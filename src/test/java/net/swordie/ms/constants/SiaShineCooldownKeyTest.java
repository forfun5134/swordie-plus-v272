package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.shine.SiaAstelle;
import org.junit.Assert;
import org.junit.Test;

/** The boosted Shine pays Shine's cooldown. */
public class SiaShineCooldownKeyTest {

    @Test
    public void boostedShineUsesShine() {
        Assert.assertEquals(SiaAstelle.SHINE, SkillConstants.getCorrectCooltimeSkillID(SiaAstelle.HEXA_SHINE));
    }

    @Test
    public void shineKeepsItsOwnKey() {
        Assert.assertEquals(SiaAstelle.SHINE, SkillConstants.getCorrectCooltimeSkillID(SiaAstelle.SHINE));
    }
}
