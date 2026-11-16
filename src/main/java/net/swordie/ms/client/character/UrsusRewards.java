package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.UrsusRewardDao;
import java.sql.*;
import java.time.Instant;
import java.util.*;

/** Durable successful-clear payments using an official-like grade baseline. */
public final class UrsusRewards {
    public enum Result {PAID,PENDING_CAPACITY,ALREADY_RECORDED,NOTHING_PENDING,RETRY}
    public record ClearSnapshot(int rank,long clearedAt,boolean golden,double mesoRate,String resetZone,String resetDay){}
    private static final UrsusRewardDao DAO=new UrsusRewardDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    public static final String POLICY_VERSION="strategywiki-fixed-v1";
    public static final int MESO_MULTIPLIER=3;
    private static final List<String> RANKS=List.of("SSS","SS","S","A","B","C","D","E");
    private record Baseline(long normal,long golden){}
    private static final java.util.function.Supplier<Map<Integer,Baseline>> BASELINES=DataTable.cached("heroic-ursus-payouts",table->{
        var rows=new HashMap<Integer,Baseline>();
        for(var row:table.rows()){
            int level=row.i("level"),rank=RANKS.indexOf(row.str("rank"));long normal=row.l("normal_heroic_mesos"),golden=row.l("golden_heroic_mesos");
            if(level<100 || level>300 || rank<0 || normal<0 || golden<normal || !POLICY_VERSION.equals(row.str("source_key"))
                    || rows.put(level*8+rank,new Baseline(normal,golden))!=null)throw new IllegalStateException("Invalid Ursus payout row "+row.line());
        }
        if(rows.size()!=201*8)throw new IllegalStateException("Incomplete Ursus payout table");
        return Map.copyOf(rows);
    });
    private UrsusRewards(){}
    public static boolean handles(Char chr){return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot();}
    private static boolean valid(Char chr){return handles(chr) && chr.getAccount()!=null && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal() && chr.getQuestManager().getId()>0;}
    public static boolean isGoldenTime(long instant){return true;}
    public static String goldenTimeDescription(){return "always on";}
    public static ClearSnapshot captureClear(int rank,long clearedAt){
        var zone=ResetClock.zone();var wallTime=Instant.ofEpochMilli(clearedAt).atZone(zone);
        return new ClearSnapshot(rank,clearedAt,isGoldenTime(clearedAt),
                ServerRates.get(ServerRates.Rate.MESO),zone.getId(),wallTime.toLocalDate().toString());
    }
    /** The baseline's normal amount already includes the Heroic factor; Golden Time pays MESO_MULTIPLIER times it, then the saved activity rate. */
    public static long quote(int level,int rank,boolean golden,double rate){
        if(level<100 || level>300 || rank<0 || rank>=RANKS.size() || !Double.isFinite(rate)
                || rate<ServerRates.Rate.MESO.getMin() || rate>ServerRates.Rate.MESO.getMax() || rate!=Math.rint(rate))throw new IllegalArgumentException("Invalid Ursus reward input");
        var baseline=BASELINES.get().get(level*8+rank);
        return Math.multiplyExact(golden?Math.multiplyExact(baseline.normal(),(long)MESO_MULTIPLIER):baseline.normal(),(long)rate);
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static Result recordClear(Char chr,UUID instance,int rank,long clearedAt){return recordClear(chr,instance,rank,clearedAt,TX);}
    static Result recordClear(Char chr,UUID instance,int rank,long clearedAt,EconomicTransaction tx){
        return recordClear(chr,instance,captureClear(rank,clearedAt),tx);
    }
    public static Result recordClear(Char chr,UUID instance,ClearSnapshot snapshot){return recordClear(chr,instance,snapshot,TX);}
    static Result recordClear(Char chr,UUID instance,ClearSnapshot snapshot,EconomicTransaction tx){
        if(!valid(chr) || instance==null || chr.isBossPractice() || snapshot==null || snapshot.clearedAt()<=0)return Result.RETRY;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);Result[] result={Result.RETRY};HeroicMesoCredit[] credit={null};List<Quest> records=new ArrayList<>();long[] paid={0};
            var outcome=tx.execute("ursus:"+chr.getId(),UUID.randomUUID().toString(),c->{
                DAO.owner(c,chr);if(DAO.find(c,chr,instance.toString(),false)!=null){result[0]=Result.ALREADY_RECORDED;return;}
                long amount=quote(chr.getLevel(),snapshot.rank(),snapshot.golden(),snapshot.mesoRate());paid[0]=amount;
                DAO.record(c,chr,instance,snapshot.rank(),snapshot.clearedAt(),snapshot.golden(),snapshot.mesoRate(),snapshot.resetZone(),amount);
                records.addAll(clearRecords(c,chr,snapshot.resetDay()));
                for(var quest:records)DAO.saveQuest(c,chr,quest);
                credit[0]=amount==0?null:HeroicMesoCredit.prepare(chr,amount);
                if(amount==0){DAO.paid(c,chr,instance.toString(),ResetClock.millis());result[0]=Result.PAID;}
                else if(credit[0]==null)result[0]=Result.PENDING_CAPACITY;
                else{credit[0].write(c);DAO.paid(c,chr,instance.toString(),ResetClock.millis());result[0]=Result.PAID;}
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                for(var quest:records){quest.setLastSavedHash();chr.getQuestManager().getQuests().put(quest.getQRKey(),quest);}
                if(credit[0]!=null){credit[0].publish();receipt(chr,paid[0]);}
                for(var quest:records)if(quest.getQRKey()==33562)chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
                return result[0];
            }catch(RuntimeException failed){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static Result claimPending(Char chr){return claimPending(chr,TX);}
    static Result claimPending(Char chr,EconomicTransaction tx){
        if(!valid(chr))return Result.NOTHING_PENDING;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);Result[] result={Result.RETRY};HeroicMesoCredit[] credit={null};long[] paid={0};
            var outcome=tx.execute("ursus:"+chr.getId(),UUID.randomUUID().toString(),c->{
                DAO.owner(c,chr);var reward=DAO.find(c,chr,null,true);if(reward==null){result[0]=Result.NOTHING_PENDING;return;}
                if(reward.amount()==0){DAO.paid(c,chr,reward.instance(),ResetClock.millis());result[0]=Result.PAID;return;}
                paid[0]=reward.amount();credit[0]=HeroicMesoCredit.prepare(chr,reward.amount());
                if(credit[0]==null){result[0]=Result.PENDING_CAPACITY;return;}
                credit[0].write(c);DAO.paid(c,chr,reward.instance(),ResetClock.millis());result[0]=Result.PAID;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{if(credit[0]!=null){credit[0].publish();receipt(chr,paid[0]);}return result[0];}catch(RuntimeException failed){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static void receipt(Char chr,long mesos){chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained mesos: %,d.",mesos));}
    private static Quest copy(Char chr,int id){
        var old=chr.getQuestManager().getQuestById(id);var q=new Quest(id,old==null?QuestStatus.Started:old.getStatus());
        if(old!=null){q.setId(old.getId());q.setQrValue(old.getCustomQrValue());q.setQrValueEx(old.getCustomQrValueEx());q.setCompletedTime(old.getCompletedTime());}return q;
    }
    private static Map<String,String> properties(String raw){
        Map<String,String> values=new LinkedHashMap<>();if(raw!=null)for(String part:raw.split(";")){int split=part.indexOf('=');if(split>0)values.put(part.substring(0,split),part.substring(split+1));}return values;
    }
    private static long integer(String value){try{return Math.max(0,Long.parseLong(value));}catch(Exception e){return 0;}}
    private static String encode(Map<String,String> values){var out=new StringJoiner(";");values.forEach((k,v)->out.add(k+"="+v));return out.toString();}
    private static List<Quest> clearRecords(Connection c,Char chr,String day)throws SQLException{
        var clear=copy(chr,33562);var values=properties(clear.getCustomQrValue());var stored=properties(DAO.questValue(c,chr,33562));
        values.put("clear",String.valueOf(Math.addExact(Math.max(integer(values.get("clear")),integer(stored.get("clear"))),1)));clear.setQrValue(encode(values));
        var pq=copy(chr,GameConstants.PARTY_QUEST_QR);var p=properties(pq.getCustomQrValue());var previous=properties(DAO.questValue(c,chr,GameConstants.PARTY_QUEST_QR));
        long entries=0,clears=0,rewards=0;
        for(var source:List.of(p,previous)){
            String[] fields=source.getOrDefault("ursus","").split(",");if(fields.length<4)continue;
            if(fields[0].equals(day))entries=Math.max(entries,integer(fields[1]));clears=Math.max(clears,integer(fields[2]));rewards=Math.max(rewards,integer(fields[3]));
        }
        p.put("ursus",day+","+entries+","+Math.addExact(clears,1)+","+rewards);pq.setQrValue(encode(p));return List.of(clear,pq);
    }
    public static String message(Result result){return switch(result){
        case PAID->"Your Ursus reward has been paid. Check your mesos and Golden Maple Leaves.";
        case PENDING_CAPACITY->"Your Ursus reward is saved but has not been paid. Make room for mesos or Golden Maple Leaves, then speak to Jawad to collect it.";
        case ALREADY_RECORDED->"This Ursus clear is already recorded. Speak to Jawad if a reward is still pending.";
        case NOTHING_PENDING->"You have no pending Ursus rewards.";
        case RETRY->"The Ursus reward could not be confirmed. Reconnect before trying again.";
    };}
}
