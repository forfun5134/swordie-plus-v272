package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;

/** Heroic V Point mutations share the same item, skill and quest commit. */
public final class V271MatrixTransactions {
    public enum Result { APPLIED,INELIGIBLE,POINT_CAP,INSUFFICIENT_POINTS,INSUFFICIENT_GEMSTONES,NO_SPACE,RETRY }
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final V271MatrixTransactionDao DAO=new V271MatrixTransactionDao();
    private static final ItemDao ITEMS=new ItemDao();
    private V271MatrixTransactions(){}
    public static boolean heroic(Char chr){return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot();}
    private static final class Rejected extends RuntimeException{final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    static int pointsAfter(int points,int perStone,int count,boolean opens){
        if(points<0 || points>9999 || perStone<0 || count<=0 || perStone==0 && !opens)return -1;
        long result=points+(long)perStone*(count-(opens?1:0));return result>9999?-1:(int)result;
    }
    public static Result useGemstones(Char chr,int itemId,int count){return useGemstones(chr,itemId,count,TX);}
    static Result useGemstones(Char chr,int itemId,int count,EconomicTransaction transactions){
        return useGemstones(chr, itemId, count, false, transactions);
    }

    static Result useGemstones(Char chr, int itemId, int count, boolean includeEquivalent) {
        return useGemstones(chr, itemId, count, includeEquivalent, TX);
    }

    private static Result useGemstones(Char chr, int itemId, int count, boolean includeEquivalent, EconomicTransaction transactions) {
        return mutate(chr,"gemstone",plan->{
            var gem=V271Matrix.gem(itemId);
            if(gem==null || count<=0 || gem.reqQuest!=0 && !chr.getQuestManager().hasQuestCompleted(gem.reqQuest))reject(Result.INELIGIBLE);
            var core=gem.openCore==0?null:V271Matrix.core(gem.openCore);
            if(gem.openCore!=0 && (core==null || !V271Matrix.groupOf(chr).contains(core.id)))reject(Result.INELIGIBLE);
            boolean opens=core!=null && V271Matrix.coreLevel(chr,core.id)==0;
            if(gem.vPoint<=0 && !opens)reject(Result.INELIGIBLE); // unsupported event-only WZ2 stones must remain intact
            var stones = V271Matrix.gemstoneStacks(chr, itemId, includeEquivalent).stream()
                    .filter(item -> usable(item, chr)).toList();
            long held = stones.stream().mapToLong(Item::getQuantity).sum();
            if (count > held) reject(includeEquivalent ? Result.INSUFFICIENT_GEMSTONES : Result.INELIGIBLE);
            int after=pointsAfter(plan.before,gem.vPoint,count,opens);if(after<0)reject(Result.POINT_CAP);
            plan.points=after;plan.consume(stones,count);if(opens)plan.core(core,1);
        },transactions);
    }
    public static Result convert(Char chr,int nodestoneCount){
        return mutate(chr,"convert",plan->{
            int unit=V271Matrix.transformValue();long cost=(long)unit*nodestoneCount;
            if(nodestoneCount<=0 || unit<=0 || V271Matrix.transformItem()<=0 || V271Matrix.transformMinutes()<=0)reject(Result.INELIGIBLE);
            if(cost>plan.before)reject(Result.INSUFFICIENT_POINTS);
            plan.points=plan.before-(int)cost;
            plan.add(V271Matrix.transformItem(),nodestoneCount,FileTime.fromEpochMillis(Math.addExact(ResetClock.millis(),Math.multiplyExact(60_000L,V271Matrix.transformMinutes()))));
        },TX);
    }
    public static Result raise(Char chr,int coreId,int target){
        return mutate(chr,"level",plan->{
            var core=V271Matrix.core(coreId);
            if(core==null || core.type==2 || !V271Matrix.groupOf(chr).contains(coreId))reject(Result.INELIGIBLE);
            int current=V271Matrix.coreLevel(chr,coreId),max=core.maxLevel>0?core.maxLevel:30;
            if(target<=current || target>max || current==0 && core.notSelfOpen)reject(Result.INELIGIBLE);
            int cost=V271Matrix.costBetween(coreId,current,target);if(cost<=0)reject(Result.INELIGIBLE);
            if(cost>plan.before)reject(Result.INSUFFICIENT_POINTS);
            plan.points-=cost;plan.core(core,target);
        },TX);
    }
    public static Result reset(Char chr){
        return mutate(chr,"reset",plan->{
            long cost=V271Matrix.resetCost();if(cost<0 || chr.getMoney()<cost)reject(Result.INELIGIBLE);
            long refund=0;
            for(int id:V271Matrix.groupOf(chr)){
                var core=V271Matrix.core(id);if(core==null || core.type==2)continue;
                int current=V271Matrix.coreLevel(chr,id),base=core.notSelfOpen?0:1;
                if(current>base){refund+=V271Matrix.costBetween(id,base,current);plan.core(core,base);}
            }
            if(refund+plan.before>9999)reject(Result.POINT_CAP);
            plan.points+=Math.toIntExact(refund);plan.money=chr.getMoney()-cost;
        },TX);
    }
    public static Result registerSpecial(Char chr,int coreId){return registerSpecial(chr,coreId,TX);}
    static Result registerSpecial(Char chr,int coreId,EconomicTransaction tx){
        return mutate(chr,"special-register",plan->{
            var def=V271SpecialNodes.definition(coreId);int cost=V271SpecialNodes.registrationCost();
            if(def==null || !def.purchasable() || def.days()<=0 || cost<=0)reject(Result.INELIGIBLE);
            plan.specials();if(plan.special.containsKey(coreId))reject(Result.INELIGIBLE);
            if(plan.points<cost)reject(Result.INSUFFICIENT_POINTS);
            plan.points-=cost;
            plan.special.put(coreId,new V271SpecialNodes.Owned(coreId,Math.addExact(ResetClock.millis(),def.days()*86_400_000L),false));
        },tx);
    }
    public static Result extendSpecial(Char chr,int coreId){
        return mutate(chr,"special-extend",plan->{
            var def=V271SpecialNodes.definition(coreId);if(def==null || !def.purchasable())reject(Result.INELIGIBLE);
            plan.specials();var owned=plan.special.get(coreId);if(owned==null)reject(Result.INELIGIBLE);
            long now=ResetClock.millis();int cost=V271SpecialNodes.extensionCost(owned.expiresAt(),now);
            if(cost<=0)reject(Result.INELIGIBLE);if(plan.points<cost)reject(Result.INSUFFICIENT_POINTS);
            plan.points-=cost;
            plan.special.put(coreId,new V271SpecialNodes.Owned(coreId,V271SpecialNodes.extensionExpiry(now),owned.active() && owned.expiresAt()>now));
        },TX);
    }
    public static Result equipSpecial(Char chr,int coreId,boolean equip){
        return mutate(chr,equip?"special-equip":"special-unequip",plan->{
            var def=V271SpecialNodes.definition(coreId);if(def==null || !def.purchasable())reject(Result.INELIGIBLE);
            plan.specials();var owned=plan.special.get(coreId);
            if(owned==null || owned.expiresAt()<=ResetClock.millis() || owned.active()==equip)reject(Result.INELIGIBLE);
            for(var other:new ArrayList<>(plan.special.values()))if(other.active())plan.deactivate(other);
            if(equip){
                plan.special.put(coreId,new V271SpecialNodes.Owned(coreId,owned.expiresAt(),true));
                plan.skill(def.effect().getSkillID(),1);plan.equipped=def;
            }
        },TX);
    }
    public static void expireSpecial(Char chr,long now){
        if(!heroic(chr) || chr.getAccount()==null || !chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST))return;
        CharacterMutation.LOCK.lock();
        try{
            var expired=V271SpecialNodes.owned(chr).values().stream().filter(n->n.active() && n.expiresAt()<=now).toList();
            if(expired.isEmpty())return;
            // Stop expired effects even if a database outage prevents persisting the inactive flag yet.
            for(var node:expired){var def=V271SpecialNodes.definition(node.coreId());if(def!=null)chr.getTemporaryStatManager().removeStatsBySkill(def.effect().getSkillID());}
            mutate(chr,"special-expire",plan->{
                plan.specials();for(var node:new ArrayList<>(plan.special.values()))if(node.active() && node.expiresAt()<=now)plan.deactivate(node);
            },TX);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static boolean usable(Item item,Char chr){
        return item.getId()>0 && item.getQuantity()>0 && item.getInvType()==InvType.CONSUME && item.getInventory()==chr.getConsumeInventory()
                && item.getDateExpire()!=null && (item.getDateExpire().isMaxTime() || item.getDateExpire().toMillis()>ResetClock.millis());
    }
    private static Result mutate(Char chr,String action,Consumer<Prepared> build,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            if(!heroic(chr) || chr.getAccount()==null || chr.getUserId()<=0 || chr.getLevel()<200
                    || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal()
                    || !chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST) || V271Matrix.groupOf(chr).isEmpty())return Result.INELIGIBLE;
            CharacterMutation.requireMutable(chr);Prepared[] prepared={null};String request=UUID.randomUUID().toString();
            var outcome=transactions.execute("matrix:"+chr.getId(),request,c->{
                if(!DAO.owns(c,chr))reject(Result.INELIGIBLE);
                var plan=new Prepared(chr);if(plan.before<0 || plan.before>9999)reject(Result.POINT_CAP);
                build.accept(plan);plan.write(c);DAO.record(c,request,chr.getId(),action,plan.before,plan.points);prepared[0]=plan;
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN || outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{prepared[0].publish();return Result.APPLIED;}catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static Item copy(Item source){
        var item=source.deepCopy();item.setId(source.getId());item.setInit(source.isInit());item.setInventory(source.getInventory());item.setBagItemIndex(source.getBagItemIndex());item.setForceSaveNextFlush(true);return item;
    }
    private static final class Prepared {
        final Char chr;final int before;int points;Long money;Quest pointQuest;
        final Map<Item,Item> changed=new LinkedHashMap<>();
        final List<Item> added=new ArrayList<>(),removed=new ArrayList<>();
        final List<QueryHolder<Item>> writes=new ArrayList<>();
        final Map<Integer,Skill> skills=new LinkedHashMap<>();
        Map<Integer,V271SpecialNodes.Owned> special;
        final Set<Integer> removedEffects=new HashSet<>();
        V271SpecialNodes.Definition equipped;
        Prepared(Char chr){this.chr=chr;before=points=V271Matrix.getPoints(chr);}
        void consume(List<Item> stones,int count){
            int remaining=count;
            for(var original:stones){
                var item=changed.computeIfAbsent(original,V271MatrixTransactions::copy);int n=Math.min(remaining,item.getQuantity());
                item.setQuantity(item.getQuantity()-n);remaining-=n;if(remaining==0)return;
            }
            reject(Result.INELIGIBLE);
        }
        void add(int itemId,int count,FileTime expiry){
            var info=ItemData.getItemInfoByID(itemId);if(info==null || info.getInvType()!=InvType.CONSUME)reject(Result.RETRY);
            var inv=chr.getConsumeInventory();int remaining=count,max=Math.max(1,info.getSlotMax());
            for(var original:inv.getItems()){
                var current=changed.getOrDefault(original,original);
                if(current.getItemId()!=itemId || !current.getDateExpire().equals(expiry) || current.getQuantity()>=max)continue;
                var item=changed.computeIfAbsent(original,V271MatrixTransactions::copy);int n=Math.min(remaining,max-item.getQuantity());item.setQuantity(item.getQuantity()+n);remaining-=n;if(remaining==0)return;
            }
            Set<Integer> slots=new HashSet<>();inv.getItems().stream().filter(Item::isNotInBag).filter(i->changed.getOrDefault(i,i).getQuantity()>0).forEach(i->slots.add(i.getBagIndex()));
            while(remaining>0){
                int slot=1;while(slots.contains(slot))slot++;if(slot>inv.getSlots())reject(Result.NO_SPACE);
                var item=ItemData.getItemDeepCopy(itemId);if(item==null)reject(Result.RETRY);
                item.setQuantity(Math.min(max,remaining));remaining-=item.getQuantity();item.setDateExpire(expiry.deepCopy());item.setInventory(inv);item.setBagIndex(slot);item.assignId();added.add(item);slots.add(slot);
            }
        }
        void core(V271Matrix.Core core,int level){
            if(core.skills.isEmpty())reject(Result.INELIGIBLE);
            for(int id:core.skills)skill(id,level);
        }
        void skill(int id,int level){
            var original=chr.getSkill(id);var skill=original==null?SkillData.getSkillDeepCopyById(id):SkillData.getSkillDeepCopy(original);
            if(skill==null)reject(Result.RETRY);
            if(original!=null)skill.setId(original.getId());skill.setCurrentLevel(level);skills.put(id,skill);
        }
        void specials(){if(special==null)special=new LinkedHashMap<>(V271SpecialNodes.owned(chr));}
        void deactivate(V271SpecialNodes.Owned node){
            special.put(node.coreId(),new V271SpecialNodes.Owned(node.coreId(),node.expiresAt(),false));
            var def=V271SpecialNodes.definition(node.coreId());
            if(def!=null){skill(def.effect().getSkillID(),0);removedEffects.add(def.effect().getSkillID());}
        }
        void write(Connection c)throws SQLException {
            var inv=chr.getConsumeInventory();
            if(EconomicTransaction.update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new SQLException("Missing Matrix inventory");
            for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.CONSUME){if(!old.isInit())EconomicTransaction.update(c,"DELETE FROM items WHERE id=?",old.getId());removed.add(old);}
            for(var original:changed.keySet())if(!original.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? AND itemid=? FOR UPDATE")){
                s.setLong(1,original.getId());s.setLong(2,inv.getId());s.setInt(3,original.getItemId());try(var r=s.executeQuery()){if(!r.next())reject(Result.INELIGIBLE);}
            }
            var all=new ArrayList<Item>();
            for(var original:inv.getItems()){
                var value=changed.getOrDefault(original,original);
                if(value.getQuantity()==0){if(!original.isInit() && EconomicTransaction.update(c,"DELETE FROM items WHERE id=? AND inventoryid=?",original.getId(),inv.getId())!=1)throw new SQLException("Matrix stone debit missing");}
                else if(!value.isClean())all.add(value);
            }
            all.addAll(added);
            for(var item:all){var q=ITEMS.snapshotForTransaction(item);q.captureHash();if(!q.isClean() && EconomicTransaction.update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Matrix item write failed");writes.add(q);}
            for(var skill:skills.values())DAO.writeSkill(c,chr.getId(),skill);
            if(special!=null)DAO.writeSpecials(c,chr.getId(),special);
            var original=V271Matrix.pointQuest(chr);pointQuest=new Quest(1477,original.getStatus());pointQuest.setQrValue(original.getQRValue());pointQuest.setCompletedTime(original.getCompletedTime());pointQuest.setProperty(V271Matrix.POINT_KEY,points);
            DAO.writePoints(c,chr.getQuestManager().getId(),pointQuest);
            if(money!=null && EconomicTransaction.update(c,"UPDATE characterstats SET money=? WHERE id=?",money,chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing Matrix wallet");
        }
        void publish(){
            var inv=chr.getConsumeInventory();
            changed.forEach((original,value)->{
                if(value.getQuantity()==0)inv.removeItem(original,false);
                else{original.setQuantity(value.getQuantity());original.setInit(false);original.setForceSaveNextFlush(false);original.setLastSavedHash();}
            });
            for(var item:added)inv.addItem(item);
            for(var q:writes)if(!q.isClean()){q.getElement().setInit(false);q.getElement().setForceSaveNextFlush(false);q.setLastSavedHash();}
            chr.getRemovedItems().removeAll(removed);
            for(var skill:skills.values()){
                chr.addSkill(skill,true);var actual=chr.getSkill(skill.getSkillId());actual.setId(skill.getId());actual.setLastSavedHash();
            }
            pointQuest.setLastSavedHash();chr.getQuestManager().getQuests().put(1477,pointQuest);
            if(money!=null)chr.getAvatarData().getCharacterStat().setMoney(money);
            if(special!=null){
                V271SpecialNodes.publish(chr,special);
                for(int skill:removedEffects)chr.getTemporaryStatManager().removeStatsBySkill(skill);
                if(!removedEffects.isEmpty() || equipped!=null)chr.setSpecialNode(new SpecialNode());
                if(equipped!=null && equipped.preCooldown()>chr.getRemainingCoolTime(equipped.effect().getSkillID()))
                    chr.addSkillCoolTime(equipped.effect().getSkillID(),equipped.preCooldown());
            }
            changed.forEach((original,value)->chr.write(WvsContext.inventoryOperation(true,false,value.getQuantity()==0?InventoryOperation.Remove:original.isInBag()?InventoryOperation.UpdateBagQuantity:InventoryOperation.UpdateQuantity,(short)original.getBagIndex(),(byte)-1,0,original)));
            for(var item:added)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));
            for(var skill:skills.values())chr.write(WvsContext.changeSkillRecordResult(skill));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(pointQuest)));
            if(money!=null)chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,money),false));
        }
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    public static void tell(Char chr,Result result){
        if(result==Result.APPLIED)return;
        chr.chatMessage(switch(result){case POINT_CAP->"This request would exceed the 9,999 V Point limit. Your items and points have been kept.";
            case INSUFFICIENT_POINTS->"You don't have enough V Points.";case NO_SPACE->"Make room in your Use inventory first.";
            case INSUFFICIENT_GEMSTONES->"You don't have enough usable Nodestones for that amount.";
            case INELIGIBLE->"This V Matrix request is not available for this character or item.";default->"The V Matrix change could not be confirmed. Reconnect before trying again.";});
    }
}
