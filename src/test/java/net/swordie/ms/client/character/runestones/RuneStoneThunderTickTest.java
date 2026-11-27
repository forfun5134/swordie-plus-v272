package net.swordie.ms.client.character.runestones;

import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.SkillData;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Rune of Thunder strikes every 5 s (Skill.wz 80001762 x=5000), not every 4 s. */
public class RuneStoneThunderTickTest {

    @Test
    public void tickIsTheSkillDataXAndFallsBackToFiveSeconds() {
        assertEquals(5000, RuneStone.thunderAttackDelayMs(5000));
        assertEquals(7000, RuneStone.thunderAttackDelayMs(7000));
        assertEquals(5000, RuneStone.thunderAttackDelayMs(0));
    }

    @Test
    public void skillDataGivesFiveSeconds() {
        SkillInfo si = SkillData.getSkillInfoById(80001762);
        Assume.assumeNotNull(si);
        assertEquals(5000, RuneStone.thunderAttackDelayMs(si.getValue(SkillStat.x, 1)));
    }
}
