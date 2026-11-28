package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Test;

/** Combo Orb max from Skill.wz x: Advanced Combo 5 + d(lv/6), Combo Synergy and Combo Attack 5; the counter is orbs + 1. */
public class HeroComboMaxTest {

    @Test
    public void counterIsOrbsPlusOne() {
        Assert.assertEquals(6, Hero.maxComboCount(5));
        Assert.assertEquals(11, Hero.maxComboCount(10));
        Assert.assertEquals(0, Hero.maxComboCount(0));
    }

    @Test
    public void advancedComboMaxGrowsWithLevel() {
        GameDataAssume.skills();
        Assert.assertEquals(5, SkillData.getSkillInfoById(Hero.ADVANCED_COMBO).getValue(SkillStat.x, 1));
        Assert.assertEquals(6, SkillData.getSkillInfoById(Hero.ADVANCED_COMBO).getValue(SkillStat.x, 6));
        Assert.assertEquals(10, SkillData.getSkillInfoById(Hero.ADVANCED_COMBO).getValue(SkillStat.x, 30));
        Assert.assertEquals(5, SkillData.getSkillInfoById(Hero.COMBO_SYNERGY).getValue(SkillStat.x, 1));
        Assert.assertEquals(5, SkillData.getSkillInfoById(Hero.COMBO_ATTACK).getValue(SkillStat.x, 1));
    }
}
