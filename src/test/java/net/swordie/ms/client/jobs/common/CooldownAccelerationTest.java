package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Cooldown Acceleration (80004146): a listed skill's cooldown loses the Origin's cast time while the stat is up. */
public class CooldownAccelerationTest {

    private static final int DIVIDED_HEAVENS_CAST_MS = 7200;
    private static final int AEONIAN_RISE_COOLDOWN_MS = 180000;
    private static final int OTHER_SKILL = 161121000;

    private Char chr;
    private TemporaryStatManager tsm;

    @Before
    public void aCharacter() {
        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
    }

    private void accelerate() {
        tsm.putCharacterStatValue(CharacterTemporaryStat.OriginSkillCooltimeBuff,
                new Option(DIVIDED_HEAVENS_CAST_MS, HexaSkillHandler.COOLDOWN_ACCELERATION, 15), true);
    }

    @Test
    public void aListedSkillLosesTheCastTime() {
        accelerate();
        assertEquals(AEONIAN_RISE_COOLDOWN_MS - DIVIDED_HEAVENS_CAST_MS,
                HexaSkillHandler.accelerateCooldown(chr, Job.AEONIAN_RISE, AEONIAN_RISE_COOLDOWN_MS));
    }

    @Test
    public void otherSkillsKeepTheirCooldown() {
        accelerate();
        assertEquals(AEONIAN_RISE_COOLDOWN_MS,
                HexaSkillHandler.accelerateCooldown(chr, OTHER_SKILL, AEONIAN_RISE_COOLDOWN_MS));
    }

    @Test
    public void withoutTheStatNothingChanges() {
        assertEquals(AEONIAN_RISE_COOLDOWN_MS,
                HexaSkillHandler.accelerateCooldown(chr, Job.AEONIAN_RISE, AEONIAN_RISE_COOLDOWN_MS));
    }
}
