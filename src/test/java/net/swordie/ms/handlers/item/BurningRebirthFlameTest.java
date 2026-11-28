package net.swordie.ms.handlers.item;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.ScrollStat;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/**
 * Rebirth Flames 2536001-2536006 (GMS v271 notes 44597: Burning and Karma Burning keep/replace, the Powerful
 * Rebirth Flame rates). Names, createType and reqEquipLevelMax are from v272 Item.wz 0253.img and String.wz.
 */
public class BurningRebirthFlameTest {

    private static final int[] IDS = {2536001, 2536002, 2536003, 2536004, 2536005, 2536006};
    private static final String[] NAMES = {"Karma Black Rebirth Flame", "Burning Rebirth Flame",
            "Burning Rebirth Flame", "Karma Burning Rebirth Flame", "Karma Burning Rebirth Flame",
            "Black Rebirth Flame"};
    private static final int[] CREATE_TYPE = {7, 6, 6, 6, 6, 7};

    @Test
    public void everyIdIsARebirthFlame() {
        for (int id : IDS) {
            Assert.assertTrue("" + id, ItemConstants.isRebirthFlame(id));
            Assert.assertFalse("" + id, ItemConstants.isClassicRebirthFlame(id));
        }
        Assert.assertFalse(ItemConstants.isRebirthFlame(2536000));
        Assert.assertFalse(ItemConstants.isRebirthFlame(2536007));
        Assert.assertTrue(ItemConstants.isRebirthFlame(2048716));
        Assert.assertTrue(ItemConstants.isClassicRebirthFlame(2048717));
    }

    @Test
    public void everyIdOpensTheKeepOrReplaceWindow() {
        for (int i = 0; i < IDS.length; i++) {
            Assert.assertTrue(IDS[i] + " " + NAMES[i], ItemUpgradeHandler.isChoiceFlameName(NAMES[i]));
        }
        Assert.assertFalse(ItemUpgradeHandler.isChoiceFlameName("Powerful Rebirth Flame"));
        Assert.assertFalse(ItemUpgradeHandler.isChoiceFlameName(null));
    }

    @Test
    public void blackRollsEternalAndBurningRollsPowerful() {
        for (int i = 0; i < IDS.length; i++) {
            Map<ScrollStat, Integer> stats = Map.of(ScrollStat.createType, CREATE_TYPE[i]);
            Assert.assertEquals("" + IDS[i], NAMES[i].contains("Black"), ItemUpgradeHandler.isEternalFlame(stats));
        }
        Assert.assertTrue(ItemUpgradeHandler.isEternalFlame(Map.of(ScrollStat.createType, 21))); // Abyssal 2048760
        Assert.assertFalse(ItemUpgradeHandler.isEternalFlame(Map.of()));
    }
}
