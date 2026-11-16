package net.swordie.ms.connection.packet;

import net.swordie.ms.enums.MonsterCollectionResultType;
import org.junit.Assert;
import org.junit.Test;

/**
 * The result codes the v271 client's Monster Collection result reader (145B3C230) shows: 7 is "You cannot do that
 * right now.", 8 starts an exploration without a message, 9 is the Exploration Box notice, 10 too few exploration slots
 * and 12 all monsters out exploring.
 */
public class MonsterCollectionResultTest {

    private static int code(MonsterCollectionResultType type) {
        byte[] data = WvsContext.monsterCollectionResult(type, null).getData();
        return (data[2] & 0xFF) | (data[3] & 0xFF) << 8 | (data[4] & 0xFF) << 16 | (data[5] & 0xFF) << 24;
    }

    @Test
    public void explorationResultsUseTheV271Codes() {
        Assert.assertEquals(3, code(MonsterCollectionResultType.FullInventory));
        Assert.assertEquals(6, code(MonsterCollectionResultType.TryAgainInAMoment));
        Assert.assertEquals(8, code(MonsterCollectionResultType.ExploreBegin));
        Assert.assertEquals(9, code(MonsterCollectionResultType.ExplorationBoxSuccess));
        Assert.assertEquals(10, code(MonsterCollectionResultType.NotEnoughExplorationSlots));
        Assert.assertEquals(12, code(MonsterCollectionResultType.AllMonstersExploring));
    }
}
