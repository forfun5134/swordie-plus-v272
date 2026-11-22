package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptType;

import java.util.List;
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
 * <p>Ladder rewards and counts are resources/data/ultima-supplies-272.tsv, read from the window's own itemslots.
 */
public final class UltimaReport {

    /** 1794's buttons (UI.wz 2606UltimaStepUp): the sub-window, shop and story entries. */
    private static final int BUTTON_SUPPLY_REPORT = 2001;   // attendArea/button:attendDesc
    private static final int BUTTON_TRAINING_REPORT = 2003; // skillArea/button:skillDesc
    private static final int BUTTON_CREDIT_SHOP = 2004;     // shopArea/button:coinShop
    private static final int BUTTON_MESO_SHOP = 2005;       // shopArea/button:mesoShop
    private static final int BUTTON_ARCHIVE = 2007;         // archiveArea/button:archiveDesc
    /** 1795's buttons: getReward1..60 are 1001..1060, then the coupon and claim-all buttons. */
    private static final int BUTTON_STEP_OFFSET = 1000;
    private static final int LAST_STEP = 60;
    private static final int BUTTON_COUPONS = 2000;         // button:getExpCoupon
    private static final int BUTTON_CLAIM_ALL = 2001;       // button:rewardAll

    static final int SUPPLY_PASS_RECORD = 600526;   // keys aPass, aBWeek, aCWeek
    static final int COUPON_RECORD = 600527;        // keys coupon, couponMax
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

    /** The meso and credit shop NPCs' scripts (scripts/npc/npc_9063977.py, npc_9063979.py); they open 9063978/9063980. */
    private static final int MESO_SHOP_NPC = 9063977;
    private static final int CREDIT_SHOP_NPC = 9063979;
    /** The stored-coupon NPC: its dialog is npc_9063969.py (capture 2026-11-22 21:47:57, npc=9063969). */
    static final int COUPON_NPC = 9063969;
    private static final String COUPON_SCRIPT = "npc_9063969";

    /** "3x EXP Coupon (30 min)" and "4x EXP Coupon (30 min)": the item the coupon dialog grants, and the trade's. */
    public static final int EXP_COUPON_3X = 2450163;
    public static final int EXP_COUPON_4X = 2450198;
    /** The dialog's trade: 15 stored 3x coupons for one 4x coupon. */
    public static final int TRADE_COUPONS = 15;

    /** One ladder step: its claim button is 1000 + level, and the reward is the step's own itemslot. */
    record Supply(int level, int item, int count) {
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
                case BUTTON_SUPPLY_REPORT -> UltimaEvent.open(chr, UltimaEvent.SUPPLY);
                case BUTTON_TRAINING_REPORT -> UltimaEvent.open(chr, UltimaEvent.TRAINING);
                case BUTTON_ARCHIVE -> UltimaEvent.open(chr, UltimaEvent.ARCHIVE);
                case BUTTON_CREDIT_SHOP -> chr.getScriptManager().startScript(CREDIT_SHOP_NPC, "npc_9063979",
                        ScriptType.Npc);
                case BUTTON_MESO_SHOP -> chr.getScriptManager().startScript(MESO_SHOP_NPC, "npc_9063977",
                        ScriptType.Npc);
                default -> {
                }
            }
            return;
        }
        if (ui != UltimaEvent.SUPPLY) {
            return;
        }
        if (button == BUTTON_COUPONS) {
            chr.getScriptManager().startScript(COUPON_NPC, COUPON_SCRIPT, ScriptType.Npc);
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

    /** @return the coupons the character still has stored (600527 coupon) */
    public static int coupons(Char chr) {
        return intValue(chr, COUPON_RECORD, "coupon");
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
        set(chr, COUPON_RECORD, "coupon", String.valueOf(stored - count));
        EventGifts.give(chr, EXP_COUPON_3X, count, "Operation Ultima 3x EXP Coupon");
        return "I gave you an EXP Coupon. Please check your inventory.";
    }

    /** @return the line to show: the 4x coupon the 15 stored 3x coupons bought, or why nothing was traded */
    public static String tradeCoupons(Char chr) {
        int stored = coupons(chr);
        if (stored < TRADE_COUPONS) {
            return String.format("You need %d 3x EXP Coupons to trade.", TRADE_COUPONS);
        }
        set(chr, COUPON_RECORD, "coupon", String.valueOf(stored - TRADE_COUPONS));
        EventGifts.give(chr, EXP_COUPON_4X, 1, "Operation Ultima 4x EXP Coupon");
        return "Here is your 4x EXP Coupon. Please check your inventory.";
    }

    private static Supply supply(int step) {
        return SUPPLIES.get().stream().filter(s -> s.level() == step).findFirst().orElse(null);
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
