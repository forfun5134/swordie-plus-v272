package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Operation Ultima Report (window 1794) and its Supply Report (1795); UI.wz UIWindowEvent3.img/2606UltimaStepUp and
 * .../2606UltimaStepUpReward. The Report's buttons open the sub-windows and the two shops, and the Supply Report's
 * buttons claim the 60-step ladder and the stored 3x EXP coupons.
 *
 * <p>Records, named after the label that reads them (UI.wz 2606UltimaStepUp): 600526 aPass (attendPass), 600527 coupon
 * (expCoupon), 600528 keys 1..35 and 600529 keys 36..60 (getReward1..60's showBy), 600530 viewCnt (archiveViewCnt),
 * 600531 wPass (skillPass), 600534 point (eventCoin) and 506005 sp1/sp2 (the Training Report's card counts). 600530
 * also holds the archive's row and reward states; {@link UltimaArchive} writes viewCnt, this class only reads the
 * ladder back ({@link #claimedSteps}).
 *
 * <p>The daily check-in, from the 2026-11-23 GMS capture (gms-1123-ultima-checkin, 21:46:16.958): one check-in writes
 * 600528 with the next step at 1, then 600527 "couponMax=9;day=3" and "couponMax=12;day=4". So a week has five days,
 * couponMax is 3 x day, and each check-in unlocks the next unclaimed ladder step. A check-in leaves 600527:coupon
 * alone; a ladder claim adds 3 (the claim dialog: every claim gives 3x EXP Coupon x3), and the capture shows coupon=10
 * with couponMax=9, so it is not clamped to couponMax. day, couponMax, chk and week are keys the client never reads
 * (600527's only qrex is the trade's coupon &gt;= 15).
 *
 * <p>Ladder rewards and counts are resources/data/ultima-supplies-272.tsv, read from the window's own itemslots.
 */
public final class UltimaReport {

    /** 1794's buttons (UI.wz 2606UltimaStepUp): the sub-window, shop and story entries. */
    private static final int BUTTON_SUPPLY_PASS = 2000;     // attendArea/button:attendPass
    private static final int BUTTON_SUPPLY_REPORT = 2001;   // attendArea/button:attendDesc
    private static final int BUTTON_DEFENCE_PASS = 2002;    // skillArea/button:skillPass
    private static final int BUTTON_TRAINING_REPORT = 2003; // skillArea/button:skillDesc
    private static final int BUTTON_CREDIT_SHOP = 2004;     // shopArea/button:coinShop
    private static final int BUTTON_MESO_SHOP = 2005;       // shopArea/button:mesoShop
    private static final int BUTTON_ARCHIVE = 2007;         // archiveArea/button:archiveDesc
    /** 1795's buttons: getReward1..60 are 1001..1060, then the coupon and claim-all buttons. */
    private static final int BUTTON_STEP_OFFSET = 1000;
    private static final int LAST_STEP = 60;
    private static final int BUTTON_COUPONS = 2000;         // button:getExpCoupon
    private static final int BUTTON_CLAIM_ALL = 2001;       // button:rewardAll
    /** GMS's "Select a reward." popup: 1724, UIWindowEvent3.img/2512FantasiaEXP (opened by the coupon Claim button). */
    static final int COUPON_SELECT_WINDOW = 1724;
    private static final int COUPON_SELECT_3X = 2001;       // its left Claim button
    private static final int COUPON_SELECT_4X = 2002;       // its right Claim button: trades 15 for one 4x

    static final int SUPPLY_PASS_RECORD = 600526;   // keys aPass, aBWeek, aCWeek
    static final int COUPON_RECORD = 600527;        // keys coupon, couponMax, day, chk, week
    static final int LADDER_RECORD = 600528;        // ladder keys 1..35
    static final int LADDER_RECORD_2 = 600529;      // ladder keys 36..60
    static final int VIEW_COUNT_RECORD = 600530;    // key viewCnt, the archive's viewed-record counter
    static final int DEFENCE_PASS_RECORD = 600531;  // key wPass
    static final int CREDIT_RECORD = 600534;        // key point, the Alliance Credits
    static final int TRAINING_RECORD = 506005;      // keys sp1, sp2

    /** A ladder key: 1 claimable, 2 claimed (capture 2026-11-22 21:48:51, 600528 "1=2;2=2;3=1"). */
    private static final String CLAIMABLE = "1";
    private static final String CLAIMED = "2";
    /** getReward1..35 read 600528, getReward36..60 read 600529 (their showBy's questID). */
    private static final int FIRST_PAGE_LAST_STEP = 35;

    /** 600527's keys this class writes; the client reads none of them except coupon (the trade's 15). */
    private static final String KEY_DAY = "day";
    private static final String KEY_COUPON_MAX = "couponMax";
    private static final String KEY_CHECKED_IN = "chk";
    private static final String KEY_WEEK = "week";
    private static final String KEY_COUPON = "coupon";
    private static final String SUPPLY_PASS_KEY = "aPass";
    private static final String DEFENCE_PASS_KEY = "wPass";

    /** The five dots under "Claimable Supplies" read this record, not 600527 (UI.wz attendArea/weekLayers/check1..5). */
    static final int ATTEND_RECORD = 600546;
    private static final String KEY_WEEKLY_COUNT = "weeklyCount";
    private static final String KEY_LAST_RESET = "lastReset";
    private static final String KEY_LAST_DATE = "lastDate";

    /** A week has five check-in days (capture 2026-11-23: day=3), so couponMax caps at 15. */
    static final int DAYS_PER_WEEK = 5;
    /** Five passes of each kind a week (capture 2026-11-23: 600526 aPass=5, 600531 wPass=5). */
    static final int PASSES_PER_WEEK = 5;
    /** couponMax = 3 x day, read back as 3x EXP Coupons in the Supply Report. */
    static final int COUPONS_PER_DAY = 3;
    /** The claim dialog: every ladder claim gives 3x EXP Coupon x3 (capture 2026-11-22). */
    static final int COUPONS_PER_CLAIM = 3;
    /** 1794's helpBox and the captured line: each pass costs 3,000 Maple Points. */
    static final int PASS_COST = 3000;
    /** A Defence Pass credits one missed completion: the 2,000 kills of a Training Report completion. */
    static final int KILLS_PER_PASS = UltimaTraining.KILLS_PER_COMPLETION;

    private static final DateTimeFormatter WEEK = DateTimeFormatter.ofPattern("yy/MM/dd");

    /** The meso and credit shop NPCs' scripts (scripts/npc/npc_9063977.py, npc_9063979.py); they open 9063978/9063980. */
    private static final int MESO_SHOP_NPC = 9063977;
    private static final int CREDIT_SHOP_NPC = 9063979;
    /** The stored-coupon NPC: its dialog is npc_9063969.py (capture 2026-11-22 21:47:57, npc=9063969). */
    public static final int COUPON_NPC = 9063969;
    private static final String COUPON_SCRIPT = "npc_9063969";
    /** 1794's story button (2008, archiveArea/button:story). */
    private static final int BUTTON_STORY = 2008;
    /**
     * The story NPC the prompt comes from: the 2026-11-26 capture's 0x09AD 160-byte line "Hear me out first. You must
     * advance the '[Operation Ultima] Hard-Fought Intel' quest..." is npc 9064001 (12:54:38.207), not 9064009.
     */
    static final int STORY_NPC = 9064001;

    /** "3x EXP Coupon (30 min)" and "4x EXP Coupon (30 min)": the item the coupon dialog grants, and the trade's. */
    public static final int EXP_COUPON_3X = 2450163;
    public static final int EXP_COUPON_4X = 2450198;
    /** The dialog's trade: 15 stored 3x coupons for one 4x coupon. */
    public static final int TRADE_COUPONS = 15;

    /** One ladder step: its claim button is 1000 + level, and the reward is the step's own itemslot. */
    record Supply(int level, int item, int count) {
    }

    /** Why a 1794 pass cannot be used, in the order it is checked; null when it can. */
    public enum PassRefusal {
        NO_SUPPLY_PASS("You have no Supply Pass to use."),
        NO_DEFENCE_PASS("You have no Defence Pass to use."),
        NO_MISSED_CHECK_IN("You have no missed check-in left this week."),
        NO_MISSED_COMPLETION("Your Defence Mission is already complete for this week."),
        NO_POINTS("Please make sure you have enough Maple Points and try again.");

        private final String message;

        PassRefusal(String message) {
            this.message = message;
        }

        /** The dialog's refusal line. */
        public String message() {
            return message;
        }
    }

    private static final Supplier<List<Supply>> SUPPLIES = DataTable.cached("ultima-supplies-272", t -> t.rows()
            .stream().map(r -> new Supply(r.i("level"), r.i("item"), r.i("count"))).toList());

    private UltimaReport() {
    }

    /** A click in the Report (1794) or the Supply Report (1795). */
    public static void onButton(Char chr, int ui, int button) {
        if (!UltimaEvent.inPeriod()) {
            chr.chatMessage("The Operation Ultima event has ended.");
            return;
        }
        if (ui == UltimaEvent.REPORT) {
            switch (button) {
                case BUTTON_SUPPLY_PASS -> chr.getScriptManager().startScript(COUPON_NPC, COUPON_SCRIPT,
                        ScriptType.Npc, Map.of("action", "supplyPass"));
                case BUTTON_DEFENCE_PASS -> chr.getScriptManager().startScript(COUPON_NPC, COUPON_SCRIPT,
                        ScriptType.Npc, Map.of("action", "defencePass"));
                case BUTTON_SUPPLY_REPORT -> UltimaEvent.open(chr, UltimaEvent.SUPPLY);
                case BUTTON_TRAINING_REPORT -> UltimaEvent.open(chr, UltimaEvent.TRAINING);
                case BUTTON_ARCHIVE -> UltimaEvent.open(chr, UltimaEvent.ARCHIVE);
                case BUTTON_CREDIT_SHOP -> chr.getScriptManager().startScript(CREDIT_SHOP_NPC, "npc_9063979",
                        ScriptType.Npc);
                case BUTTON_MESO_SHOP -> chr.getScriptManager().startScript(MESO_SHOP_NPC, "npc_9063977",
                        ScriptType.Npc);
                case BUTTON_STORY -> {
                    // "Enter Ultimapolis": the prompt GMS shows (npc 9064001, capture 12:54:38.207); the Chapter 1 story
                    // itself is not scripted yet
                    chr.getScriptManager().startScript(STORY_NPC, "ultimaStory_prompt", ScriptType.Npc);
                }
                default -> {
                }
            }
            return;
        }
        if (ui == COUPON_SELECT_WINDOW) {
            if (button == COUPON_SELECT_3X) {
                chr.getScriptManager().startScript(COUPON_NPC, COUPON_SCRIPT, ScriptType.Npc);
            } else if (button == COUPON_SELECT_4X) {
                chr.getScriptManager().startScript(COUPON_NPC, COUPON_SCRIPT, ScriptType.Npc,
                        Map.of("action", "trade"));
            }
            return;
        }
        if (ui != UltimaEvent.SUPPLY) {
            return;
        }
        if (button == BUTTON_COUPONS) {
            // GMS's own "Select a reward." window: 1724 (2512FantasiaEXP), whose two Claim buttons are 2001 and 2002
            chr.write(FieldPacket.openUI(COUPON_SELECT_WINDOW));
            return;
        }
        if (button == BUTTON_CLAIM_ALL) {
            int claimed = claimAll(chr);
            chr.chatMessage(claimed == 0 ? "No Supply Report rewards are available to claim."
                    : String.format("Claimed %d Supply Report reward(s).", claimed));
            return;
        }
        if (button >= BUTTON_STEP_OFFSET + 1 && button <= BUTTON_STEP_OFFSET + LAST_STEP) {
            claimStep(chr, button - BUTTON_STEP_OFFSET);
        }
    }

    /** The 1795 click of one ladder step, with the reason in chat when it does not pay. */
    public static void claimStep(Char chr, int step) {
        Supply supply = supply(step);
        if (supply == null) {
            return;
        }
        if (claimInternal(chr, supply)) {
            return;
        }
        chr.chatMessage(CLAIMED.equals(keyValue(chr, record(step), String.valueOf(step)))
                ? String.format("Supply Report step %d has already been claimed.", step)
                : String.format("Supply Report step %d is not claimable yet.", step));
    }

    /** @return how many steps this claim paid; the ladder's rewardAll button */
    public static int claimAll(Char chr) {
        int claimed = 0;
        for (Supply supply : SUPPLIES.get()) {
            if (claimInternal(chr, supply)) {
                claimed++;
            }
        }
        return claimed;
    }

    private static boolean claimInternal(Char chr, Supply supply) {
        // the window only draws a step's claim button while its key is 1, so an unset key is not claimable either
        if (!CLAIMABLE.equals(keyValue(chr, record(supply.level()), String.valueOf(supply.level())))) {
            return false;
        }
        // the marker first: a gift box that fails to save must not leave the reward claimable again
        set(chr, record(supply.level()), String.valueOf(supply.level()), CLAIMED);
        // every claim leaves 3x EXP Coupon x3 in the Supply Report (the claim dialog's own line); couponMax is the
        // week's ceiling, not a clamp, and the capture has coupon=10 with couponMax=9
        set(chr, COUPON_RECORD, KEY_COUPON, String.valueOf(coupons(chr) + COUPONS_PER_CLAIM));
        // the archive's rows open every fifth claim (UltimaArchive.refresh): 5, 10, ... 60
        UltimaArchive.refresh(chr);
        EventGifts.give(chr, supply.item(), supply.count(),
                String.format("Operation Ultima Supply Report step %d", supply.level()));
        return true;
    }

    /** @return how many of the 60 ladder steps were claimed, which is what the archive's rows count */
    static int claimedSteps(Char chr) {
        int claimed = 0;
        for (int step = 1; step <= LAST_STEP; step++) {
            if (CLAIMED.equals(keyValue(chr, record(step), String.valueOf(step)))) {
                claimed++;
            }
        }
        return claimed;
    }

    /**
     * The daily check-in, which the report's open and the login sync both run so either one reaches it first. The
     * 2026-11-23 capture shows one check-in unlocking the next step and writing couponMax = 3 x day and day + 1; the
     * daily marker is written before the day moves, so a second open on the same day cannot advance the week.
     */
    static void checkIn(Char chr) {
        if (!eligible(chr)) {
            return;
        }
        resetWeek(chr);
        String today = ResetClock.todayYYMMDD();
        // the marker first: two report opens on the same day must not both advance the week
        if (today.equals(keyValue(chr, COUPON_RECORD, KEY_CHECKED_IN)) || day(chr) >= DAYS_PER_WEEK) {
            return;
        }
        set(chr, COUPON_RECORD, KEY_CHECKED_IN, today);
        advanceDay(chr);
    }

    /**
     * 1794's attendPass button (after its confirm dialog): 3,000 Maple Points for one missed check-in. The day moves as
     * a check-in's would, but couponMax stops at the week's 15.
     *
     * @return null when the pass was used, else why not (nothing is charged then)
     */
    public static PassRefusal useSupplyPass(Char chr) {
        PassRefusal refusal = passRefusal(chr, SUPPLY_PASS_RECORD, SUPPLY_PASS_KEY, PassRefusal.NO_SUPPLY_PASS);
        if (refusal != null) {
            return refusal;
        }
        resetWeek(chr);
        if (day(chr) >= DAYS_PER_WEEK) {
            return PassRefusal.NO_MISSED_CHECK_IN;
        }
        pay(chr, SUPPLY_PASS_RECORD, SUPPLY_PASS_KEY);
        advanceDay(chr);
        return null;
    }

    /**
     * 1794's skillPass button (after its confirm dialog): 3,000 Maple Points for one missed Training Report completion,
     * which is 2,000 of the 10,000 weekly Defence Mission kills.
     *
     * @return null when the pass was used, else why not (nothing is charged then)
     */
    public static PassRefusal useDefencePass(Char chr) {
        PassRefusal refusal = passRefusal(chr, DEFENCE_PASS_RECORD, DEFENCE_PASS_KEY, PassRefusal.NO_DEFENCE_PASS);
        if (refusal != null) {
            return refusal;
        }
        if (UltimaTraining.kills(chr) >= UltimaTraining.KILLS_PER_WEEK) {
            return PassRefusal.NO_MISSED_COMPLETION;
        }
        pay(chr, DEFENCE_PASS_RECORD, DEFENCE_PASS_KEY);
        UltimaTraining.addKills(chr, KILLS_PER_PASS);
        return null;
    }

    /** @return why the pass cannot be used; the pass count first, then the Maple Points it costs */
    private static PassRefusal passRefusal(Char chr, int record, String key, PassRefusal noPass) {
        if (intValue(chr, record, key) <= 0) {
            return noPass;
        }
        if (chr.getAccount() == null || chr.getNX() < PASS_COST) {
            return PassRefusal.NO_POINTS;
        }
        return null;
    }

    /** The charge is the marker, taken before the pass is spent, so a failed write can never hand out a free pass. */
    private static void pay(Char chr, int record, String key) {
        int passes = intValue(chr, record, key);
        chr.deductNX(PASS_COST);
        set(chr, record, key, String.valueOf(passes - 1));
    }

    /** One more day this week: couponMax = 3 x day (at most 15), and the next unclaimed step turns claimable. */
    private static void advanceDay(Char chr) {
        int day = day(chr) + 1;
        set(chr, COUPON_RECORD, KEY_DAY, String.valueOf(day));
        set(chr, COUPON_RECORD, KEY_COUPON_MAX,
                String.valueOf(Math.min(COUPONS_PER_DAY * DAYS_PER_WEEK, COUPONS_PER_DAY * day)));
        // the five dots under "Claimable Supplies" read 600546, not 600527: the 2026-11-23 capture's check-in wrote
        // 600546 "weeklyCount=4;lastReset=20261118;lastDate=20261123;day=4" in the same burst
        set(chr, ATTEND_RECORD, KEY_WEEKLY_COUNT, String.valueOf(day));
        set(chr, ATTEND_RECORD, KEY_DAY, String.valueOf(day));
        set(chr, ATTEND_RECORD, KEY_LAST_RESET, weekStartDate());
        set(chr, ATTEND_RECORD, KEY_LAST_DATE, ResetClock.today("yyyyMMdd"));
        unlockNextStep(chr);
    }

    private static String weekStartDate() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    /** Sets the step after the highest one that already has a key to 1, as the capture's step 4 was unlocked. */
    private static void unlockNextStep(Char chr) {
        int next = 1;
        for (int step = 1; step <= LAST_STEP; step++) {
            String value = keyValue(chr, record(step), String.valueOf(step));
            if (CLAIMABLE.equals(value) || CLAIMED.equals(value)) {
                next = step + 1;
            }
        }
        if (next <= LAST_STEP) {
            set(chr, record(next), String.valueOf(next), CLAIMABLE);
        }
    }

    /** Wednesday 00:00 in the server's reset clock, as ChallengerPass and ItemBurningPlus reset; the ladder stays. */
    static void resetWeek(Char chr) {
        String week = weekKey();
        if (week.equals(keyValue(chr, COUPON_RECORD, KEY_WEEK))) {
            return;
        }
        set(chr, COUPON_RECORD, KEY_WEEK, week);
        set(chr, COUPON_RECORD, KEY_DAY, "0");
        set(chr, COUPON_RECORD, KEY_COUPON_MAX, "0");
        set(chr, ATTEND_RECORD, KEY_WEEKLY_COUNT, "0");
        set(chr, ATTEND_RECORD, KEY_DAY, "0");
        set(chr, ATTEND_RECORD, KEY_LAST_RESET, weekStartDate());
        // five passes of each kind a week (capture 2026-11-23: 600526 aPass=5 on day 3, 600531 wPass=5)
        set(chr, SUPPLY_PASS_RECORD, SUPPLY_PASS_KEY, String.valueOf(PASSES_PER_WEEK));
        set(chr, DEFENCE_PASS_RECORD, DEFENCE_PASS_KEY, String.valueOf(PASSES_PER_WEEK));
    }

    /** @return the week the reset key is stored as, yy/MM/dd, as the neighbours keep theirs */
    static String weekKey() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(WEEK);
    }

    /** @return the check-in day this week, 0 before the first one or after a reset */
    static int day(Char chr) {
        return intValue(chr, COUPON_RECORD, KEY_DAY);
    }

    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.started(chr) && chr.getLevel() >= UltimaEvent.MIN_LEVEL && UltimaEvent.inPeriod();
    }

    /** @return the coupons the character still has stored (600527 coupon) */
    public static int coupons(Char chr) {
        return intValue(chr, COUPON_RECORD, KEY_COUPON);
    }

    /** @return the line to show: the granted coupons, or why nothing was granted */
    public static String claimCoupons(Char chr, int count) {
        int stored = coupons(chr);
        if (count <= 0) {
            return "No EXP Coupons were claimed.";
        }
        if (count > stored) {
            return String.format("You only have %d 3x EXP Coupon(s) stored.", stored);
        }
        set(chr, COUPON_RECORD, KEY_COUPON, String.valueOf(stored - count));
        EventGifts.give(chr, EXP_COUPON_3X, count, "Operation Ultima 3x EXP Coupon");
        return "I gave you an EXP Coupon. Please check your inventory.";
    }

    /** @return the line to show: the 4x coupon the 15 stored 3x coupons bought, or why nothing was traded */
    public static String tradeCoupons(Char chr) {
        int stored = coupons(chr);
        if (stored < TRADE_COUPONS) {
            return String.format("You need %d 3x EXP Coupons to trade.", TRADE_COUPONS);
        }
        set(chr, COUPON_RECORD, KEY_COUPON, String.valueOf(stored - TRADE_COUPONS));
        EventGifts.give(chr, EXP_COUPON_4X, 1, "Operation Ultima 4x EXP Coupon");
        return "Here is your 4x EXP Coupon. Please check your inventory.";
    }

    private static Supply supply(int step) {
        return SUPPLIES.get().stream().filter(s -> s.level() == step).findFirst().orElse(null);
    }

    /** The 60 ladder rewards, the one table the claims and the report's reward slots both read. */
    static java.util.List<Supply> supplies() {
        return SUPPLIES.get();
    }

    private static int record(int step) {
        return step <= FIRST_PAGE_LAST_STEP ? LADDER_RECORD : LADDER_RECORD_2;
    }

    private static String keyValue(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private static int intValue(Char chr, int record, String key) {
        String value = keyValue(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }
}
