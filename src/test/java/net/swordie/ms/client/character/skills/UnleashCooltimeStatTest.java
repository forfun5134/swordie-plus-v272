package net.swordie.ms.client.character.skills;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UnleashCooltimeStatTest {

    /** Skill.wz common unleashCooltime (Kinesis's Ultimates: 2, 10 or 5 sec under Breakthrough) is read as a stat. */
    @Test
    public void unleashCooltimeIsASkillStat() {
        assertEquals(SkillStat.unleashCooltime, SkillStat.getSkillStatByString("unleashCooltime"));
    }

    /** skills.dat keeps a stat by its place in the enum: a new one goes last so the dats built before still read. */
    @Test
    public void theNewStatComesLast() {
        SkillStat[] all = SkillStat.values();
        assertEquals(SkillStat.unleashCooltime, all[all.length - 1]);
    }
}
