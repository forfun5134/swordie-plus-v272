package net.swordie.ms.client.character;

import net.swordie.ms.util.container.Tuple;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** GMS 271 Exploration Box opens: the pick, the Premium item and the tier's Reward Pouch. */
public class ExplorationBoxTest {

    private static void assertGains(List<Tuple<Integer, Integer>> gains, int... flat) {
        Assert.assertEquals(flat.length / 2, gains.size());
        for (int i = 0; i < gains.size(); i++) {
            Assert.assertEquals(flat[2 * i], (int) gains.get(i).getLeft());
            Assert.assertEquals(flat[2 * i + 1], (int) gains.get(i).getRight());
        }
    }

    @Test
    public void aTriflingBoxGivesThirtySpellTracesOrAMysticalCube() {
        assertGains(ExplorationBox.roll(ExplorationBox.TRIFLING, 0, 0), 4000999, 30, 2024112, 1, 2434933, 1);
        assertGains(ExplorationBox.roll(ExplorationBox.TRIFLING, 1, 1), 2710033, 1, 2024113, 1, 2434933, 1);
    }

    @Test
    public void adequateAndDecentBoxesMatchGms() {
        assertGains(ExplorationBox.roll(2434930, 0, 3), 4000999, 50, 2024115, 3, 2434934, 1);
        assertGains(ExplorationBox.roll(2434931, 0, 1), 4000999, 90, 2024113, 5, 2434935, 1);
    }

    @Test
    public void everyPremiumItemCanCome() {
        for (int i = 0; i < 6; i++) {
            Assert.assertEquals(2024112 + i, (int) ExplorationBox.roll(ExplorationBox.SUBSTANTIAL, 0, i).get(1).getLeft());
        }
        Assert.assertEquals(2024112, (int) ExplorationBox.roll(ExplorationBox.SUBSTANTIAL, 0, 6).get(1).getLeft());
    }

    @Test
    public void explorationTiersPickTheirBox() {
        Assert.assertEquals(2434929, ExplorationBox.forTier(0));
        Assert.assertEquals(2434931, ExplorationBox.forTier(2));
        Assert.assertEquals(2434932, ExplorationBox.forTier(3));
        Assert.assertEquals(2434932, ExplorationBox.forTier(9));
        Assert.assertEquals(2434929, ExplorationBox.forTier(-1));
    }

    @Test
    public void onlyTheFourBoxesAreHandled() {
        Assert.assertTrue(ExplorationBox.handles(2434929));
        Assert.assertTrue(ExplorationBox.handles(2434932));
        Assert.assertFalse(ExplorationBox.handles(2434933));
    }
}
