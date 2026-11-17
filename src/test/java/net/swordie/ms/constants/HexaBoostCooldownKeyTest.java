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
    private static final int HEXA_SHOGETSU_FORM = 500061081;
    private static final int SHOGETSU_FORM = 400011026;

    @Test
    public void boostedSkillsUseTheirBaseKey() {
        Assert.assertEquals(SPIRIT_UNLEASH_RADIANT_FLAME,
                SkillConstants.getCorrectCooltimeSkillID(HEXA_SPIRIT_UNLEASH_RADIANT_FLAME));
        Assert.assertEquals(LEGACY_RESTORATION, SkillConstants.getCorrectCooltimeSkillID(HEXA_LEGACY_RESTORATION));
    }

    @Test
    public void hexaShogetsuFormIsTheFormAndKeysItsCooldown() {
        Assert.assertEquals(SHOGETSU_FORM, SkillConstants.getHexaBoostBaseSkill(HEXA_SHOGETSU_FORM));
        Assert.assertEquals(SHOGETSU_FORM, SkillConstants.getCorrectCooltimeSkillID(HEXA_SHOGETSU_FORM));
    }

    @Test
    public void hexaObsidianBarrierAndElementalBarrageCastsKeyTheirBase() {
        Assert.assertEquals(400031037, SkillConstants.getCorrectCooltimeSkillID(500061018));
        Assert.assertEquals(400031038, SkillConstants.getCorrectCooltimeSkillID(500061019));
        Assert.assertEquals(400031039, SkillConstants.getCorrectCooltimeSkillID(500061020));
        Assert.assertEquals(400031040, SkillConstants.getCorrectCooltimeSkillID(500061021));
        Assert.assertEquals(400021012, SkillConstants.getCorrectCooltimeSkillID(500061041));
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
