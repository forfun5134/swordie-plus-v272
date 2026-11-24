package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.dao.ItemDao;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Detached, permanent ordinary item reward; caller serializes the character and commits its source receipt. */
public final class HeroicItemReward {
    static final class InventoryConflict extends SQLException {
        InventoryConflict(String message){super(message);}
    }
    private final Char chr;private final Inventory inv;
    private final Map<Item,Item> changed=new LinkedHashMap<>();
    private final List<Item> added=new ArrayList<>(),removed=new ArrayList<>(),consumed=new ArrayList<>();
    private final List<QueryHolder<Item>> writes=new ArrayList<>();
    private HeroicItemReward(Char chr,Inventory inv){this.chr=chr;this.inv=inv;}
    static HeroicItemReward prepare(Char chr,int itemId,int quantity){
        return prepare(chr,itemId,quantity,0);
    }
    static HeroicItemReward prepare(Char chr,int itemId,int quantity,int periodMinutes){
        var all=prepareAll(chr,List.of(new Grant(itemId,quantity,periodMinutes)),null);return all==null?null:all.get(0);
    }
    /**
     * @param period    minutes from now, 0 = no period
     * @param expiresAt an absolute expiry in epoch milliseconds instead of a period, 0 = none
     * @param shape     changes each new item before it gets its id (a symbol's level), or null
     */
    public record Grant(int item,int quantity,int period,long expiresAt,Consumer<Item> shape){
        public Grant(int item,int quantity,int period){this(item,quantity,period,0,null);}
    }
    /** The chat line a committed reward shows for each item it gave. */
    public static void receipt(Char chr,int itemId,int quantity){
        chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",
                Objects.toString(StringData.getItemStringById(itemId),"Item "+itemId),quantity));
    }
    static List<HeroicItemReward> prepareAll(Char chr,List<Grant> grants,Item consume){
        return prepareExchange(chr,grants,consume==null?Map.of():Map.of(consume,1));
    }
    /**
     * Equips (one per slot, never stacked) are allowed here too.
     *
     * @param mergeStacks whether permanent items may top up existing stacks; without it every grant is a new row, which
     *                    a save that doesn't take the mutation lock can't overwrite
     * @return one plan per inventory, or null when they don't fit
     */
    public static List<HeroicItemReward> prepareGrants(Char chr,List<Grant> grants,boolean mergeStacks){
        return prepareExchange(chr,grants,Map.of(),mergeStacks);
    }
    static List<HeroicItemReward> prepareExchange(Char chr,List<Grant> grants,Map<Item,Integer> costs){
        return prepareExchange(chr,grants,costs,true);
    }
    private static InvType inventoryOf(int itemId){
        if(ItemConstants.isEquip(itemId)){
            if(ItemData.getEquipInfoById(itemId)==null)return null;
            // a cash equip that is a decoration (an aura) goes to the Decoration inventory, every other equip to Equip
            var template=ItemData.getEquipDeepCopy(itemId,false);
            return template!=null && template.getInvType()==InvType.DEC?InvType.DEC:InvType.EQUIP;
        }
        var info=ItemData.getItemInfoByID(itemId);return info==null?null:info.getInvType();
    }
    /** Cash and Decoration items are one per slot and carry their cash serial; a pet starts its magic time now. */
    private static boolean single(InvType type){return type==InvType.EQUIP || type==InvType.CASH || type==InvType.DEC;}
    private static void shapeCash(Item item,InvType type){
        if(type!=InvType.CASH && type!=InvType.DEC)return;
        item.setCash(true);item.setCashItemSerialNumber(item.getId());
        if(item instanceof PetItem pet){
            var info=ItemData.getPetInfoByID(pet.getItemId());
            pet.setDateDead(info!=null && info.getLife()>0?FileTime.fromEpochMillis(Math.addExact(ResetClock.millis(),info.getLife()*DAY_MILLIS)):FileTime.MAX_TIME());
        }
    }
    private static final long DAY_MILLIS=86_400_000L;
    /**
     * Grants paid for by using up items (a box that is opened), every inventory planned at once.
     *
     * @param costs the items used up and how many of each
     * @return one plan per inventory, or null when the grants don't fit
     */
    public static List<HeroicItemReward> prepareExchange(Char chr,List<Grant> grants,Map<Item,Integer> costs,boolean mergeStacks){
        if(!CharacterMutation.LOCK.isHeldByCurrentThread())throw new IllegalStateException("Reward preparation requires mutation lock");
        Map<InvType,HeroicItemReward> plans=new LinkedHashMap<>();
        for(var cost:costs.entrySet()){
            var consume=cost.getKey();int quantity=cost.getValue();
            var inv=chr.getInventoryByType(consume.getInvType());
            if(quantity<=0 || consume.getQuantity()<quantity || !inv.getItems().contains(consume))throw new IllegalArgumentException("Missing consumed item");
            var plan=plans.computeIfAbsent(inv.getType(),type->new HeroicItemReward(chr,inv));
            if(consume.getQuantity()==quantity)plan.consumed.add(consume);
            else{var copy=HeroicCashInventory.copy(consume);copy.setQuantity(consume.getQuantity()-quantity);plan.changed.put(consume,copy);}
        }
        for(var grant:grants){
            var type=inventoryOf(grant.item());if(type==null)throw new IllegalArgumentException("Missing reward template");
            var plan=plans.computeIfAbsent(type,t->new HeroicItemReward(chr,chr.getInventoryByType(t)));
            if(!plan.add(grant,mergeStacks))return null;
        }return List.copyOf(plans.values());
    }
    private boolean add(Grant grant,boolean mergeStacks){
        int itemId=grant.item(),quantity=grant.quantity(),periodMinutes=grant.period();long expiresAt=grant.expiresAt();
        var type=inventoryOf(itemId);boolean equip=single(type);
        var info=equip?null:ItemData.getItemInfoByID(itemId);int slotMax=equip?1:info.getSlotMax();
        if(quantity<=0 || periodMinutes<0 || expiresAt<0 || periodMinutes>0 && expiresAt>0 || slotMax<=0 || type!=InvType.ETC && type!=InvType.CONSUME && type!=InvType.INSTALL && !equip)throw new IllegalArgumentException("Missing ordinary reward data");
        if(RewardPointCoupons.handles(chr,itemId)){periodMinutes=0;expiresAt=0;}
        boolean permanent=periodMinutes==0 && expiresAt==0;
        if(mergeStacks && !equip)for(var old:inv.getItems())if(!consumed.contains(old) && permanent && old.getItemId()==itemId && old.isNotInBag() && old.getDateExpire().isMaxTime()){
            var current=changed.getOrDefault(old,old);int take=Math.min(quantity,Math.max(0,slotMax-current.getQuantity()));
            if(take>0){var copy=HeroicCashInventory.copy(current);copy.setQuantity(current.getQuantity()+take);changed.put(old,copy);quantity-=take;}
        }
        for(var item:added)if(permanent && !equip && item.getItemId()==itemId && item.getDateExpire().isMaxTime()){
            int take=Math.min(quantity,Math.max(0,slotMax-item.getQuantity()));item.setQuantity(item.getQuantity()+take);quantity-=take;
        }
        var slots=new HashSet<Integer>();inv.getItems().stream().filter(i->i.isNotInBag() && !consumed.contains(i)).forEach(i->slots.add(i.getBagIndex()));added.forEach(i->slots.add(i.getBagIndex()));
        while(quantity>0){
            int slot=1;while(slots.contains(slot))slot++;if(slot>inv.getSlots())return false;slots.add(slot);
            var item=ItemData.getItemDeepCopy(itemId);if(item==null)throw new IllegalStateException("Missing reward template");
            var expiry=expiresAt>0?FileTime.fromEpochMillis(expiresAt):periodMinutes==0?FileTime.MAX_TIME():FileTime.fromEpochMillis(ResetClock.millis()+periodMinutes*60_000L);
            item.setInventory(inv);item.setBagIndex(slot);item.setBagItemIndex(-1);item.setDateExpire(expiry);item.setQuantity(Math.min(quantity,slotMax));
            if(grant.shape()!=null)grant.shape().accept(item);
            item.assignId();shapeCash(item,type);
            RewardPointCoupons.prepareGrant(chr,item);quantity-=item.getQuantity();added.add(item);
        }
        return true;
    }
    /** @return the new items the plan adds, with their ids */
    public List<Item> added(){return List.copyOf(added);}
    public void write(Connection c)throws SQLException {
        String column=switch(inv.getType()){case ETC->"etcinventory";case INSTALL->"installinventory";case CONSUME->"consumeinventory";case EQUIP->"equipinventory";case CASH->"cashinventory";case DEC->"decinventory";default->throw new IllegalStateException("Unsupported reward inventory");};
        try(var s=c.prepareStatement("SELECT id FROM characters WHERE id=? AND userid=? AND "+column+"=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setLong(3,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new InventoryConflict("Reward inventory owner mismatch");}
        }
        if(update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new InventoryConflict("Missing reward inventory");
        for(var old:chr.getRemovedItems())if(old.getInvType()==inv.getType()){if(!old.isInit())update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId());removed.add(old);}
        for(var item:consumed)if(!item.isInit() && update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND quantity=?",item.getId(),inv.getId(),item.getLastSavedQuantity())!=1)throw new InventoryConflict("Consumed item changed");
        var values=new ArrayList<Item>();for(var old:inv.getItems())if(!consumed.contains(old))values.add(changed.getOrDefault(old,old));values.addAll(added);
        for(var item:values)if(!item.isClean()){
            if(!item.isInit() && !added.contains(item))try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")){
                s.setLong(1,item.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new InventoryConflict("Missing reward inventory item");}
            }
            var q=new ItemDao().snapshotForTransaction(item);q.captureHash();if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Reward item write failed");writes.add(q);
        }
    }
    public void publish(){
        for(var item:consumed){inv.getItems().remove(item);item.setQuantity(0);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)item.getBagIndex(),(byte)-1,0,item));item.setInventory(null);}
        changed.forEach((old,value)->{old.setQuantity(value.getQuantity());HeroicCashInventory.mark(old);old.updateToChar(chr);});
        for(var item:added){inv.addItem(item);HeroicCashInventory.mark(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));}
        for(var q:writes)if(!q.isClean()){HeroicCashInventory.mark(q.getElement());q.setLastSavedHash();}chr.getRemovedItems().removeAll(removed);
    }
}
