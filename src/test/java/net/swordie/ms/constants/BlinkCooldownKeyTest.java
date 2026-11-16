package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.Job;
import org.junit.Assert;
import org.junit.Test;

public class BlinkCooldownKeyTest {

    @Test
    public void floatingBlinkPaysBlinksCooldown() {
        Assert.assertEquals(Job.BLINK, SkillConstants.getCorrectCooltimeSkillID(Job.BLINK_FLOAT));
        Assert.assertEquals(Job.BLINK, SkillConstants.getCorrectCooltimeSkillID(Job.BLINK));
    }
}
