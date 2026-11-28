package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.ItemDao;
import java.sql.*;
import java.util.*;

import static net.swordie.ms.client.character.HeroicGiftTransaction.update;

/** Mailbox acquisition and redemption share a durable account/world ledger.
 * Reward state stays detached until the SQL commit has a known outcome. */
public final class HeroicGiftClaims {
    public enum ClaimResult { GRANTED, INELIGIBLE, ALREADY_CLAIMED, NO_SPACE, MESO_CAP, RETRY }
    private static final HeroicGiftTransaction TRANSACTIONS = new HeroicGiftTransaction(HikariCPDataSource::getConnection);
    private static final ItemDao ITEMS = new ItemDao();
    private HeroicGiftClaims() {}

    public static void onLevelUp(Char chr, int previous, int current) {
        if (eligibleWorld(chr) && HeroicGiftRewards.stages().stream()
                .anyMatch(s -> previous < s.minimumLevel() && current >= s.minimumLevel())) {
            HeroicGiftOffer.sync(chr);
            chr.write(EventListPacket.invalidate());
        }
    }

    /** At login, before SET_FIELD: the event is offered only to a character that can collect the account's next box. */
    public static void prepareOffer(Char chr) {
        if (eligibleWorld(chr)) {
            HeroicGiftOffer.sync(chr);
        }
    }

    public static ClaimResult acquire(Char chr) {
        CharacterMutation.LOCK.lock();
        try {
            if(!eligibleWorld(chr))return ClaimResult.INELIGIBLE;
            CharacterMutation.requireMutable(chr);
            for(var stage:HeroicGiftRewards.stages()) {
                var result=run(chr,stage,true);
                if(result!=ClaimResult.ALREADY_CLAIMED)return offered(chr,result);
            }
            return offered(chr,ClaimResult.ALREADY_CLAIMED);
        } finally { CharacterMutation.LOCK.unlock(); }
    }
    public static ClaimResult claim(Char chr,int boxId) {
        CharacterMutation.LOCK.lock();
        try {
            var stage=HeroicGiftRewards.forBox(boxId);
            if(stage==null || !eligibleWorld(chr))return ClaimResult.INELIGIBLE;
            CharacterMutation.requireMutable(chr);
            return offered(chr,run(chr,stage,false));
        } finally { CharacterMutation.LOCK.unlock(); }
    }
    private static ClaimResult offered(Char chr,ClaimResult result) {
        if(result==ClaimResult.GRANTED)HeroicGiftOffer.sync(chr);
        return result;
    }
    private static boolean eligibleWorld(Char chr) {
        return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot()
                && chr.getAccount()!=null && chr.getUserId()>0
                && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();
    }
    private static ClaimResult run(Char chr,HeroicGiftRewards.Stage stage,boolean acquisition) {
        return run(chr,stage,acquisition,TRANSACTIONS);
    }
    static ClaimResult run(Char chr,HeroicGiftRewards.Stage stage,boolean acquisition,HeroicGiftTransaction transactions) {
        if(!CharacterMutation.LOCK.isHeldByCurrentThread())throw new IllegalStateException("Character mutation lock required");
        var key=new HeroicGiftTransaction.Key(chr.getUserId(),chr.getAccount().getWorldId(),stage.number(),acquisition,chr.getId(),stage.boxId());
        Prepared[] prepared={null};
        try {
            var outcome=transactions.execute(key,UUID.randomUUID().toString(),c -> {
                if(chr.getLevel()<stage.minimumLevel())reject(ClaimResult.INELIGIBLE);
                if(acquisition && !chr.getQuestManager().canStartQuestQuietly(HeroicGiftRewards.acquisitionQuestId()))reject(ClaimResult.INELIGIBLE);
                checkOwner(c,chr);
                prepared[0]=prepare(chr,stage,acquisition);
                prepared[0].write(c);
            });
            return switch(outcome) {
                case COMMITTED -> {
                    try { prepared[0].publish();yield ClaimResult.GRANTED; }
                    catch(RuntimeException e) { quarantine(chr);yield ClaimResult.RETRY; }
                }
                case ALREADY_CLAIMED -> ClaimResult.ALREADY_CLAIMED;
                case OUT_OF_ORDER -> ClaimResult.INELIGIBLE;
                case ROLLED_BACK -> ClaimResult.RETRY;
                case UNKNOWN -> { quarantine(chr);yield ClaimResult.RETRY; }
            };
        } catch(HeroicGiftTransaction.Rejected e) { return e.reason; }
    }
    private static void quarantine(Char chr) {
        // The durable claim is the recovery authority. Never let disconnect/autosave write this stale object.
        CharacterMutation.quarantine(chr);
        if(chr.getClient()!=null)chr.getClient().close();
    }
    private static void reject(ClaimResult result) throws HeroicGiftTransaction.Rejected { throw new HeroicGiftTransaction.Rejected(result); }
    private static void checkOwner(Connection c,Char chr) throws SQLException,HeroicGiftTransaction.Rejected {
        try(var s=c.prepareStatement("SELECT cs.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata JOIN characterstats cs ON cs.id=ad.characterstat WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.worldid=? AND a.id=? AND cs.id=? FOR UPDATE")) {
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());s.setInt(5,chr.getAccount().getId());s.setInt(6,chr.getAvatarData().getCharacterStat().getId());
            try(var r=s.executeQuery()){if(!r.next())reject(ClaimResult.INELIGIBLE);}
        }
    }
    private static Item detached(Item original) {
        var copy=original.deepCopy();copy.setId(original.getId());copy.setInit(original.isInit());
        copy.setBagItemIndex(original.getBagItemIndex());copy.setInventory(original.getInventory());
        copy.setForceSaveNextFlush(true);return copy;
    }
    private static Prepared prepare(Char chr,HeroicGiftRewards.Stage stage,boolean acquisition) throws HeroicGiftTransaction.Rejected {
        var p=new Prepared(chr);
        p.rewardItems=acquisition?List.of(new HeroicGiftRewards.RewardItem(stage.boxId(),1,0)):stage.items();
        p.rewardMesos=acquisition?0:stage.mesos();
        p.money=chr.getMoney();
        if(!acquisition) {
            p.consumed=chr.getConsumeInventory().getItemByItemID(stage.boxId());
            if(p.consumed==null || p.consumed.getQuantity()!=1 || p.consumed.isInit())reject(ClaimResult.INELIGIBLE);
            if(stage.mesos()>GameConstants.MAX_MONEY-p.money)reject(ClaimResult.MESO_CAP);
            p.money+=stage.mesos();
        }
        for(var reward:p.rewardItems) {
            var info=ItemData.getItemInfoByID(reward.itemId());
            var template=ItemData.getItemDeepCopy(reward.itemId());
            if(info==null || template==null)reject(ClaimResult.RETRY);
            Inventory inv=chr.getInventoryByType(template.getInvType());
            if(inv==null || inv.getId()==0)reject(ClaimResult.RETRY);
            FileTime expiry=reward.durationMillis()==0?FileTime.MAX_TIME():FileTime.fromEpochMillis(System.currentTimeMillis()+reward.durationMillis());
            int left=reward.quantity(),max=Math.max(1,info.getSlotMax());
            if(info.isOnly() && inv.getItems().stream().anyMatch(i -> i!=p.consumed && i.getItemId()==reward.itemId()))reject(ClaimResult.NO_SPACE);
            if(inv.getType().isStackable(reward.itemId())) {
                for(var original:inv.getItems()) {
                    var candidate=p.changed.getOrDefault(original,original);
                    if(original==p.consumed || candidate.getItemId()!=reward.itemId() || !candidate.getDateExpire().equals(expiry) || candidate.getQuantity()>=max)continue;
                    var copy=p.changed.computeIfAbsent(original,HeroicGiftClaims::detached);
                    int n=Math.min(left,max-copy.getQuantity());copy.setQuantity(copy.getQuantity()+n);left-=n;
                    if(left==0)break;
                }
            }
            Set<Integer> slots=new HashSet<>();
            inv.getItems().stream().filter(i -> i!=p.consumed && i.isNotInBag()).forEach(i -> slots.add(i.getBagIndex()));
            p.added.stream().filter(i -> i.getInventory()==inv).forEach(i -> slots.add(i.getBagIndex()));
            while(left>0) {
                int slot=1;while(slots.contains(slot))slot++;
                if(slot>inv.getSlots())reject(ClaimResult.NO_SPACE);
                Item item=template.deepCopy();item.setQuantity(Math.min(left,max));left-=item.getQuantity();
                item.setBagIndex(slot);item.setDateExpire(expiry);item.setInventory(inv);item.assignId();
                p.added.add(item);slots.add(slot);
            }
        }
        // Include dirty pre-existing inventory state in the same commit, so a pending pickup/removal cannot
        // collide with a reserved slot or be resurrected by the next save.
        for(var inv:List.of(chr.getConsumeInventory(),chr.getCashInventory()))for(var item:inv.getItems())
            if(item!=p.consumed && !item.isClean() && !p.changed.containsKey(item))p.dirty.add(item);
        for(var item:chr.getRemovedItems())if(item.getInvType()==InvType.CONSUME || item.getInvType()==InvType.CASH)p.removed.add(item);
        if(acquisition) {
            p.quest=new Quest(HeroicGiftRewards.acquisitionQuestId(), stage.number()==4?QuestStatus.Completed:QuestStatus.NotStarted);
            p.quest.setQrValue(Integer.toString(stage.number()));
            p.quest.setCompletedTime(stage.number()==4?FileTime.currentTime():FileTime.fromType(FileTime.Type.ZERO_TIME));
        }
        return p;
    }
    private static final class Prepared {
        final Char chr;
        final Map<Item,Item> changed=new LinkedHashMap<>();
        final List<Item> added=new ArrayList<>(),removed=new ArrayList<>(),dirty=new ArrayList<>();
        final List<QueryHolder<Item>> writes=new ArrayList<>();
        List<HeroicGiftRewards.RewardItem> rewardItems;
        long rewardMesos;
        Item consumed;long money;Quest quest;
        Prepared(Char chr){this.chr=chr;}
        void write(Connection c) throws SQLException,HeroicGiftTransaction.Rejected {
            for(var inv:List.of(chr.getConsumeInventory(),chr.getCashInventory())) {
                if(update(c,"UPDATE inventories SET slots=? WHERE id=?",inv.getSlots(),inv.getId())!=1)throw new SQLException("Missing inventory");
            }
            if(consumed!=null && update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND itemid=? AND quantity=1",consumed.getId(),consumed.getInventory().getId(),consumed.getItemId())!=1)reject(ClaimResult.INELIGIBLE);
            for(var item:removed)if(!item.isInit())update(c,"DELETE FROM items WHERE id=?",item.getId());
            List<Item> all=new ArrayList<>(changed.values());all.addAll(added);all.addAll(dirty);
            for(var item:all) {
                var q=ITEMS.snapshotForTransaction(item);q.captureHash();
                if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new SQLException("Gift item write did not affect one row");
                writes.add(q);
            }
            if(update(c,"UPDATE characterstats SET money=? WHERE id=?",money,chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing character stats");
            if(quest!=null) {
                try(var s=c.prepareStatement("SELECT id FROM quests WHERE questmanager_id=? AND QRKey=? FOR UPDATE")) {
                    s.setLong(1,chr.getQuestManager().getId());s.setInt(2,quest.getQRKey());
                    try(var r=s.executeQuery()){if(r.next())quest.setId(r.getLong(1));}
                }
                var time=FileTimeConverter.toDbColumn(quest.getCompletedTime());
                if(quest.getId()!=0)update(c,"UPDATE quests SET status=?,qrValue=?,completedTime=? WHERE id=?",quest.getStatus().ordinal(),quest.getCustomQrValue(),time,quest.getId());
                else try(var s=c.prepareStatement("INSERT INTO quests(QRKey,qrValue,status,completedTime,questmanager_id) VALUES(?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                    s.setInt(1,quest.getQRKey());s.setString(2,quest.getCustomQrValue());s.setInt(3,quest.getStatus().ordinal());s.setObject(4,time);s.setLong(5,chr.getQuestManager().getId());s.executeUpdate();
                    try(var r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing quest key");quest.setId(r.getLong(1));}
                }
            }
        }
        void publish() {
            if(consumed!=null)consumed.getInventory().removeItem(consumed,false);
            changed.forEach((original,copy)->{original.setQuantity(copy.getQuantity());original.setInit(false);original.setForceSaveNextFlush(false);original.setLastSavedHash();});
            for(var item:added){item.getInventory().addItem(item);item.setInit(false);item.setForceSaveNextFlush(false);item.setLastSavedHash();}
            for(var q:writes)if(!q.isClean()){
                q.getElement().setInit(false);q.getElement().setForceSaveNextFlush(false);q.setLastSavedHash();
            }
            chr.getRemovedItems().removeAll(removed);
            chr.getAvatarData().getCharacterStat().setMoney(money);
            if(quest!=null){quest.setLastSavedHash();chr.getQuestManager().getQuests().put(quest.getQRKey(),quest);}
            // Publish every memory field before any packet can fail.
            if(consumed!=null)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)consumed.getBagIndex(),(byte)0,0,consumed));
            changed.forEach((original,copy)->chr.write(WvsContext.inventoryOperation(true,false,original.isInBag()?InventoryOperation.UpdateBagQuantity:InventoryOperation.UpdateQuantity,(short)original.getBagIndex(),(byte)-1,0,original)));
            for(var item:added)chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Add,(short)item.getBagIndex(),(byte)-1,0,item));
            chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,money),false));
            if(quest!=null)chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            chr.write(EventListPacket.invalidate()); // acquire/use changes which stage the star menu can offer
            // Announce only the committed grant, not final stack totals or unrelated dirty items.
            if(rewardMesos>0) {
                chr.write(WvsContext.message(MessagePacket.dropPickupMessage(Math.toIntExact(rewardMesos),(short)0)));
                chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained mesos: %,d.",rewardMesos));
            }
            for(var reward:rewardItems) {
                chr.write(WvsContext.message(MessagePacket.dropPickupMessage(
                        reward.itemId(),0,DropPickupMessageType.Item,(short)0,reward.quantity())));
                // Scripted boxes use GameDesc chat explicitly; pickup notices are a separate UI path.
                String name=Objects.toString(StringData.getItemStringById(reward.itemId()),"Heroic gift reward");
                chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",name,reward.quantity()));
            }
        }
    }
    public static String message(ClaimResult result) {
        return switch(result){
            case GRANTED -> "Your Heroic Gift Box is in your Use inventory. Double-click it to receive your rewards.";
            case INELIGIBLE -> "Reach the box's level and collect/use the previous Heroic box first.";
            case ALREADY_CLAIMED -> "This Heroic gift has already been claimed in this world.";
            case NO_SPACE -> "Make room in your Use and Cash inventories, then try again.";
            case MESO_CAP -> "Make room for the box's mesos, then try again.";
            case RETRY -> "The gift could not be confirmed. Reconnect and try again.";
        };
    }
    /** @return what the box's quest tells the character: the account's progress says why a box isn't collected */
    public static String acquireMessage(Char chr,ClaimResult result) {
        if((result==ClaimResult.INELIGIBLE || result==ClaimResult.ALREADY_CLAIMED) && eligibleWorld(chr)) {
            String reason=HeroicGiftOffer.reason(chr);
            if(reason!=null)return reason;
        }
        return message(result);
    }
    public static void tell(Char chr,ClaimResult result) {
        if(result!=ClaimResult.GRANTED)chr.chatMessage(message(result));
        chr.dispose();
    }
}
