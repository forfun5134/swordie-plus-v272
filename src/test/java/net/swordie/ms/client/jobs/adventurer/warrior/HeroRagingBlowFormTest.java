package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.skills.Option;
import org.junit.Assert;
import org.junit.Test;

/**
 * The 272 client picks the Raging Blow form itself (0x145af3c4c): 1121008 turns into 1120017 once ComboCounter's
 * y + 1 <= n. GMS (2234, remote Hero 13038036): counter 1 cast 1121008 seven times
 * (-10), counter 11 after Cry Valhalla cast 1120017 (-18), Advanced Combo 30 (10 orbs).
 */
public class HeroRagingBlowFormTest {

    private static final int FULL_ORBS = 10;

    private static int clientForm(Option counter) {
        return (counter.yOption & 0xffff) + 1 <= counter.nOption ? Hero.RAGING_BLOW_2 : Hero.RAGING_BLOW;
    }

    @Test
    public void lowOrbsCastTheRegularForm() {
        Assert.assertEquals(Hero.RAGING_BLOW, clientForm(Hero.comboCounterOption(1, FULL_ORBS, 0)));
        Assert.assertEquals(Hero.RAGING_BLOW, clientForm(Hero.comboCounterOption(2, FULL_ORBS, 0)));
        Assert.assertEquals(Hero.RAGING_BLOW, clientForm(Hero.comboCounterOption(FULL_ORBS, FULL_ORBS, 0)));
    }

    @Test
    public void fullOrbsCastTheEnhancedForm() {
        Assert.assertEquals(Hero.RAGING_BLOW_2, clientForm(Hero.comboCounterOption(Hero.maxComboCount(FULL_ORBS), FULL_ORBS, 0)));
    }

    @Test
    public void counterCarriesTheOrbMaxAndTheEffectFlag() {
        Option o = Hero.comboCounterOption(3, 7, 1);
        Assert.assertEquals(3, o.nOption);
        Assert.assertEquals(Hero.COMBO_ATTACK, o.rOption);
        Assert.assertEquals(1, o.xOption);
        Assert.assertEquals(7, o.yOption);
    }
}
