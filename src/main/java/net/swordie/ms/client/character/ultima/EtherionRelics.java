package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Randomizer;
import net.swordie.ms.util.ResetClock;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Operation Ultima Etherion Relics (windows 1806, 1807, 1808 and 1817; UI.wz UIWindowEvent5.img/2606eterion,
 * .../2606eterionActivate, .../2606eterionEnchant and .../2606eterionLvRwd).
 *
 * <p>Everything the four windows draw comes from three quest records; there is no Etherion packet in the client's
 * data. Read from the windows themselves:
 * <ul>
 *   <li>{@code 600552} — {@code etr} (Etherion held, label:eterionCnt), {@code missionCnt} (the label's "Remaining
 *       Collections This Week": one more every Wednesday at midnight, and one per full collection gauge, less the ones
 *       collected), {@code missionDone} (the 12 collection markers), {@code core} (core activations not yet spent), one
 *       relic flag per slot, one core level per slot, {@code 15}/{@code 20}/{@code 25} (combined-level perks), {@code
 *       r0} (the combined-level-30 medal: 1 claimable, 2 claimed) and {@code r1} (the 300 Etherion of mission 12: 1
 *       claimable, 2 claimed). {@code missionAble} and {@code lastWeek} are on GMS's record but no window binds them, so
 *       this class never writes them.</li>
 *   <li>{@code 600553} — {@code m0}, the collection gauge: {@code gaugeBar:0} reads {@code questID 600553} {@code key
 *       m0} with {@code max 10000}, and {@code label:m0} prints {@code #R600553Exm0#}.</li>
 *   <li>{@code 600621} — {@code totalLv} (combined core level, label:totalLv), {@code nextM} (label:nextMissionLv) and
 *       {@code enhFail1}..{@code enhFail6} ({@code gaugeBar:0} of each 1808 detail, {@code max 30}, the Lv. 5 pity
 *       counter).</li>
 *   <li>{@code 103122} — the selection state the client draws: {@code enhSel} (the selected core index, the one value
 *       1807's slot buttons and 1808's six tabs read), {@code activate} (1807's confirm button while it is 1), and the
 *       {@code fail}/{@code pay}/{@code success} result flags GMS adds with it. GMS's 103122 writes
 *       only those keys ({@code lvRwdToggle=1;enhSel=0}, {@code success=0;pay=0;fail=0;lvRwdToggle=0;
 *       enhSel=0}); {@code sel1}..{@code sel6} and {@code selSum} are the client's own display state and are
 *       not written here.</li>
 * </ul>
 *
 * <p>The relic and core keys are numeric, one pair per slot, straight from the windows' own conditions: slot 1 reads
 * {@code 0} and {@code 1} for its relic and {@code 2} and {@code 3} for its core (both must hold the value), slots 2..6
 * read {@code 2n} for the relic and {@code 2n+1} for the core level. 1808's {@code successRate} table reads the level
 * from the same key it charges by: 90/50/20/15/5% for 10/30/50/100/150 Etherion.
 *
 * <p>{@code enhSel} is one index: 1808's six tabs test it at 0/2/3/4/5/6 (slot 1 is 0, slot n is n, and 1 is unused),
 * so 1807's slot click and 1808's tab click both write that one value.
 *
 * <p>Weekly collections follow the window's helpbox: one collection at the event's first week and one more every
 * Wednesday at midnight, and 10,000 near-level monsters fill one collection, up to 12 in all.
 *
 * <p>Records are the character's own, as in the four neighbouring Ultima modules. The page says progress is shared
 * across the account; a world-wide or account-wide ledger would need a table the other Ultima modules do not have.
 */
public final class EtherionRelics {

    public static final int WINDOW = UltimaEvent.RELICS;
    /** 1807: pick the slots to put a core activation into. */
    public static final int ACTIVATE = 1807;
    /** 1808: enhance an activated core. */
    public static final int ENCHANT = 1808;
    /** 1817: the combined core level rewards. */
    public static final int LEVEL_REWARDS = 1817;

    static final int RECORD = UltimaEvent.RELIC_RECORD;
    static final int KILL_RECORD = 600553;
    static final int TOTAL_RECORD = 600621;
    static final int UI_RECORD = UltimaEvent.RELIC_TOGGLE_RECORD;

    /** 1806's buttons (UI.wz 2606eterion). */
    static final int BUTTON_COLLECT = 1001;        // button:collect, shown while missionCnt >= 1
    static final int BUTTON_ACTIVATE = 1002;       // button:coreActivate, shown while core > 0
    static final int BUTTON_ENCHANT = 1003;        // button:coreEnchant
    static final int BUTTON_LEVEL_REWARDS = 8002;  // button:popupLvRwd
    static final int BUTTON_FINAL_REWARD = 8001;   // gaugeTotal/coreIcon/button:get: missionDone >= 12 and r1 == 1
    /** 1807: slot 1..6 select buttons are 1001..1006, then the confirm. */
    static final int BUTTON_SLOT_OFFSET = 1000;
    static final int BUTTON_ACTIVATE_CONFIRM = 1008;
    /** 1808: the six relic tabs are 3001..3006, the six enchant buttons 3009..3014. */
    static final int BUTTON_TAB_OFFSET = 3000;
    static final int BUTTON_ENCHANT_OFFSET = 3008;
    /** 1817: button:getLvRwd, shown while r0 == 1. */
    static final int BUTTON_MEDAL = 1001;

    static final int SLOTS = 6;
    static final int MISSIONS = 12;
    static final int MAX_LEVEL = 6;
    static final int KILLS_PER_COLLECTION = 10_000;
    static final int FINAL_ETHERION = 300;
    static final int MEDAL_THRESHOLD = 30;
    static final int MEDAL_COUPON = 2832578;
    /** The Lv. 5 failures after which the next attempt on that core succeeds (1808's helpbox). */
    static final int PITY = 30;
    /** Cost in Etherion and success rate, by the core's current level (the index is the level being left). */
    static final int[] COST = {0, 10, 30, 50, 100, 150};
    static final int[] RATE = {0, 90, 50, 20, 15, 5};
    /** The combined core levels that switch on a perk (1817's 15, 20 and 25 rows; 30 is the medal). */
    static final int[] PERK_LEVELS = {15, 20, 25};

    /** The near-level band of the collection, the same 20 as the neighbouring events. */
    private static final int NEAR_LEVEL = 20;

    /** The client's own relic names, from the 1806 helpboxes and 1808's descriptions. */
    static final String[] RELIC_NAMES = {
            "Arcane River/Grandis Daily Quest Rewards", "Monster Park Clear EXP", "Sol Erda from Hunting",
            "Sol Erda from Bosses", "Epic Dungeon Base EXP Reward", "Treasure Hunter EXP Obtained"};

    /** Slot 1 reads two keys for each of its relic and core; slots 2..6 read one (see the class comment). */
    private static final String[][] RELIC_KEYS = {{"0", "1"}, {"4"}, {"6"}, {"8"}, {"10"}, {"12"}};
    private static final String[][] CORE_KEYS = {{"2", "3"}, {"5"}, {"7"}, {"9"}, {"11"}, {"13"}};

    private static final String KEY_ETHERION = "etr";
    private static final String KEY_TOTAL_ETHERION = "totalEtr";
    private static final String KEY_READY = "missionCnt";
    private static final String KEY_DONE = "missionDone";
    private static final String KEY_CORE_POINTS = "core";
    private static final String KEY_TOTAL_LEVEL = "totalLv";
    private static final String KEY_NEXT_MILESTONE = "nextM";
    private static final String KEY_SELECTED = "enhSel";
    private static final String KEY_SELECTING = "activate";
    private static final String KEY_RESULT_FAIL = "fail";
    private static final String KEY_RESULT_PAY = "pay";
    private static final String KEY_RESULT_SUCCESS = "success";
    private static final String KEY_FAIL_PREFIX = "enhFail";

    private static final String KEY_MEDAL = "r0";
    private static final String KEY_FINAL_REWARD = "r1";

    private static final String CLAIMABLE = "1";
    private static final String CLAIMED = "2";

    private EtherionRelics() {
    }

    /** Opens a child window; 1807, 1808 and 1817 only exist while 1806 is up, and 1806 needs 1794. */
    static void openChild(Char chr, int window) {
        UltimaEvent.open(chr, WINDOW);
        if (window == ENCHANT) {
            ensureResultFlags(chr);
        }
        chr.write(FieldPacket.openUI(window));
    }

    /**
     * The three result keys 1808 reads. GMS adds them as 0 when the window opens ({@code fail=0},
     * then {@code pay=0;fail=0}, then {@code success=0;pay=0;fail=0;lvRwdToggle=1;enhSel=0}); only a missing key is
     * written, so a later value is never reset by reopening.
     */
    private static void ensureResultFlags(Char chr) {
        for (String key : new String[]{KEY_RESULT_FAIL, KEY_RESULT_PAY, KEY_RESULT_SUCCESS}) {
            if (isEmpty(key(chr, UI_RECORD, key))) {
                setIfChanged(chr, UI_RECORD, key, "0");
            }
        }
    }

    /** A click in any of the four windows. */
    public static void onButton(Char chr, int ui, int button) {
        // every window's buttons come through here; only the relic windows are answered
        if ((ui != WINDOW && ui != ACTIVATE && ui != ENCHANT && ui != LEVEL_REWARDS) || !openFor(chr)) {
            return;
        }
        switch (ui) {
            case WINDOW -> relicWindow(chr, button);
            case ACTIVATE -> activateWindow(chr, button);
            case ENCHANT -> enchantWindow(chr, button);
            case LEVEL_REWARDS -> levelRewardWindow(chr, button);
            default -> {
            }
        }
    }

    /**
     * 1806: collect (1001), the two child windows (1002, 1003, 8002) and the 300 Etherion of mission 12 (8001). The
     * close (1000) and help (1006) buttons never need the server.
     */
    static void relicWindow(Char chr, int button) {
        settle(chr);
        switch (button) {
            case BUTTON_COLLECT -> collect(chr);
            case BUTTON_ACTIVATE -> openChild(chr, ACTIVATE);
            case BUTTON_ENCHANT -> openChild(chr, ENCHANT);
            case BUTTON_LEVEL_REWARDS -> openChild(chr, LEVEL_REWARDS);
            case BUTTON_FINAL_REWARD -> claimFinalReward(chr);
            default -> {
            }
        }
    }

    /** 1807: 1001..1006 mark a slot for activation, 1008 puts a core into every marked slot. */
    static void activateWindow(Char chr, int button) {
        settle(chr);
        if (button >= BUTTON_SLOT_OFFSET + 1 && button <= BUTTON_SLOT_OFFSET + SLOTS) {
            selectSlot(chr, button - BUTTON_SLOT_OFFSET);
            return;
        }
        if (button == BUTTON_ACTIVATE_CONFIRM) {
            confirmActivation(chr);
        }
    }

    /** 1808: 3001..3006 pick the relic whose detail is shown, 3009..3014 enchant that slot's core. */
    static void enchantWindow(Char chr, int button) {
        settle(chr);
        if (button >= BUTTON_TAB_OFFSET + 1 && button <= BUTTON_TAB_OFFSET + SLOTS) {
            // the open detail is one index (103122:enhSel), the same key 1807's slot buttons write
            int slot = button - BUTTON_TAB_OFFSET;
            setIfChanged(chr, UI_RECORD, KEY_SELECTED, String.valueOf(enchantIndex(slot)));
            return;
        }
        if (button >= BUTTON_ENCHANT_OFFSET + 1 && button <= BUTTON_ENCHANT_OFFSET + SLOTS) {
            enhance(chr, button - BUTTON_ENCHANT_OFFSET);
        }
    }

    /** 1817: the combined-level-30 medal coupon. */
    static void levelRewardWindow(Char chr, int button) {
        settle(chr);
        if (button == BUTTON_MEDAL) {
            claimMedal(chr);
        }
    }

    /**
     * A monster died: every near-level character the kill is credited to fills the collection gauge, in a party or
     * alone. Reaching 10,000 stores one collection and starts the next.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        for (Char chr : credited) {
            if (!eligible(chr) || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
                continue;
            }
            settle(chr);
            if (missionsDone(chr) >= MISSIONS || ready(chr) >= MISSIONS - missionsDone(chr)) {
                continue;
            }
            int kills = kills(chr) + 1;
            if (kills >= KILLS_PER_COLLECTION) {
                // the collection first: a write that fails must not also keep the kills
                setIfChanged(chr, RECORD, KEY_READY, String.valueOf(ready(chr) + 1));
                setIfChanged(chr, KILL_RECORD, "m0", "0");
            } else {
                setIfChanged(chr, KILL_RECORD, "m0", String.valueOf(kills));
            }
        }
    }

    /**
     * Creates the records a fresh character lacks, re-sends the two the event sync's own list does not carry (600552
     * and 103122 are on it), and brings the weekly unlock and the combined level up to date. Login and channel entry
     * both run this, as the neighbours do.
     */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null
                || !UltimaEvent.started(chr)) {
            return;
        }
        settle(chr);
        resend(chr, KILL_RECORD);
        resend(chr, TOTAL_RECORD);
    }

    /** The 1001 click: one stored collection becomes the next mission, with the reward that mission carries. */
    static void collect(Char chr) {
        int done = missionsDone(chr);
        int ready = ready(chr);
        if (done >= MISSIONS) {
            chr.chatMessage(String.format("You have collected all %d Etherion energy of the event.", MISSIONS));
            return;
        }
        if (ready <= 0) {
            chr.chatMessage(String.format("The gauge needs %,d monsters near your level before it can be collected.",
                    KILLS_PER_COLLECTION));
            return;
        }
        int mission = done + 1;
        // the markers first: a reward that fails to save must not let the same collection be claimed twice
        Map<String, String> markers = new LinkedHashMap<>();
        markers.put(KEY_DONE, String.valueOf(mission));
        markers.put(KEY_READY, String.valueOf(ready - 1));
        chr.getScriptManager().setQuestEx(RECORD, markers);
        grant(chr, mission);
        mirrorLevels(chr);
        chr.chatMessage(message(mission));
    }

    /** What collection {@code mission} (1..12) pays, in the page's own order. */
    private static void grant(Char chr, int mission) {
        if (mission == 1) {
            activateRelic(chr, 1);
            addCorePoints(chr, 1);
        } else if (mission % 2 == 1) {
            activateRelic(chr, (mission + 1) / 2);
        } else if (mission <= 10) {
            addCorePoints(chr, 1);
        } else {
            // mission 12: the 300 Etherion is the 8001 button's claim, not a grant on collection
            setIfChanged(chr, RECORD, KEY_FINAL_REWARD, CLAIMABLE);
        }
    }

    private static String message(int mission) {
        if (mission == 1) {
            return String.format("Energy collected: %s relic activated, with 1 core to place.", RELIC_NAMES[0]);
        }
        if (mission % 2 == 1 && mission < MISSIONS) {
            return String.format("Energy collected: %s relic activated.", RELIC_NAMES[(mission + 1) / 2 - 1]);
        }
        if (mission == MISSIONS) {
            return "Energy collected: 12 of 12. 300 Etherion are waiting in the Etherion Relics window.";
        }
        return "Energy collected: 1 core activation to place.";
    }

    private static void addCorePoints(Char chr, int amount) {
        setIfChanged(chr, RECORD, KEY_CORE_POINTS, String.valueOf(corePoints(chr) + amount));
    }

    /** Marks the relics of one slot active; 1806 shows a relic as active only when every key of its slot reads 1. */
    private static void activateRelic(Char chr, int slot) {
        for (String key : RELIC_KEYS[slot - 1]) {
            setIfChanged(chr, RECORD, key, "1");
        }
    }

    /** The 1001..1006 click of 1807: pick the slot the next core goes into (one index, 103122:enhSel). */
    static void selectSlot(Char chr, int slot) {
        if (!relicActive(chr, slot)) {
            chr.chatMessage(String.format("Activate the %s relic before placing a core in it.", RELIC_NAMES[slot - 1]));
            return;
        }
        if (coreLevel(chr, slot) > 0) {
            chr.chatMessage(String.format("The %s core is already active.", RELIC_NAMES[slot - 1]));
            return;
        }
        // 'activate' is what draws 1807's confirm button (1008) while a core is selected
        setIfChanged(chr, UI_RECORD, KEY_SELECTED, String.valueOf(enchantIndex(slot)));
        setIfChanged(chr, UI_RECORD, KEY_SELECTING, "1");
    }

    /**
     * The 1008 click: one core activation into the selected slot. The point is spent first, so a core that fails to save
     * cannot be activated twice.
     */
    static void confirmActivation(Char chr) {
        int points = corePoints(chr);
        // 'activate' is the pending-selection flag; enhSel alone defaults to slot 1 (index 0) on a fresh record
        int slot = "1".equals(key(chr, UI_RECORD, KEY_SELECTING)) ? selectedSlot(chr) : 0;
        if (slot == 0) {
            chr.chatMessage("Select the core you want to activate first.");
            return;
        }
        if (points <= 0) {
            chr.chatMessage("You have no core activation left.");
            return;
        }
        if (!relicActive(chr, slot) || coreLevel(chr, slot) > 0) {
            chr.chatMessage("The selected core cannot be activated.");
            setIfChanged(chr, UI_RECORD, KEY_SELECTING, "0");
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_CORE_POINTS, String.valueOf(points - 1));
        chr.getScriptManager().setQuestEx(RECORD, values);
        for (String key : CORE_KEYS[slot - 1]) {
            setIfChanged(chr, RECORD, key, "1");
        }
        setIfChanged(chr, TOTAL_RECORD, KEY_FAIL_PREFIX + slot, "0");
        setIfChanged(chr, UI_RECORD, KEY_SELECTING, "0");
        mirrorLevels(chr);
        chr.chatMessage("1 core activated.");
    }

    /**
     * 103122:enhSel as 1808's six tabs read it: slot 1 is 0 and slot n is n (the window has no {@code enhSel == 1}).
     */
    static int enchantIndex(int slot) {
        return slot == 1 ? 0 : slot;
    }

    /** @return the slot {@code enhSel} points at, or 0 when nothing valid is selected */
    static int selectedSlot(Char chr) {
        int index = intValue(chr, UI_RECORD, KEY_SELECTED);
        int slot = index == 0 ? 1 : index;
        return slot >= 1 && slot <= SLOTS ? slot : 0;
    }

    /**
     * The 3009..3014 click: one enhancement at the slot's current level. The Etherion is spent before the roll, so a
     * failed enhancement still costs it (the page says so). At Lv. 5 the slot's pity counter rises on every failure and
     * the attempt after the 30th succeeds.
     */
    static void enhance(Char chr, int slot) {
        int level = coreLevel(chr, slot);
        String name = RELIC_NAMES[slot - 1];
        if (level <= 0) {
            chr.chatMessage(String.format("Activate a core for the %s relic first.", name));
            return;
        }
        if (level >= MAX_LEVEL) {
            chr.chatMessage(String.format("The %s core is already at Lv. %d.", name, MAX_LEVEL));
            return;
        }
        int cost = COST[level];
        int held = etherion(chr);
        if (held < cost) {
            chr.chatMessage(String.format("Enhancing the %s core to Lv. %d costs %,d Etherion. You have %,d.",
                    name, level + 1, cost, held));
            return;
        }
        // the cost is the marker: taken before the roll, so a lost write cannot buy a free attempt
        Map<String, String> spend = new LinkedHashMap<>();
        spend.put(KEY_ETHERION, String.valueOf(held - cost));
        chr.getScriptManager().setQuestEx(RECORD, spend);
        boolean success = (level == 5 && failures(chr, slot) >= PITY) || Randomizer.isSuccess(RATE[level]);
        if (success) {
            for (String key : CORE_KEYS[slot - 1]) {
                setIfChanged(chr, RECORD, key, String.valueOf(level + 1));
            }
            setIfChanged(chr, TOTAL_RECORD, KEY_FAIL_PREFIX + slot, "0");
            mirrorLevels(chr);
            chr.chatMessage(String.format("The %s core reached Lv. %d.", name, level + 1));
            return;
        }
        if (level == 5) {
            setIfChanged(chr, TOTAL_RECORD, KEY_FAIL_PREFIX + slot, String.valueOf(failures(chr, slot) + 1));
        }
        chr.chatMessage(String.format("The %s core stayed at Lv. %d.", name, level));
    }

    /** The 8001 click: mission 12's 300 Etherion, once. */
    static void claimFinalReward(Char chr) {
        if (missionsDone(chr) < MISSIONS) {
            chr.chatMessage("Collect all 12 Etherion energy first.");
            return;
        }
        if (!CLAIMABLE.equals(key(chr, RECORD, KEY_FINAL_REWARD))) {
            chr.chatMessage(CLAIMED.equals(key(chr, RECORD, KEY_FINAL_REWARD))
                    ? "You have already claimed the 300 Etherion." : "Nothing is waiting to be claimed.");
            return;
        }
        setIfChanged(chr, RECORD, KEY_FINAL_REWARD, CLAIMED);
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_ETHERION, String.valueOf(etherion(chr) + FINAL_ETHERION));
        values.put(KEY_TOTAL_ETHERION, String.valueOf(totalEtherion(chr) + FINAL_ETHERION));
        chr.getScriptManager().setQuestEx(RECORD, values);
        chr.chatMessage(String.format("You received %d Etherion.", FINAL_ETHERION));
    }

    /** The 1817 click: the Etherion Overload Medal Coupon, once the combined core level is 30. */
    static void claimMedal(Char chr) {
        if (totalLevel(chr) < MEDAL_THRESHOLD) {
            chr.chatMessage(String.format("A combined core level of %d is needed for the Etherion Overload Medal.",
                    MEDAL_THRESHOLD));
            return;
        }
        if (!CLAIMABLE.equals(key(chr, RECORD, KEY_MEDAL))) {
            chr.chatMessage(CLAIMED.equals(key(chr, RECORD, KEY_MEDAL))
                    ? "You have already claimed the Etherion Overload Medal Coupon."
                    : "Nothing is waiting to be claimed.");
            return;
        }
        setIfChanged(chr, RECORD, KEY_MEDAL, CLAIMED);
        EventGifts.give(chr, MEDAL_COUPON, 1, "Etherion Overload Medal Coupon");
    }

    /** Creates the records a fresh character lacks, in one write per record; a key that already exists is left as is. */
    private static void ensure(Char chr) {
        Map<String, String> record = new LinkedHashMap<>();
        for (String key : new String[]{KEY_ETHERION, KEY_TOTAL_ETHERION, KEY_READY, KEY_DONE,
                KEY_CORE_POINTS, KEY_MEDAL, KEY_FINAL_REWARD}) {
            if (isEmpty(key(chr, RECORD, key))) {
                record.put(key, "0");
            }
        }
        Map<String, String> totals = new LinkedHashMap<>();
        for (int slot = 1; slot <= SLOTS; slot++) {
            if (isEmpty(key(chr, TOTAL_RECORD, KEY_FAIL_PREFIX + slot))) {
                totals.put(KEY_FAIL_PREFIX + slot, "0");
            }
            for (String key : RELIC_KEYS[slot - 1]) {
                if (isEmpty(key(chr, RECORD, key))) {
                    record.put(key, "0");
                }
            }
            for (String key : CORE_KEYS[slot - 1]) {
                if (isEmpty(key(chr, RECORD, key))) {
                    record.put(key, "0");
                }
            }
        }
        if (!record.isEmpty()) {
            chr.getScriptManager().setQuestEx(RECORD, record);
        }
        if (!totals.isEmpty()) {
            chr.getScriptManager().setQuestEx(TOTAL_RECORD, totals);
        }
    }

    /**
     * Brings the derived values up to date: the collections this week's Wednesdays have unlocked, and the combined core
     * level with the perks it switches on. The collection count only ever moves up here, so this can run on every open,
     * kill and click; collecting lowers it explicitly.
     */
    private static void settle(Char chr) {
        ensure(chr);
        // 600552:missionCnt is the window's "Remaining Collections This Week": the helpbox says it grows by 1 every
        // Wednesday, so the floor is the event's week count less the missions already collected
        int floor = Math.max(0, availableMissions() - missionsDone(chr));
        if (ready(chr) < floor) {
            setIfChanged(chr, RECORD, KEY_READY, String.valueOf(floor));
        }
        mirrorLevels(chr);
    }

    /** Writes the combined core level, the next milestone and the perks it has reached. */
    private static void mirrorLevels(Char chr) {
        int total = totalLevel(chr);
        setIfChanged(chr, TOTAL_RECORD, KEY_TOTAL_LEVEL, String.valueOf(total));
        setIfChanged(chr, TOTAL_RECORD, KEY_NEXT_MILESTONE, String.valueOf(nextMilestone(total)));
        for (int level : PERK_LEVELS) {
            if (total >= level) {
                setIfChanged(chr, RECORD, String.valueOf(level), "1");
            }
        }
        if (total >= MEDAL_THRESHOLD && !CLAIMED.equals(key(chr, RECORD, KEY_MEDAL))) {
            setIfChanged(chr, RECORD, KEY_MEDAL, CLAIMABLE);
        }
    }

    /** The first combined-level milestone above {@code total}, or the medal's when every perk is reached. */
    static int nextMilestone(int total) {
        for (int level : PERK_LEVELS) {
            if (total < level) {
                return level;
            }
        }
        return MEDAL_THRESHOLD;
    }

    /**
     * The collections the weekly unlock has reached: one at the event's first week and one more every Wednesday at
     * midnight, at most 12. A character that starts late sees the same count, because the window's unlock is the
     * event's, not the character's.
     */
    static int availableMissions() {
        LocalDateTime start = UltimaEvent.periodStart();
        if (start == null) {
            return MISSIONS;
        }
        LocalDate first = ResetClock.weekStart(start.toLocalDate(), DayOfWeek.WEDNESDAY);
        LocalDate now = ResetClock.weekStart(DayOfWeek.WEDNESDAY);
        long weeks = ChronoUnit.WEEKS.between(first, now);
        return (int) Math.max(1, Math.min(MISSIONS, weeks + 1));
    }

    // ------------------------------------------------------------------------------------------------ reading state

    /** @return the kills toward the next collection, as 1806's gauge reads them */
    static int kills(Char chr) {
        return intValue(chr, KILL_RECORD, "m0");
    }

    /** @return the collections ready to collect, as 1806's collect button and missionCnt label read them */
    static int ready(Char chr) {
        return intValue(chr, RECORD, KEY_READY);
    }

    /** @return the missions collected so far, 0..12 */
    static int missionsDone(Char chr) {
        return Math.min(MISSIONS, intValue(chr, RECORD, KEY_DONE));
    }

    /** @return the core activations not yet placed */
    static int corePoints(Char chr) {
        return intValue(chr, RECORD, KEY_CORE_POINTS);
    }

    static int etherion(Char chr) {
        return intValue(chr, RECORD, KEY_ETHERION);
    }

    static int totalEtherion(Char chr) {
        return intValue(chr, RECORD, KEY_TOTAL_ETHERION);
    }

    /** @return a slot's core level; every key of the slot holds it */
    static int coreLevel(Char chr, int slot) {
        if (slot < 1 || slot > SLOTS) {
            return 0;
        }
        int level = 0;
        for (String key : CORE_KEYS[slot - 1]) {
            level = Math.max(level, intValue(chr, RECORD, key));
        }
        return Math.min(MAX_LEVEL, Math.max(0, level));
    }

    static int totalLevel(Char chr) {
        int total = 0;
        for (int slot = 1; slot <= SLOTS; slot++) {
            total += coreLevel(chr, slot);
        }
        return total;
    }

    static boolean relicActive(Char chr, int slot) {
        if (slot < 1 || slot > SLOTS) {
            return false;
        }
        for (String key : RELIC_KEYS[slot - 1]) {
            if (!"1".equals(key(chr, RECORD, key))) {
                return false;
            }
        }
        return true;
    }

    /** @return the Lv. 5 failures of a slot's core, which 1808's gauge draws out of 30 */
    static int failures(Char chr, int slot) {
        return intValue(chr, TOTAL_RECORD, KEY_FAIL_PREFIX + slot);
    }

    /** @return whether the window may be used, with the reason in chat when it may not */
    private static boolean openFor(Char chr) {
        if (eligible(chr)) {
            return true;
        }
        if (!UltimaEvent.inPeriod()) {
            chr.chatMessage("The Operation Ultima event has ended.");
        } else {
            chr.chatMessage("The Operation Ultima Etherion Relics are not available to you.");
        }
        return false;
    }

    /** The eligibility the kill hook needs: no chat, because it runs on every monster a character kills. */
    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.inPeriod() && UltimaEvent.started(chr) && chr.getLevel() >= UltimaEvent.MIN_LEVEL;
    }

    private static String key(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private static int intValue(Char chr, int record, String key) {
        String value = key(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void setIfChanged(Char chr, int record, String key, String value) {
        if (!value.equals(key(chr, record, key))) {
            chr.getScriptManager().setQRValue(record, key, value);
        }
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
