package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ArtifactMissionType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.loaders.ArtifactData.SpecialMission;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.AccountArtifactStateDao;
import org.apache.logging.log4j.*;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Server-observed lifetime milestones; native actions 5/6 collect them explicitly, once per world account. */
public final class ArtifactMissionService {
    public enum Result {GRANTED,ALREADY_CLAIMED,INELIGIBLE,RETRY}
    private static final Logger log=LogManager.getLogger();
    private static final AccountArtifactStateDao DAO=new AccountArtifactStateDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Map<Integer,Integer> RECORDS=Map.of(0,503135,1,503136,2,503137,3,503138,10,503383);
    private ArtifactMissionService(){}
    private static boolean valid(Char chr){return AccountArtifactService.available(chr);}
    private interface Work {Result run(Connection c,List<AccountArtifactService.Done> paid)throws SQLException;}
    private static Result execute(Char chr,EconomicTransaction tx,Work work){
        if(!valid(chr))return Result.INELIGIBLE;
        var settings=ServerFeatures.forAccount(chr.getAccount());
        boolean held=AccountArtifactService.lock(chr);
        try {
            Result[] result={Result.RETRY};AccountArtifactState[] states=new AccountArtifactState[2];List<AccountArtifactService.Done> paid=new ArrayList<>();
            var outcome=tx.execute("artifact:"+chr.getAccount().getId(),UUID.randomUUID().toString(),c->{
                paid.clear();states[0]=DAO.initialize(c,chr,settings);result[0]=work.run(c,paid);states[1]=DAO.loadForUpdate(c,chr.getAccount().getId());
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){AccountArtifactService.quarantine(chr,null);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{AccountArtifactService.publish(chr,states[0],states[1],paid);}catch(RuntimeException failed){AccountArtifactService.quarantine(chr,failed);return Result.RETRY;}
            return result[0];
        }finally{CharacterMutation.unlock(held);}
    }
    public static void onQuestCompleted(Char chr,int questId){
        if(!valid(chr))return;
        var missions=ArtifactData.getSpecialMissionsForQuest(questId);
        if(missions.isEmpty())return;
        var result=execute(chr,TX,(c,paid)->{observe(c,chr,missions,Facts.live(chr));return Result.INELIGIBLE;});
        if(result==Result.RETRY)log.warn("Artifact quest observation will be reconciled for character {}, quest {}",chr.getId(),questId);
    }
    public static void reconcile(Char chr){
        if(!valid(chr))return;
        var result=execute(chr,TX,(c,paid)->{observe(c,chr,ArtifactData.getSpecialMissions().values(),facts(c,chr));return Result.INELIGIBLE;});
        if(result==Result.RETRY)AccountArtifactService.failed(chr,"Artifact mission progress could not be confirmed");
    }
    /** Called only by the existing successful floor-clear paths, never by a packet or floor-entry hook. */
    public static void onFloorCleared(Char chr,boolean oz,int floor){
        if(!valid(chr) || chr.isBossPractice() || floor<1 || floor>(oz?50:100))return;
        int quest=oz?42002:3893;String key=oz?"tf":"Floor";
        var result=execute(chr,TX,(c,paid)->{
            update(c,"INSERT INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,'LIFETIME','qrex',?,?) ON DUPLICATE KEY UPDATE value=GREATEST(value,VALUES(value))",chr.getAccount().getId(),quest+":"+key,floor);
            var facts=new Facts();facts.value(quest+":"+key,floor);observe(c,chr,ArtifactData.getSpecialMissionsForQuest(quest),facts);return Result.INELIGIBLE;
        });
        if(result==Result.RETRY)AccountArtifactService.failed(chr,"Artifact cleared floor could not be confirmed");
    }
    public static Result claim(Char chr,int mission){return claim(chr,mission,TX);}
    static Result claim(Char chr,int mission,EconomicTransaction tx){
        var m=ArtifactData.getSpecialMissions().get(mission);
        if(m==null || !m.supported() || !RECORDS.containsKey(m.id()/100))return Result.INELIGIBLE;
        return execute(chr,tx,(c,paid)->{
            observe(c,chr,List.of(m),facts(c,chr));return collect(c,chr,m,paid);
        });
    }
    public static Result claimAll(Char chr){return claimAll(chr,TX);}
    static Result claimAll(Char chr,EconomicTransaction tx){
        return execute(chr,tx,(c,paid)->{
            var missions=ArtifactData.getSpecialMissions().values();observe(c,chr,missions,facts(c,chr));boolean granted=false;
            for(var m:missions)if(m.supported() && collect(c,chr,m,paid)==Result.GRANTED)granted=true;
            return granted?Result.GRANTED:Result.INELIGIBLE;
        });
    }
    private static Result collect(Connection c,Char chr,SpecialMission m,List<AccountArtifactService.Done> paid)throws SQLException {
        int id=chr.getAccount().getId(),state=state(c,id,m.id());
        if(state==2)return Result.ALREADY_CLAIMED;
        if(state!=1)return Result.INELIGIBLE;
        boolean awarded=AccountArtifactService.award(c,chr,"special:"+m.id(),m.exp(),m.points());
        update(c,"UPDATE heroic_artifact_progress SET value=2 WHERE account_id=? AND period_key='LIFETIME' AND kind='special' AND progress_key=?",id,String.valueOf(m.id()));
        if(awarded)paid.add(new AccountArtifactService.Done(ArtifactMissionType.SPECIAL,m.id(),m.exp(),m.points(),false));
        return awarded?Result.GRANTED:Result.ALREADY_CLAIMED;
    }
    private static int state(Connection c,int id,int mission)throws SQLException {
        try(var s=c.prepareStatement("SELECT value FROM heroic_artifact_progress WHERE account_id=? AND period_key='LIFETIME' AND kind='special' AND progress_key=?")){
            s.setInt(1,id);s.setString(2,String.valueOf(mission));try(var r=s.executeQuery()){return r.next()?r.getInt(1):0;}
        }
    }
    private static void observe(Connection c,Char chr,Collection<SpecialMission> missions,Facts f)throws SQLException {
        int id=chr.getAccount().getId();
        for(var m:missions){
            if(!m.supported() || !RECORDS.containsKey(m.id()/100))continue;
            boolean eligible=switch(m.type()){
                case "setQuestComplete" -> f.completed.contains(m.questId());
                case "qrexIntValue" -> bossProof(c,id,m) || !m.bossRecord() && f.values.getOrDefault(m.questId()+":"+m.key(),Set.of()).stream().anyMatch(m::compares);
                case "symbolLevelUp" -> f.symbols.getOrDefault(m.itemId(),0)>=m.value();
                case "monsterCollectionCount" -> f.collection.size()>=m.value();
                default -> false;
            };
            if(eligible)update(c,"INSERT IGNORE INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,'LIFETIME','special',?,1)",id,String.valueOf(m.id()));
        }
    }
    private static boolean bossProof(Connection c,int id,SpecialMission m)throws SQLException {
        try(var s=c.prepareStatement("SELECT value FROM heroic_artifact_progress WHERE account_id=? AND period_key='LIFETIME' AND kind='qrex' AND progress_key=?")){
            s.setInt(1,id);s.setString(2,m.questId()+":"+m.key());try(var r=s.executeQuery()){return r.next() && m.compares(r.getInt(1));}
        }
    }
    private static final class Facts {
        final Set<Integer> completed=new HashSet<>(),collection=new HashSet<>();
        final Map<String,Set<Integer>> values=new HashMap<>();final Map<Integer,Integer> symbols=new HashMap<>();
        void value(String key,int value){values.computeIfAbsent(key,k->new HashSet<>()).add(value);}
        void quest(int id,int status,String qr){
            if(status==QuestStatus.Completed.ordinal())completed.add(id);
            if(qr!=null)for(var pair:qr.split(";")){
                int split=pair.indexOf('=');if(split<1)continue;
                try{
                    int amount=Integer.parseInt(pair.substring(split+1));String key=pair.substring(0,split);value(id+":"+key,amount);
                    // Existing die_dojang stores the highest successfully cleared floor here.
                    if(id==3887 && key.equals("best") && amount>=1 && amount<=100)value("3893:Floor",amount);
                }catch(NumberFormatException ignored){}
            }
        }
        static Facts live(Char chr){
            var f=new Facts();
            for(var q:chr.getQuestManager().getQuests().values())f.quest(q.getQRKey(),q.getStatus().ordinal(),q.getCustomQrValue());
            // Legion rank has an account authority; a client-facing quest projection is not proof of rank.
            f.values.remove("18771:rank");f.value("18771:rank",chr.getAccount().getUnionRankOrZero());
            f.collection.addAll(chr.getAccount().getMonsterCollection().getMobs());
            for(var inventory:List.of(chr.getEquipInventory(),chr.getEquippedInventory()))for(var item:inventory.getItems())
                if(item instanceof Equip equip)f.symbols.merge(equip.getItemId(),(int)equip.getSymbolLevel(),Math::max);
            return f;
        }
    }
    private static Facts facts(Connection c,Char chr)throws SQLException {
        var f=Facts.live(chr);int id=chr.getAccount().getId();
        // Other characters contribute only through this world account's owned source rows.
        try(var s=c.prepareStatement("SELECT q.QRKey,q.status,q.qrValue FROM quests q JOIN characters ch ON ch.questmanager=q.questmanager_id WHERE ch.accid=? AND ch.userid=?")){
            s.setInt(1,id);s.setInt(2,chr.getUserId());try(var r=s.executeQuery()){while(r.next())if(r.getInt(1)!=18771)f.quest(r.getInt(1),r.getInt(2),r.getString(3));}
        }
        try(var s=c.prepareStatement("SELECT u.unionRank FROM accounts a JOIN unions u ON u.id=a.unionid WHERE a.id=?")){
            s.setInt(1,id);try(var r=s.executeQuery()){if(r.next())f.value("18771:rank",r.getInt(1));}
        }
        try(var s=c.prepareStatement("SELECT i.itemId,i.symbolLevel FROM items i JOIN characters ch ON i.inventoryid IN (ch.equipinventory,ch.equippedinventory) WHERE ch.accid=? AND ch.userid=? AND i.symbolLevel>0")){
            s.setInt(1,id);s.setInt(2,chr.getUserId());try(var r=s.executeQuery()){while(r.next())f.symbols.merge(r.getInt(1),r.getInt(2),Math::max);}
        }
        boolean collectionAuthority=chr.getAccount().getMonsterCollection().isHeroicAuthority();
        try(var s=c.prepareStatement(collectionAuthority?"SELECT mob_id FROM heroic_collection_mobs WHERE account_id=?":"SELECT m.mobid FROM monster_collection_mobs m JOIN accounts a ON a.monstercollectionid=m.collectionid WHERE a.id=?")){
            s.setInt(1,id);try(var r=s.executeQuery()){while(r.next())f.collection.add(r.getInt(1));}
        }
        return f;
    }
    /** Native 140097330/1411FA9D0: 100 state digits per mapped quest, 0 locked / 1 ready / 2 collected. */
    static void project(Char chr,boolean send){
        if(!valid(chr))return;
        Map<Integer,StringBuilder> groups=new TreeMap<>();RECORDS.keySet().forEach(g->groups.put(g,new StringBuilder("0".repeat(100))));
        try(var c=HikariCPDataSource.getConnection();var s=c.prepareStatement("SELECT progress_key,value FROM heroic_artifact_progress WHERE account_id=? AND period_key='LIFETIME' AND kind='special'")){
            s.setInt(1,chr.getAccount().getId());try(var r=s.executeQuery()){while(r.next()){
                int mission=Integer.parseInt(r.getString(1)),state=r.getInt(2);var m=ArtifactData.getSpecialMissions().get(mission);var group=groups.get(mission/100);
                if(m!=null && m.supported() && group!=null && (state==1 || state==2))group.setCharAt(mission%100,(char)('0'+state));
            }}
            c.rollback();
        }catch(SQLException e){throw new IllegalStateException("Artifact mission projection could not be loaded",e);}
        for(var entry:groups.entrySet())AccountArtifactService.record(chr,RECORDS.get(entry.getKey()),"missionState="+entry.getValue(),send);
    }
}
