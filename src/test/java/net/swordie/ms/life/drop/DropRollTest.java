package net.swordie.ms.life.drop;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DropRollTest {
    private static final int[][] CHANCES = {
            // chance, dropRate, expected chance out of MAX_DROP_CHANCE
            {500, 100, 500},
            {500, 200, 1000},
            {500, 150, 750},
            {100, 300, 300},
            {333, 150, 499},
            {1, 150, 1},
            {1, 50, 0},
            {990, 99, 980},
            {100, 29, 29},
            {15, 820, 123},
            {25, 116, 29},
            {8000, 200, 16000},
            {10000, 100, 10000},
            {0, 100, 0},
            {0, 1000, 0},
            {500, 0, 0},
            {Integer.MAX_VALUE, 200, Integer.MAX_VALUE},
    };

    private static final int[][] MESOS = {
            // money, mesoRate, expected mesos
            {1000, 100, 1000},
            {1000, 200, 2000},
            {1000, 150, 1500},
            {1001, 150, 1501},
            {7, 50, 3},
            {999, 101, 1008},
            {100, 57, 57},
            {25, 116, 29},
            {1000, 0, 0},
            {0, 200, 0},
            {2_000_000_000, 200, Integer.MAX_VALUE},
    };

    @Test
    public void chanceAtRate() {
        for (int[] row : CHANCES) {
            assertEquals("chance " + row[0] + " at " + row[1] + "%", row[2], DropInfo.chanceAtRate(row[0], row[1]));
        }
    }

    @Test
    public void mesosAtRate() {
        for (int[] row : MESOS) {
            assertEquals("mesos " + row[0] + " at " + row[1] + "%", row[2], DropInfo.mesosAtRate(row[0], row[1]));
        }
    }

    @Test
    public void ceilingIsTenThousand() {
        assertEquals(10000, GameConstants.MAX_DROP_CHANCE);
    }

    @Test
    public void rowsAtOrPastTheCeilingAlwaysDrop() {
        for (int i = 0; i < 1000; i++) {
            assertTrue(new DropInfo(1, GameConstants.MAX_DROP_CHANCE).willDrop(100));
            assertTrue(new DropInfo(1, 5000).willDrop(200));
            assertTrue(new DropInfo(1, Integer.MAX_VALUE).willDrop(200));
        }
    }

    @Test
    public void zeroChanceOrZeroRateNeverDrops() {
        for (int i = 0; i < 1000; i++) {
            assertFalse(new DropInfo(1, 0).willDrop(1000));
            assertFalse(new DropInfo(1, GameConstants.MAX_DROP_CHANCE - 1).willDrop(0));
            assertFalse(new DropInfo(1, 1).willDrop(50));
        }
    }

    @Test
    public void halfChanceDropsAboutHalfTheTime() {
        DropInfo row = new DropInfo(1, 2500);
        int rolls = 200_000, drops = 0;
        for (int i = 0; i < rolls; i++) {
            if (row.willDrop(200)) {
                drops++;
            }
        }
        assertEquals(0.5, drops / (double) rolls, 0.01);
    }
}
