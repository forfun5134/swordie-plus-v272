package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import org.junit.Assert;
import org.junit.Test;

/**
 * The Phantom's stealable rule, as the client's check decides it (docs/phantom-stealable-skills.md, v271.5
 * 0x140FFD780).
 */
public class SkillStealRuleTest {

    // Skill.wz ids: Cross Surge (psd=1), Dark Impale 1321012, Gungnir's Descent 1321013
    // (canNotStealableSkill=1), Puncture 1121015 (refused by id), Maple Warrior 1121000, a passive Hyper Skill
    // 1320043 and an active one 1321052
    private static final int CROSS_SURGE = 1311015;
    private static final int DARK_IMPALE = 1321012;
    private static final int GUNGNIRS_DESCENT = 1321013;
    private static final int PUNCTURE = 1121015;
    private static final int MAPLE_WARRIOR = 1121000;
    private static final int PASSIVE_HYPER = 1320043;
    private static final int ACTIVE_HYPER = 1321052;
    private static final int HYPER_PASSIVE = 1;

    private static SkillInfo info(int skillId) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(skillId);
        return si;
    }

    @Test
    public void passivesCanBeStolen() {
        SkillInfo crossSurge = info(CROSS_SURGE);
        crossSurge.setPsd(true);
        Assert.assertTrue(SkillStealManager.isStealable(CROSS_SURGE, crossSurge));
        Assert.assertTrue(SkillStealManager.isStealable(DARK_IMPALE, info(DARK_IMPALE)));
    }

    @Test
    public void refusedSkills() {
        SkillInfo gungnir = info(GUNGNIRS_DESCENT);
        gungnir.setCanNotStealableSkill(true);
        Assert.assertFalse(SkillStealManager.isStealable(GUNGNIRS_DESCENT, gungnir));
        Assert.assertFalse(SkillStealManager.isStealable(PUNCTURE, info(PUNCTURE)));
        Assert.assertFalse(SkillStealManager.isStealable(MAPLE_WARRIOR, info(MAPLE_WARRIOR)));
        Assert.assertFalse(SkillStealManager.isStealable(CROSS_SURGE, null));
    }

    @Test
    public void onlyActiveHyperSkills() {
        SkillInfo passive = info(PASSIVE_HYPER);
        passive.setHyper(HYPER_PASSIVE);
        SkillInfo active = info(ACTIVE_HYPER);
        active.setHyper(SkillStealManager.HYPER_ACTIVE);
        Assert.assertFalse(SkillStealManager.isStealable(PASSIVE_HYPER, passive));
        Assert.assertTrue(SkillStealManager.isStealable(ACTIVE_HYPER, active));
    }
}
