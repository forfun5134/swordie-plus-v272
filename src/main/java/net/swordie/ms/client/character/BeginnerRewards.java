package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.util.*;
import java.util.function.Supplier;

/** Verified tutorial rewards; inventory and completed quest are published only after a known commit. */
public final class BeginnerRewards {
    public enum Result { GRANTED,ALREADY_CLAIMED,INELIGIBLE,NO_SPACE,RETRY }
    public record Reward(int questId,int minimumLevel,int prerequisite,int itemId,int quantity,long durationMillis,String kind){}
    private static final BeginnerRewardClaimDao DAO=new BeginnerRewardClaimDao();
    private static final ItemDao ITEMS=new ItemDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Supplier<Map<Integer,List<Reward>>> REWARDS=DataTable.cached("heroic-beginner-rewards",table->{
        Map<Integer,List<Reward>> result=new HashMap<>();
        for(var row:table.rows()){
            var reward=new Reward(row.i("quest_id"),row.i("min_level"),row.i("prerequisite_quest"),row.i("item_id"),row.i("quantity"),Long.parseLong(row.str("duration_ms")),row.str("reward_kind"));
            if(row.str("source_key").isBlank() || reward.quantity()!=1 || reward.durationMillis()<0 || !Set.of("PET","EQUIP").contains(reward.kind()))throw new IllegalArgumentException("Unverified tutorial reward");
            result.computeIfAbsent(reward.questId(),q->new ArrayList<>()).add(reward);
        }
        result.replaceAll((q,list)->List.copyOf(list));return Map.copyOf(result);
    });
    private BeginnerRewards(){}
    public static boolean handles(Char chr,int questId){
        return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot() && (questId==61643 || questId==61649 || questId==61650);
    }
    public static List<Reward> rewards(int questId){return REWARDS.get().getOrDefault(questId,List.of());}
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    public static Result claim(Char chr,int questId){return claim(chr,questId,TX);}
    static Result claim(Char chr,int questId,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            if(chr==null || chr.getWorld()==null || !chr.getWorld().isReboot() || chr.getAccount()==null || chr.getUserId()<=0
                    || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal() || rewards(questId).isEmpty())return Result.INELIGIBLE;
            CharacterMutation.requireMutable(chr);
            Prepared[] prepared={null};String scope="beginner:"+chr.getId(),operation="quest:"+questId;
            var outcome=transactions.execute(scope,operation,c->{
                owner(c,chr);
                if(DAO.claimed(c,chr.getId(),questId) || chr.getQuestManager().hasQuestCompleted(questId))reject(Result.ALREADY_CLAIMED);
                for(var reward:rewards(questId))if(chr.getLevel()<reward.minimumLevel() || reward.prerequisite()!=0 && !chr.getQuestManager().hasQuestCompleted(reward.prerequisite()))reject(Result.INELIGIBLE);
                prepared[0]=prepare(chr,questId);prepared[0].write(c);
                DAO.record(c,chr.getId(),questId,chr.getUserId(),chr.getAccount().getWorldId(),scope,operation);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.ALREADY_CLAIMED;
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{prepared[0].publish();return Result.GRANTED;}catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static void owner(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.worldid=? AND a.id=? AND ch.questmanager=? AND ch.equipinventory=? AND ch.cashinventory=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());s.setInt(5,chr.getAccount().getId());
            s.setLong(6,chr.getQuestManager().getId());s.setLong(7,chr.getEquipInventory().getId());s.setLong(8,chr.getCashInventory().getId());
            try(var r=s.executeQuery()){if(!r.next())reject(Result.INELIGIBLE);}
        }
    }
    private static Prepared prepare(Char chr,int questId){
        var prepared=new Prepared(chr,questId);long now=ResetClock.millis();
        for(var reward:rewards(questId)){
            var item=ItemData.getItemDeepCopy(reward.itemId());
            if(item==null || reward.kind().equals("PET") && !(item instanceof PetItem) || reward.kind().equals("EQUIP") && !(item instanceof Equip))reject(Result.RETRY);
            var inv=chr.getInventoryByType(item.getInvType());if(inv==null || inv.getId()<=0)reject(Result.RETRY);
            if(ItemData.isOneOfAKind(reward.itemId()) && inv.getItems().stream().anyMatch(i->i.getItemId()==reward.itemId()))reject(Result.NO_SPACE);
            var slots=new HashSet<Integer>();inv.getItems().stream().filter(Item::isNotInBag).forEach(i->slots.add(i.getBagIndex()));
            prepared.added.stream().filter(i->i.getInventory()==inv).forEach(i->slots.add(i.getBagIndex()));
            int slot=1;while(slots.contains(slot))slot++;if(slot>inv.getSlots())reject(Result.NO_SPACE);
            var expiry=reward.durationMillis()==0?FileTime.MAX_TIME():FileTime.fromEpochMillis(Math.addExact(now,reward.durationMillis()));
            item.setInventory(inv);item.setBagIndex(slot);item.setQuantity(1);item.setDateExpire(expiry);item.assignId();
            if(questId==61649 && reward.itemId()==1152207){
                // v271 has no manual reveal action; v267 grants three lines when adding non-fixed potential.
                // Roll before the atomic item/quest write, using the existing option weights and prime-line policy.
                var shoulder=(Equip)item;
                shoulder.setHiddenOptionBase(ItemGrade.HiddenRare.getVal(),100);
                shoulder.releaseOptions(false, ServerFeatures.forCharacter(chr));
            }
            if(item instanceof PetItem pet){
                pet.setCash(true);pet.setCashItemSerialNumber(pet.getId());pet.setDateDead(expiry.deepCopy());
            }
            prepared.added.add(item);
        }
        for(var inv:List.of(chr.getEquipInventory(),chr.getCashInventory()))for(var item:inv.getItems())if(!item.isClean())prepared.dirty.add(item);
        for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.EQUIP || old.getInvType()==InvType.CASH)prepared.removed.add(old);
        return prepared;
    }
    private static final class Prepared {
        final Char chr;final Quest quest;
        final List<Item> added=new ArrayList<>(),dirty=new ArrayList<>(),removed=new ArrayList<>();
        final List<QueryHolder<Item>> writes=new ArrayList<>();
        Prepared(Char chr,int questId){this.chr=chr;quest=new Quest(questId,QuestStatus.Completed);quest.setCompletedTime(FileTime.fromEpochMillis(ResetClock.millis()));}
        void write(Connection c)throws SQLException {
            for(var inv:List.of(chr.getEquipInventory(),chr.getCashInventory()))if(EconomicTransaction.update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new SQLException("Missing tutorial inventory");
            for(var old:removed)if(!old.isInit())EconomicTransaction.update(c,"DELETE FROM items WHERE id=?",old.getId());
            var all=new ArrayList<>(dirty);all.addAll(added);
            for(var item:all){var query=ITEMS.snapshotForTransaction(item);query.captureHash();if(!query.isClean() && EconomicTransaction.update(c,query.getQuery(),query.getArgs())!=1)throw new SQLException("Tutorial reward write failed");writes.add(query);}
            DAO.completeQuest(c,chr.getQuestManager().getId(),quest);
        }
        void publish(){
            for(var item:added)item.getInventory().addItem(item);
            for(var query:writes)if(!query.isClean()){query.getElement().setInit(false);query.getElement().setForceSaveNextFlush(false);query.setLastSavedHash();}
            chr.getRemovedItems().removeAll(removed);quest.setLastSavedHash();chr.getQuestManager().getQuests().put(quest.getQRKey(),quest);
            for(var item:added)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        }
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static String message(Result result){return switch(result){
        case GRANTED->"Your tutorial gift is now in your inventory.";
        case ALREADY_CLAIMED->"This character has already received this tutorial gift.";
        case NO_SPACE->"Make room in your Equip and Cash inventories, then try again.";
        case INELIGIBLE->"This tutorial gift is not available yet.";
        case RETRY->"The gift could not be confirmed. Reconnect and try again.";
    };}
}
