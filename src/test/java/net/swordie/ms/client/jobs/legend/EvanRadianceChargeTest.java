package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What each landed attack adds to Elemental Radiance, in the order of one GMS circle (Evan 5th Job Skills.txt 20:48:53-20:49:05). */
public class EvanRadianceChargeTest {

    private static final int ELEMENTAL_CHARGE = 3;
    private static final int DRAGON_FLASH = 22110023;
    private static final int THUNDER_CIRCLE = 22141011;
    private static final int THUNDER_FLASH = 22140023;
    private static final int THUNDER_FLASH_HIT = 22140024;
    private static final int ADVANCED_DRAGON_SPARK = 22110021;
    private static final int MANA_BURST_IV = 22170060;
    private static final int MANA_BURST_IV_SECOND = 22170061;
    private static final int THUNDER_FLASH_PLAIN = 22140022;
    private static final int ENHANCED_MAGIC_DEBRIS = 22170070;

    private static SkillInfo radiance() {
        SkillInfo si = new SkillInfo();
        si.putSkillList(1, List.of(400021000));
        si.putSkillList(2, List.of(22111011, 22110025, THUNDER_CIRCLE, THUNDER_FLASH, THUNDER_FLASH_HIT));
        si.putSkillList(3, List.of(MANA_BURST_IV_SECOND, ADVANCED_DRAGON_SPARK, 22000015));
        return si;
    }

    @Test
    public void elementalSkillsChargeOncePerCircleAndOtherAttacksOne() {
        SkillInfo si = radiance();
        Set<Integer> landed = new HashSet<>();
        int[][] attacks = {
                {DRAGON_FLASH, 1},
                {THUNDER_CIRCLE, ELEMENTAL_CHARGE},
                {ADVANCED_DRAGON_SPARK, 0},
                {THUNDER_FLASH, ELEMENTAL_CHARGE},
                {MANA_BURST_IV, 1},
                {MANA_BURST_IV_SECOND, 0},
                {THUNDER_FLASH, Evan.RADIANCE_NO_ORBS},
                {THUNDER_FLASH_PLAIN, 1},
                {THUNDER_CIRCLE, Evan.RADIANCE_NO_ORBS},
                {THUNDER_FLASH_HIT, ELEMENTAL_CHARGE},
                {THUNDER_FLASH_HIT, Evan.RADIANCE_NO_ORBS},
                {ENHANCED_MAGIC_DEBRIS, 1},
        };
        for (int[] attack : attacks) {
            Assert.assertEquals("skill " + attack[0], attack[1],
                    Evan.radianceCharge(si, attack[0], ELEMENTAL_CHARGE, landed));
        }
    }

    @Test
    public void aNewCircleChargesElementalSkillsAgain() {
        SkillInfo si = radiance();
        Set<Integer> landed = new HashSet<>();
        Assert.assertEquals(ELEMENTAL_CHARGE, Evan.radianceCharge(si, THUNDER_CIRCLE, ELEMENTAL_CHARGE, landed));
        landed.clear();
        Assert.assertEquals(ELEMENTAL_CHARGE, Evan.radianceCharge(si, THUNDER_CIRCLE, ELEMENTAL_CHARGE, landed));
    }
}
