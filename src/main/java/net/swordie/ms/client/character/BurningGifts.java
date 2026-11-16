package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hyper Burning MAX's gift window (Event List -> Hyper Burning MAX, UIMake 140145 QuanahBurning), as GMS v272 runs it:
 * the creation support gift (quest 101243), each gift level's menu, and taking everything claimable at once. Each
 * reward goes to the account once (BurningRewards' ledger); the window's record 600941 marks it under the key UI.wz
 * gives it there, which the window's level checks read.
 */
public final class BurningGifts {

    public static final int WINDOW = 140145;
    static final int BUTTON_SUPPORT = 0;
    static final int BUTTON_ALL = 3000;
    static final int BUTTON_OPENED = 10000;
    private static final int[] CLOSED_ON_OPEN = {1663, 1346};
    static final int SUPPORT_QUEST = 101243;
    static final int PROGRESS_RECORD = 101423;
    static final int CLAIM_RECORD = 600941;
    private static final String CLAIMED = "1";
    private static final String UNCLAIMED = "0";
    private static final int SUPPORT_LEVEL = 30;
    static final int[] GIFT_LEVELS = {200, 210, 215, 220, 225, 230, 235, 240, 245, 250, 255, 260};
    /** UI.wz UIWindowEvent.img QuanahBurning/step/1..12: each gift level's qrexKey is this plus the reward's slot */
    private static final int[] GIFT_KEY_BASE = {0, 100, 150, 200, 250, 300, 350, 400, 450, 500, 550, 600};
    static final int NOT_NOW = 100;
    private static final String SCRIPT = "hyperBurningGift";
    private static final int ADMIN = 9010000;
    private static final DateTimeFormatter END = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) hh:mm a", Locale.US);

    private BurningGifts() {
    }

    static boolean isHyper(Char chr) {
        return BurningModule.isHyper(chr.getAvatarData().getCharacterStat().getBurningType());
    }

    /** The Event List's Hyper Burning MAX entry opens its window, with the guide the first time. */
    public static void onEventListEntry(Char chr) {
        if (!isHyper(chr)) {
            return;
        }
        for (int ui : CLOSED_ON_OPEN) {
            chr.write(FieldPacket.closeUI(ui));
        }
        syncRecord(chr);
        chr.write(FieldPacket.openUI(WINDOW));
        ScriptManagerImpl sm = chr.getScriptManager();
        if (!"1".equals(sm.getQRValue(PROGRESS_RECORD, "guide"))) {
            sm.setQRValue(PROGRESS_RECORD, "guide", "1");
            run(chr, "guide", 0);
        }
    }

    /** A button of the window: 10000 as it opens, 0 the support gift, 1.. a gift level's menu, 3000 take all. */
    public static void onButton(Char chr, int window, int button) {
        if (window != WINDOW || !isHyper(chr)) {
            return;
        }
        if (button == BUTTON_OPENED) {
            chr.getScriptManager().setQRValue(PROGRESS_RECORD, "before", String.valueOf(chr.getLevel()));
        } else if (button == BUTTON_SUPPORT) {
            if (!chr.getQuestManager().hasQuestCompleted(SUPPORT_QUEST)) {
                run(chr, "support", 0);
            }
        } else if (button == BUTTON_ALL) {
            run(chr, "all", 0);
        } else if (button >= 1 && button <= GIFT_LEVELS.length && chr.getLevel() >= GIFT_LEVELS[button - 1]) {
            run(chr, "level", button);
        }
    }

    /**
     * Record 600941 as the account's claims make it, so the window checks the levels taken: a claimed reward's key is
     * set, and a key set for a reward not taken (left by keys numbered by gift index) reads unclaimed again.
     */
    static void syncRecord(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        for (int i = 0; i < GIFT_LEVELS.length; i++) {
            for (Reward r : rewardsOf(GIFT_LEVELS[i])) {
                String key = key(i, r.slot());
                boolean set = CLAIMED.equals(sm.getQRValue(CLAIM_RECORD, key));
                boolean claimed = claimed(chr, r);
                if (set != claimed) {
                    sm.setQRValue(CLAIM_RECORD, key, claimed ? CLAIMED : UNCLAIMED);
                }
            }
        }
    }

    private static void run(Char chr, String action, int gift) {
        chr.getScriptManager().startScript(ADMIN, SCRIPT, ScriptType.Npc, Map.of("action", action, "gift", gift));
    }

    static List<Reward> rewardsOf(int level) {
        List<Reward> list = new ArrayList<>();
        for (Reward r : BurningRewards.all()) {
            if (r.kind() == Kind.HYPER && r.level() == level) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparingInt(Reward::slot));
        return list;
    }

    static String key(int giftIndex, int slot) {
        return String.format("%03d", GIFT_KEY_BASE[giftIndex] + slot);
    }

    private static int giftIndex(int level) {
        for (int i = 0; i < GIFT_LEVELS.length; i++) {
            if (GIFT_LEVELS[i] == level) {
                return i;
            }
        }
        return -1;
    }

    private static int accountId(Char chr) {
        return chr.getAccount() == null ? 0 : chr.getAccount().getId();
    }

    static boolean claimed(Char chr, Reward r) {
        return BurningRewards.claimed(accountId(chr), r);
    }

    static boolean meets(Char chr, Reward r) {
        return r.needsQuest() == 0 || chr.getQuestManager().hasQuestCompleted(r.needsQuest());
    }

    private static boolean isSymbol(Reward r) {
        return ItemConstants.isArcaneSymbol(r.item());
    }

    static String menuLine(Reward r) {
        if (isSymbol(r)) {
            return String.format("#i%d:# #t%d:# Lv. 10", r.item(), r.item());
        }
        return r.count() > 1 ? String.format("#i%d:##t%d:# x%d", r.item(), r.item(), r.count())
                : String.format("#i%d:# #t%d:#", r.item(), r.item());
    }

    static String listLine(Reward r) {
        if (isSymbol(r)) {
            return String.format("#b#e#i%d# #t%d# Lv. 10", r.item(), r.item());
        }
        return String.format("#b#e#i%d:# #t%d# x%d", r.item(), r.item(), r.count());
    }

    /** The menu of gift button 1.. (Lv. 200, 210, ...), with what the account already has marked. */
    public static String menu(Char chr, int button) {
        int level = GIFT_LEVELS[button - 1];
        StringBuilder sb = new StringBuilder(String.format("Congratulations on reaching #b#eLv. %d#n#k!\r\n"
                + "Take this gift I prepared to help you on your adventures!\r\n\r\n", level));
        for (Reward r : rewardsOf(level)) {
            if (claimed(chr, r)) {
                sb.append(String.format("#L%d##n#k%s#n#k #r(Obtained)#k#l\r\n", r.slot(), menuLine(r)));
            } else {
                sb.append(String.format("#L%d##b#e%s#n#k#l\r\n", r.slot(), menuLine(r)));
            }
        }
        sb.append("\r\n#L").append(NOT_NOW).append("##n#k Thanks, but don't want it right now.#l");
        return sb.toString();
    }

    static Reward reward(int button, int slot) {
        if (button < 1 || button > GIFT_LEVELS.length) {
            return null;
        }
        for (Reward r : rewardsOf(GIFT_LEVELS[button - 1])) {
            if (r.slot() == slot) {
                return r;
            }
        }
        return null;
    }

    /** "obtained", "needs" (its quest isn't done), "none" (no such reward) or "ok". */
    public static String state(Char chr, int button, int slot) {
        Reward r = reward(button, slot);
        if (r == null) {
            return "none";
        }
        if (claimed(chr, r)) {
            return "obtained";
        }
        return meets(chr, r) ? "ok" : "needs";
    }

    private static LocalDateTime end(Char chr) {
        Kind kind = chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_HYPER_CHALLENGER
                ? Kind.HYPER_CHALLENGER : Kind.HYPER;
        Window w = BurningWindows.of(kind);
        return w == null ? null : w.end();
    }

    public static String endText(Char chr) {
        LocalDateTime end = end(chr);
        return end == null ? "" : end.format(END);
    }

    /** A gift's items expire when the event's window ends ("Use the gifts by ..."), its equips never: null. */
    static FileTime giftExpire(Char chr, int itemId) {
        LocalDateTime end = end(chr);
        return end == null || ItemConstants.isEquip(itemId) ? null : FileTime.fromClientDate(end);
    }

    private static Item giftItem(Char chr, Reward r) {
        Item item = ItemData.getItemDeepCopy(r.item());
        if (item == null) {
            return null;
        }
        item.setQuantity(r.count());
        FileTime expire = giftExpire(chr, r.item());
        if (expire != null) {
            item.setDateExpire(expire);
        }
        return item;
    }

    public static String claimText(Char chr, int button, int slot) {
        Reward r = reward(button, slot);
        String end = endText(chr);
        return String.format("\r\nDo you want to claim this reward now?\r\n\r\n#b#e#i%d:# #t%d:##n#k#e\r\n\r\n"
                + "#k#n#r* Rewards can only be claimed once per account.#n#k\r\n#n#r* #eClaim the rewards#n by %s.\r\n"
                + "    #eUse the rewards#n by %s.", r.item(), r.item(), end, end);
    }

    /** Takes one menu reward (a Hyper Burning MAX character at the gift's level): its 600941 key, then the item. */
    public static boolean claim(Char chr, int button, int slot) {
        Reward r = reward(button, slot);
        if (r == null || !isHyper(chr) || chr.getLevel() < r.level() || !meets(chr, r) || !fits(chr, List.of(r))
                || !BurningRewards.claim(accountId(chr), r)) {
            return false;
        }
        give(chr, List.of(r));
        return true;
    }

    /** Whether the rewards' items all go in: a reward is claimed only when it can be given. */
    static boolean fits(Char chr, List<Reward> rewards) {
        List<Item> items = new ArrayList<>();
        for (Reward r : rewards) {
            Item item = giftItem(chr, r);
            if (item != null) {
                items.add(item);
            }
        }
        return InventoryModule.canHold(chr, items);
    }

    /** What All Claim gives, in GMS's order: the open creation support gift, then each gift level's items by id, equips last. */
    static List<Reward> claimable(Char chr) {
        List<Reward> list = new ArrayList<>();
        if (!chr.getQuestManager().hasQuestCompleted(SUPPORT_QUEST)) {
            for (Reward r : rewardsOf(SUPPORT_LEVEL)) {
                if (!claimed(chr, r)) {
                    list.add(r);
                }
            }
        }
        for (int level : GIFT_LEVELS) {
            if (chr.getLevel() < level) {
                break;
            }
            for (Reward r : rewardsOf(level)) {
                if (!claimed(chr, r) && meets(chr, r)) {
                    list.add(r);
                }
            }
        }
        list.sort(Comparator.comparingInt((Reward r) -> giftIndex(r.level()))
                .thenComparing(r -> ItemConstants.isEquip(r.item()))
                .thenComparingInt(Reward::item));
        return list;
    }

    /** The take-all question, or null when nothing is left. */
    public static String claimAllText(Char chr) {
        List<Reward> list = claimable(chr);
        if (list.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("Please accept the gifts to help you on your adventure.\r\n"
                + "Would you like to receive all of the gifts below?\r\n\r\n");
        for (Reward r : list) {
            sb.append(listLine(r)).append("\r\n");
        }
        String end = endText(chr);
        sb.append("\r\n#n#r* The gifts can only be claimed #eonce per account#n.\r\n#n#r* #eClaim the gifts#n by ")
                .append(end).append(".\r\n    #eUse the gifts#n by ").append(end)
                .append(".\r\n#r* You cannot obtain items you do not meet the requirements for.");
        return sb.toString();
    }

    /** @return false when the gifts don't all fit or the character isn't Hyper Burning MAX (nothing claimed then) */
    public static boolean claimAll(Char chr) {
        if (!isHyper(chr)) {
            return false;
        }
        List<Reward> list = claimable(chr);
        if (!fits(chr, list)) {
            return false;
        }
        if (list.stream().anyMatch(r -> r.level() == SUPPORT_LEVEL)) {
            claimSupport(chr);
        }
        List<Reward> taken = new ArrayList<>();
        for (Reward r : list) {
            if (r.level() != SUPPORT_LEVEL && BurningRewards.claim(accountId(chr), r)) {
                taken.add(r);
            }
        }
        List<Reward> items = taken.stream().filter(r -> !ItemConstants.isEquip(r.item())).toList();
        List<Reward> equips = taken.stream().filter(r -> ItemConstants.isEquip(r.item())).toList();
        if (!items.isEmpty()) {
            give(chr, items);
        }
        for (Reward r : equips) {
            give(chr, List.of(r));
        }
        return true;
    }

    /** The creation support gift: quest 101243 complete with receive=1, its items in one update. */
    public static boolean claimSupport(Char chr) {
        if (!isHyper(chr) || chr.getQuestManager().hasQuestCompleted(SUPPORT_QUEST) || !fits(chr, rewardsOf(SUPPORT_LEVEL))) {
            return false;
        }
        List<Reward> rewards = new ArrayList<>();
        for (Reward r : rewardsOf(SUPPORT_LEVEL)) {
            if (BurningRewards.claim(accountId(chr), r)) {
                rewards.add(r);
            }
        }
        chr.getQuestManager().completeQuestSilently(SUPPORT_QUEST);
        chr.getScriptManager().setQRValue(SUPPORT_QUEST, "receive", "1");
        if (!rewards.isEmpty()) {
            giveItems(chr, rewards);
        }
        return true;
    }

    private static void give(Char chr, List<Reward> rewards) {
        ScriptManagerImpl sm = chr.getScriptManager();
        for (Reward r : rewards) {
            int index = giftIndex(r.level());
            if (index >= 0) {
                sm.setQRValue(CLAIM_RECORD, key(index, r.slot()), CLAIMED);
            }
        }
        giveItems(chr, rewards);
    }

    private static void giveItems(Char chr, List<Reward> rewards) {
        List<Item> items = new ArrayList<>();
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        for (Reward r : rewards) {
            Item item = giftItem(chr, r);
            if (item == null) {
                continue;
            }
            items.add(item);
            shown.add(new Tuple<>(r.item(), r.count()));
        }
        InventoryModule.addItems(chr, items, true);
        chr.write(UserPacket.effect(Effect.gainQuestItem(shown)));
    }
}
