package net.swordie.ms.handlers.life;

import net.swordie.ms.constants.QuestConstants;
import org.junit.Assert;
import org.junit.Test;

public class CrystalSaleStatusTest {

    @Test
    public void recordsTheClientReads() {
        Assert.assertEquals(501619, QuestConstants.POWER_CRYSTAL_QUEST);
        Assert.assertEquals(101990, QuestConstants.POWER_CRYSTAL_CHAR_QUEST);
    }

    @Test
    public void worldRowIsSalesLeftOverMax() {
        Assert.assertEquals("count=179;max=180;type=2", ShopModule.crystalWorldRecord(179));
    }

    @Test
    public void characterRowIsSalesLeft() {
        Assert.assertEquals("max=14", ShopModule.crystalCharRecord(14));
        Assert.assertEquals("max=0", ShopModule.crystalCharRecord(0));
    }
}
