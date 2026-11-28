package net.swordie.ms.handlers.life.modules;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.loaders.SkillData;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Qiongqi 8880900 asking for 274 level 2 (Mob.wz skill 1, skillForbid 20000) through MOB_REQUEST subtype 2. Without the
 * mob skill data a request that passes every other gate stops at the data check; with it, it is answered.
 */
public class MobSkillRequestGateTest {

    private static final String NO_DATA = "not in the skill data or outside its HP range";
    private static final String BLOCKED_OR_COOLDOWN = "blocked or on cooldown";

    private Mob mob;
    private MobSkill skill;

    @Before
    public void qiongqi() {
        mob = new Mob(8880900);
        mob.setMaxHp(2100000000L);
        mob.setHp(2100000000L);
        skill = new MobSkill();
        skill.setSkillIdx(1);
        skill.setSkillID(274);
        skill.setLevel(2);
        skill.setSkillForbid(20000);
    }

    @Test
    public void aFirstRequestPassesTheDelayBlockAndCooldownGates() {
        String expected = SkillData.getMobSkillInfoByIdAndLevel(skill.getSkillID(), skill.getLevel()) == null ? NO_DATA : null;
        assertEquals(expected, MobModule.skillRequestRefusal(mob, skill));
    }

    @Test
    public void aSecondRequestInsideTheCooldownGetsNoAnswer() {
        MobModule.startRequestedSkillCooldown(mob, skill);
        assertEquals(BLOCKED_OR_COOLDOWN, MobModule.skillRequestRefusal(mob, skill));
    }

    @Test
    public void aBlockedSkillGetsNoAnswer() {
        mob.addBlockedSkill(skill);
        assertEquals(BLOCKED_OR_COOLDOWN, MobModule.skillRequestRefusal(mob, skill));
    }

    @Test
    public void aMobThatBlocksEverythingGetsNoAnswer() {
        mob.setBlockEverything(true);
        assertEquals("blocks everything", MobModule.skillRequestRefusal(mob, skill));
    }

    @Test
    public void aMobInItsSkillDelayGetsNoAnswer() {
        mob.setSkillDelay(60000);
        assertEquals("skill delay", MobModule.skillRequestRefusal(mob, skill));
    }

    @Test
    public void aSkillOutsideTheMobsListGetsNoAnswer() {
        assertEquals("not in the mob's skill list", MobModule.skillRequestRefusal(mob, null));
    }
}
