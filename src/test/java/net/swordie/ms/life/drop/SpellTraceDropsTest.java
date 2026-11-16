package net.swordie.ms.life.drop;

import net.swordie.ms.util.Util;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SpellTraceDropsTest {
    private static final long SEED = 271;
    private static final int KILLS = 200_000;
    private static final double TOLERANCE = 0.10;
    private static final int ORDINARY_MOB = 8642005;

    private static final int[][] OFFICIAL_RATES = {
            // monster level, Spell Trace drops per 10,000 kills on GMS for that level range
            {213, 602},
            {274, 602},
            {131, 602},
            {80, 372},
            {55, 372},
            {25, 372},
    };

    private static int traces(int mobLevel, boolean boss, boolean bossFightAdd, int killerLevel) {
        Set<DropInfo> drops = new HashSet<>();
        SpellTraceDrops.add(drops, ORDINARY_MOB, mobLevel, boss, bossFightAdd);
        MesoDrops.applyLevelGap(drops, killerLevel, mobLevel);
        int n = 0;
        for (DropInfo di : drops) {
            if (di.getItemID() == SpellTraceDrops.ITEM_ID && di.willDrop(KillRates.BASE)) {
                assertEquals(1, di.getMinQuant());
                assertEquals(1, di.getMaxQuant());
                assertEquals(1, di.getQuantity());
                n++;
            }
        }
        return n;
    }

    @Test
    public void dropsPerKillMatchTheOfficialRates() {
        Util.random.setSeed(SEED);
        for (int[] row : OFFICIAL_RATES) {
            double official = row[1] / 10000D;
            int dropped = 0;
            for (int i = 0; i < KILLS; i++) {
                dropped += traces(row[0], false, false, row[0]);
            }
            double ours = (double) dropped / KILLS;
            assertTrue("level " + row[0] + " gives " + ours + " per kill, GMS " + official,
                    Math.abs(ours - official) <= official * TOLERANCE);
            assertTrue(ours < official);
        }
    }

    @Test
    public void aKillerFarAboveTheMonsterStillGetsTheSameRate() {
        Util.random.setSeed(SEED);
        int level = 213;
        int near = 0;
        int far = 0;
        for (int i = 0; i < KILLS; i++) {
            near += traces(level, false, false, level);
            far += traces(level, false, false, level + 60);
        }
        assertTrue(far > 0);
        assertTrue(Math.abs(far - near) <= near * TOLERANCE);
    }

    @Test
    public void lowLevelMonstersBossesAndBossFightAddsDropNone() {
        Util.random.setSeed(SEED);
        for (int i = 0; i < KILLS; i++) {
            assertEquals(0, traces(20, false, false, 20));
            assertEquals(0, traces(250, true, false, 250));
            assertEquals(0, traces(250, false, true, 250));
        }
    }

    @Test
    public void theDropRateMultipliesTheChance() {
        assertEquals(570 * 2, DropInfo.chanceAtRate(SpellTraceDrops.chanceFor(213), 200));
    }
}
