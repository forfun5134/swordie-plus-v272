package net.swordie.ms.life.drop;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.util.Util;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MesoDropsTest {
    private static final long SEED = 271;
    private static final int KILLS = 200_000;
    private static final double TOLERANCE = 0.10;
    private static final int LEVEL_GAP_LIMIT = 30;

    private static final int[][] GMS_KILLS = {
            // mob id, level, kills seen, meso drops seen
            {8645299, 274, 6492, 6483},
            {8642005, 213, 5404, 4070},
            {8644703, 256, 2819, 2260},
            {8645134, 263, 297, 197},
            {3401002, 36, 213, 173},
    };

    private static Set<DropInfo> killDrops(int mobId, int mobLevel, int killerLevel) {
        Set<DropInfo> drops = new HashSet<>();
        drops.add(MesoDrops.rowFor(mobId, mobLevel));
        MesoDrops.applyLevelGap(drops, killerLevel, mobLevel);
        return drops;
    }

    private static int mesoDrops(Set<DropInfo> drops) {
        int n = 0;
        for (DropInfo di : drops) {
            if (di.isMoney() && di.willDrop(KillRates.BASE)) {
                n++;
            }
        }
        return n;
    }

    @Test
    public void mesoDropsPerKillMatchWhatTheMeasuredMonstersGave() {
        Util.random.setSeed(SEED);
        for (int[] mob : GMS_KILLS) {
            double gms = (double) mob[3] / mob[2];
            int dropped = 0;
            for (int i = 0; i < KILLS; i++) {
                dropped += mesoDrops(killDrops(mob[0], mob[1], mob[1]));
            }
            double ours = (double) dropped / KILLS;
            assertTrue("mob " + mob[0] + " gives " + ours + " meso drops per kill, GMS " + gms,
                    Math.abs(ours - gms) <= gms * TOLERANCE);
        }
    }

    @Test
    public void killsFromLevelGapLimitUpDropNoMesos() {
        Util.random.setSeed(SEED);
        int mobLevel = 213;
        int atLimit = 0;
        int justUnder = 0;
        for (int i = 0; i < KILLS; i++) {
            atLimit += mesoDrops(killDrops(8642005, mobLevel, mobLevel + LEVEL_GAP_LIMIT));
            justUnder += mesoDrops(killDrops(8642005, mobLevel, mobLevel + LEVEL_GAP_LIMIT - 1));
        }
        assertEquals(0, atLimit);
        assertTrue(justUnder > 0);
    }

    @Test
    public void mesoAmountsStayInsideTheRowRange() {
        Util.random.setSeed(SEED);
        int mobLevel = 213;
        for (int i = 0; i < KILLS; i++) {
            DropInfo row = MesoDrops.rowFor(8642005, mobLevel);
            row.generateNextDrop();
            assertTrue(row.getMoney() >= GameConstants.MIN_MONEY_MULT * mobLevel);
            assertTrue(row.getMoney() <= GameConstants.maxMesoDrop(mobLevel));
        }
    }
}
