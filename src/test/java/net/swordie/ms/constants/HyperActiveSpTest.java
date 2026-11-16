package net.swordie.ms.constants;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HyperActiveSpTest {

    @Test
    public void theTotalAtALevelIsThePointsOfEveryLevelUpToIt() {
        int sum = 0;
        for (int level = 1; level <= GameConstants.MAX_CHAR_LEVEL; level++) {
            sum += SkillConstants.getHyperActiveSkillSpByLv(level);
            assertEquals("level " + level, sum, SkillConstants.getTotalActiveHyperSpByLevel((short) level));
        }
        assertEquals(3, sum);
    }
}
