package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.QuestStatus;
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
 * Hyper Burning MAX's gift window (Event List -> Hyper Burning MAX), as GMS v272 runs it: the creation support gift
 * (quest 101243), each gift level's menu, and taking everything claimable at once. Each reward goes to the account once
 * (BurningRewards' ledger); the window's claim record marks it under the key UI.wz gives it there, which the window's
 * level checks read. A Challenger World Hyper Burning MAX character (type 100) has UIMake 140145 QuanahBurning, a Hyper
 * Burning MAX character (type 5) UIMake 1346 HyperStepup: the same steps and rewards, each with its own record.
 */
public final class BurningGifts {

    /** The window of each Hyper Burning MAX type: its UIMake id and its steps' qrex record (UI.wz UIWindowEvent.img). */
    public enum GiftWindow {
        QUANAH_BURNING(140145, 600941),
        HYPER_STEPUP(1346, 600194);

        private final int ui;
        private final int claimRecord;

        GiftWindow(int ui, int claimRecord) {
            this.ui = ui;
            this.claimRecord = claimRecord;
        }

        public int ui() {
            return ui;
        }

        public int claimRecord() {
            return claimRecord;
        }
    }

    static final int BUTTON_SUPPORT = 0;
    static final int BUTTON_ALL = 3000;
    static final int BUTTON_OPENED = 10000;
    /** GMS closes Beyond Burning's window and the other Hyper Burning MAX window before it opens one */
    private static final int BEYOND_WINDOW = 1663;
    /** The step quests of UI.wz burningBeyond step 1..20 (levels 261..280); only their completion matters here. */
    private static final int[] BEYOND_STEP_QUESTS = {
            102688, 102689, 102690, 102691, 102692, 102693, 102694, 102695, 102696, 102697,
            103048, 103049, 103050, 103051, 103052, 103053, 103054, 103055, 103056, 103057};
    static final int SUPPORT_QUEST = 101243;
    static final int PROGRESS_RECORD = 101423;
    private static final String CLAIMED = "1";
    private static final String UNCLAIMED = "0";
    private static final int SUPPORT_LEVEL = 30;
    static final int[] GIFT_LEVELS = {200, 210, 215, 220, 225, 230, 235, 240, 245, 250, 255, 260};
    /** UI.wz UIWindowEvent.img QuanahBurning/step/1..12: each gift level's qrexKey is this plus the reward's slot */
    private static final int[] GIFT_KEY_BASE = {0, 100, 150, 200, 250, 300, 350, 400, 450, 500, 550, 600};
    static final int NOT_NOW = 100;
    private static final String SCRIPT = "hyperBurningGift";
    private static final int ADMIN = 9010000;
    private static final DateTimeFormatter END = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a", Locale.US);

    private BurningGifts() {
    }

    static boolean isHyper(Char chr) {
        return BurningModule.isHyper(chr.getAvatarData().getCharacterStat().getBurningType());
    }

    /** A Beyond character can still open the Hyper Burning MAX window for gifts it has not claimed. */
    static boolean isBeyond(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_BEYOND;
    }

    /** @return whether the character may use the Beyond window's claim buttons (the event's own characters only) */
    private static boolean canClaimBeyond(Char chr) {
        if (chr.getAvatarData() == null) {
            return false;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        return !cs.isBurningEnded() && BurningRewards.kindAt(cs, 261) == Kind.BEYOND;
    }

    private static boolean isChallenger(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_HYPER_CHALLENGER;
    }

    /** @return the character's gift window, null when it isn't Hyper Burning MAX */
    public static GiftWindow windowOf(Char chr) {
        if (isHyper(chr)) {
            return isChallenger(chr) ? GiftWindow.QUANAH_BURNING : GiftWindow.HYPER_STEPUP;
        }
        if (isBeyond(chr)) {
            // the HBM gifts below 260 stay claimable from this window
            return GiftWindow.HYPER_STEPUP;
        }
        return null;
    }

    static int claimRecord(Char chr) {
        return (isChallenger(chr) ? GiftWindow.QUANAH_BURNING : GiftWindow.HYPER_STEPUP).claimRecord();
    }

    /** The Event List's Hyper Burning MAX entry opens its window, with the guide the first time. */
    public static void onEventListEntry(Char chr) {
        GiftWindow window = windowOf(chr);
        if (window == null) {
            return;
        }
        chr.write(FieldPacket.closeUI(BEYOND_WINDOW));
        for (GiftWindow other : GiftWindow.values()) {
            if (other != window) {
                chr.write(FieldPacket.closeUI(other.ui()));
            }
        }
        syncRecord(chr);
        chr.write(FieldPacket.openUI(window.ui()));
        ScriptManagerImpl sm = chr.getScriptManager();
        if (!"1".equals(sm.getQRValue(PROGRESS_RECORD, "guide"))) {
            sm.setQRValue(PROGRESS_RECORD, "guide", "1");
            run(chr, "guide", 0);
        }
    }

    /** A button of the window: 10000 as it opens, 0 the support gift, 1.. a gift level's menu, 3000 take all. */
    public static void onButton(Char chr, int window, int button) {
        if (window == BEYOND_WINDOW) {
            onBeyondButton(chr, button);
            return;
        }
        GiftWindow own = windowOf(chr);
        if (own == null || window != own.ui()) {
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

    /** The Beyond window: 0 Receive (the step shown), 130 its Lv. 280 gift, 3000 all; 10..30 the step tabs. */
    private static void onBeyondButton(Char chr, int button) {
        if (!canClaimBeyond(chr)) {
            return;
        }
        if (button == BUTTON_OPENED) {
            // the window opened: record the step it opens on, as the Hyper Burning MAX window does
            BurningModule.syncBeyondWindow(chr);
            return;
        }
        int claimed;
        if (button == BUTTON_ALL) {
            claimed = BurningRewards.claimBeyond(chr);
        } else if (button == 130) {
            claimed = BurningRewards.claimBeyondStep(chr, 280);
        } else if (button >= 1 && button <= 20) {
            // the step's Receive button reports its step type (UI.wz burningBeyond/step.type), one per gift level
            claimed = BurningRewards.claimBeyondStep(chr, 260 + button);
        } else if (button == 0) {
            // the window's own receive0, which has no id: claim the first unclaimed reached step
            int level = BurningRewards.selectedBeyondLevel(chr);
            if (level < 261 || level > chr.getLevel() || !BurningRewards.hasUnclaimedBeyond(chr, level)) {
                level = BurningRewards.currentBeyondLevel(chr);
            }
            claimed = level == 0 ? 0 : BurningRewards.claimBeyondStep(chr, level);
        } else {
            return;
        }
        String text = claimed < 0
                ? "Your inventory is full. Please make room in the item tabs before claiming the gifts."
                : claimed == 0 ? "No Beyond Burning rewards are left to claim."
                : String.format("Claimed %d Beyond Burning reward(s).", claimed);
        chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(text)));
    }

    /**
     * Completes the Beyond step quests before SET_FIELD carries the quest list: the window's Claim/All Claim
     * buttons check the reached steps' quests, which are event records and not in Quest.wz.
     */
    public static void prepareBeyond(Char chr) {
        if (chr.getQuestManager() == null || chr.getAvatarData() == null
                || BurningRewards.kindAt(chr.getAvatarData().getCharacterStat(), 261) != Kind.BEYOND) {
            return;
        }
        completeBeyondStart(chr);
        BurningRewards.ensureBeyondRecord(chr);
        for (int level = 261; level <= Math.min(280, chr.getLevel()); level++) {
            startStepQuest(chr, level);
        }
    }

    /** The window's START step is the "Set as Beyond Burning" quest (102703); it must be completed once. */
    private static void completeBeyondStart(Char chr) {
        var qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(102703);
        if (quest == null) {
            quest = new Quest(102703, QuestStatus.Started);
            qm.addCustomQuest(quest);
        }
        if (quest.getStatus() != QuestStatus.Completed) {
            quest.setStatus(QuestStatus.Completed);
            quest.setCompletedTime(FileTime.currentTime());
            qm.sendRecord(quest);
        }
    }

    /** The Beyond window's claimed keys (600524), which the client drops on a new connection. */
    public static void syncBeyond(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        BurningRewards.ensureBeyondRecord(chr);
        completeBeyondStart(chr);
        // the window's step quests are the client's condition for its Claim button: keep the reached ones started
        for (int level = 261; level <= Math.min(280, chr.getLevel()); level++) {
            startStepQuest(chr, level);
        }
        var quest = chr.getQuestManager().getQuestById(BurningRewards.BEYOND_RECORD);
        if (quest == null) {
            return;
        }
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /**
     * A level-up creates the new Beyond step record and moves the window's once-move step, so the step is claimable
     * at once instead of after the next channel change or login.
     */
    public static void onLevelUp(Char chr, int oldLevel, int newLevel) {
        if (chr.getQuestManager() == null || chr.getAvatarData() == null) {
            return;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (cs.isBurningEnded() || BurningRewards.kindAt(cs, 261) != Kind.BEYOND) {
            return;
        }
        for (int level = Math.max(261, oldLevel + 1); level <= Math.min(280, newLevel); level++) {
            startStepQuest(chr, level);
        }
        BurningModule.syncBeyondWindow(chr);
    }

    /**
     * A Beyond step's quest is not in Quest.wz. It stays started while its gift can be claimed — that is what the
     * window's Claim button checks — and is completed when the gift is taken.
     */
    private static void startStepQuest(Char chr, int level) {
        if (level < 261 || level > 280) {
            return;
        }
        var qm = chr.getQuestManager();
        int id = BEYOND_STEP_QUESTS[level - 261];
        Quest quest = qm.getQuestById(id);
        if (quest == null) {
            quest = new Quest(id, QuestStatus.Started);
            qm.addCustomQuest(quest);
        }
        boolean changed = false;
        if (quest.getStatus() != QuestStatus.Started) {
            quest.setStatus(QuestStatus.Started);
            changed = true;
        }
        // the window's step check reads the record value, as the Hyper Burning MAX gifts carry start=1
        String value = quest.getQRValue();
        if (value == null || value.isEmpty()) {
            quest.setQrValue("start=1");
            changed = true;
        } else if (!value.contains("start=1")) {
            quest.setQrValue(value + ";start=1");
            changed = true;
        }
        if (changed) {
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    /** A taken step's gift completes its quest, which greys the Claim button for that step. */
    static void completeStepQuest(Char chr, int level) {
        if (level < 261 || level > 280 || chr.getQuestManager() == null) {
            return;
        }
        var qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(BEYOND_STEP_QUESTS[level - 261]);
        if (quest == null || quest.getStatus() == QuestStatus.Completed) {
            return;
        }
        quest.setStatus(QuestStatus.Completed);
        quest.setCompletedTime(FileTime.currentTime());
        qm.sendRecord(quest);
    }

    /**
     * The window's claim record as the account's claims make it, so the window checks the levels taken: a claimed
     * reward's key is set, and a key set for a reward not taken (left by keys numbered by gift index) reads unclaimed
     * again.
     */
    static void syncRecord(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        int record = claimRecord(chr);
        for (int i = 0; i < GIFT_LEVELS.length; i++) {
            for (Reward r : rewardsOf(GIFT_LEVELS[i])) {
                String key = key(i, r.slot());
                boolean set = CLAIMED.equals(sm.getQRValue(record, key));
                boolean claimed = claimed(chr, r);
                if (set != claimed) {
                    sm.setQRValue(record, key, claimed ? CLAIMED : UNCLAIMED);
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

    private static Window event(Char chr) {
        return BurningWindows.of(isChallenger(chr) ? Kind.HYPER_CHALLENGER : Kind.HYPER);
    }

    private static LocalDateTime end(Char chr) {
        Window w = event(chr);
        return w == null ? null : w.end();
    }

    private static LocalDateTime useBy(Char chr) {
        Window w = event(chr);
        return w == null ? null : w.giftsUseBy();
    }

    private static String text(LocalDateTime time) {
        return time == null ? "" : time.format(END);
    }

    public static String endText(Char chr) {
        return text(end(chr));
    }

    public static String useByText(Char chr) {
        return text(useBy(chr));
    }

    /** A gift's items expire at the event's gifts_use_by ("Use the gifts by ..."), its equips never: null. */
    static FileTime giftExpire(Char chr, int itemId) {
        LocalDateTime useBy = useBy(chr);
        return useBy == null || ItemConstants.isEquip(itemId) ? null : FileTime.fromClientDate(useBy);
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
        return String.format("\r\nDo you want to claim this reward now?\r\n\r\n#b#e#i%d:# #t%d:##n#k#e\r\n\r\n"
                + "#k#n#r* Rewards can only be claimed once per account.#n#k\r\n#n#r* #eClaim the rewards#n by %s.\r\n"
                + "    #eUse the rewards#n by %s.", r.item(), r.item(), endText(chr), useByText(chr));
    }

    /** Takes one menu reward (a Hyper Burning MAX character at the gift's level): its claim record key, then the item. */
    public static boolean claim(Char chr, int button, int slot) {
        Reward r = reward(button, slot);
        if (r == null || (!isHyper(chr) && !isBeyond(chr)) || chr.getLevel() < r.level() || !meets(chr, r)) {
            return false;
        }
        if (!fits(chr, List.of(r))) {
            chr.chatMessage("Your inventory is full. Please make room in the item tabs before claiming the gift.");
            return false;
        }
        if (!BurningRewards.claim(accountId(chr), r)) {
            return false;
        }
        give(chr, List.of(r));
        completeLevelIfDone(chr, r.level());
        return true;
    }

    /** A level's tab ticks once every one of its items is claimed, as the creation support gift's does (its quest done). */
    static void completeLevelIfDone(Char chr, int level) {
        for (Reward r : rewardsOf(level)) {
            if (!claimed(chr, r)) {
                return;
            }
        }
        int quest = BurningModule.giftQuest(level);
        if (quest != 0) {
            chr.getQuestManager().completeQuestSilently(quest);
        }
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
        sb.append("\r\n#n#r* The gifts can only be claimed #eonce per account#n.\r\n#n#r* #eClaim the gifts#n by ")
                .append(endText(chr)).append(".\r\n    #eUse the gifts#n by ").append(useByText(chr))
                .append(".\r\n#r* You cannot obtain items you do not meet the requirements for.");
        return sb.toString();
    }

    /** @return false when the gifts don't all fit or the character isn't Hyper Burning MAX (nothing claimed then) */
    public static boolean claimAll(Char chr) {
        if (!isHyper(chr) && !isBeyond(chr)) {
            return false;
        }
        List<Reward> list = claimable(chr);
        if (!fits(chr, list)) {
            chr.chatMessage("Your inventory is full. Please make room in the item tabs before claiming the gifts.");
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
        taken.stream().map(Reward::level).distinct().forEach(level -> completeLevelIfDone(chr, level));
        return true;
    }

    /** The creation support gift: quest 101243 complete with receive=1, its items in one update. */
    public static boolean claimSupport(Char chr) {
        if ((!isHyper(chr) && !isBeyond(chr)) || chr.getQuestManager().hasQuestCompleted(SUPPORT_QUEST)) {
            return false;
        }
        if (!fits(chr, rewardsOf(SUPPORT_LEVEL))) {
            chr.chatMessage("Your inventory is full. Please make room in the item tabs before claiming the gift.");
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

    /** The claim keys go in by gift level and place (GMS: 002, 003, 004, then 001), the items as listed. */
    private static void give(Char chr, List<Reward> rewards) {
        ScriptManagerImpl sm = chr.getScriptManager();
        int record = claimRecord(chr);
        List<Reward> byPlace = new ArrayList<>(rewards);
        byPlace.sort(Comparator.comparingInt((Reward r) -> giftIndex(r.level())).thenComparingInt(Reward::slot));
        for (Reward r : byPlace) {
            int index = giftIndex(r.level());
            if (index >= 0) {
                sm.setQRValue(record, key(index, r.slot()), CLAIMED);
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
