package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.UrsusRewards;
import net.swordie.ms.client.character.quest.Quest;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Caller holds the character economic scope and owns the commit. */
public final class UrsusRewardDao {
    public record Reward(String instance,long amount,long clearedAt,boolean golden,Long paidAt){}
    public void owner(Connection c,Char chr)throws SQLException{
        try(var s=c.prepareStatement("SELECT cs.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata JOIN characterstats cs ON cs.id=ad.characterstat WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND cs.id=? AND ch.questmanager=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getAccount().getId());s.setInt(4,chr.getAccount().getWorldId());s.setInt(5,chr.getAvatarData().getCharacterStat().getId());s.setLong(6,chr.getQuestManager().getId());
            try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Ursus reward owner mismatch");}
        }
    }
    public Reward find(Connection c,Char chr,String instance,boolean pending)throws SQLException{
        String filter=pending?"paid_at IS NULL":"instance_id=?";
        try(var s=c.prepareStatement("SELECT instance_id,amount,cleared_at,golden_time,paid_at FROM heroic_ursus_rewards WHERE character_id=? AND user_id=? AND account_id=? AND world_id=? AND "+filter+" ORDER BY cleared_at,instance_id LIMIT 1 FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getAccount().getId());s.setInt(4,chr.getAccount().getWorldId());if(!pending)s.setString(5,instance);
            try(var r=s.executeQuery()){if(!r.next())return null;long paid=r.getLong(5);boolean unpaid=r.wasNull();return new Reward(r.getString(1),r.getLong(2),r.getLong(3),r.getBoolean(4),unpaid?null:paid);}
        }
    }
    public void record(Connection c,Char chr,UUID instance,int rank,long cleared,boolean golden,double rate,String resetZone,long amount)throws SQLException{
        update(c,"INSERT INTO heroic_ursus_rewards(instance_id,character_id,user_id,account_id,world_id,level,rank_no,cleared_at,golden_time,reset_zone,meso_rate,policy_version,amount) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                instance.toString(),chr.getId(),chr.getUserId(),chr.getAccount().getId(),chr.getAccount().getWorldId(),chr.getLevel(),rank,cleared,golden,resetZone,rate,UrsusRewards.POLICY_VERSION,amount);
    }
    public void paid(Connection c,Char chr,String instance,long when)throws SQLException{
        if(update(c,"UPDATE heroic_ursus_rewards SET paid_at=? WHERE instance_id=? AND character_id=? AND paid_at IS NULL",when,instance,chr.getId())!=1)throw new SQLException("Ursus payment already changed");
    }
    public String questValue(Connection c,Char chr,int quest)throws SQLException{
        try(var s=c.prepareStatement("SELECT qrValue FROM quests WHERE questmanager_id=? AND QRKey=? FOR UPDATE")){
            s.setLong(1,chr.getQuestManager().getId());s.setInt(2,quest);try(var r=s.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    public void saveQuest(Connection c,Char chr,Quest quest)throws SQLException{new BeginnerRewardClaimDao().completeQuest(c,chr.getQuestManager().getId(),quest);}
}
