package net.swordie.ms.client.character;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.BeginnerRewardClaimDao;
import java.sql.*;
import java.util.*;
import java.time.DayOfWeek;
import net.swordie.ms.world.field.instance.instancehelper.arcane.ArcaneWeekly;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** GMS v271 activity rewards. Numeric provenance is recorded in heroic-v271-daily-activities.md. */
public final class ArcaneRewards {
    private static final org.apache.logging.log4j.Logger log=org.apache.logging.log4j.LogManager.getLogger();
    public enum Result { GRANTED, ALREADY_CLAIMED, INELIGIBLE, NO_SPACE, RETRY }
    public record Region(int daily,int content,int coupon,int prerequisite,int level,long dailyExp,long weeklyExp){}
    private static final List<Region> REGIONS=List.of(
            new Region(38451,34170,2635509,34120,200,732132258L,187726220L),
            new Region(38455,34222,2635510,34218,210,2141658246L,549143140L),
            new Region(38459,34341,2635511,34331,220,3189098250L,817717500L),
            new Region(38463,16214,2635512,34478,225,3305187639L,847484010L),
            new Region(38467,39077,2635513,34272,230,4398266165L,1127760555L),
            new Region(38471,34596,2635514,37871,235,4530843954L,1161754860L));
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private ArcaneRewards(){}
    public static boolean heroic(Char chr){return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot();}
    public static Region daily(int quest){return REGIONS.stream().filter(r->quest>=r.daily() && quest<r.daily()+3).findFirst().orElse(null);}
    public static boolean handles(Char chr,int quest){return heroic(chr) && daily(quest)!=null;}
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    private static void owner(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata JOIN inventories i ON i.id=ch.consumeinventory WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.id=? AND a.worldid=? AND ch.questmanager=? AND i.id=? AND ad.characterstat=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getId());s.setInt(5,chr.getAccount().getWorldId());
            s.setLong(6,chr.getQuestManager().getId());s.setLong(7,chr.getConsumeInventory().getId());s.setLong(8,chr.getAvatarData().getCharacterStat().getId());
            try(var r=s.executeQuery()){if(!r.next())reject(Result.INELIGIBLE);}
        }
    }
    private static boolean eligible(Char chr,Region region){return heroic(chr) && region!=null && chr.getAccount()!=null && chr.getUserId()>0
            && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal() && chr.getLevel()>=region.level() && chr.getQuestManager().hasQuestCompleted(region.prerequisite());}
    static long scalar(Connection c,String sql,Object... args)throws SQLException {
        try(var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){return r.next()?r.getLong(1):0;}}
    }
    public static Result claimDaily(Char chr,int questId,boolean requestExp){return claimDaily(chr,questId,requestExp,TX);}
    static Result claimDaily(Char chr,int questId,boolean requestExp,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            var region=daily(questId);if(!eligible(chr,region))return Result.INELIGIBLE;
            CharacterMutation.requireMutable(chr);String day=ResetClock.today().toString();
            Prepared[] prepared={null};String scope="arcane:"+chr.getAccount().getId();
            var outcome=transactions.execute(scope,"daily:"+chr.getId()+":"+region.daily()+":"+day+":"+requestExp,c->{
                owner(c,chr);
                int claimed=(int)scalar(c,"SELECT quest_id FROM heroic_arcane_daily WHERE character_id=? AND region=? AND period=?",chr.getId(),region.daily(),day);
                var quest=chr.getQuestManager().getQuestById(questId);
                if(claimed==0 && (quest==null || quest.getStatus()!=QuestStatus.Started || quest.getProgressRequirements().isEmpty() || !quest.isComplete(chr)))reject(Result.INELIGIBLE);
                if(claimed!=0 && claimed!=questId)reject(Result.ALREADY_CLAIMED);
                boolean exp=requestExp && scalar(c,"SELECT claims FROM heroic_arcane_exp WHERE account_id=? AND region=? AND kind='D' AND period=?",chr.getAccount().getId(),region.daily(),day)==0;
                if(claimed!=0 && !exp)reject(Result.ALREADY_CLAIMED);
                var p=new Prepared(chr);prepared[0]=p;
                if(claimed==0){
                    if(!p.inventory.add(region.coupon(),40))reject(Result.NO_SPACE);
                    update(c,"INSERT INTO heroic_arcane_daily(character_id,region,period,quest_id) VALUES(?,?,?,?)",chr.getId(),region.daily(),day,questId);
                    p.quest=new Quest(questId,QuestStatus.Completed);p.quest.setCompletedTime(FileTime.fromEpochMillis(ResetClock.millis()));
                }
                if(exp){
                    update(c,"INSERT INTO heroic_arcane_exp(account_id,region,kind,period,claims) VALUES(?,?,'D',?,1)",chr.getAccount().getId(),region.daily(),day);
                    p.exp=ArcaneExperience.prepare(chr,region.dailyExp());p.expAmount=region.dailyExp();
                }
                p.write(c);
            });
            return finish(chr,outcome,prepared[0]);
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static Result finish(Char chr,EconomicTransaction.Outcome outcome,Prepared p){
        if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.ALREADY_CLAIMED;
        if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
        if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
        try{p.publish();}catch(RuntimeException e){log.error("Could not publish committed Arcane reward for character {}",chr.getId(),e);quarantine(chr);return Result.RETRY;}
        try{ChallengerWorld.onSymbolDaily(chr);}catch(RuntimeException e){log.error("Challenger World symbol daily failed for character {}",chr.getId(),e);}
        return Result.GRANTED;
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static Region content(int id){return REGIONS.stream().filter(r->r.content()==id).findFirst().orElse(null);}
    private static String week(){return ResetClock.weekStart(DayOfWeek.THURSDAY).toString();}
    private static void seedWeek(Connection c,Char chr,Region region,String period)throws SQLException {
        // Keep current legacy counters when upgrading an existing character. The ledger owns later changes.
        int count=0,instant=0;var q=chr.getQuestManager().getQuestById(region.content());
        if(q!=null)try{
            var date=java.time.LocalDate.parse(q.getProperty("lastDate"),java.time.format.DateTimeFormatter.ofPattern("yy/MM/dd"));
            if(ResetClock.weekStart(date,DayOfWeek.THURSDAY).toString().equals(period)){
                count=Math.max(0,Integer.parseInt(q.getProperty("wCount")));instant=Math.max(0,Integer.parseInt(q.getProperty("iCount")));
            }
        }catch(RuntimeException ignored){}
        update(c,"INSERT IGNORE INTO heroic_arcane_weekly(character_id,region,period,clears,instant) VALUES(?,?,?,?,?)",chr.getId(),region.daily(),period,count,instant);
    }
    /** Called only by the server's final successful instance callback, never from a client clear flag. */
    public static Result recordCompletion(Char chr,int contentQuestId,UUID completionId){
        return recordCompletion(chr,contentQuestId,completionId,ResetClock.millis());
    }
    /** Retries keep the original completion instant, including across a weekly reset. Only RETRY is worth retrying. */
    public static Result recordCompletion(Char chr,int contentQuestId,UUID completionId,long clearedAt){return recordCompletion(chr,contentQuestId,completionId,clearedAt,TX);}
    static Result recordCompletion(Char chr,int contentQuestId,UUID completionId,long clearedAt,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            var r=content(contentQuestId);if(!eligible(chr,r) || completionId==null || clearedAt<=0 || clearedAt>ResetClock.millis() || !ArcaneWeekly.isOpen(chr))return Result.INELIGIBLE;
            if(chr.isGiftCommitUncertain())return Result.RETRY;
            CharacterMutation.requireMutable(chr);String period=ResetClock.weekStart(ResetClock.dayOf(clearedAt),DayOfWeek.THURSDAY).toString();
            var outcome=transactions.execute("arcane:"+chr.getAccount().getId(),"clear:"+completionId+":"+chr.getId(),c->{
                owner(c,chr);seedWeek(c,chr,r,period);
                if(!ArcaneWeekly.unlimited(chr) && count(c,chr,r,period,"clears")>=ArcaneWeekly.limit(r.content()))reject(Result.INELIGIBLE);
                update(c,"INSERT INTO heroic_arcane_completions(run_id,character_id,account_id,region,period,cleared_at) VALUES(?,?,?,?,?,?)",completionId.toString(),chr.getId(),chr.getAccount().getId(),r.daily(),period,clearedAt);
                update(c,"UPDATE heroic_arcane_weekly SET clears=clears+1 WHERE character_id=? AND region=? AND period=?",chr.getId(),r.daily(),period);
                update(c,"INSERT IGNORE INTO heroic_arcane_unlocks(character_id,region) VALUES(?,?)",chr.getId(),r.daily());
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN)quarantine(chr);
            if(outcome==EconomicTransaction.Outcome.COMMITTED){mirror(chr,r);return Result.GRANTED;}
            if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED){mirror(chr,r);return Result.ALREADY_CLAIMED;}
            return Result.RETRY;
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static int count(Connection c,Char chr,Region region,String period,String field)throws SQLException {
        if(!Set.of("clears","instant").contains(field))throw new IllegalArgumentException("Counter");
        return (int)scalar(c,"SELECT "+field+" FROM heroic_arcane_weekly WHERE character_id=? AND region=? AND period=?",chr.getId(),region.daily(),period);
    }
    private static boolean unlocked(Connection c,Char chr,Region r)throws SQLException {
        var q=chr.getQuestManager().getQuestById(r.content());
        return q!=null && "1".equals(q.getProperty("first")) || scalar(c,"SELECT COUNT(*) FROM heroic_arcane_unlocks WHERE character_id=? AND region=?",chr.getId(),r.daily())>0;
    }
    private static int instantLeft(Connection c,Char chr,Region r,String period)throws SQLException {
        if(!ArcaneWeekly.isOpen(chr) || !unlocked(c,chr,r))return 0;
        int allowed=0,idx=REGIONS.indexOf(r),clears=count(c,chr,r,period,"clears"),instant=count(c,chr,r,period,"instant");
        for(int i=idx+1;i<=idx+2 && i<REGIONS.size();i++)if(unlocked(c,chr,REGIONS.get(i)))allowed++;
        // Esfera has no later Arcane content: its third clear is available after two manual clears.
        if(idx==5 && clears-instant>=2)allowed=1;
        return ArcaneWeekly.unlimited(chr)?allowed:Math.max(0,Math.min(allowed-instant,ArcaneWeekly.limit(r.content())-clears));
    }
    public static int clears(Char chr,int contentQuestId){return viewCount(chr,contentQuestId,false);}
    public static int instantLeft(Char chr,int contentQuestId){return viewCount(chr,contentQuestId,true);}
    private static int viewCount(Char chr,int contentQuestId,boolean instant){
        var r=content(contentQuestId);if(!eligible(chr,r))return instant?0:ArcaneWeekly.limit(contentQuestId);
        CharacterMutation.LOCK.lock();
        try(var c=HikariCPDataSource.getConnection()){
            seedWeek(c,chr,r,week());int result=instant?instantLeft(c,chr,r,week()):count(c,chr,r,week(),"clears");c.commit();return result;
        }catch(SQLException e){log.warn("Could not read Arcane weekly counters",e);return instant?0:Integer.MAX_VALUE;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    public static UUID pending(Char chr,int contentQuestId){
        var r=content(contentQuestId);if(!eligible(chr,r))return null;
        try(var c=HikariCPDataSource.getConnection();var s=c.prepareStatement("SELECT run_id FROM heroic_arcane_completions WHERE character_id=? AND account_id=? AND region=? AND claimed=FALSE ORDER BY cleared_at,run_id LIMIT 1")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getAccount().getId());s.setInt(3,r.daily());try(var rows=s.executeQuery()){return rows.next()?UUID.fromString(rows.getString(1)):null;}
        }catch(SQLException e){log.warn("Could not read pending Arcane rewards",e);return null;}
    }
    public static Result claimWeekly(Char chr,int contentQuestId,boolean instant,UUID completionId){return claimWeekly(chr,contentQuestId,instant,completionId,TX);}
    static Result claimWeekly(Char chr,int contentQuestId,boolean instant,UUID completionId,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            var r=content(contentQuestId);if(!eligible(chr,r) || !instant && completionId==null)return Result.INELIGIBLE;
            CharacterMutation.requireMutable(chr);Prepared[] prepared={null};String current=week();
            String operation=instant?"instant:"+UUID.randomUUID():"weekly:"+completionId+":"+chr.getId();
            var outcome=transactions.execute("arcane:"+chr.getAccount().getId(),operation,c->{
                owner(c,chr);String period=current;
                if(instant){seedWeek(c,chr,r,period);if(instantLeft(c,chr,r,period)<=0)reject(Result.INELIGIBLE);}
                else try(var s=c.prepareStatement("SELECT period,claimed FROM heroic_arcane_completions WHERE run_id=? AND character_id=? AND account_id=? AND region=? FOR UPDATE")){
                    s.setString(1,completionId.toString());s.setInt(2,chr.getId());s.setInt(3,chr.getAccount().getId());s.setInt(4,r.daily());
                    try(var rows=s.executeQuery()){if(!rows.next())reject(Result.INELIGIBLE);if(rows.getBoolean(2))reject(Result.ALREADY_CLAIMED);period=rows.getString(1);}
                }
                var p=new Prepared(chr);prepared[0]=p;if(!p.inventory.add(r.coupon(),ArcaneWeekly.symbolsPerClear(r.content())))reject(Result.NO_SPACE);
                if(instant)update(c,"UPDATE heroic_arcane_weekly SET clears=clears+1,instant=instant+1 WHERE character_id=? AND region=? AND period=?",chr.getId(),r.daily(),period);
                else {
                    update(c,"UPDATE heroic_arcane_completions SET claimed=TRUE WHERE run_id=? AND character_id=?",completionId.toString(),chr.getId());
                    int claims=(int)scalar(c,"SELECT claims FROM heroic_arcane_exp WHERE account_id=? AND region=? AND kind='W' AND period=?",chr.getAccount().getId(),r.daily(),period);
                    if(claims<ArcaneWeekly.limit(r.content())){
                        update(c,"INSERT INTO heroic_arcane_exp(account_id,region,kind,period,claims) VALUES(?,?,'W',?,1) ON DUPLICATE KEY UPDATE claims=claims+1",chr.getAccount().getId(),r.daily(),period);
                        long weeklyExp=ArcaneWeekly.expPerClaim(r.content(),r.weeklyExp());p.exp=ArcaneExperience.prepare(chr,weeklyExp);p.expAmount=weeklyExp;
                    }
                }
                p.write(c);
            });
            var result=finish(chr,outcome,prepared[0]);if(result==Result.GRANTED)mirror(chr,r);return result;
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static void mirror(Char chr,Region r){
        try(var c=HikariCPDataSource.getConnection()){
            var q=chr.getQuestManager().getQuestById(r.content());if(q==null){q=new Quest(r.content(),QuestStatus.Started);chr.getQuestManager().getQuests().put(r.content(),q);}
            q.setProperty("wCount",count(c,chr,r,week(),"clears"));q.setProperty("iCount",count(c,chr,r,week(),"instant"));q.setProperty("lastDate",ResetClock.todayYYMMDD());
            if(unlocked(c,chr,r))q.setProperty("first",1);
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }catch(SQLException e){log.warn("Could not refresh Arcane weekly display",e);}
    }
    private static final class Prepared {
        final Char chr;final ArcaneInventory inventory;Quest quest;ArcaneExperience.Plan exp;long expAmount;
        Prepared(Char chr){this.chr=chr;inventory=new ArcaneInventory(chr);}
        void write(Connection c)throws SQLException {
            try {
            inventory.write(c);
            if(quest!=null)new BeginnerRewardClaimDao().completeQuest(c,chr.getQuestManager().getId(),quest);
            if(exp!=null)ArcaneExperience.write(c,chr,exp);
            } catch(SQLException e){log.warn("Arcane reward write rolled back for character {}",chr.getId(),e);throw e;}
        }
        void publish(){
            inventory.publish();
            if(quest!=null){quest.setLastSavedHash();chr.getQuestManager().getQuests().put(quest.getQRKey(),quest);chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));}
            if(exp!=null)ArcaneExperience.publish(chr,exp,expAmount);
        }
    }
    public static String message(Result result){return switch(result){
        case GRANTED->"Your Arcane rewards have been delivered. EXP is included only when eligible and requested.";
        case ALREADY_CLAIMED->"These Arcane rewards have already been claimed.";
        case INELIGIBLE->"Complete the activity and its prerequisites before collecting these rewards.";
        case NO_SPACE->"Make room in your USE inventory, then collect your pending reward.";
        case RETRY->"The reward could not be confirmed. Reconnect and try again.";
    };}
}
