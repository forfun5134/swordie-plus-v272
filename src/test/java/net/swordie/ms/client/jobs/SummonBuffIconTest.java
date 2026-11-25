package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.keys.FuncKeyRules;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import org.junit.Assert;
import org.junit.Test;

/** Burning Soul Blade has a summon time and GMS shows its buff icon, though its data has no showSummonedBuffIcon. */
public class SummonBuffIconTest {

    @Test
    public void burningSoulBladeShowsTheIconWithoutTheDataFlag() {
        SkillInfo si = new SkillInfo();
        Assert.assertTrue(SkillBuffs.showsSummonBuffIcon(si, Hero.BURNING_SOUL_BLADE));
        Assert.assertTrue(SkillBuffs.showsSummonBuffIcon(si, Hero.BURNING_SOUL_BLADE_STATIONARY));
    }

    @Test
    public void otherSummonsNeedTheDataFlag() {
        SkillInfo si = new SkillInfo();
        Assert.assertFalse(SkillBuffs.showsSummonBuffIcon(si, Hero.SWORD_ILLUSION));
        si.addKeyFlag(FuncKeyRules.SUMMON_BUFF_ICON);
        Assert.assertTrue(SkillBuffs.showsSummonBuffIcon(si, Hero.SWORD_ILLUSION));
        Assert.assertFalse(SkillBuffs.showsSummonBuffIcon(null, Hero.BURNING_SOUL_BLADE));
    }
}
