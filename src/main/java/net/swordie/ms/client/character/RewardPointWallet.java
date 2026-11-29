package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.*;
import net.swordie.ms.loaders.DataTable;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Account-wide earned/spendable points; daily boss claims are per user and world. */
public final class RewardPointWallet {
    public enum Result { RECORDED,REDEEMED,ALREADY_CLAIMED,INELIGIBLE,CAP_REACHED,RETRY }
    public record Balance(int pending,int spendable){}
    public record Source(String key,int questId,int amount,int minimumLevel,int mobId,int worldQuest,String worldKey,int uiIndex){}
    private static final RewardPointWalletDao DAO=new RewardPointWalletDao();
    private static final BeginnerRewardClaimDao QUESTS=new BeginnerRewardClaimDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Supplier<Map<String,Source>> SOURCES=DataTable.cached("heroic-reward-point-sources",table->{
        Map<String,Source> result=new LinkedHashMap<>();
        for(var row:table.rows()){
            var s=new Source(row.str("source_key"),row.i("quest_id"),row.i("amount"),row.i("min_level"),row.i("mob_id"),row.i("world_quest"),row.str("world_key"),row.i("ui_index"));
            if(!row.str("event_kind").equals("BOSS_CLEAR") || !row.str("scope").equals("USER_WORLD") || !row.str("period").equals("DAILY") || row.str("source_ref").isBlank()
                    || s.amount()<=0 || s.mobId()<=0 || result.put(s.key(),s)!=null)throw new IllegalArgumentException("Unsupported Reward Point source");
        }
        return Collections.unmodifiableMap(result);
    });
    private RewardPointWallet(){}
    public static Map<String,Source> sources(){return SOURCES.get();}
    public static boolean heroic(Char chr){return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot();}
    public static boolean handles(Char chr,int quest){return heroic(chr) && sources().containsKey("boss:"+quest);}
    private static boolean valid(Char chr){return heroic(chr) && chr.getAccount()!=null && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();}
    public static long creditExpiry(long creditedAt){return Instant.ofEpochMilli(creditedAt).atZone(ResetClock.DEFAULT_ZONE).toLocalDate().withDayOfMonth(1).plusMonths(2).atStartOfDay(ResetClock.DEFAULT_ZONE).toInstant().toEpochMilli();}
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result r){result=r;}}
    private static void reject(Result r){throw new Rejected(r);}
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}

    /** Called only from the successful server-side mob-death path, never from quest or packet notices. */
    public static void recordBossDefeat(Char chr,int mobId){
        if(!valid(chr) || chr.isBossPractice())return;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);
            var matching=sources().values().stream().filter(s->s.mobId()==mobId && chr.getLevel()>=s.minimumLevel()).toList();
            if(matching.isEmpty())return;
            var out=TX.execute("rp:"+chr.getUserId(),UUID.randomUUID().toString(),c->{
                DAO.lockWallet(c,chr);
                for(var source:matching)observe(c,chr.getId(),source);
            });
            if(out!=EconomicTransaction.Outcome.COMMITTED)throw new IllegalStateException("Reward Point clear evidence was not confirmed");
            sync(chr);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static void observe(Connection c,int character,Source source)throws SQLException {
        update(c,"INSERT INTO heroic_rp_evidence(character_id,source_key,event_id,observed_at,consumed) VALUES(?,?,?,?,FALSE) ON DUPLICATE KEY UPDATE event_id=IF(consumed,VALUES(event_id),event_id),observed_at=IF(consumed,VALUES(observed_at),observed_at),consumed=FALSE",
                character,source.key(),UUID.randomUUID().toString(),ResetClock.millis());
    }
    public static void recordBossDefeat(net.swordie.ms.life.mob.Mob mob,net.swordie.ms.world.World world,net.swordie.ms.world.field.instance.Instance fieldInstance){
        int credited=BossConstants.clearCreditMob(mob.getTemplateId(),mob.getField()==null?0:mob.getField().getId());
        if(world==null || !world.isReboot() || sources().values().stream().noneMatch(s->s.mobId()==credited))return;
        var characters=new HashSet<>(mob.getDamageDone().keySet());
        var instances=new HashSet<net.swordie.ms.world.field.instance.Instance>();
        if(fieldInstance!=null)instances.add(fieldInstance);
        for(var chr:characters)if(chr.getInstance()!=null)instances.add(chr.getInstance());
        Set<Integer> all=new HashSet<>(),practice=new HashSet<>();
        for(var instance:instances){
            characters.addAll(instance.getChars());all.addAll(instance.getCharIds());
            for(int id:instance.getCharIds())if(instance.wasBossPracticeParticipant(id))practice.add(id);
        }
        for(var chr:characters){
            all.remove(chr.getId());if(chr.isBossPractice() || practice.contains(chr.getId()))continue;
            if(chr.getWorld()!=null)recordBossDefeat(chr,credited);
            else recordOfflineBossDefeat(chr.getId(),world.getWorldId().getVal(),credited);
        }
        for(int id:all)if(!practice.contains(id))recordOfflineBossDefeat(id,world.getWorldId().getVal(),credited);
    }
    /** Trusted disconnected instance participant; the database supplies owner, world and level. */
    public static void recordOfflineBossDefeat(int character,int world,int mobId){
        int user,level;
        try(var c=HikariCPDataSource.getConnection();var s=c.prepareStatement("SELECT ch.userid,cs.level FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata av ON av.id=ch.avatardata JOIN characterstats cs ON cs.id=av.characterstat WHERE ch.id=? AND ch.userid=a.userid AND a.worldid=?")){
            s.setInt(1,character);s.setInt(2,world);
            try(var r=s.executeQuery()){
                if(!r.next())throw new SQLException("Missing clear participant");user=r.getInt(1);level=r.getInt(2);
            }
        }catch(SQLException e){throw new IllegalStateException("Reward Point clear could not be recorded",e);}
        var matching=sources().values().stream().filter(source->source.mobId()==mobId && level>=source.minimumLevel()).toList();if(matching.isEmpty())return;
        var out=TX.execute("rp:"+user,UUID.randomUUID().toString(),tx->{DAO.lock(tx,user);for(var source:matching)observe(tx,character,source);});
        if(out!=EconomicTransaction.Outcome.COMMITTED)throw new IllegalStateException("Offline clear evidence unconfirmed");
    }
    public static Result claimQuest(Char chr,int quest){return claimQuest(chr,quest,TX);}
    static Result claimQuest(Char chr,int quest,EconomicTransaction tx){return record(chr,"boss:"+quest,null,tx);}
    public static Result recordSource(Char chr,String sourceKey,String eventKey){if(eventKey==null)return Result.INELIGIBLE;return record(chr,sourceKey,eventKey,TX);}
    private static Result record(Char chr,String key,String expectedEvent,EconomicTransaction tx){
        if(!valid(chr) || !sources().containsKey(key) || chr.isBossPractice())return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);var source=sources().get(key);Quest[] completed={null};String request=UUID.randomUUID().toString();
            var out=tx.execute("rp:"+chr.getUserId(),request,c->{
                DAO.lock(c,chr.getUserId());if(!DAO.owner(c,chr) || chr.getLevel()<source.minimumLevel())reject(Result.INELIGIBLE);
                if(DAO.claimedToday(c,chr.getUserId(),chr.getAccount().getWorldId(),key))reject(Result.ALREADY_CLAIMED);
                String event=DAO.evidence(c,chr.getId(),key);if(event==null || expectedEvent!=null && !event.equals(expectedEvent))reject(Result.INELIGIBLE);
                if((long)DAO.balance(c,chr.getUserId()).pending()+source.amount()>5000)reject(Result.CAP_REACHED);
                long now=ResetClock.millis();
                update(c,"INSERT INTO heroic_rp_sources(request_id,user_id,world_id,character_id,source_key,period_key,event_id,amount,pending,earned_at,expires_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                        request,chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),key,ResetClock.today().toString(),event,source.amount(),source.amount(),now,Math.addExact(now,604_800_000L));
                update(c,"UPDATE heroic_rp_evidence SET consumed=TRUE WHERE character_id=? AND source_key=?",chr.getId(),key);
                completed[0]=new Quest(source.questId(),QuestStatus.Completed);completed[0].setCompletedTime(FileTime.fromEpochMillis(now));QUESTS.completeQuest(c,chr.getQuestManager().getId(),completed[0]);
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out!=EconomicTransaction.Outcome.COMMITTED)return out==EconomicTransaction.Outcome.ALREADY_COMMITTED?Result.ALREADY_CLAIMED:Result.RETRY;
            try{
                completed[0].setLastSavedHash();chr.getQuestManager().getQuests().put(source.questId(),completed[0]);refresh(chr);
                chr.chatMessageWhenInField(ChatType.GameDesc,String.format(Locale.US,
                        "You've earned Reward Points: %,d. Enter the Cash Shop within 7 days to credit them.",source.amount()));
                return Result.RECORDED;
            }
            catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.LOCK.unlock();}
    }
    /** Chat receipt for points that became spendable (Cash Shop credit and Reward Point coupons). */
    static String creditedReceipt(int amount){
        return "You've gained Reward Points: "+String.format(Locale.US,"%,d",amount)+". They are ready to spend.";
    }
    public static Result redeem(Char chr){return redeem(chr,TX);}
    static Result redeem(Char chr,EconomicTransaction tx){
        if(!valid(chr))return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);String request=UUID.randomUUID().toString();int[] credited={0};
            var out=tx.execute("rp:"+chr.getUserId(),request,c->{
                DAO.lock(c,chr.getUserId());if(!DAO.owner(c,chr))reject(Result.INELIGIBLE);
                int pending=DAO.balance(c,chr.getUserId()).pending();if(pending==0)reject(Result.ALREADY_CLAIMED);
                String day=ResetClock.today().toString(),month=day.substring(0,7);
                long daily=DAO.scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_rp_redemptions WHERE user_id=? AND day_key=?",chr.getUserId(),day);
                long monthly=DAO.scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_rp_redemptions WHERE user_id=? AND month_key=?",chr.getUserId(),month);
                int amount=(int)Math.min(pending,Math.min(Math.max(0,5000-daily),Math.max(0,50000-monthly)));if(amount==0)reject(Result.CAP_REACHED);
                int remaining=amount;long now=ResetClock.millis();
                try(var s=c.prepareStatement("SELECT request_id,pending FROM heroic_rp_sources WHERE user_id=? AND pending>0 AND expires_at>? ORDER BY earned_at,request_id FOR UPDATE")){
                    s.setInt(1,chr.getUserId());s.setLong(2,now);try(var r=s.executeQuery()){while(remaining>0 && r.next()){
                        int take=Math.min(remaining,r.getInt(2));update(c,"UPDATE heroic_rp_sources SET pending=pending-? WHERE request_id=?",take,r.getString(1));remaining-=take;
                    }}
                }
                if(remaining!=0)throw new SQLException("Pending points changed under lock");
                update(c,"INSERT INTO heroic_rp_lots(request_id,user_id,remaining,expires_at) VALUES(?,?,?,?)",request,chr.getUserId(),amount,creditExpiry(now));
                update(c,"INSERT INTO heroic_rp_redemptions(request_id,user_id,day_key,month_key,amount,credited_at) VALUES(?,?,?,?,?,?)",request,chr.getUserId(),day,month,amount,now);
                credited[0]=amount;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                refresh(chr);
                // Credited on Cash Shop entry, which has no field chat: the receipt shows on return to the field.
                chr.chatMessageWhenInField(ChatType.GameDesc,creditedReceipt(credited[0]));
                return Result.REDEEMED;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.LOCK.unlock();}
    }
    public static Balance snapshot(Char chr){
        if(!heroic(chr))return new Balance(0,chr==null?0:Math.max(0,chr.getRewardPoints()));
        if(!valid(chr))throw new IllegalStateException("Invalid Reward Point owner");
        try(var c=HikariCPDataSource.getConnection()){
            if(!DAO.owner(c,chr))throw new SQLException("Reward Point owner mismatch");return DAO.balance(c,chr.getUserId());
        }catch(SQLException e){throw new IllegalStateException("Reward Points could not be loaded",e);}
    }
    public static Balance lockWallet(Connection c,Char chr)throws SQLException{return DAO.lockWallet(c,chr);}
    public static boolean debit(Connection c,Char chr,int amount)throws SQLException{return DAO.debit(c,chr,amount);}
    /** Whole direct credit, sharing boss redemption caps and expiry. Caller owns the wallet lock and transaction. */
    static boolean creditDirect(Connection c,Char chr,String request,int amount)throws SQLException {
        if(!canCreditDirect(c,chr,amount))return false;
        String day=ResetClock.today().toString(),month=day.substring(0,7);long now=ResetClock.millis();
        update(c,"INSERT INTO heroic_rp_lots(request_id,user_id,remaining,expires_at) VALUES(?,?,?,?)",request,chr.getUserId(),amount,creditExpiry(now));
        update(c,"INSERT INTO heroic_rp_redemptions(request_id,user_id,day_key,month_key,amount,credited_at) VALUES(?,?,?,?,?,?)",request,chr.getUserId(),day,month,amount,now);
        return true;
    }
    static boolean canCreditDirect(Connection c,Char chr,int amount)throws SQLException {
        if(amount<=0 || c.getAutoCommit())throw new SQLException("Invalid direct Reward Point credit");
        String day=ResetClock.today().toString(),month=day.substring(0,7);
        long daily=DAO.scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_rp_redemptions WHERE user_id=? AND day_key=?",chr.getUserId(),day);
        long monthly=DAO.scalar(c,"SELECT COALESCE(SUM(amount),0) FROM heroic_rp_redemptions WHERE user_id=? AND month_key=?",chr.getUserId(),month);
        return amount<=5000-daily && amount<=50000-monthly;
    }
    static void refresh(Char chr){
        sync(chr);
        if(chr.getUser()!=null)for(var account:chr.getUser().getAccounts()){
            var other=account.getCurrentChr();if(other!=null && other!=chr && heroic(other))sync(other);
        }
    }
    /** Projections can be rebuilt after any stale quest save; they never authorize a claim. */
    public static void sync(Char chr){
        if(!valid(chr))return;
        CharacterMutation.LOCK.lock();
        try(var c=HikariCPDataSource.getConnection()){
            if(!DAO.owner(c,chr))throw new SQLException("Reward Point owner mismatch");
            var claimedKeys=DAO.sourceKeys(c,"SELECT source_key FROM heroic_rp_sources WHERE user_id=? AND world_id=? AND period_key=?",chr.getUserId(),chr.getAccount().getWorldId(),ResetClock.today().toString());
            var evidenceKeys=DAO.sourceKeys(c,"SELECT source_key FROM heroic_rp_evidence WHERE character_id=? AND consumed=FALSE",chr.getId());
            Map<Integer,Map<String,String>> worlds=new LinkedHashMap<>();
            for(var source:sources().values()){
                boolean claimed=claimedKeys.contains(source.key());
                worlds.computeIfAbsent(source.worldQuest(),q->new LinkedHashMap<>()).put(source.worldKey(),claimed?"1":"0");
                if(chr.getLevel()<source.minimumLevel())continue;
                var quest=chr.getQuestManager().getQuestById(source.questId());
                if(quest==null){quest=new Quest(source.questId(),QuestStatus.Started);chr.getQuestManager().getQuests().put(source.questId(),quest);}
                quest.setStatus(claimed?QuestStatus.Completed:QuestStatus.Started);
                quest.setQrValue(evidenceKeys.contains(source.key())?"001":"000");
                if(claimed && quest.getCompletedTime()==null)quest.setCompletedTime(FileTime.fromEpochMillis(ResetClock.millis()));
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            }
            for(var world:worlds.entrySet()){
                var q=chr.getQuestManager().getOrCreateQuestById(world.getKey());
                for(var entry:world.getValue().entrySet())q.setProperty(entry.getKey(),entry.getValue());
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
            }
            var balance=DAO.balance(c,chr.getUserId());var pending=chr.getQuestManager().getOrCreateQuestById(18192);
            pending.setProperty("count",DAO.pendingCount(c,chr.getUserId()));pending.setProperty("val",balance.pending());pending.setProperty("val2",balance.pending());
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(pending)));
        }catch(SQLException e){throw new IllegalStateException("Reward Point display could not be refreshed",e);}
        finally{CharacterMutation.LOCK.unlock();}
    }
}
