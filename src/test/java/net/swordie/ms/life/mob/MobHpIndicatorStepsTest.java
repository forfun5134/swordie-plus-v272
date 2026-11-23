package net.swordie.ms.life.mob;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * MOB_HP_INDICATOR counts in the template's Mob.wz info/hpNoticePerNum. A Mu Lung Dojo boss (1000) sent in whole
 * percents showed 98% as 9.8%: its bar fell to about 10% on the first hit. From knightranger (MR !21)
 */
public class MobHpIndicatorStepsTest {

    @Test
    public void dojoBossesCountInThousandths() {
        assertEquals(1000, Mob.hpIndicatorSteps(9305600));
        assertEquals(1000, Mob.hpIndicatorSteps(9305610));
    }

    @Test
    public void theBossesAlreadyListedKeepTheirSteps() {
        assertEquals(10000, Mob.hpIndicatorSteps(8880410)); // Verus Hilla
        assertEquals(1000, Mob.hpIndicatorSteps(8880500)); // Black Mage phase 1 knight
    }

    @Test
    public void otherMobsCountInWholePercents() {
        assertEquals(100, Mob.hpIndicatorSteps(100100)); // Snail
    }
}
