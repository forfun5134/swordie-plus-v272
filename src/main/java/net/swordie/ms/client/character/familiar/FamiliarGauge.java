package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.*;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.FamiliarProgressionDao;
import java.time.LocalDate;
import net.swordie.ms.life.Familiar;
import java.util.List;
import java.util.UUID;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/**
 * Server-clock gauge of official-like Heroic familiars, under the mutation lock and a transaction. GMS settles it every
 * minute, dropping the part of a unit not yet used up; a recall keeps that part for the next summon.
 */
public final class FamiliarGauge {
    private static final FamiliarProgressionDao DAO=new FamiliarProgressionDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    enum Action { START, PULSE, SETTLE, END, LOGIN, REFILL }
    static final long SETTLE_MS=60_000;
    private static final long UNIT_MS=60_000;
    private FamiliarGauge() {}

    /** Community table verifies 0..102 DEF. Ten is an explicit floor for preserved higher custom stats. */
    public static int rate(int combinedDefense){return Math.max(10,15-Math.max(0,combinedDefense)/20);}
    public static boolean start(Char chr){return apply(chr,Action.START,TX);}
    public static boolean pulse(Char chr){return apply(chr,Action.PULSE,TX);}
    public static boolean settle(Char chr){return apply(chr,Action.SETTLE,TX);}
    /** Gauge left after {@code elapsedMs} out at {@code rate} units a minute on top of {@code usedUnits}, rounded in the player's favour. */
    static int remaining(int base,long usedUnits,long elapsedMs,int rate){return (int)Math.max(0,base-(usedUnits+elapsedMs*rate)/UNIT_MS);}
    /** The part of a unit {@link #remaining} rounded away. */
    static long leftover(long usedUnits,long elapsedMs,int rate){return (usedUnits+elapsedMs*rate)%UNIT_MS;}
    /** Time out until the gauge is empty. */
    static long msUntilEmpty(int base,long usedUnits,int rate){return rate<=0?Long.MAX_VALUE:Math.max(0,(base*UNIT_MS-usedUnits+rate-1)/rate);}
    static int rate(List<Familiar> familiars){return rate(familiars.stream().mapToInt(f->Math.max(0,f.getDefense())+1).sum());}
    public static boolean end(Char chr){return apply(chr,Action.END,TX);}
    public static void onLogin(Char chr){apply(chr,Action.LOGIN,TX);}
    public static boolean useEssence(Char chr,int slot,int tick){return useEssence(chr,slot,tick,TX);}
    static boolean useEssence(Char chr,int slot,int tick,EconomicTransaction tx) {
        if(!FamiliarPolicy.officialLike(chr) || slot<=0)return false;
        CharacterMutation.LOCK.lock();
        try {
            var item=chr.getConsumeInventory().getItemBySlot(slot);
            if(item==null || item.getId()<=0 || item.getItemId()!=ItemConstants.FAMILIAR_ESSENCE || item.getQuantity()<1 || !item.isNotInBag()
                    || !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=ResetClock.millis())return false;
            return apply(chr,Action.REFILL,tx,item,tick);
        }finally{CharacterMutation.LOCK.unlock();}
    }

    static boolean apply(Char chr,Action action,EconomicTransaction tx) {
        return apply(chr,action,tx,null,0);
    }
    private static boolean apply(Char chr,Action action,EconomicTransaction tx,Item essence,int tick) {
        if(chr==null || chr.getAccount()==null || chr.getUserId()<=0)return false;
        var fcm=chr.getFamiliarCodexManager();
        if(!FamiliarPolicy.officialLike(chr) && !(action==Action.END && fcm.hasGaugeSession()))return true;
        CharacterMutation.LOCK.lock();
        try {
            if(CharacterMutation.isQuarantined(chr)) { fcm.setGaugeSession(false,0);return false; }
            CharacterMutation.requireMutable(chr);
            long now=ResetClock.millis();String today=ResetClock.today().toString();int shown=fcm.getSummonGauge();
            int[] display={0};long[] nextDue={now+SETTLE_MS};boolean[] active={false},refilled={false};
            String operation=essence==null?"gauge:"+UUID.randomUUID():"essence:"+essence.getId()+":"+Integer.toUnsignedString(tick);
            var outcome=tx.execute("familiar:"+chr.getId(),operation,c->{
                var state=DAO.lock(c,chr);
                int base=Math.clamp(state.gauge(),0,GameConstants.MAX_SUMMON_GAUGE);
                long anchor=state.started(),seen=state.seen(),used=state.used();int drain=state.rate();String day=state.day();
                if(LocalDate.parse(day).isBefore(ResetClock.today())) {
                    base=GameConstants.MAX_SUMMON_GAUGE;day=today;
                    // A live session straddling midnight consumes only its new-day time. An offline login does not.
                    anchor=anchor>0 && action!=Action.LOGIN ? ResetClock.startOfDay(ResetClock.today()):0;
                    seen=anchor;used=0;
                }
                long until=action==Action.LOGIN ? Math.min(now,Math.max(anchor,seen)):now;
                boolean finish=action==Action.END || action==Action.LOGIN;
                long elapsed=anchor>0 ? Math.max(0,until-anchor):0;
                long charge=used+elapsed*Math.clamp(drain,0,15);
                display[0]=remaining(base,used,elapsed,Math.clamp(drain,0,15));
                if(finish || display[0]==0) {
                    used=display[0]>0?charge%UNIT_MS:0;base=display[0];anchor=0;drain=0;seen=0;
                } else if(action==Action.SETTLE && anchor>0) {
                    base=display[0];anchor=now;seen=now;used=0;charge=0;
                } else if(anchor>0) {
                    seen=now;
                }
                if(essence!=null && display[0]<GameConstants.MAX_SUMMON_GAUGE) {
                    var inv=chr.getConsumeInventory();
                    try(var s=c.prepareStatement("SELECT id FROM characters WHERE id=? AND consumeinventory=? FOR UPDATE")) {
                        s.setInt(1,chr.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new java.sql.SQLException("Essence inventory owner mismatch");}
                    }
                    if(!essence.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")) {
                        s.setLong(1,essence.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new java.sql.SQLException("Missing Essence");}
                    }
                    var snapshot=new net.swordie.orm.dao.ItemDao().snapshotForTransaction(essence);
                    if(!snapshot.isClean() && update(c,snapshot.getQuery(),snapshot.getArgs())!=1)throw new java.sql.SQLException("Essence snapshot failed");
                    int changed=essence.getQuantity()==1?update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND quantity=1",essence.getId(),inv.getId())
                            :update(c,"UPDATE items SET quantity=quantity-1 WHERE id=? AND inventoryid=? AND quantity=?",essence.getId(),inv.getId(),essence.getQuantity());
                    if(changed!=1)throw new java.sql.SQLException("Essence quantity changed");
                    // Settle this interval once before starting the restored interval (same rounding as recall).
                    display[0]=remaining(base,used,elapsed,Math.clamp(drain,0,15));
                    base=display[0]=Math.min(GameConstants.MAX_SUMMON_GAUGE,display[0]+GameConstants.MAX_SUMMON_GAUGE/2);
                    if(anchor>0)anchor=seen=now;
                    used=0;
                    refilled[0]=true;
                }
                if(action==Action.START && anchor==0 && display[0]>0) {
                    base=display[0];anchor=now;seen=now;
                    // All 1,388 shipped v271 templates have effective base PDD=1; record PDD is added growth.
                    drain=rate(fcm.getActiveFamiliarsToSummon());
                }
                if(anchor>0 && !finish && essence==null) {
                    int currentRate=rate(fcm.getActiveFamiliarsToSummon());
                    if(currentRate!=drain) { used=charge;anchor=seen=now;drain=currentRate; }
                }
                active[0]=anchor>0;
                if(active[0])nextDue[0]=Math.min(nextDue[0],anchor+msUntilEmpty(base,used,drain));
                nextDue[0]=Math.min(nextDue[0],ResetClock.nextDailyReset());
                update(c,"UPDATE heroic_familiar_progression SET summon_gauge=?,gauge_day=?,gauge_started_at=?,gauge_rate=?,gauge_seen_at=?,gauge_used_units=? WHERE character_id=?",base,day,anchor,drain,seen,used,chr.getId());
                // Only timer receipts expire. Item receipts remain replay guards for their item serial/tick.
                if(action==Action.LOGIN)update(c,"DELETE FROM heroic_economic_receipts WHERE scope_key=? AND operation_key LIKE 'gauge:%' AND committed_at<CURRENT_TIMESTAMP(3)-INTERVAL 1 DAY","familiar:"+chr.getId());
            });
            if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED)return false;
            if(outcome!=EconomicTransaction.Outcome.COMMITTED) {
                CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();return false;
            }
            fcm.setSummonGauge(display[0]);fcm.setGaugeSession(active[0],nextDue[0]);
            if(refilled[0]) {
                int slot=essence.getBagIndex();essence.setQuantity(essence.getQuantity()-1);
                essence.setInit(false);essence.setForceSaveNextFlush(false);essence.setLastSavedHash();
                if(essence.getQuantity()==0) {
                    chr.getConsumeInventory().getItems().remove(essence);
                    chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)slot,(byte)-1,0,essence));essence.setInventory(null);
                } else essence.updateToChar(chr);
            }
            if(action!=Action.START && action!=Action.LOGIN || display[0]!=shown)
                fcm.updateForClient(FamiliarCodexUpdateMask.SummonGauge.getVal());
            return action==Action.REFILL?refilled[0]:action!=Action.START || display[0]>0;
        }finally{CharacterMutation.LOCK.unlock();}
    }
}
