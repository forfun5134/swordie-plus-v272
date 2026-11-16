package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.BeginnerRewardClaimDao;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Atomic RP-item delivery for the retained configurable, per-character Daily Gift calendar. */
final class HeroicAttendanceCoupons {
    enum Result { GRANTED,ALREADY_CLAIMED,INELIGIBLE,FULL_INVENTORY,RETRY }
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result result){this.result=result;}}
    private HeroicAttendanceCoupons(){}
    private static String today(){return ResetClock.today().format(DateTimeFormatter.BASIC_ISO_DATE);}
    private static boolean valid(Char chr){return RewardPointWallet.heroic(chr) && chr.getAccount()!=null && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();}
    private static boolean owner(Connection c,Char chr)throws SQLException {
        return ArcaneRewards.scalar(c,"SELECT COUNT(*) FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND ch.questmanager=? FOR UPDATE",chr.getId(),chr.getUserId(),chr.getAccount().getId(),chr.getAccount().getWorldId(),chr.getQuestManager().getId())==1;
    }
    static void reconcile(Char chr){
        if(!valid(chr) || CharacterMutation.isQuarantined(chr))return;CharacterMutation.LOCK.lock();
        try(var c=HikariCPDataSource.getConnection();var s=c.prepareStatement("SELECT MAX(gift_index)+1,MAX(game_day) FROM heroic_attendance_coupons WHERE character_id=? AND account_id=? AND user_id=? AND world_id=? AND month_key=?")){
            String month=today().substring(0,6);s.setInt(1,chr.getId());s.setInt(2,chr.getAccount().getId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());s.setString(5,month);
            try(var r=s.executeQuery()){if(r.next() && r.getInt(1)>0){
                var state=chr.getQuestManager().getOrCreateQuestById(DailyGiftModule.STATE_QR);boolean same=month.equals(state.getProperty("month"));
                int day=same?Math.max(state.getIntProperty("day"),r.getInt(1)):r.getInt(1);String last=state.getProperty("last");
                if(last==null || last.compareTo(r.getString(2))<0)last=r.getString(2);
                state.setProperty("month",month);state.setProperty("day",day);state.setProperty("last",last);
            }}c.rollback();
        }catch(SQLException e){throw new IllegalStateException("Attendance reconciliation failed",e);}finally{CharacterMutation.LOCK.unlock();}
    }
    static Result claim(Char chr,int day,int item,int quantity){return claim(chr,day,item,quantity,TX);}
    static Result claim(Char chr,int day,int item,int quantity,EconomicTransaction tx){
        if(!valid(chr) || !RewardPointCoupons.handles(chr,item))return Result.INELIGIBLE;CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;CharacterMutation.requireMutable(chr);reconcile(chr);
            String date=today(),month=date.substring(0,6);HeroicItemReward[] gift={null};Quest[] record={null};Result[] result={Result.RETRY};
            var outcome=tx.execute("attendance:"+chr.getId(),UUID.randomUUID().toString(),c->{
                if(!owner(c,chr))throw new Rejected(Result.INELIGIBLE);
                if(ArcaneRewards.scalar(c,"SELECT COUNT(*) FROM heroic_attendance_coupons WHERE character_id=? AND month_key=? AND gift_index=?",chr.getId(),month,day)>0){result[0]=Result.ALREADY_CLAIMED;return;}
                if(!today().equals(date) || !DailyGiftModule.readyCoupon(chr,day,item,quantity))throw new Rejected(Result.INELIGIBLE);
                gift[0]=HeroicItemReward.prepare(chr,item,quantity);if(gift[0]==null)throw new Rejected(Result.FULL_INVENTORY);
                var old=chr.getQuestManager().getQuestById(DailyGiftModule.STATE_QR);
                var next=new Quest(DailyGiftModule.STATE_QR,old==null?QuestStatus.Started:old.getStatus());
                next.setProperty("month",month);next.setProperty("day",day+1);next.setProperty("last",date);record[0]=next;
                gift[0].write(c);new BeginnerRewardClaimDao().completeQuest(c,chr.getQuestManager().getId(),next);
                update(c,"INSERT INTO heroic_attendance_coupons(character_id,month_key,gift_index,account_id,user_id,world_id,game_day,item_id,quantity) VALUES(?,?,?,?,?,?,?,?,?)",chr.getId(),month,day,chr.getAccount().getId(),chr.getUserId(),chr.getAccount().getWorldId(),date,item,quantity);result[0]=Result.GRANTED;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                if(result[0]==Result.GRANTED){gift[0].publish();record[0].setLastSavedHash();chr.getQuestManager().getQuests().put(DailyGiftModule.STATE_QR,record[0]);HeroicItemReward.receipt(chr,item,quantity);}
                else if(result[0]==Result.ALREADY_CLAIMED)reconcile(chr);return result[0];
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
}
