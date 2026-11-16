package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.*;
import net.swordie.orm.dao.ItemDao;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Prepared changes to one inventory (Cash unless given) used inside a caller-owned economic transaction. */
final class HeroicCashInventory {
    // the characters column that owns each inventory this can write
    private static final Map<InvType,String> OWNER_COLUMNS=Map.of(InvType.CASH,"cashinventory",InvType.EQUIP,"equipinventory",InvType.DEC,"decinventory");
    final Char chr;final InvType type;final Map<Item,Item> changed=new LinkedHashMap<>();
    final List<Item> added=new ArrayList<>(),removed=new ArrayList<>(),queued=new ArrayList<>();
    final List<QueryHolder<Item>> writes=new ArrayList<>();
    HeroicCashInventory(Char chr){this(chr,InvType.CASH);}
    HeroicCashInventory(Char chr,InvType type){this.chr=chr;this.type=type;}
    Inventory inventory(){return chr.getInventoryByType(type);}
    static Item copy(Item original){var item=original.deepCopy();item.setId(original.getId());item.setInit(original.isInit());item.setInventory(original.getInventory());item.setForceSaveNextFlush(true);return item;}
    int freeSlot(){var slots=new HashSet<Integer>();inventory().getItems().stream().filter(Item::isNotInBag).forEach(i->slots.add(i.getBagIndex()));int slot=1;while(slots.contains(slot))slot++;return slot<=inventory().getSlots()?slot:0;}
    void write(Connection c)throws SQLException {
        var inv=inventory();
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN inventories i ON i.id=ch."+OWNER_COLUMNS.get(type)+" WHERE ch.id=? AND ch.userid=? AND i.id=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setLong(3,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Cash inventory owner mismatch");}
        }
        update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId());
        for(var old:chr.getRemovedItems())if(old.getInvType()==type){if(!old.isInit())update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId());queued.add(old);}
        for(var old:removed){if(!old.isInit() && update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId())!=1)throw new SQLException("Missing consumed Cash item");}
        var values=new ArrayList<Item>();for(var old:inv.getItems())if(!removed.contains(old))values.add(changed.getOrDefault(old,old));values.addAll(added);
        for(var item:values)if(!item.isClean()){
            if(!item.isInit() && !added.contains(item))try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")){
                s.setLong(1,item.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Missing changed Cash item");}
            }
            var q=new ItemDao().snapshotForTransaction(item);q.captureHash();if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Cash inventory write failed");writes.add(q);
        }
    }
    void publish(){
        var inv=inventory();
        for(var item:removed){inv.getItems().remove(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)item.getBagIndex(),(byte)-1,0,item));item.setInventory(null);}
        changed.forEach((old,value)->{old.setQuantity(value.getQuantity());if(old instanceof PetItem pet && value instanceof PetItem changedPet){pet.setDateDead(changedPet.getDateDead());pet.setActiveState(changedPet.getActiveState());}mark(old);old.updateToChar(chr);});
        for(var item:added){inv.addItem(item);mark(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));}
        for(var q:writes)if(!q.isClean()){mark(q.getElement());q.setLastSavedHash();}
        chr.getRemovedItems().removeAll(queued);
    }
    static void mark(Item item){item.setInit(false);item.setForceSaveNextFlush(false);item.setLastSavedHash();}
}
