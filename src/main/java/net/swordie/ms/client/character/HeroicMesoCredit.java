package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.dao.ItemDao;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Detached meso/Golden Leaf credit. The caller commits its entitlement and this credit together. */
final class HeroicMesoCredit {
    private final Char chr;private long money;
    private final Map<Item,Item> changed=new LinkedHashMap<>();
    private final List<Item> added=new ArrayList<>(),removed=new ArrayList<>();
    private final List<QueryHolder<Item>> writes=new ArrayList<>();
    private HeroicMesoCredit(Char chr){this.chr=chr;}
    static HeroicMesoCredit prepare(Char chr,long amount){
        if(!CharacterMutation.LOCK.isHeldByCurrentThread())throw new IllegalStateException("Meso preparation requires mutation lock");
        if(amount<=0 || chr.getMoney()<0 || amount>Long.MAX_VALUE-chr.getMoney())return null;
        var settings=ServerFeatures.forCharacter(chr);long keep=GoldenLeafModule.keepMesos(settings);
        var result=new HeroicMesoCredit(chr);long total=chr.getMoney()+amount;result.money=total;
        var inv=chr.getEtcInventory();
        if(settings.on(ServerFeatures.Feature.GOLDEN_LEAVES) && total-keep>=GoldenLeafModule.LEAF_MESOS){
            var info=ItemData.getItemInfoByID(GoldenLeafModule.LEAF);var template=ItemData.getItemDeepCopy(GoldenLeafModule.LEAF);
            if(info==null || template==null)throw new IllegalStateException("Golden Leaf data is missing");
            int max=Math.max(1,info.getSlotMax());
            long want=Math.min(Integer.MAX_VALUE,(total-keep)/GoldenLeafModule.LEAF_MESOS),remaining=want;
            for(var item:inv.getItems()){
                if(item.getItemId()!=GoldenLeafModule.LEAF || item.getDateExpire()==null || !item.getDateExpire().isMaxTime() || item.getQuantity()>=max)continue;
                int n=(int)Math.min(remaining,max-item.getQuantity());if(n<=0)break;
                var copy=HeroicCashInventory.copy(item);copy.setBagItemIndex(item.getBagItemIndex());copy.setQuantity(item.getQuantity()+n);result.changed.put(item,copy);remaining-=n;
            }
            var used=new HashSet<Integer>();inv.getItems().stream().filter(Item::isNotInBag).forEach(i->used.add(i.getBagIndex()));
            for(int slot=1;remaining>0 && slot<=inv.getSlots();slot++){
                if(used.contains(slot))continue;
                var item=template.deepCopy();item.setInventory(inv);item.setBagIndex(slot);item.setBagItemIndex(-1);item.setQuantity((int)Math.min(remaining,max));item.setDateExpire(FileTime.MAX_TIME());item.assignId();
                result.added.add(item);remaining-=item.getQuantity();
            }
            result.money=total-(want-remaining)*GoldenLeafModule.LEAF_MESOS;
        }
        return result.money<=GameConstants.MAX_MONEY?result:null;
    }
    void write(Connection c)throws SQLException {
        if(!changed.isEmpty() || !added.isEmpty()){
            var inv=chr.getEtcInventory();
            try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN inventories i ON i.id=ch.etcinventory WHERE ch.id=? AND ch.userid=? AND i.id=? FOR UPDATE")){
                s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setLong(3,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Meso overflow inventory owner mismatch");}
            }
            update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId());
            for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.ETC){if(!old.isInit())update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",old.getId(),inv.getId());removed.add(old);}
            var items=new ArrayList<Item>();for(var item:inv.getItems())items.add(changed.getOrDefault(item,item));items.addAll(added);
            var dao=new ItemDao();
            for(var item:items)if(!item.isClean()){
                if(!item.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")){
                    s.setLong(1,item.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Missing overflow inventory item");}
                }
                var q=dao.snapshotForTransaction(item);q.captureHash();if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Overflow inventory write failed");writes.add(q);
            }
        }
        if(update(c,"UPDATE characterstats SET money=? WHERE id=?",money,chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing Ursus wallet");
    }
    void publish(){
        chr.getAvatarData().getCharacterStat().setMoney(money);
        changed.forEach((old,value)->{old.setQuantity(value.getQuantity());HeroicCashInventory.mark(old);});
        for(var item:added){chr.getEtcInventory().addItem(item);HeroicCashInventory.mark(item);}
        for(var q:writes)if(!q.isClean()){HeroicCashInventory.mark(q.getElement());q.setLastSavedHash();}
        chr.getRemovedItems().removeAll(removed);
        for(var old:changed.keySet())old.updateToChar(chr);
        for(var item:added)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));
        chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,money),false));
    }
}
