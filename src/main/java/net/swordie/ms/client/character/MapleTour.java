package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.MapleTourInstanceHelper;
import net.swordie.orm.connection.HikariCPDataSource;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Verified 200+ free route. Lower tiers and additional-entry payments remain unavailable. */
public final class MapleTour {
    public static final int LOBBY=867149000,FIRST_FIELD=867150000,COIN=4310286;
    public enum EntryResult { ENTERED,INELIGIBLE,LIMIT_REACHED,PAYMENT_REQUIRED,CHARACTER_LOCKED,PAYOUT_REQUIRED,RETRY }
    public enum PayoutResult { PAID,NO_EARNINGS,NOT_MATURE,MESO_CAP,RETRY }
    public record PayoutQuote(long availableMesos,long maturesAt,boolean earlyPenalty){}
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private MapleTour(){}
    private static boolean valid(Char chr){return RewardPointWallet.heroic(chr) && chr.getAccount()!=null && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();}
    public static long quoteClear(int level,double rate){
        if(level<200 || level>300 || !Double.isFinite(rate) || rate<1 || rate>10000 || rate!=Math.rint(rate))throw new IllegalArgumentException("Unsupported Maple Tour reward inputs");
        // Integer arithmetic, nearest half-up. Official v220 percentages + independently observed GMS amounts.
        long baseline=(27_234_075L*(700+4L*(Math.min(level,250)-200))+500)/1000;
        return Math.multiplyExact(baseline,(long)rate);
    }
    private static long scalar(Connection c,String sql,Object...args)throws SQLException{return ArcaneRewards.scalar(c,sql,args);}
    private static boolean owner(Connection c,Char chr)throws SQLException {
        return scalar(c,"SELECT COUNT(*) FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata av ON av.id=ch.avatardata WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND av.characterstat=? FOR UPDATE",
                chr.getId(),chr.getUserId(),chr.getAccount().getId(),chr.getAccount().getWorldId(),chr.getAvatarData().getCharacterStat().getId())==1;
    }
    private static void lock(Connection c,Char chr)throws SQLException {update(c,"INSERT INTO heroic_tour_accounts(user_id) VALUES(?) ON DUPLICATE KEY UPDATE user_id=user_id",chr.getUserId());}
    private static String scope(Char chr){return "tour:"+chr.getUserId();}
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static EntryResult enter(Char chr,int dungeonId){
        if(!valid(chr) || dungeonId!=FIRST_FIELD || chr.getField()==null || chr.getField().getId()!=LOBBY || chr.getInstance()!=null)return EntryResult.INELIGIBLE;
        UUID run=UUID.randomUUID();var admitted=admit(chr,run);if(admitted!=EntryResult.ENTERED)return admitted;
        try{
            var instance=new Instance(chr);instance.setInstanceHelper(new MapleTourInstanceHelper(chr.getId(),run));instance.setup(FIRST_FIELD,0);instance.setTimeout(600);return EntryResult.ENTERED;
        }catch(RuntimeException e){abandon(chr,run);throw e;}
    }
    static EntryResult admit(Char chr,UUID run){
        if(!valid(chr) || run==null || chr.getLevel()<200 || chr.getLevel()>300
                || JobConstants.isZero(chr.getJob()) && !chr.getQuestManager().hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST))return EntryResult.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return EntryResult.RETRY;CharacterMutation.requireMutable(chr);EntryResult[] answer={EntryResult.RETRY};
            var outcome=TX.execute(scope(chr),"admit:"+run,c->{
                lock(c,chr);if(!owner(c,chr)){answer[0]=EntryResult.INELIGIBLE;return;}
                long now=ResetClock.millis();String day=ResetClock.today().toString();
                update(c,"UPDATE heroic_tour_runs SET status='ABANDONED' WHERE user_id=? AND status='RUNNING' AND expires_at<=?",chr.getUserId(),now);
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND paid_at IS NULL AND status IN ('RUNNING','READY','COMPLETE') AND character_id<>?",chr.getUserId(),chr.getId())>0){answer[0]=EntryResult.CHARACTER_LOCKED;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND paid_at IS NULL AND status IN ('READY','COMPLETE') AND matures_at<=?",chr.getUserId(),now)>0){answer[0]=EntryResult.PAYOUT_REQUIRED;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND status IN ('RUNNING','READY')",chr.getUserId())>0){answer[0]=EntryResult.RETRY;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND period=? AND status<>'ABANDONED'",chr.getUserId(),day)>=2){answer[0]=EntryResult.PAYMENT_REQUIRED;return;}
                update(c,"INSERT INTO heroic_tour_runs(run_id,user_id,world_id,character_id,dungeon_id,period,status,started_at,expires_at) VALUES(?,?,?,?,?,?,'RUNNING',?,?)",run.toString(),chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),FIRST_FIELD,day,now,now+600_000L);answer[0]=EntryResult.ENTERED;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return EntryResult.RETRY;}
            return outcome==EconomicTransaction.Outcome.COMMITTED?answer[0]:EntryResult.RETRY;
        }finally{CharacterMutation.LOCK.unlock();}
    }
    /** Only the live server instance, with all of this stage's spawned monsters defeated, can advance proof. */
    public static boolean recordStage(Char chr,UUID run,int stage){
        if(chr==null || chr.getInstance()==null || !(chr.getInstance().getInstanceHelper() instanceof MapleTourInstanceHelper helper)
                || !helper.provesStage(chr,run,stage))return false;
        return progress(chr,run,stage);
    }
    static boolean progress(Char chr,UUID run,int stage){
        if(!valid(chr) || run==null || stage<1 || stage>6)return false;
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return false;boolean[] applied={false};
            var outcome=TX.execute(scope(chr),UUID.randomUUID().toString(),c->{
                lock(c,chr);if(!owner(c,chr))return;long now=ResetClock.millis();
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE run_id=? AND user_id=? AND character_id=? AND stage>=? AND status<>'ABANDONED'",run.toString(),chr.getUserId(),chr.getId(),stage)==1){applied[0]=true;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE run_id=? AND user_id=? AND character_id=? AND stage=? AND status='RUNNING' AND expires_at>?",run.toString(),chr.getUserId(),chr.getId(),stage-1,now)!=1)return;
                // At midnight a completed run belongs to its completion day; the account lock serializes capacity.
                if(stage==6){
                    String day=ResetClock.today().toString();
                    if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND period=? AND run_id<>? AND status<>'ABANDONED'",chr.getUserId(),day,run.toString())>=2)return;
                    double rate=ServerRates.get(ServerRates.Rate.MESO);long amount=quoteClear(chr.getLevel(),rate);
                    long maturity=scalar(c,"SELECT COALESCE(MIN(matures_at),0) FROM heroic_tour_runs WHERE user_id=? AND paid_at IS NULL AND status IN ('READY','COMPLETE')",chr.getUserId());
                    if(maturity==0)maturity=ResetClock.startOfDay(ResetClock.today().plusDays(7));
                    update(c,"UPDATE heroic_tour_runs SET stage=6,status='READY',period=?,cleared_at=?,clear_level=?,meso_rate=?,amount=?,matures_at=? WHERE run_id=?",day,now,chr.getLevel(),(int)rate,amount,maturity,run.toString());
                }else update(c,"UPDATE heroic_tour_runs SET stage=? WHERE run_id=?",stage,run.toString());
                applied[0]=true;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return false;}
            return outcome==EconomicTransaction.Outcome.COMMITTED && applied[0];
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static void abandon(Char chr,UUID run){
        if(!valid(chr) || run==null)return;CharacterMutation.LOCK.lock();
        try{if(CharacterMutation.isQuarantined(chr))return;
            var out=TX.execute(scope(chr),"abandon:"+run,c->{lock(c,chr);if(owner(c,chr))update(c,"UPDATE heroic_tour_runs SET status='ABANDONED' WHERE run_id=? AND user_id=? AND character_id=? AND status='RUNNING'",run.toString(),chr.getUserId(),chr.getId());});
            if(out==EconomicTransaction.Outcome.UNKNOWN)quarantine(chr);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static boolean complete(Char chr,UUID run){return complete(chr,run,TX);}
    static boolean complete(Char chr,UUID run,EconomicTransaction tx){
        if(!valid(chr) || run==null)return false;CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return false;HeroicItemReward[] coin={null};boolean[] completed={false};
            var outcome=tx.execute(scope(chr),UUID.randomUUID().toString(),c->{
                lock(c,chr);if(!owner(c,chr))return;
                try(var s=c.prepareStatement("SELECT status FROM heroic_tour_runs WHERE run_id=? AND user_id=? AND character_id=? AND stage=6 FOR UPDATE")){
                    s.setString(1,run.toString());s.setInt(2,chr.getUserId());s.setInt(3,chr.getId());try(var r=s.executeQuery()){
                        if(!r.next())return;if(r.getString(1).equals("COMPLETE")){completed[0]=true;return;}if(!r.getString(1).equals("READY"))return;
                    }
                }
                coin[0]=HeroicItemReward.prepare(chr,COIN,1);if(coin[0]==null)return;coin[0].write(c);
                update(c,"UPDATE heroic_tour_runs SET status='COMPLETE' WHERE run_id=?",run.toString());completed[0]=true;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return false;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return false;
            try{if(coin[0]!=null)coin[0].publish();if(completed[0])sync(chr);return completed[0];}catch(RuntimeException e){quarantine(chr);return false;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static int claimPendingCompletions(Char chr){
        if(!valid(chr))return 0;List<UUID> runs=new ArrayList<>();
        try(var c=HikariCPDataSource.getConnection();var s=c.prepareStatement("SELECT run_id FROM heroic_tour_runs WHERE user_id=? AND character_id=? AND status='READY' ORDER BY cleared_at")){
            s.setInt(1,chr.getUserId());s.setInt(2,chr.getId());try(var r=s.executeQuery()){while(r.next())runs.add(UUID.fromString(r.getString(1)));}
        }catch(SQLException e){throw new IllegalStateException("Maple Tour rewards could not be loaded",e);}
        int count=0;for(var run:runs)if(complete(chr,run))count++;return count;
    }
    public static PayoutQuote quotePayout(Char chr,long now){
        if(!valid(chr))return new PayoutQuote(0,0,false);
        try(var c=HikariCPDataSource.getConnection()){
            if(!owner(c,chr))return new PayoutQuote(0,0,false);return quote(c,chr,now);
        }catch(SQLException e){throw new IllegalStateException("Maple Tour wages could not be loaded",e);}
    }
    /** Rebuild the native Express International Delivery notifier from durable unpaid completions. */
    public static void sync(Char chr){
        if(!valid(chr))return;CharacterMutation.LOCK.lock();
        try{
            var quote=quotePayout(chr,ResetClock.millis());var quest=chr.getQuestManager().getOrCreateQuestById(65406);
            quest.setProperty("start",quote.availableMesos()>0?"1":"0");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static PayoutQuote quote(Connection c,Char chr,long now)throws SQLException {
        long total=scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_tour_runs WHERE user_id=? AND character_id=? AND status='COMPLETE' AND paid_at IS NULL",chr.getUserId(),chr.getId());
        long due=scalar(c,"SELECT COALESCE(MIN(matures_at),0) FROM heroic_tour_runs WHERE user_id=? AND character_id=? AND status='COMPLETE' AND paid_at IS NULL",chr.getUserId(),chr.getId());
        boolean early=total>0 && now<due;return new PayoutQuote(early?total/2:total,due,early);
    }
    public static PayoutResult claimPayout(Char chr,boolean early){return claimPayout(chr,early,TX);}
    static PayoutResult claimPayout(Char chr,boolean early,EconomicTransaction tx){
        if(!valid(chr))return PayoutResult.NO_EARNINGS;CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return PayoutResult.RETRY;HeroicMesoCredit[] credit={null};PayoutResult[] result={PayoutResult.RETRY};String request=UUID.randomUUID().toString();
            long[] paidAmount={0};
            var outcome=tx.execute(scope(chr),request,c->{
                lock(c,chr);if(!owner(c,chr))return;long now=ResetClock.millis();var q=quote(c,chr,now);
                if(q.availableMesos()==0){result[0]=PayoutResult.NO_EARNINGS;return;}
                if(q.earlyPenalty() && !early){result[0]=PayoutResult.NOT_MATURE;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_tour_runs WHERE user_id=? AND status IN ('RUNNING','READY')",chr.getUserId())>0)return;
                credit[0]=HeroicMesoCredit.prepare(chr,q.availableMesos());if(credit[0]==null){result[0]=PayoutResult.MESO_CAP;return;}
                long full=scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_tour_runs WHERE user_id=? AND character_id=? AND status='COMPLETE' AND paid_at IS NULL",chr.getUserId(),chr.getId());
                credit[0].write(c);update(c,"UPDATE heroic_tour_runs SET paid_at=? WHERE user_id=? AND character_id=? AND status='COMPLETE' AND paid_at IS NULL",now,chr.getUserId(),chr.getId());
                update(c,"INSERT INTO heroic_tour_payouts(request_id,user_id,character_id,paid_at,amount,forfeited) VALUES(?,?,?,?,?,?)",request,chr.getUserId(),chr.getId(),now,q.availableMesos(),full-q.availableMesos());
                paidAmount[0]=q.availableMesos();result[0]=PayoutResult.PAID;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return PayoutResult.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return PayoutResult.RETRY;
            try{
                if(credit[0]!=null){
                    credit[0].publish();sync(chr);
                    // Use the committed payout, not the earlier quote, full wages or resulting wallet total.
                    chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained mesos: %,d.",paidAmount[0]));
                }
                return result[0];
            }catch(RuntimeException e){quarantine(chr);return PayoutResult.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
}
