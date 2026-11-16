package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.dao.ItemDao;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Detached Consume inventory addition; the caller owns the character mutation lock and transaction. */
final class ArcaneInventory {
    final Char chr;
    final Map<Item,Item> changed=new LinkedHashMap<>();
    final List<Item> added=new ArrayList<>(),removed=new ArrayList<>();
    final List<QueryHolder<Item>> writes=new ArrayList<>();
    private final Map<Integer,Integer> granted=new LinkedHashMap<>();
    ArcaneInventory(Char chr){this.chr=chr;}
    boolean add(int itemId,int quantity){
        granted.merge(itemId,quantity,Integer::sum);
        var inv=chr.getConsumeInventory();var info=ItemData.getItemInfoByID(itemId);
        if(info==null || info.getInvType()!=InvType.CONSUME || info.getSlotMax()<=0)throw new IllegalStateException("Missing Arcane coupon data");
        for(var old:inv.getItems())if(old.getItemId()==itemId && old.isNotInBag() && old.getDateExpire().equals(FileTime.MAX_TIME())){
            int take=Math.min(quantity,Math.max(0,info.getSlotMax()-old.getQuantity()));
            if(take>0){var copy=HeroicCashInventory.copy(old);copy.setQuantity(old.getQuantity()+take);changed.put(old,copy);quantity-=take;}
        }
        var slots=new HashSet<Integer>();inv.getItems().stream().filter(Item::isNotInBag).forEach(i->slots.add(i.getBagIndex()));
        while(quantity>0){
            int slot=1;while(slots.contains(slot))slot++;if(slot>inv.getSlots())return false;slots.add(slot);
            var item=ItemData.getItemDeepCopy(itemId);if(item==null)throw new IllegalStateException("Missing Arcane coupon template");
            item.setInventory(inv);item.setBagIndex(slot);item.setDateExpire(FileTime.MAX_TIME());item.setQuantity(Math.min(quantity,info.getSlotMax()));item.assignId();
            quantity-=item.getQuantity();added.add(item);
        }
        return true;
    }
    void write(Connection c)throws SQLException {
        var inv=chr.getConsumeInventory();
        if(update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new SQLException("Missing Consume inventory");
        for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.CONSUME){if(!old.isInit())update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId());removed.add(old);}
        var values=new ArrayList<Item>();for(var old:inv.getItems())values.add(changed.getOrDefault(old,old));values.addAll(added);
        for(var item:values)if(!item.isClean()){
            if(!item.isInit() && !added.contains(item))try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")){
                s.setLong(1,item.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Missing Consume item");}
            }
            var q=new ItemDao().snapshotForTransaction(item);q.captureHash();if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Arcane coupon write failed");writes.add(q);
        }
    }
    void publish(){
        changed.forEach((old,value)->{old.setQuantity(value.getQuantity());HeroicCashInventory.mark(old);old.updateToChar(chr);});
        for(var item:added){chr.getConsumeInventory().addItem(item);HeroicCashInventory.mark(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));}
        for(var q:writes)if(!q.isClean()){HeroicCashInventory.mark(q.getElement());q.setLastSavedHash();}
        chr.getRemovedItems().removeAll(removed);
        granted.forEach((id,quantity)->chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",
                Objects.toString(StringData.getItemStringById(id),"Item "+id),quantity)));
    }
}
