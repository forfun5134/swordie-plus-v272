package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.util.*;
import java.util.function.Supplier;

/** A meso-only catalog. A purchase commits its wallet, inventory and receipt together. */
public final class HeroicUtilityShop {
    public enum Result { PURCHASED,INVALID_OFFER,INSUFFICIENT_FUNDS,LIMIT_REACHED,NO_SPACE,RETRY }
    public record Offer(int id,int itemId,int quantity,long price,int limit,String limitPeriod,long durationMillis,int cashSn){}
    private static final HeroicUtilityPurchaseDao DAO=new HeroicUtilityPurchaseDao();
    private static final ItemDao ITEMS=new ItemDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Supplier<Map<Integer,Offer>> OFFERS=DataTable.cached("heroic-utility-shop",table->{
        Map<Integer,Offer> result=new HashMap<>();
        for(var row:table.rows()){
            var offer=new Offer(row.i("offer_id"),row.i("item_id"),row.i("quantity"),Long.parseLong(row.str("price")),row.i("limit"),row.str("limit_period"),Long.parseLong(row.str("duration_ms")),row.i("cash_sn"));
            // No stock limit exists on the verified meso ticket. Reject unsupported limits rather than ignoring one.
            if(!row.str("currency").equals("MESO") || row.str("source_key").isBlank() || offer.quantity()<=0 || offer.price()<=0 || offer.durationMillis()<0
                    || offer.limit()!=0 || !offer.limitPeriod().equals("NONE") || offer.cashSn()!=offer.id() || result.put(offer.id(),offer)!=null)
                throw new IllegalArgumentException("Unverified utility offer");
        }
        return Map.copyOf(result);
    });
    private static final int MESO_SERIALS_FROM=87_000_000,MESO_SERIALS_TO=88_000_000;
    private HeroicUtilityShop(){}
    public static Offer offer(int id){return OFFERS.get().get(id);}
    /** Commodity serials the client checks out with mesos (its Meso Shop range, 87xxxxxx). */
    public static boolean isMesoSerial(int sn){return sn>=MESO_SERIALS_FROM && sn<MESO_SERIALS_TO;}
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    public static Result buy(Char chr,int offerId,int packs){return buy(chr,offerId,packs,TX);}
    static Result buy(Char chr,int offerId,int packs,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            var offer=offer(offerId);
            if(chr==null || chr.getWorld()==null || !chr.getWorld().isReboot() || chr.getAccount()==null || chr.getUserId()<=0
                    || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal() || offer==null || packs<=0
                    || (long)packs*offer.quantity()>Short.MAX_VALUE)return Result.INVALID_OFFER;
            CharacterMutation.requireMutable(chr);
            long cost=Math.multiplyExact(offer.price(),packs),now=ResetClock.millis();
            long expiry=offer.durationMillis()==0?0:Math.addExact(now,offer.durationMillis());
            String request=UUID.randomUUID().toString();Prepared[] prepared={null};
            var outcome=transactions.execute("utility:"+chr.getUserId()+":"+chr.getAccount().getWorldId(),request,c->{
                if(!DAO.owns(c,chr))reject(Result.INVALID_OFFER);
                if(chr.getMoney()<cost)reject(Result.INSUFFICIENT_FUNDS);
                prepared[0]=new Prepared(chr,chr.getMoney()-cost);
                prepared[0].add(offer.itemId(),Math.multiplyExact(packs,offer.quantity()),expiry==0?FileTime.MAX_TIME():FileTime.fromEpochMillis(expiry));
                prepared[0].write(c);DAO.record(c,request,chr,offerId,packs,cost,expiry,now);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                prepared[0].publish();
                String name=Objects.toString(StringData.getItemStringById(offer.itemId()),"Item "+offer.itemId());
                chr.chatMessageWhenInField(ChatType.GameDesc,String.format(Locale.ROOT,"You've spent mesos: %,d.",cost));
                chr.chatMessageWhenInField(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",name,Math.multiplyExact(packs,offer.quantity())));
                return Result.PURCHASED;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}
        catch(ArithmeticException e){return Result.INVALID_OFFER;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static Item copy(Item original){
        var item=original.deepCopy();item.setId(original.getId());item.setInit(original.isInit());item.setInventory(original.getInventory());item.setForceSaveNextFlush(true);return item;
    }
    private static final class Prepared {
        final Char chr;final long money;
        final Map<Item,Item> changed=new LinkedHashMap<>();
        final List<Item> added=new ArrayList<>(),removed=new ArrayList<>();
        final List<QueryHolder<Item>> writes=new ArrayList<>();
        Prepared(Char chr,long money){this.chr=chr;this.money=money;}
        void add(int itemId,int count,FileTime expiry){
            var info=ItemData.getItemInfoByID(itemId);if(info==null || info.getInvType()!=InvType.CASH || !info.isCash())reject(Result.RETRY);
            var inv=chr.getCashInventory();if(inv.getId()<=0)reject(Result.RETRY);
            int remaining=count,max=Math.max(1,info.getSlotMax());
            for(var original:inv.getItems()){
                if(original.getInventory()!=inv || original.getItemId()!=itemId || !original.isNotInBag() || !original.getDateExpire().equals(expiry) || original.getQuantity()<=0 || original.getQuantity()>=max)continue;
                var item=copy(original);int n=Math.min(remaining,max-item.getQuantity());item.setQuantity(item.getQuantity()+n);changed.put(original,item);remaining-=n;if(remaining==0)return;
            }
            Set<Integer> slots=new HashSet<>();inv.getItems().stream().filter(Item::isNotInBag).forEach(i->slots.add(i.getBagIndex()));
            while(remaining>0){
                int slot=1;while(slots.contains(slot))slot++;if(slot>inv.getSlots())reject(Result.NO_SPACE);
                var item=ItemData.getItemDeepCopy(itemId);if(item==null)reject(Result.RETRY);
                item.setQuantity(Math.min(max,remaining));remaining-=item.getQuantity();item.setDateExpire(expiry.deepCopy());item.setInventory(inv);item.setBagIndex(slot);item.assignId();item.setCashItemSerialNumber(item.getId());
                added.add(item);slots.add(slot);
            }
        }
        void write(Connection c)throws SQLException {
            var inv=chr.getCashInventory();
            if(EconomicTransaction.update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new SQLException("Missing utility inventory");
            for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.CASH){if(!old.isInit())EconomicTransaction.update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId());removed.add(old);}
            for(var original:changed.keySet())if(!original.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? AND itemid=? FOR UPDATE")){
                s.setLong(1,original.getId());s.setLong(2,inv.getId());s.setInt(3,original.getItemId());try(var r=s.executeQuery()){if(!r.next())reject(Result.INVALID_OFFER);}
            }
            var all=new ArrayList<Item>();for(var original:inv.getItems()){var item=changed.getOrDefault(original,original);if(!item.isClean())all.add(item);}all.addAll(added);
            for(var item:all){var q=ITEMS.snapshotForTransaction(item);q.captureHash();if(!q.isClean() && EconomicTransaction.update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Utility item write failed");writes.add(q);}
            if(EconomicTransaction.update(c,"UPDATE characterstats SET money=? WHERE id=?",money,chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing utility wallet");
        }
        void publish(){
            changed.forEach((original,value)->{original.setQuantity(value.getQuantity());original.setInit(false);original.setForceSaveNextFlush(false);original.setLastSavedHash();});
            for(var item:added)item.getInventory().addItem(item);
            for(var q:writes)if(!q.isClean()){q.getElement().setInit(false);q.getElement().setForceSaveNextFlush(false);q.setLastSavedHash();}
            chr.getRemovedItems().removeAll(removed);chr.getAvatarData().getCharacterStat().setMoney(money);
            changed.forEach((original,value)->chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.UpdateQuantity,(short)original.getBagIndex(),(byte)-1,0,original)));
            for(var item:added)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));
            chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,money),false));
        }
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static String message(Result result){return switch(result){
        case PURCHASED->"Your Monster Park ticket is in your Cash inventory. It expires in 14 days.";
        case INVALID_OFFER->"That meso offer is not available.";
        case INSUFFICIENT_FUNDS->"You do not have enough mesos.";
        case LIMIT_REACHED->"You have reached this offer's purchase limit.";
        case NO_SPACE->"Make room in your Cash inventory, then try again.";
        case RETRY->"The purchase could not be confirmed. Reconnect before trying again.";
    };}
}
