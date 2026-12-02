package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.client.jobs.shine.SiaAstelle;
import org.junit.Assert;
import org.junit.Test;

/** A Kanna HEXA enhancement pays the cooldown of the skill it replaces. */
public class KannaCooldownKeyTest {

    @Test
    public void hexaSummonsUseTheBaseSummon() {
        Assert.assertEquals(Kanna.SUMMON_ONI, SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_SUMMON_ONI));
        Assert.assertEquals(Kanna.SUMMON_TENGU, SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_SUMMON_TENGU));
        Assert.assertEquals(Kanna.SUMMON_OROCHI, SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_SUMMON_OROCHI));
    }

    @Test
    public void hexaOrdersUseTheBaseOrder() {
        Assert.assertEquals(Kanna.ORDER_SPINNING_STRIKE,
                SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_ORDER_SPINNING_STRIKE));
        Assert.assertEquals(Kanna.ORDER_SHADE_FLETCHED_ARROW,
                SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_ORDER_SHADE_FLETCHED_ARROW));
        Assert.assertEquals(Kanna.ORDER_PULVERIZING_STRIKE,
                SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_ORDER_PULVERIZING_STRIKE));
        Assert.assertEquals(Kanna.ORDER_EXECUTE, SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_ORDER_EXECUTE));
    }

    @Test
    public void hexaHeartWreckTalismanUsesHeartWreckTalisman() {
        Assert.assertEquals(Kanna.HEART_WRECK_TALISMAN,
                SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_HEART_WRECK_TALISMAN));
    }

    @Test
    public void hexaPulverizingStrikeResonanceKeepsItsOwnKey() {
        Assert.assertEquals(Kanna.HEXA_ORDER_PULVERIZING_STRIKE_2,
                SkillConstants.getCorrectCooltimeSkillID(Kanna.HEXA_ORDER_PULVERIZING_STRIKE_2));
    }

    @Test
    public void hexaTwilightBloomUsesTwilightBloom() {
        Assert.assertEquals(Job.SENGOKU_FORCE_ASSEMBLE, SkillConstants.getCorrectCooltimeSkillID(Job.HEXA_TWILIGHT_BLOOM));
        Assert.assertEquals(Job.SENGOKU_FORCE_ASSEMBLE, SkillConstants.getCorrectCooltimeSkillID(Job.HEXA_TWILIGHT_BLOOM_2));
    }

    @Test
    public void shineTreeOfStarsUsesTreeOfStars() {
        Assert.assertEquals(SiaAstelle.TREE_OF_STARS, SkillConstants.getCorrectCooltimeSkillID(SiaAstelle.SHINE_TREE_OF_STARS_A));
        Assert.assertEquals(SiaAstelle.TREE_OF_STARS, SkillConstants.getCorrectCooltimeSkillID(SiaAstelle.SHINE_TREE_OF_STARS_B));
    }

    @Test
    public void otherSkillsKeepTheirOwnKey() {
        Assert.assertEquals(Kanna.FINAL_REST, SkillConstants.getCorrectCooltimeSkillID(Kanna.FINAL_REST));
    }
}
