package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * The Maple Guide's level rewards (resources/data/maple-guide-rewards.tsv), claimed one by one as GMS v272 gives them:
 * the items, record 501922 (level = the character's id), the system line and the quest complete effect. A reward with a
 * Cash item gives each item apart with its own gain effect before the record; the others come in one update.
 */
public final class MapleGuideRewards {

    private static final Logger log = LogManager.getLogger();
    public static final int REQUEST_TAB_SEEN = 2;
    public static final int REQUEST_LEVEL_REWARD = 4;
    static final int CLAIM_RECORD = 501922;
    static final int NEW_RECORD = 39391;
    private static final String[] TABS = {"level", "boss", "special"};

    record Reward(int index, int level, int item, int count, int days) {
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("maple-guide-rewards",
            t -> t.rows().stream().map(r -> new Reward(r.i("index"), r.i("level"), r.i("item"), r.i("count"),
                    r.i("days"))).toList());

    private MapleGuideRewards() {
    }

    static List<Reward> of(int index) {
        return REWARDS.get().stream().filter(r -> r.index() == index).toList();
    }

    static String claimKey(Reward reward) {
        return String.valueOf(reward.level());
    }

    static String distributedLine(int level) {
        return String.format("The <Maple Guide> Level %d reward has been distributed.", level);
    }

    private static Item make(Reward r) {
        Item item = ItemData.getItemDeepCopy(r.item());
        if (item == null) {
            log.error("Maple Guide reward {} (row {}) is not in the item data", r.item(), r.index());
            return null;
        }
        item.setQuantity(r.count());
        if (r.days() > 0) {
            item.setDateExpire(FileTime.fromEpochMillis(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(r.days())));
        }
        return item;
    }

    /** @return false when the row is unknown, above the character's level, taken already or doesn't fit */
    public static boolean claim(Char chr, int index) {
        List<Reward> rewards = of(index);
        if (rewards.isEmpty() || chr.getLevel() < rewards.get(0).level()) {
            return false;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String key = claimKey(rewards.get(0));
        String taken = sm.getQRValue(CLAIM_RECORD, key);
        if (taken != null && !taken.isEmpty()) {
            return false;
        }
        List<Item> items = new ArrayList<>();
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        for (Reward r : rewards) {
            Item item = make(r);
            if (item == null) {
                return false;
            }
            items.add(item);
            shown.add(new Tuple<>(r.item(), r.count()));
        }
        if (!InventoryModule.canHold(chr, new ArrayList<>(items))) {
            return false;
        }
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        boolean apart = items.stream().anyMatch(i -> i.getInvType() == InvType.CASH);
        if (apart) {
            for (Item item : items) {
                chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
                InventoryModule.addItem(chr, item, true);
            }
            for (Tuple<Integer, Integer> gain : shown) {
                chr.write(UserPacket.effect(Effect.gainQuestItem(List.of(gain))));
            }
        } else {
            InventoryModule.addItems(chr, items, true);
        }
        sm.setQRValue(CLAIM_RECORD, key, String.valueOf(chr.getId()));
        chr.write(WvsContext.message(MessagePacket.systemMessage(distributedLine(rewards.get(0).level()))));
        if (!apart) {
            chr.write(UserPacket.effect(Effect.gainQuestItem(shown)));
        }
        chr.write(UserPacket.effect(Effect.questCompleteEffect()));
        return true;
    }

    /** A tab of the guide was looked at (0 levels, 1 bosses, 2 special): its new-content mark in 39391 goes to 0. */
    public static void onTabSeen(Char chr, int tab) {
        if (tab < 0 || tab >= TABS.length) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String mark = sm.getQRValue(NEW_RECORD, TABS[tab]);
        if (mark != null && !mark.isEmpty() && !"0".equals(mark)) {
            sm.setQRValue(NEW_RECORD, TABS[tab], "0");
        }
    }
}
