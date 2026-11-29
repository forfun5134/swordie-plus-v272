package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.events.BurningEventClaims;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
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
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.Optional;
import java.util.Set;

/**
 * Hyper Burning MAX's gift window (Event List -> Hyper Burning MAX), as GMS v272 runs it: the creation support gift
 * (quest 101243), each gift level's menu, and taking everything claimable at once. Each reward goes to the account once
 * (BurningRewards' ledger), or, while a run governs the track in the character's world, once per login in that run
 * (BurningEventClaims, apart from the ledger); the window's claim record marks it under the key UI.wz gives it there,
 * which the window's level checks read. A Challenger World Hyper Burning MAX character (type 100) has UIMake 140145 QuanahBurning, a Hyper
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
    private static final int BUTTON_LAST_GIFT = 130;
    /** "Set as Beyond Burning", the window's START step */
    private static final int BEYOND_START_QUEST = 102703;
    /** GMS closes Beyond Burning's window and the other Hyper Burning MAX window before it opens one */
    private static final int BEYOND_WINDOW = 1663;
    /** The step quests of UI.wz burningBeyond step 1..20 (levels 261..280, resources/data/burning-beyond-steps.tsv); only their completion matters here. */
    private static final Supplier<int[]> BEYOND_STEP_QUESTS = DataTable.cached("burning-beyond-steps", t -> {
        int[] quests = new int[BurningRewards.BEYOND_LAST_LEVEL - BurningRewards.BEYOND_FIRST_LEVEL + 1];
        for (DataTable.Row r : t.rows()) {
            int at = r.i("level") - BurningRewards.BEYOND_FIRST_LEVEL;
            if (at >= 0 && at < quests.length) {
                quests[at] = r.i("quest");
            }
        }
        return quests;
    });
    static final int SUPPORT_QUEST = 101243;
    static final int PROGRESS_RECORD = 101423;
    private static final String CLAIMED = "1";
    private static final String UNCLAIMED = "0";
    static final int SUPPORT_LEVEL = 30;
    private static final String SUPPORT_RECEIVED = "receive";
    private static final int SYMBOL_START_EXP = 1;
    static final int[] GIFT_LEVELS = {200, 210, 215, 220, 225, 230, 235, 240, 245, 250, 255, 260};
    /** UI.wz UIWindowEvent.img QuanahBurning/step/1..12: each gift level's qrexKey is this plus the reward's slot */
    private static final int[] GIFT_KEY_BASE = {0, 100, 150, 200, 250, 300, 350, 400, 450, 500, 550, 600};
    static final int NOT_NOW = 100;
    /** said when the gifts taken can't be read: nothing is shown as open or given then */
    public static final String UNREADABLE = "Your gift records can't be checked right now, so no gift can be claimed. "
            + "Please try again in a moment.";
    static final String STATE_UNREADABLE = "unreadable";
    private static final String SCRIPT = "hyperBurningGift";
    private static final int ADMIN = 9010000;
    private static final DateTimeFormatter END = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a", Locale.US);

    private static final Logger log = LogManager.getLogger(BurningGifts.class);

    private BurningGifts() {
    }

    static boolean isHyper(Char chr) {
        return BurningModule.isHyper(chr.getAvatarData().getCharacterStat().getBurningType());
    }

    /**
     * A Beyond character of v272's own Beyond Burning can still open the Hyper Burning MAX window for gifts it has not
     * claimed. A run's Beyond burner is its own designation: its Hyper Burning MAX gifts are a Hyper Burning MAX run's.
     */
    static boolean isBeyond(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_BEYOND
                && !BurningModule.isRunBurn(chr);
    }

    /** @return whether the character claims from the Hyper Burning MAX gift window */
    static boolean usesGiftWindow(Char chr) {
        return isHyper(chr) || isBeyond(chr);
    }

    /** said when the gifts don't all fit */
    static final String FULL = "Your inventory is full. Please make room in the item tabs before claiming the gifts.";

    private static boolean isChallenger(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_HYPER_CHALLENGER;
    }

    /** @return the character's gift window, null when it has none */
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
        syncStepRecords(chr);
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
            if (!supportReceived(chr)) {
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
        if (!BurningRewards.canClaimBeyond(chr)) {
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
        } else if (button == BUTTON_LAST_GIFT) {
            claimed = BurningRewards.claimBeyondStep(chr, BurningRewards.BEYOND_LAST_LEVEL);
        } else if (button >= 1 && button <= 20) {
            // the step's Receive button reports its step type (UI.wz burningBeyond/step.type), one per gift level
            claimed = BurningRewards.claimBeyondStep(chr, BurningModule.HYPER_MAX_LEVEL + button);
        } else if (button == 0) {
            // the window's own receive0, which has no id: claim the first unclaimed reached step
            int level = BurningRewards.selectedBeyondLevel(chr);
            if (level < BurningRewards.BEYOND_FIRST_LEVEL || level > BurningRewards.beyondReachedLevel(chr)
                    || !BurningRewards.hasUnclaimedBeyond(chr, level)) {
                level = BurningRewards.currentBeyondLevel(chr);
            }
            claimed = level == 0 ? 0 : BurningRewards.claimBeyondStep(chr, level);
        } else {
            return;
        }
        String text = claimed < 0 ? FULL
                : claimed == 0 ? "No Beyond Burning rewards are left to claim."
                : String.format("Claimed %d Beyond Burning reward(s).", claimed);
        chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(text)));
    }

    /**
     * Ensures the Hyper Burning MAX window's level steps carry start=1 before SET_FIELD: the window hides and disables
     * any level step without it, including characters enrolled while step records were off.
     */
    public static void prepareHyper(Char chr) {
        if (chr == null || chr.getAvatarData() == null || chr.getQuestManager() == null || windowOf(chr) == null) {
            return;
        }
        syncStepRecords(chr);
    }

    static void syncStepRecords(Char chr) {
        Optional<EventContext> run = run(chr);
        boolean needed = run.map(r -> RunBurns.on(r, RunBurns.STEP_RECORDS) || RunBurns.on(r, RunBurns.LEVEL_REWARDS))
                .orElse(true);
        if (!needed) {
            return;
        }
        BurningModule.ensureGiftStepRecords(chr, chr.getAvatarData().getCharacterStat().getBurningStartLevel());
    }

    /**
     * Completes the Beyond step quests before SET_FIELD carries the quest list: the window's Claim/All Claim
     * buttons check the reached steps' quests, which are event records and not in Quest.wz.
     */
    public static void prepareBeyond(Char chr) {
        if (chr.getQuestManager() == null || !BurningRewards.canClaimBeyond(chr)) {
            return;
        }
        completeBeyondStart(chr);
        BurningRewards.ensureBeyondRecord(chr);
        startReachedSteps(chr);
    }

    /** The reached steps' quests, which the window's Claim buttons check, started (a claimed one stays completed). */
    private static void startReachedSteps(Char chr) {
        for (int level = BurningRewards.beyondFirstLevel(chr); level <= BurningRewards.beyondReachedLevel(chr); level++) {
            startStepQuest(chr, level);
        }
    }

    /** The window's START step quest must be completed once. */
    private static void completeBeyondStart(Char chr) {
        var qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(BEYOND_START_QUEST);
        if (quest == null) {
            quest = new Quest(BEYOND_START_QUEST, QuestStatus.Started);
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
        if (chr.getQuestManager() == null || !BurningRewards.canClaimBeyond(chr)) {
            return;
        }
        BurningRewards.ensureBeyondRecord(chr);
        completeBeyondStart(chr);
        // the window's step quests are the client's condition for its Claim button: keep the reached ones started
        startReachedSteps(chr);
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
        if (chr.getQuestManager() == null || !BurningRewards.canClaimBeyond(chr)) {
            return;
        }
        int last = Math.min(newLevel, BurningRewards.beyondLastLevel(chr));
        for (int level = Math.max(BurningRewards.beyondFirstLevel(chr), oldLevel + 1); level <= last; level++) {
            startStepQuest(chr, level);
        }
        BurningModule.syncBeyondWindow(chr);
    }

    /**
     * A Beyond step's quest is not in Quest.wz. It stays started while its gift can be claimed — that is what the
     * window's Claim button checks — and is completed when the gift is taken.
     */
    private static void startStepQuest(Char chr, int level) {
        if (level < BurningRewards.BEYOND_FIRST_LEVEL || level > BurningRewards.BEYOND_LAST_LEVEL) {
            return;
        }
        var qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        int id = BEYOND_STEP_QUESTS.get()[level - BurningRewards.BEYOND_FIRST_LEVEL];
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
        if (level < BurningRewards.BEYOND_FIRST_LEVEL || level > BurningRewards.BEYOND_LAST_LEVEL
                || chr.getQuestManager() == null) {
            return;
        }
        var qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(BEYOND_STEP_QUESTS.get()[level - BurningRewards.BEYOND_FIRST_LEVEL]);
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
        Taken runClaims = runClaims(chr);
        if (!runClaims.readable()) {
            return;
        }
        for (int i = 0; i < GIFT_LEVELS.length; i++) {
            for (Reward r : rewardsOf(chr, GIFT_LEVELS[i])) {
                String key = key(i, r.slot());
                boolean set = CLAIMED.equals(sm.getQRValue(record, key));
                boolean claimed = claimed(chr, r, runClaims);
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
        return rewardsOf(Optional.empty(), level);
    }

    static List<Reward> rewardsOf(Char chr, int level) {
        return rewardsOf(run(chr), level);
    }

    /** @return the level's gifts as the run gives them (the shipped ones with no run), by place */
    static List<Reward> rewardsOf(Optional<EventContext> run, int level) {
        List<Reward> list = new ArrayList<>();
        for (Reward r : RunRewards.of(run, Kind.HYPER)) {
            if (r.level() == level) {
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

    /**
     * @return the run whose claims are the character's gifts: the ACTIVE run that governs the track in its world, else
     * a run still taking claims in which the character is the designated burner (its gifts earned but not yet taken)
     */
    public static Optional<EventContext> run(Char chr) {
        if (!isHyper(chr) || chr.getAccount() == null) {
            return Optional.empty();
        }
        Instant now = BurningModule.now();
        Optional<EventContext> governing = RunBurns.governing(chr, Track.HYPER_MAX, now);
        if (governing.isPresent()) {
            return governing;
        }
        return BurningEventService.get().held(chr, Track.HYPER_MAX, now).stream().findFirst();
    }

    /**
     * What the gifts taken so far are: under a run its claims decide; otherwise the account's ledger does, and the
     * keys are the login's claims in runs that covered the world, so a gift taken in a run isn't given again. When
     * the claims can't be read the answer is unreadable: no gift is open then, and the ledger never decides alone.
     */
    private record Taken(boolean inRun, Set<String> keys, boolean readable) {
        static final Taken UNREADABLE = new Taken(false, Set.of(), false);
    }

    private static Taken runClaims(Char chr) {
        Optional<EventContext> run = run(chr);
        if (run.isPresent()) {
            return BurningEventClaims.claimedGifts(run.get()).map(keys -> new Taken(true, keys, true))
                    .orElse(Taken.UNREADABLE);
        }
        if (chr.getAccount() == null || chr.getUserId() <= 0) {
            return new Taken(false, Set.of(), true);
        }
        return BurningEventClaims.claimedGiftsInWorld(chr.getUserId(), chr.getAccount().getWorldId(), Track.HYPER_MAX)
                .map(keys -> new Taken(false, keys, true)).orElse(Taken.UNREADABLE);
    }

    /** Tells the player when the gifts taken can't be checked. @return whether they could be read */
    private static boolean readable(Char chr, Taken taken) {
        if (!taken.readable()) {
            chr.chatMessage(UNREADABLE);
        }
        return taken.readable();
    }

    /** an unreadable answer counts every gift as taken, so nothing is given on it */
    private static boolean claimed(Char chr, Reward r, Taken taken) {
        return !taken.readable() || taken.keys().contains(r.key())
                || !taken.inRun() && BurningRewards.claimed(accountId(chr), r);
    }

    static boolean meets(Char chr, Reward r) {
        return r.needsQuest() == 0 || chr.getQuestManager().hasQuestCompleted(r.needsQuest());
    }

    private static boolean isSymbol(Reward r) {
        return r.symbolLevel() > 0 && ItemConstants.isSymbol(r.item());
    }

    static String menuLine(Reward r) {
        if (isSymbol(r)) {
            return String.format("#i%d:# #t%d:# Lv. %d", r.item(), r.item(), r.symbolLevel());
        }
        return r.count() > 1 ? String.format("#i%d:##t%d:# x%d", r.item(), r.item(), r.count())
                : String.format("#i%d:# #t%d:#", r.item(), r.item());
    }

    static String listLine(Reward r) {
        if (isSymbol(r)) {
            return String.format("#b#e#i%d# #t%d# Lv. %d", r.item(), r.item(), r.symbolLevel());
        }
        return String.format("#b#e#i%d:# #t%d# x%d", r.item(), r.item(), r.count());
    }

    /** The menu of gift button 1.. (Lv. 200, 210, ...), with what the account already has marked. */
    public static String menu(Char chr, int button) {
        int level = GIFT_LEVELS[button - 1];
        Taken runClaims = runClaims(chr);
        if (!runClaims.readable()) {
            return UNREADABLE;
        }
        StringBuilder sb = new StringBuilder(String.format("Congratulations on reaching #b#eLv. %d#n#k!\r\n"
                + "Take this gift I prepared to help you on your adventures!\r\n\r\n", level));
        for (Reward r : rewardsOf(chr, level)) {
            if (claimed(chr, r, runClaims)) {
                sb.append(String.format("#L%d##n#k%s#n#k #r(Obtained)#k#l\r\n", r.slot(), menuLine(r)));
            } else {
                sb.append(String.format("#L%d##b#e%s#n#k#l\r\n", r.slot(), menuLine(r)));
            }
        }
        sb.append("\r\n#L").append(NOT_NOW).append("##n#k Thanks, but don't want it right now.#l");
        return sb.toString();
    }

    static Reward reward(int button, int slot) {
        return reward(Optional.empty(), button, slot);
    }

    static Reward reward(Optional<EventContext> run, int button, int slot) {
        if (button < 1 || button > GIFT_LEVELS.length) {
            return null;
        }
        for (Reward r : rewardsOf(run, GIFT_LEVELS[button - 1])) {
            if (r.slot() == slot) {
                return r;
            }
        }
        return null;
    }

    /** "obtained", "needs" (its quest isn't done), "none" (no such reward), "unreadable" or "ok". */
    public static String state(Char chr, int button, int slot) {
        Reward r = reward(run(chr), button, slot);
        if (r == null) {
            return "none";
        }
        Taken taken = runClaims(chr);
        if (!taken.readable()) {
            return STATE_UNREADABLE;
        }
        if (claimed(chr, r, taken)) {
            return "obtained";
        }
        return meets(chr, r) ? "ok" : "needs";
    }

    private static Window event(Char chr) {
        return BurningWindows.of(isChallenger(chr) ? Kind.HYPER_CHALLENGER : Kind.HYPER);
    }

    /** @return whether the level gifts are given: under a run its level_rewards switch says; otherwise they are */
    static boolean levelGiftsOn(Char chr) {
        return run(chr).map(r -> RunBurns.on(r, RunBurns.LEVEL_REWARDS)).orElse(true);
    }

    private static LocalDateTime utc(Instant at) {
        return LocalDateTime.ofInstant(at, ZoneOffset.UTC);
    }

    /** Under a run the gifts are claimed until the run's claim deadline, and what they give expires with the run's items. */
    private static LocalDateTime end(Char chr) {
        Optional<EventContext> run = run(chr);
        if (run.isPresent()) {
            return utc(run.get().run().config().claimDeadline());
        }
        Window w = event(chr);
        return w == null ? null : w.end();
    }

    private static LocalDateTime useBy(Char chr) {
        Optional<EventContext> run = run(chr);
        if (run.isPresent()) {
            return utc(run.get().run().config().equipmentExpiry());
        }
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
        return giftItem(chr, r, run(chr));
    }

    /** Under a run the items expire with the run's items (equips never); otherwise at the window's use-by date. */
    private static Item giftItem(Char chr, Reward r, Optional<EventContext> run) {
        Item item = ItemData.getItemDeepCopy(r.item());
        if (item == null) {
            return null;
        }
        item.setQuantity(r.count());
        if (isSymbol(r) && item instanceof Equip symbol) {
            symbol.initSymbolStats(r.symbolLevel(), SYMBOL_START_EXP, chr.getJob());
        }
        FileTime expire;
        if (run.isPresent()) {
            expire = ItemConstants.isEquip(r.item()) ? null
                    : FileTime.fromEpochMillis(run.get().run().config().equipmentExpiry().toEpochMilli());
        } else {
            expire = giftExpire(chr, r.item());
        }
        if (expire != null) {
            item.setDateExpire(expire);
        }
        return item;
    }

    public static String claimText(Char chr, int button, int slot) {
        Reward r = reward(run(chr), button, slot);
        return String.format("\r\nDo you want to claim this reward now?\r\n\r\n#b#e#i%d:# #t%d:##n#k#e\r\n\r\n"
                + "#k#n#r* Rewards can only be claimed once per account.#n#k\r\n#n#r* #eClaim the rewards#n by %s.\r\n"
                + "    #eUse the rewards#n by %s.", r.item(), r.item(), endText(chr), useByText(chr));
    }

    /** Takes one menu reward (a Hyper Burning MAX character at the gift's level): its claim record key, then the item. */
    public static boolean claim(Char chr, int button, int slot) {
        Optional<EventContext> run = run(chr);
        Reward r = reward(run, button, slot);
        if (r == null || !usesGiftWindow(chr) || chr.getLevel() < r.level() || !meets(chr, r) || !levelGiftsOn(chr)) {
            return false;
        }
        if (run.isPresent()) {
            if (!claimInRun(chr, run.get(), List.of(r))) {
                return false;
            }
        } else {
            Taken taken = runClaims(chr);
            if (!readable(chr, taken) || claimed(chr, r, taken)) {
                return false;
            }
            if (!fits(chr, List.of(r))) {
                chr.chatMessage(FULL);
                return false;
            }
            if (!BurningRewards.claim(accountId(chr), r)) {
                return false;
            }
            give(chr, List.of(r));
        }
        completeLevelIfDone(chr, r.level());
        return true;
    }

    /**
     * Takes the gifts as the run's claims, all or none: the claim rows, the items and the receipt commit together.
     * What the claim record and the effect show follows, as for the ledger's gifts.
     */
    static boolean claimInRun(Char chr, EventContext run, List<Reward> rewards) {
        List<Item> items = new ArrayList<>();
        for (Reward r : rewards) {
            Item item = giftItem(chr, r, Optional.of(run));
            if (item == null) {
                return false;
            }
            items.add(item);
        }
        ActionResult result = BurningEventClaims.claimGifts(chr, run, rewards.stream().map(Reward::key).toList(), items);
        if (result != ActionResult.APPLIED) {
            return false;
        }
        markClaimed(chr, rewards.stream().filter(r -> r.level() != SUPPORT_LEVEL).toList());
        showGained(chr, rewards);
        return true;
    }

    /** A level's tab ticks once every one of its items is claimed, as the creation support gift's does (its quest done). */
    static void completeLevelIfDone(Char chr, int level) {
        Taken runClaims = runClaims(chr);
        if (!runClaims.readable()) {
            return;
        }
        for (Reward r : rewardsOf(chr, level)) {
            if (!claimed(chr, r, runClaims)) {
                return;
            }
        }
        int quest = BurningModule.giftQuest(level);
        if (quest != 0) {
            chr.getQuestManager().completeQuestSilently(quest);
        }
    }

    /** Whether the rewards' items can all be made and go in: a reward is claimed only when it can be given. */
    static boolean fits(Char chr, List<Reward> rewards) {
        List<Item> items = new ArrayList<>();
        for (Reward r : rewards) {
            Item item = giftItem(chr, r);
            if (item == null) {
                return false;
            }
            items.add(item);
        }
        return InventoryModule.canHold(chr, items);
    }

    /** What All Claim gives, in GMS's order: the open creation support gift, then each gift level's items by id, equips last. */
    static List<Reward> claimable(Char chr) {
        return claimable(chr, runClaims(chr));
    }

    private static List<Reward> claimable(Char chr, Taken runClaims) {
        List<Reward> list = new ArrayList<>();
        if (!runClaims.readable()) {
            return list;
        }
        if (!supportReceived(chr)) {
            for (Reward r : rewardsOf(chr, SUPPORT_LEVEL)) {
                if (!claimed(chr, r, runClaims)) {
                    list.add(r);
                }
            }
        }
        for (int level : GIFT_LEVELS) {
            if (chr.getLevel() < level || !levelGiftsOn(chr)) {
                break;
            }
            for (Reward r : rewardsOf(chr, level)) {
                if (!claimed(chr, r, runClaims) && meets(chr, r)) {
                    list.add(r);
                }
            }
        }
        list.sort(Comparator.comparingInt((Reward r) -> giftIndex(r.level()))
                .thenComparing(r -> ItemConstants.isEquip(r.item()))
                .thenComparingInt(Reward::item));
        return list;
    }

    /** The take-all question, {@link #UNREADABLE} when the gifts taken can't be read, or null when nothing is left. */
    public static String claimAllText(Char chr) {
        Taken taken = runClaims(chr);
        if (!taken.readable()) {
            return UNREADABLE;
        }
        List<Reward> list = claimable(chr, taken);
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
        if (!usesGiftWindow(chr)) {
            return false;
        }
        Taken read = runClaims(chr);
        if (!readable(chr, read)) {
            return false;
        }
        List<Reward> list = claimable(chr, read);
        Optional<EventContext> run = run(chr);
        if (run.isPresent()) {
            return claimAllInRun(chr, run.get(), list);
        }
        if (!fits(chr, list)) {
            chr.chatMessage(FULL);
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

    /** Under a run, take-all is one claim for every open step, the support gift's items among them. */
    private static boolean claimAllInRun(Char chr, EventContext run, List<Reward> list) {
        if (list.isEmpty()) {
            return true;
        }
        if (!claimInRun(chr, run, list)) {
            return false;
        }
        if (list.stream().anyMatch(r -> r.level() == SUPPORT_LEVEL)) {
            completeSupport(chr);
        }
        list.stream().map(Reward::level).filter(level -> level != SUPPORT_LEVEL).distinct()
                .forEach(level -> completeLevelIfDone(chr, level));
        return true;
    }

    private static void completeSupport(Char chr) {
        chr.getQuestManager().completeQuestSilently(SUPPORT_QUEST);
        chr.getScriptManager().setQRValue(SUPPORT_QUEST, SUPPORT_RECEIVED, CLAIMED);
    }

    /**
     * @return whether the character received the support gift: 101243 records it (receive=1); a 101243 completed
     * without it is no claim, the claims and the ledger decide its rewards
     */
    static boolean supportReceived(Char chr) {
        Quest quest = chr.getQuestManager().getQuestById(SUPPORT_QUEST);
        return quest != null && quest.getStatus() == QuestStatus.Completed
                && CLAIMED.equals(quest.getProperty(SUPPORT_RECEIVED));
    }

    /**
     * At login, before SET_FIELD: a 101243 completed without its receipt and without a claim of its rewards (the old
     * Hyper start completed it for display only) is taken out, so the window offers the support gift again.
     */
    public static void reopenUnclaimedSupport(Char chr) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm == null ? null : qm.getQuestById(SUPPORT_QUEST);
        if (quest == null || quest.getStatus() != QuestStatus.Completed || supportReceived(chr)) {
            return;
        }
        Taken taken = runClaims(chr);
        if (!taken.readable() || rewardsOf(chr, SUPPORT_LEVEL).stream().anyMatch(r -> claimed(chr, r, taken))) {
            return;
        }
        qm.removeQuest(SUPPORT_QUEST);
        log.info(String.format("Burning gifts: reopened the support gift of %s (%d): 101243 was completed without a "
                + "claim", chr.getName(), chr.getId()));
    }

    /** The creation support gift: quest 101243 complete with receive=1, its items in one update. */
    public static boolean claimSupport(Char chr) {
        if (!usesGiftWindow(chr) || supportReceived(chr)) {
            return false;
        }
        Optional<EventContext> run = run(chr);
        if (run.isPresent()) {
            Optional<Set<String>> read = BurningEventClaims.claimedGifts(run.get());
            if (read.isEmpty()) {
                chr.chatMessage(UNREADABLE);
                return false;
            }
            Set<String> taken = read.get();
            List<Reward> open = rewardsOf(run, SUPPORT_LEVEL).stream().filter(r -> !taken.contains(r.key())).toList();
            if (!open.isEmpty() && !claimInRun(chr, run.get(), open)) {
                return false;
            }
            completeSupport(chr);
            return true;
        }
        Taken taken = runClaims(chr);
        if (!readable(chr, taken)) {
            return false;
        }
        if (!fits(chr, rewardsOf(chr, SUPPORT_LEVEL))) {
            chr.chatMessage(FULL);
            return false;
        }
        List<Reward> rewards = new ArrayList<>();
        for (Reward r : rewardsOf(chr, SUPPORT_LEVEL)) {
            if (!claimed(chr, r, taken) && BurningRewards.claim(accountId(chr), r)) {
                rewards.add(r);
            }
        }
        completeSupport(chr);
        if (!rewards.isEmpty()) {
            giveItems(chr, rewards);
        }
        return true;
    }

    /** The claim keys go in by gift level and place (GMS: 002, 003, 004, then 001), the items as listed. */
    private static void give(Char chr, List<Reward> rewards) {
        markClaimed(chr, rewards);
        giveItems(chr, rewards);
    }

    private static void markClaimed(Char chr, List<Reward> rewards) {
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

    /** The effect of gifts a claim already put in the inventory. */
    private static void showGained(Char chr, List<Reward> rewards) {
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        for (Reward r : rewards) {
            shown.add(new Tuple<>(r.item(), r.count()));
        }
        chr.write(UserPacket.effect(Effect.gainQuestItem(shown)));
    }
}
