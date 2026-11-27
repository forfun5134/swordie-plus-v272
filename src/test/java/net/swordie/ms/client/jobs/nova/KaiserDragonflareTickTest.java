package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.SkillData;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Dragonflare's Fire Energy comes every 240 ms (Skill.wz 400011118 subTime), not every 250 ms. */
public class KaiserDragonflareTickTest {

    @Test
    public void tickIsTheSkillDataSubTimeAndFallsBackToTheOldInterval() {
        assertEquals(240, Kaiser.dragonBlazeTickMs(240));
        assertEquals(250, Kaiser.dragonBlazeTickMs(0));
    }

    @Test
    public void skillDataGives240() {
        SkillInfo si = SkillData.getSkillInfoById(Kaiser.DRAGON_BLAZE);
        Assume.assumeNotNull(si);
        assertEquals(240, Kaiser.dragonBlazeTickMs(si.getValue(SkillStat.subTime, 1)));
    }
}
