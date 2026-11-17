package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import org.junit.Assert;
import org.junit.Test;

/** An Ice/Lightning HEXA skill pays the cooldown of the skill whose changeSkill names it. */
public class IceLightningCooldownKeyTest {

    @Test
    public void hexaFrozenOrbUsesFrozenOrb() {
        Assert.assertEquals(IceLightning.FROZEN_ORB, SkillConstants.getCorrectCooltimeSkillID(IceLightning.HEXA_FROZEN_ORB));
    }

    @Test
    public void hexaLightningOrbUsesLightningOrb() {
        Assert.assertEquals(IceLightning.LIGHTNING_ORB, SkillConstants.getCorrectCooltimeSkillID(IceLightning.HEXA_LIGHTNING_ORB));
    }

    @Test
    public void hexaBlizzardStillUsesBlizzard() {
        Assert.assertEquals(IceLightning.BLIZZARD, SkillConstants.getCorrectCooltimeSkillID(IceLightning.HEXA_BLIZZARD));
    }

    @Test
    public void baseSkillsKeepTheirOwnKey() {
        Assert.assertEquals(IceLightning.FROZEN_ORB, SkillConstants.getCorrectCooltimeSkillID(IceLightning.FROZEN_ORB));
        Assert.assertEquals(IceLightning.LIGHTNING_ORB, SkillConstants.getCorrectCooltimeSkillID(IceLightning.LIGHTNING_ORB));
    }
}
