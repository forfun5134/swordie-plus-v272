package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.packet.GmsLoginTables;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Flame tier odds are GMS's optionVarProb rows (PROBABILITY_TABLES, Out 298), one per flame kind: the flame's
 * info/createType in v272 Item.wz picks the row.
 */
public class FlameOddsTest {
    /** flame item, its info/createType (v272 Item.wz 0204/0253.img), the odds of tiers 3-7 in GMS's table */
    private record Kind(String name, List<Integer> items, int createType, int[] odds) {
    }

    private static final List<Kind> KINDS = List.of(
            new Kind("Powerful", List.of(2048716, 2048780, 2536002), 6, new int[]{20, 30, 36, 14, 0}),
            new Kind("Eternal, Black", List.of(2048717, 2048787, 2536006), 7, new int[]{0, 29, 45, 25, 1}),
            new Kind("RED", List.of(2048720), 8, new int[]{25, 30, 30, 15, 0}),
            new Kind("Abyssal", List.of(2048794, 2048796, 2536012), 12, new int[]{0, 0, 63, 34, 3}),
            new Kind("Lava Stone", List.of(2048760, 2048779), 21, new int[]{63, 30, 5, 1, 1}));

    @Test
    public void everyFlameKindHasItsGmsRow() {
        for (Kind kind : KINDS) {
            Assert.assertArrayEquals(kind.name(), kind.odds(), GmsLoginTables.flameTierOdds(kind.createType()));
        }
    }

    @Test
    public void aTypeWithoutARowRollsLikePowerfulOrEternal() {
        Assert.assertArrayEquals(GmsLoginTables.flameTierOdds(7), GmsLoginTables.flameTierOdds(13));
        Assert.assertArrayEquals(GmsLoginTables.flameTierOdds(7), GmsLoginTables.flameTierOdds(99));
        Assert.assertArrayEquals(GmsLoginTables.flameTierOdds(6), GmsLoginTables.flameTierOdds(-1));
    }

    @Test
    public void everyRowsOddsAreAHundredPercent() {
        for (int[] row : GmsLoginTables.probabilityTables().get("optionVarProb").second()) {
            int sum = 0;
            for (int odd : row) {
                sum += odd;
            }
            Assert.assertTrue(sum == 100 || sum == 0);
        }
    }

    @Test
    public void rolledTiersFollowTheRow() throws Exception {
        FeatureValues settings = new FeatureValues(FeatureOverrides.worldScope(ServerFeatures.defaults()));
        Method roll = Equip.class.getDeclaredMethod("rollFlameTier", int.class, FeatureValues.class);
        roll.setAccessible(true);
        int n = 20000;
        for (Kind kind : KINDS) {
            int[] seen = new int[8];
            for (int i = 0; i < n; i++) {
                seen[(int) roll.invoke(null, kind.createType(), settings)]++;
            }
            for (int t = 0; t < 5; t++) {
                double expected = kind.odds()[t] / 100D;
                if (kind.odds()[t] == 0) {
                    Assert.assertEquals(kind.name() + " tier " + (3 + t), 0, seen[3 + t]);
                } else {
                    Assert.assertEquals(kind.name() + " tier " + (3 + t), expected, seen[3 + t] / (double) n,
                            5 * Math.sqrt(expected * (1 - expected) / n));
                }
            }
        }
    }
}
