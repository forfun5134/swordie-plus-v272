package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import org.junit.Assert;
import org.junit.Test;

/** The Black Mage fight ends with the Genesis Crux in Beyond Existence; the notice names the Black Mage and its mode. */
public class BossFirstClearBlackMageTest {

    private static final int TREASURE_MAP = 4;

    @Test
    public void theGenesisCruxClearIsTheBlackMageOfItsMode() {
        for (int mode = 0; mode < BossConstants.BLACK_MAGE_MODE_NAMES.length; mode++) {
            int field = BossConstants.BLACK_MAGE_FIELDS[mode][TREASURE_MAP];
            var boss = BossFirstClearModule.getBoss(BossConstants.BLACK_MAGE_GENESIS_CRUX, field);
            Assert.assertEquals("Black Mage (" + BossConstants.BLACK_MAGE_MODE_NAMES[mode] + ")", boss.display());
        }
    }

    @Test
    public void theLastPhaseCountsAsTheSameClear() {
        int hardPhase4 = BossConstants.BLACK_MAGE_FIELDS[0][3];
        Assert.assertEquals(BossFirstClearModule.getBoss(BossConstants.BLACK_MAGE_GENESIS_CRUX, BossConstants.BLACK_MAGE_FIELDS[0][TREASURE_MAP]),
                BossFirstClearModule.getBoss(BossConstants.BLACK_MAGE_P4, hardPhase4));
    }
}
