package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class BlazingExtinctionCooldownTest {

    @Test
    public void theThrowStartsTheSkillAndTheFoxCooldowns() {
        List<Integer> keys = SkillCooldownStart.started(BlazeWizard.BLAZING_EXTINCTION, SkillCooldownStart.Trigger.grenade)
                .stream().map(SkillCooldownStart.Rule::key).sorted().toList();
        assertEquals(List.of(BlazeWizard.BLAZING_EXTINCTION, BlazeWizard.BLAZING_EXTINCTION_FOX), keys);
    }
}
