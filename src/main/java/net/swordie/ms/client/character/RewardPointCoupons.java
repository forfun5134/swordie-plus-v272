package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Owner policy: permanent newly granted coupons; consumption credits the spendable wallet directly. */
public final class RewardPointCoupons {
    public enum Result { CREDITED, ALREADY_USED, INVALID_ITEM, CAP_REACHED, RETRY }
    // Explicit v271 String/Consume identities. Ambiguous event coupons are deliberately absent.
    private static final Map<Integer,Integer> POINTS=Map.ofEntries(
            Map.entry(2432299,500),Map.entry(2432300,1000),Map.entry(2434938,100),Map.entry(2434964,1000),
            Map.entry(2439083,100),Map.entry(2439084,100),Map.entry(2439085,100),Map.entry(2439086,100),Map.entry(2439087,100));
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final RewardPointWalletDao WALLET=new RewardPointWalletDao();
    private static final ItemDao ITEMS=new ItemDao();
    private RewardPointCoupons(){}
    public static int points(int itemId){return POINTS.getOrDefault(itemId,0);}
    public static int maximumPoints(int itemId){var pouch=RewardPointPouches.distribution(itemId);return pouch==null?points(itemId):pouch.maximum();}
    public static boolean handles(Char chr,int itemId){return RewardPointWallet.heroic(chr) && maximumPoints(itemId)>0;}
    /** Only a new grant changes. Moving/reloading an existing item must not revive an expired coupon. */
    public static void prepareGrant(Char chr,Item item){
        if(item!=null && item.isInit() && handles(chr,item.getItemId()))item.setDateExpire(FileTime.MAX_TIME());
    }
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    public static Result consume(Char chr,int slot,int tick){return consume(chr,slot,tick,TX);}
    static Result consume(Char chr,int slot,int tick,EconomicTransaction tx){
        if(!RewardPointWallet.heroic(chr) || chr.getAccount()==null || chr.getUserId()<=0 || slot<=0
                || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal())return Result.INVALID_ITEM;
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;
            CharacterMutation.requireMutable(chr);
            var inv=chr.getConsumeInventory();var item=inv.getItemBySlot(slot);
            if(item==null || !handles(chr,item.getItemId()) || item.getId()<=0 || item.getQuantity()<1 || !item.isNotInBag()
                    || !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=ResetClock.millis())return Result.INVALID_ITEM;
            String request=UUID.randomUUID().toString();int[] credited={0};
            var result=tx.execute("rp:"+chr.getUserId(),"coupon:"+item.getId()+":"+Integer.toUnsignedString(tick),c->{
                WALLET.lock(c,chr.getUserId());
                if(!WALLET.owner(c,chr) || WALLET.scalar(c,"SELECT COUNT(*) FROM characters WHERE id=? AND consumeinventory=? FOR UPDATE",chr.getId(),inv.getId())!=1)reject(Result.INVALID_ITEM);
                var pouch=RewardPointPouches.distribution(item.getItemId());
                if(!RewardPointWallet.canCreditDirect(c,chr,pouch==null?points(item.getItemId()):pouch.maximum()))reject(Result.CAP_REACHED);
                int amount=pouch==null?points(item.getItemId()):pouch.roll();
                if(!RewardPointWallet.creditDirect(c,chr,request,amount))reject(Result.CAP_REACHED);
                credited[0]=amount;
                if(!item.isInit() && WALLET.scalar(c,"SELECT COUNT(*) FROM items WHERE id=? AND inventoryid=? AND itemid=? FOR UPDATE",item.getId(),inv.getId(),item.getItemId())!=1)reject(Result.INVALID_ITEM);
                var snapshot=ITEMS.snapshotForTransaction(item);
                if(!snapshot.isClean() && update(c,snapshot.getQuery(),snapshot.getArgs())!=1)throw new SQLException("Coupon snapshot failed");
                int changed=item.getQuantity()==1?update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND quantity=1",item.getId(),inv.getId())
                        :update(c,"UPDATE items SET quantity=quantity-1 WHERE id=? AND inventoryid=? AND quantity=?",item.getId(),inv.getId(),item.getQuantity());
                if(changed!=1)throw new SQLException("Coupon quantity changed");
            });
            if(result==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(result==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.ALREADY_USED;
            if(result!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                item.setQuantity(item.getQuantity()-1);item.setInit(false);item.setForceSaveNextFlush(false);item.setLastSavedHash();
                if(item.getQuantity()==0){
                    inv.getItems().remove(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)slot,(byte)-1,0,item));item.setInventory(null);
                }else item.updateToChar(chr);
                RewardPointWallet.refresh(chr);chr.write(CCashShop.queryCashResult(chr));
                chr.chatMessage(ChatType.GameDesc,RewardPointWallet.creditedReceipt(credited[0]));
                return Result.CREDITED;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static void tell(Char chr,Result result){
        String message=switch(result){
            case CREDITED -> null; // The committed grant already sent its exact receipt.
            case ALREADY_USED -> "This coupon use has already been processed.";
            case CAP_REACHED -> "Your daily or monthly Reward Point limit cannot fit this coupon. The coupon was kept.";
            case INVALID_ITEM -> "This Reward Point coupon cannot be used.";
            case RETRY -> "The coupon use could not be confirmed. Please reconnect before trying again.";
        };if(message!=null)chr.chatMessage(message);chr.dispose();
    }
}
