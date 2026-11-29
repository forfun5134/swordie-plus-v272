package net.swordie.ms.client.jobs.common;

import org.junit.Assert;
import org.junit.Test;

/** The Monolith's faster respawns: the normal 5 s respawn cut by the skill's y%. */
public class MonolithTotemTest {

    @Test
    public void respawnCutBySkillY() {
        Assert.assertEquals(1250, ItemSkillHandler.totemRespawnIntervalMs(75));
        Assert.assertEquals(2500, ItemSkillHandler.totemRespawnIntervalMs(50));
    }

    @Test
    public void noDataUsesTheMonolithsCut() {
        Assert.assertEquals(1250, ItemSkillHandler.totemRespawnIntervalMs(0));
    }

    @Test
    public void capacityRaisedBySkillZ() {
        Assert.assertEquals(150, ItemSkillHandler.totemCapacityPercent(50)); // a totem whose data gives z = 50
        Assert.assertEquals(170, ItemSkillHandler.totemCapacityPercent(0)); // Monolith / Chains: no z in the data
    }

    @Test
    public void everyTotemIsASpawnTotem() {
        for (int id : new int[]{ItemSkillHandler.MONOLITH, ItemSkillHandler.CHAINS_OF_RESENTMENT}) {
            Assert.assertTrue(ItemSkillHandler.isSpawnTotem(id));
        }
        Assert.assertFalse(ItemSkillHandler.isSpawnTotem(ItemSkillHandler.RING_OF_TORMENT));
    }

    @Test
    public void neverDropsToZero() {
        Assert.assertEquals(50, ItemSkillHandler.totemRespawnIntervalMs(100));
    }
}
