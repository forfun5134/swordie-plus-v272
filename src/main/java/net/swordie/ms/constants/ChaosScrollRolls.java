package net.swordie.ms.constants;

import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.util.Util;

/**
 * The change a successful Chaos Scroll makes to one stat, with GMS's odds in hundredths of a percent. The Incredible
 * scrolls (incRandVol) swap the largest change for 6, and Max HP and Max MP move ten times as much.
 */
public final class ChaosScrollRolls {

    private static final int[] CHAOS = {-5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 5};
    private static final int[] INCREDIBLE_CHAOS = {-6, -4, -3, -2, -1, 0, 1, 2, 3, 4, 6};
    private static final int[] CHAOS_ODDS = {494, 297, 365, 800, 1370, 1838, 1931, 1587, 1021, 198, 99};
    private static final int[] GOODNESS = {0, 1, 2, 3, 4, 5};
    private static final int[] INCREDIBLE_GOODNESS = {0, 1, 2, 3, 4, 6};
    private static final int[] GOODNESS_ODDS = {1838, 3301, 2387, 1387, 494, 593};
    private static final int ODDS_TOTAL = 10_000;
    private static final int HP_MP_SCALE = 10;

    private ChaosScrollRolls() {
    }

    public static int roll(EquipBaseStat stat, boolean incredible, boolean noNegative) {
        return change(stat, incredible, noNegative, Util.getRandom(ODDS_TOTAL - 1));
    }

    static int change(EquipBaseStat stat, boolean incredible, boolean noNegative, int ticket) {
        int[] values = noNegative ? (incredible ? INCREDIBLE_GOODNESS : GOODNESS) : (incredible ? INCREDIBLE_CHAOS : CHAOS);
        int[] odds = noNegative ? GOODNESS_ODDS : CHAOS_ODDS;
        int scale = stat == EquipBaseStat.iMaxHP || stat == EquipBaseStat.iMaxMP ? HP_MP_SCALE : 1;
        for (int i = 0; i < odds.length; i++) {
            ticket -= odds[i];
            if (ticket < 0) {
                return values[i] * scale;
            }
        }
        return values[values.length - 1] * scale;
    }
}
