package net.swordie.ms.client.character.items;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/**
 * How many bonus stat lines a Rebirth Flame gives an equip that isn't a boss reward
 * (resources/data/flame-line-count.tsv). GMS: 99 flame results on Chaos Horntail Necklace, Utgard Giantslayer Sword
 * and Solid Gollux Earrings (Bright Cube, Bonus Bright Cube 08:24:00; Export Ren Star Enhancement and Bonus Stat
 * Reroll 11:44:45; HEXA STAT Increase 17:42:58) had 1, 2, 3, 4 lines 42, 40, 13, 4 times.
 */
public class FlameLineCountTest {

    private static final int ROLLS = 40_000;

    @Test
    public void oddsAreTheGmsShares() {
        Assert.assertArrayEquals(new int[]{40, 40, 16, 4}, Equip.flameLineCountOdds());
        Assert.assertEquals(100, Arrays.stream(Equip.flameLineCountOdds()).sum());
    }

    @Test
    public void aRollLandsInItsShare() {
        int[] odds = Equip.flameLineCountOdds();
        Assert.assertEquals(1, Equip.flameLineCountOf(0, odds));
        Assert.assertEquals(1, Equip.flameLineCountOf(39, odds));
        Assert.assertEquals(2, Equip.flameLineCountOf(40, odds));
        Assert.assertEquals(2, Equip.flameLineCountOf(79, odds));
        Assert.assertEquals(3, Equip.flameLineCountOf(80, odds));
        Assert.assertEquals(3, Equip.flameLineCountOf(95, odds));
        Assert.assertEquals(4, Equip.flameLineCountOf(96, odds));
        Assert.assertEquals(4, Equip.flameLineCountOf(99, odds));
    }

    @Test
    public void fourLinesAreRare() {
        int[] seen = new int[5];
        for (int i = 0; i < ROLLS; i++) {
            int lines = Equip.rollFlameLineCount();
            Assert.assertTrue("lines " + lines, lines >= 1 && lines <= 4);
            seen[lines]++;
        }
        Assert.assertTrue("1 line: " + seen[1], seen[1] > ROLLS * 37 / 100 && seen[1] < ROLLS * 43 / 100);
        Assert.assertTrue("2 lines: " + seen[2], seen[2] > ROLLS * 37 / 100 && seen[2] < ROLLS * 43 / 100);
        Assert.assertTrue("3 lines: " + seen[3], seen[3] > ROLLS * 14 / 100 && seen[3] < ROLLS * 18 / 100);
        Assert.assertTrue("4 lines: " + seen[4], seen[4] > ROLLS * 3 / 100 && seen[4] < ROLLS * 5 / 100);
    }
}
