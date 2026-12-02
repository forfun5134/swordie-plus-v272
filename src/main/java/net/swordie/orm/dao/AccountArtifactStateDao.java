package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.*;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.util.ResetClock;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Never participates in legacy AccountDao/CharDao saves. Callers hold the Artifact scope lock. */
public final class AccountArtifactStateDao {
    public boolean owner(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.accid=? AND ch.userid=? AND a.userid=ch.userid AND a.worldid=? FOR UPDATE")) {
            s.setInt(1,chr.getId());s.setInt(2,chr.getAccount().getId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());
            try(var r=s.executeQuery()){return r.next();}
        }
    }
    /** @param settings the account's world's game settings, read before the caller's transaction began */
    public AccountArtifactState initialize(Connection c,Char chr,FeatureValues settings)throws SQLException {
        int id=chr.getAccount().getId();
        if(!owner(c,chr))throw new SQLException("Artifact owner mismatch");
        // A live launcher override seeds only the first world-account row, never an existing balance.
        update(c,"INSERT IGNORE INTO heroic_artifact_state(account_id,world_id,week_key,points) VALUES(?,?,?,?)",id,chr.getAccount().getWorldId(),AccountArtifactService.weekKey(),
                AccountArtifactService.heroic(chr)?settings.getInt(ServerFeatures.Feature.HEROIC_ARTIFACT_STARTING_POINTS):0);
        var state=loadForUpdate(c,id);
        try(var s=c.prepareStatement("SELECT world_id FROM heroic_artifact_state WHERE account_id=?")){
            s.setInt(1,id);try(var r=s.executeQuery()){if(!r.next() || r.getInt(1)!=chr.getAccount().getWorldId())throw new SQLException("Artifact world mismatch");}
        }
        boolean changed=false;
        var crystals=new TreeMap<>(state.crystals());
        for(int i=0;i<ArtifactData.getCrystalReqLevels().size();i++)if(state.level()>=ArtifactData.getCrystalReqLevels().get(i) && !crystals.containsKey(i)){
            crystals.put(i,new AccountArtifactState.Crystal(i,1,ArtifactData.getStatSkills().subList(0,3),ResetClock.millis()+30L*86400000));changed=true;
        }
        String week=AccountArtifactService.weekKey();boolean reset=!week.equals(state.weekKey());
        if(reset || changed){
            state=new AccountArtifactState(state.revision()+1,state.level(),state.exp(),state.points(),state.freeAp(),reset?Map.of():state.missionProgress(),crystals,week,
                    reset?"":state.attendanceDay(),reset?0:state.attendance(),reset?0:state.mobCount());
            save(c,id,state);
        }
        return loadForUpdate(c,id);
    }
    public AccountArtifactState loadForUpdate(Connection c,int id)throws SQLException {
        long revision;int level,exp,points,attendance,mobs;String week,day;
        try(var s=c.prepareStatement("SELECT revision,level,exp,points,week_key,attendance_day,attendance,mob_count FROM heroic_artifact_state WHERE account_id=? FOR UPDATE")){
            s.setInt(1,id);try(var r=s.executeQuery()){
                if(!r.next())throw new SQLException("Artifact state missing");revision=r.getLong(1);level=r.getInt(2);exp=r.getInt(3);points=r.getInt(4);week=r.getString(5);day=r.getString(6);attendance=r.getInt(7);mobs=r.getInt(8);
            }
        }
        if(level<1 || level>ArtifactData.LEVELS.length)throw new SQLException("Invalid Artifact level");
        Map<Integer,AccountArtifactState.Crystal> crystals=new TreeMap<>();int ap=ArtifactData.LEVELS[level-1][2];
        try(var s=c.prepareStatement("SELECT crystal_id,level,skill1,skill2,skill3,expires_at FROM heroic_artifact_crystals WHERE account_id=? ORDER BY crystal_id FOR UPDATE")){
            s.setInt(1,id);try(var r=s.executeQuery()){while(r.next()){
                var crystal=new AccountArtifactState.Crystal(r.getInt(1),r.getInt(2),List.of(r.getInt(3),r.getInt(4),r.getInt(5)),r.getLong(6));crystals.put(crystal.id(),crystal);
                if(crystal.level()<1 || crystal.level()>ArtifactData.getMaxSlotLevel())throw new SQLException("Invalid crystal level");
                ap-=spent(crystal.level());
            }}
        }
        // Crystal levels the account level's AP can't pay for (a merged account) go back to 1, which gives the AP back.
        if(ap<0){update(c,"UPDATE heroic_artifact_crystals SET level=1 WHERE account_id=?",id);return loadForUpdate(c,id);}
        Map<Integer,Integer> progress=new TreeMap<>();
        try(var s=c.prepareStatement("SELECT kind,progress_key,value FROM heroic_artifact_progress WHERE account_id=? AND period_key=? AND kind IN ('common','boss')")){
            s.setInt(1,id);s.setString(2,week);try(var r=s.executeQuery()){while(r.next()){
                int key=Integer.parseInt(r.getString(2));progress.put(r.getString(1).equals("boss")?-key-1:key,r.getInt(3));
            }}
        }
        // Only the three highest clears appear as completed in the weekly UI.
        var bosses=progress.entrySet().stream().filter(e->e.getKey()<0).sorted(Map.Entry.<Integer,Integer>comparingByValue().reversed().thenComparingInt(Map.Entry::getKey)).toList();
        for(int i=ArtifactData.getHuntMaxCount();i<bosses.size();i++)progress.remove(bosses.get(i).getKey());
        return new AccountArtifactState(revision,level,exp,points,ap,progress,crystals,week,day,attendance,mobs);
    }
    private static int spent(int level){int ap=0;for(int l=2;l<=level;l++)ap+=ArtifactData.getEnforcePoint(l);return ap;}
    public void save(Connection c,int id,AccountArtifactState state)throws SQLException {
        for(var cr:state.crystals().values())update(c,"INSERT INTO heroic_artifact_crystals(account_id,crystal_id,level,skill1,skill2,skill3,expires_at) VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE level=VALUES(level),skill1=VALUES(skill1),skill2=VALUES(skill2),skill3=VALUES(skill3),expires_at=VALUES(expires_at)",id,cr.id(),cr.level(),cr.skillIds().get(0),cr.skillIds().get(1),cr.skillIds().get(2),cr.expiresAt());
        update(c,"UPDATE heroic_artifact_state SET revision=?,level=?,exp=?,points=?,attendance_day=?,attendance=?,mob_count=?,week_key=? WHERE account_id=?",
                state.revision(),state.level(),state.exp(),state.points(),state.attendanceDay(),state.attendance(),state.mobCount(),state.weekKey(),id);
    }
    /** The first day of the week the account's Artifact Booster no longer covers (epoch day), 0 for none. */
    public int boosterUntil(Connection c,int id)throws SQLException {
        try(var s=c.prepareStatement("SELECT value FROM heroic_artifact_progress WHERE account_id=? AND period_key='LIFETIME' AND kind='booster' AND progress_key='until'")){
            s.setInt(1,id);
            try(var r=s.executeQuery()){return r.next()?r.getInt(1):0;}
        }
    }
    public void setBoosterUntil(Connection c,int id,int epochDay)throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,'LIFETIME','booster','until',?) ON DUPLICATE KEY UPDATE value=VALUES(value)")){
            s.setInt(1,id);s.setInt(2,epochDay);s.executeUpdate();
        }
    }
    /** The Artifact EXP the week's Normal Missions (the weekly ones and the boss hunts) have paid so far. */
    public int normalMissionExp(Connection c,int id,String week)throws SQLException {
        try(var s=c.prepareStatement("SELECT COALESCE(SUM(earned_exp),0) FROM heroic_artifact_receipts WHERE account_id=? AND (receipt_key LIKE ? OR receipt_key LIKE ?)")){
            s.setInt(1,id);s.setString(2,"common:"+week+":%");s.setString(3,"boss:"+week+":%");
            try(var r=s.executeQuery()){return r.next()?(int)Math.min(Integer.MAX_VALUE,r.getLong(1)):0;}
        }
    }
    public int topBossTotal(Connection c,int id,String week)throws SQLException {
        try(var s=c.prepareStatement("SELECT value FROM heroic_artifact_progress WHERE account_id=? AND period_key=? AND kind='boss' ORDER BY value DESC LIMIT ?")){
            s.setInt(1,id);s.setString(2,week);s.setInt(3,ArtifactData.getHuntMaxCount());int total=0;
            try(var r=s.executeQuery()){while(r.next())total=Math.addExact(total,r.getInt(1));}return total;
        }
    }
}
