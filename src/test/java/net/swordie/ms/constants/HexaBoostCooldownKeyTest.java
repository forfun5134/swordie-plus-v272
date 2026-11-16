package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.Job;
import org.junit.Assert;
import org.junit.Test;

/** A HEXA-boosted 5th job skill is on the cooldown of the skill it replaces, as the client keys it. */
public class HexaBoostCooldownKeyTest {

    private static final int HEXA_SPIRIT_UNLEASH_RADIANT_FLAME = 500061069;
    private static final int SPIRIT_UNLEASH_RADIANT_FLAME = 400021054;
    private static final int HEXA_LEGACY_RESTORATION = 500061065;
    private static final int LEGACY_RESTORATION = 400011109;

    @Test
    public void boostedSkillsUseTheirBaseKey() {
        Assert.assertEquals(SPIRIT_UNLEASH_RADIANT_FLAME,
                SkillConstants.getCorrectCooltimeSkillID(HEXA_SPIRIT_UNLEASH_RADIANT_FLAME));
        Assert.assertEquals(LEGACY_RESTORATION, SkillConstants.getCorrectCooltimeSkillID(HEXA_LEGACY_RESTORATION));
    }

    @Test
    public void everyHexaConversionOverdriveUsesTheBaseKey() {
        for (int id = Job.HEXA_CONVERSION_OVERDRIVE_1; id <= 500001118; id++) {
            Assert.assertEquals(Job.CONVERSION_OVERDRIVE, SkillConstants.getCorrectCooltimeSkillID(id));
        }
    }

    @Test
    public void baseSkillsKeepTheirOwnKey() {
        Assert.assertEquals(LEGACY_RESTORATION, SkillConstants.getCorrectCooltimeSkillID(LEGACY_RESTORATION));
        Assert.assertEquals(Job.CONVERSION_OVERDRIVE, SkillConstants.getCorrectCooltimeSkillID(Job.CONVERSION_OVERDRIVE));
    }
}
