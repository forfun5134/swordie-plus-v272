package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.util.*;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.sql.*;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Full-price Reward Point offers. Prices and limits are never supplied by a client. */
public final class RewardPointShop {
    private static final Logger log=LogManager.getLogger();
    public enum Result { PURCHASED,INVALID_OFFER,INSUFFICIENT_POINTS,LIMIT_REACHED,NO_SPACE,RETRY }
    public enum TransferResult { TRANSFERRED,NOT_MANAGED,INVALID_ITEM,NO_SPACE,RETRY }
    public record Offer(int id,int itemId,int quantity,int price,int limit,String period,long durationMillis,int petLifeDays){}
    private static final ItemDao ITEMS=new ItemDao();
    private static final RewardPointWalletDao WALLET=new RewardPointWalletDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Supplier<Map<Integer,Offer>> OFFERS=DataTable.cached("heroic-reward-point-shop",table->{
        Map<Integer,Offer> out=new HashMap<>();
        for(var row:table.rows()){
            var o=new Offer(row.i("offer_id"),row.i("item_id"),row.i("quantity"),row.i("point_price"),row.i("limit"),row.str("period"),Long.parseLong(row.str("duration_ms")),row.i("pet_life_days"));
            if(o.id()!=row.i("cash_sn") || !isRewardPointSerial(o.id()) || row.str("source_ref").isBlank() || o.quantity()!=1 || o.price()<=0 || o.durationMillis()<0
                    || o.limit()<0 || !(o.limit()==0?o.period().equals("NONE"):o.period().equals("MONTHLY"))
                    || (o.itemId()/10000==500?o.petLifeDays()!=90:o.petLifeDays()!=0) || out.put(o.id(),o)!=null)throw new IllegalArgumentException("Unverified Reward Point offer");
        }
        return Map.copyOf(out);
    });
    private RewardPointShop(){}
    public static Offer offer(int id){return OFFERS.get().get(id);}
    public static boolean isRewardPointSerial(int sn){return sn>=110300000 && sn<110400000;}
    /** Maple Rewards offers the client's data puts on sale that a Heroic world doesn't sell; the Cash Shop hides them. */
    public static List<Integer> hiddenOffers(Char chr){
        if(!RewardPointWallet.heroic(chr))return List.of();
        return EtcData.getCommodityItems().stream().filter(ci->isRewardPointSerial(ci.getSn()) && ci.isOnSale() && offer(ci.getSn())==null)
                .map(CommodityItem::getSn).sorted().toList();
    }
    /** The limit type the client asks about (Req_ExtraInfo: 4 sn, 4 type) for a Maple Rewards offer. */
    public static final int LIMIT_TYPE=3;
    /** @return this month's purchases of a limited Heroic offer, for the client's Can Buy count, or null for anything else */
    public static OutPacket limitInfo(Char chr,int sn,int type){
        var o=offer(sn);
        if(!RewardPointWallet.heroic(chr) || type!=LIMIT_TYPE || o==null || o.limit()<=0 || chr.getUserId()<=0)return null;
        String month=YearMonth.from(ResetClock.today()).toString();
        try(var c=HikariCPDataSource.getConnection()){
            int bought=(int)WALLET.scalar(c,"SELECT COALESCE(SUM(packs),0) FROM heroic_rp_purchases WHERE user_id=? AND offer_id=? AND period_key=?",chr.getUserId(),sn,month);
            return CCashShop.cashItemLimit(sn,type,bought,FileTime.fromEpochMillis(ResetClock.nextMonthlyReset()));
        }catch(SQLException e){
            log.error("Reward Point limit of offer {} for user {} could not be read",sn,chr.getUserId(),e);
            return null;
        }
    }
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result r){result=r;}}
    private static void reject(Result r){throw new Rejected(r);}
    public static Result buy(Char chr,int offerId,int packs){return buy(chr,offerId,packs,TX);}
    static Result buy(Char chr,int offerId,int packs,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            var o=offer(offerId);
            if(!RewardPointWallet.heroic(chr) || chr.getAccount()==null || chr.getUserId()<=0 || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal()
                    || o==null || packs<=0 || packs>GameConstants.MAX_LOCKER_BATCH_SIZE)return Result.INVALID_OFFER;
            CharacterMutation.requireMutable(chr);
            var trunk=chr.getAccount().getTrunk();if(trunk==null || trunk.getId()<=0)return Result.RETRY;
            int cost=Math.multiplyExact(o.price(),packs);long now=ResetClock.millis();String month=YearMonth.from(ResetClock.today()).toString(),request=UUID.randomUUID().toString();
            List<CashItemInfo> added=new ArrayList<>();
            var outcome=transactions.execute("rp:"+chr.getUserId(),request,c->{
                var balance=RewardPointWallet.lockWallet(c,chr);
                if(WALLET.scalar(c,"SELECT COUNT(*) FROM accounts a JOIN trunks t ON t.id=a.trunkid WHERE a.id=? AND a.userid=? AND a.worldid=? AND t.id=? FOR UPDATE",chr.getAccount().getId(),chr.getUserId(),chr.getAccount().getWorldId(),trunk.getId())!=1)reject(Result.INVALID_OFFER);
                if(o.limit()>0 && WALLET.scalar(c,"SELECT COALESCE(SUM(packs),0) FROM heroic_rp_purchases WHERE user_id=? AND offer_id=? AND period_key=?",chr.getUserId(),offerId,month)+packs>o.limit())reject(Result.LIMIT_REACHED);
                if(balance.spendable()<cost)reject(Result.INSUFFICIENT_POINTS);
                // Include unsaved ordinary purchases as well as committed rows another character loaded.
                long slots=WALLET.scalar(c,"SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=?",trunk.getId())+trunk.getLocker().stream().filter(CashItemInfo::isInit).count();
                if(slots+packs>GameConstants.lockerLimit())reject(Result.NO_SPACE);
                for(int i=0;i<packs;i++){
                    Item item=ItemData.getItemDeepCopy(o.itemId());if(item==null)reject(Result.RETRY);
                    item.assignId();item.setQuantity(o.quantity());item.setCash(true);item.setCashItemSerialNumber(item.getId());
                    item.setDateExpire(o.durationMillis()==0?FileTime.MAX_TIME():FileTime.fromEpochMillis(Math.addExact(now,o.durationMillis())));
                    if(o.petLifeDays()>0){if(!(item instanceof PetItem))reject(Result.RETRY);((PetItem)item).setDateDead(FileTime.fromEpochMillis(now+o.petLifeDays()*86400000L));}
                    var cii=new CashItemInfo();if(cii.getId()<=0)reject(Result.RETRY);
                    cii.setAccountID(chr.getAccount().getId());cii.setCharacterID(chr.getId());cii.setCommodityID(o.id());cii.setBuyCharacterID("");cii.setItem(item);cii.setRefundable(false);
                    var query=ITEMS.snapshotForTransaction(item);if(query.isClean() || update(c,query.getQuery(),query.getArgs())!=1)throw new SQLException("Reward Point item insert failed");
                    if(update(c,"INSERT INTO cashiteminfos(id,accountID,characterID,commodityID,buyCharacterID,paybackRate,discount,orderNo,productNo,refundable,sourceFlag,storeBank,position,itemid,trunkid) VALUES(?,?,?,?,?,0,0,0,0,FALSE,0,FALSE,0,?,?)",cii.getId(),cii.getAccountID(),cii.getCharacterID(),cii.getCommodityID(),"",item.getId(),trunk.getId())!=1)throw new SQLException("Reward Point locker insert failed");
                    added.add(cii);
                }
                if(!RewardPointWallet.debit(c,chr,cost))reject(Result.INSUFFICIENT_POINTS);
                update(c,"INSERT INTO heroic_rp_purchases(request_id,user_id,world_id,character_id,offer_id,period_key,packs,paid_points,purchased_at) VALUES(?,?,?,?,?,?,?,?,?)",request,chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),offerId,month,packs,cost,now);
                for(var cii:added)update(c,"INSERT INTO heroic_rp_purchase_items(item_id,request_id) VALUES(?,?)",cii.getItem().getId(),request);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                for(var cii:added){var item=cii.getItem();item.setInit(false);item.setLastSavedHash();cii.setInit(false);cii.setLastSavedHash();trunk.addCashItem(cii);chr.write(CCashShop.cashItemResBuyDone(cii,null,null));}
                chr.write(CCashShop.queryCashResult(chr));
                var limit=limitInfo(chr,o.id(),LIMIT_TYPE);if(limit!=null)chr.write(limit);
                // the committed delta, shown when the character is back in a field (the Cash Shop has no chat)
                String name=Objects.toString(StringData.getItemStringById(o.itemId()),"Item "+o.itemId());
                chr.chatMessageWhenInField(ChatType.GameDesc,String.format(Locale.ROOT,"You've spent Reward Points: %,d.",cost));
                chr.chatMessageWhenInField(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",name,Math.multiplyExact(packs,o.quantity())));
                return Result.PURCHASED;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}
        catch(ArithmeticException e){return Result.INVALID_OFFER;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    private static final class TransferRejected extends RuntimeException {final TransferResult result;TransferRejected(TransferResult r){result=r;}}
    public static TransferResult transfer(Char chr,long itemId,boolean fromLocker){return transfer(chr,itemId,fromLocker,TX);}
    static TransferResult transfer(Char chr,long itemId,boolean fromLocker,EconomicTransaction transactions){
        if(!RewardPointWallet.heroic(chr))return TransferResult.NOT_MANAGED;
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);var trunk=chr.getAccount().getTrunk();if(trunk==null)return TransferResult.INVALID_ITEM;if(otherInventory(chr,trunk,itemId,fromLocker))return TransferResult.NOT_MANAGED;
            var inventory=new HeroicCashInventory(chr,storageType(chr,trunk,itemId,fromLocker));CashItemInfo[] moved={null};Item[] moving={null};
            var outcome=transactions.execute("rp:"+chr.getUserId(),UUID.randomUUID().toString(),c->{
                RewardPointWallet.lockWallet(c,chr);
                int origin=(int)WALLET.scalar(c,"SELECT p.offer_id FROM heroic_rp_purchase_items i JOIN heroic_rp_purchases p ON p.request_id=i.request_id WHERE i.item_id=?",itemId);
                // NX purchases move the same way, so a later revive or transfer finds their rows where the inventory is
                if(origin==0)origin=(int)WALLET.scalar(c,"SELECT p.commodity_sn FROM heroic_cash_purchase_items i JOIN heroic_cash_purchases p ON p.request_id=i.request_id WHERE i.item_id=?",itemId);
                if(origin==0)throw new TransferRejected(TransferResult.NOT_MANAGED);
                if(WALLET.scalar(c,"SELECT COUNT(*) FROM accounts WHERE id=? AND userid=? AND trunkid=?",chr.getAccount().getId(),chr.getUserId(),trunk.getId())!=1)throw new TransferRejected(TransferResult.INVALID_ITEM);
                if(fromLocker){
                    var cii=trunk.getLockerItemBySn(itemId);
                    if(cii==null || cii.getItem()==null || expired(cii.getItem()) || WALLET.scalar(c,"SELECT COUNT(*) FROM cashiteminfos WHERE id=? AND itemid=? AND trunkid=?",cii.getId(),itemId,trunk.getId())!=1)throw new TransferRejected(TransferResult.INVALID_ITEM);
                    int slot=inventory.freeSlot();if(slot==0)throw new TransferRejected(TransferResult.NO_SPACE);
                    var item=HeroicCashInventory.copy(cii.getItem());item.setInventory(inventory.inventory());item.setBagIndex(slot);item.setBagItemIndex(0);inventory.added.add(item);
                    if(update(c,"DELETE FROM cashiteminfos WHERE id=? AND itemid=? AND trunkid=?",cii.getId(),itemId,trunk.getId())!=1)throw new SQLException("Locker item disappeared");
                    moved[0]=cii;moving[0]=item;inventory.write(c);
                }else{
                    var item=inventory.inventory().getItems().stream().filter(i->i.getId()==itemId).findFirst().orElse(null);
                    if(item==null || expired(item) || !item.isNotInBag() || item instanceof PetItem pet && pet.getActiveState()!=0)throw new TransferRejected(TransferResult.INVALID_ITEM);
                    long lockerRows=WALLET.scalar(c,"SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=?",trunk.getId());
                    if(lockerRows+trunk.getLocker().stream().filter(CashItemInfo::isInit).count()>=GameConstants.lockerLimit())throw new TransferRejected(TransferResult.NO_SPACE);
                    inventory.write(c);var stored=HeroicCashInventory.copy(item);stored.setInventory(null);stored.setTrunk(null);stored.setBagIndex(0);
                    var q=ITEMS.snapshotForTransaction(stored);if(update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Cash storage transfer failed");
                    var cii=new CashItemInfo();cii.setItem(stored);cii.setAccountID(chr.getAccount().getId());cii.setCharacterID(chr.getId());cii.setCommodityID(origin);cii.setBuyCharacterID("");
                    update(c,"INSERT INTO cashiteminfos(id,accountID,characterID,commodityID,buyCharacterID,paybackRate,discount,orderNo,productNo,refundable,sourceFlag,storeBank,position,itemid,trunkid) VALUES(?,?,?,?,?,0,0,0,0,FALSE,0,FALSE,0,?,?)",cii.getId(),cii.getAccountID(),cii.getCharacterID(),origin,"",itemId,trunk.getId());
                    moved[0]=cii;moving[0]=item;
                }
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return TransferResult.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return TransferResult.RETRY;
            try{
                if(fromLocker){trunk.getLocker().remove(moved[0]);inventory.publish();chr.write(CCashShop.resMoveLtoSDone(moving[0]));}
                else{inventory.publish();inventory.inventory().getItems().remove(moving[0]);moving[0].setInventory(null);var cii=moved[0];HeroicCashInventory.mark(cii.getItem());cii.setInit(false);cii.setLastSavedHash();trunk.addCashItem(cii);chr.write(CCashShop.resMoveStoLDone(cii,null));}
                return TransferResult.TRANSFERRED;
            }catch(RuntimeException e){quarantine(chr);return TransferResult.RETRY;}
        }catch(TransferRejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    /** The inventories this transfer writes; an item of another one (a cash chair in Set-up) keeps the ordinary move. */
    private static final Set<InvType> TRANSFER_TYPES=EnumSet.of(InvType.CASH,InvType.EQUIP,InvType.DEC);
    private static boolean otherInventory(Char chr,Trunk trunk,long itemId,boolean fromLocker){
        var locker=fromLocker?trunk.getLockerItemBySn(itemId):null;
        if(locker!=null && locker.getItem()!=null)return !TRANSFER_TYPES.contains(locker.getItem().getInvType());
        return !fromLocker && Stream.of(InvType.CONSUME,InvType.INSTALL,InvType.ETC).flatMap(t->chr.getInventoryByType(t).getItems().stream()).anyMatch(i->i.getId()==itemId);
    }
    /** Equipment bought with points moves to and from its own inventory (Decoration for cash equipment), the rest Cash. */
    private static InvType storageType(Char chr,Trunk trunk,long itemId,boolean fromLocker){
        var locker=fromLocker?trunk.getLockerItemBySn(itemId):null;
        var item=locker!=null?locker.getItem():Stream.of(InvType.DEC,InvType.EQUIP).flatMap(t->chr.getInventoryByType(t).getItems().stream())
                .filter(i->i.getId()==itemId).findFirst().orElse(null);
        return item!=null && (item.getInvType()==InvType.DEC || item.getInvType()==InvType.EQUIP)?item.getInvType():InvType.CASH;
    }
    private static boolean expired(Item item){return item.getDateExpire()!=null && !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=ResetClock.millis();}
}
