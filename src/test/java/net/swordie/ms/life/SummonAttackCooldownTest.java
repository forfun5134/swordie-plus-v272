package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Elemental Fury starts its cooldown with the first packet of a cast and the rest of that cast finds it running. */
public class SummonAttackCooldownTest {

    private static Char fighter(boolean onCooldown) {
        Char chr = mock(Char.class);
        when(chr.hasSkill(FirePoison.ELEMENTAL_FURY)).thenReturn(true);
        when(chr.getSkillLevel(FirePoison.ELEMENTAL_FURY)).thenReturn(30);
        when(chr.hasSkillOnCooldown(FirePoison.ELEMENTAL_FURY)).thenReturn(onCooldown);
        return chr;
    }

    @Test
    public void firstPacketStartsTheCooldown() {
        Char chr = fighter(false);
        Summon.startAttackCooldown(chr, FirePoison.ELEMENTAL_FURY);
        verify(chr).setSkillCooldown(FirePoison.ELEMENTAL_FURY, 30);
    }

    @Test
    public void laterPacketsOfTheCastKeepIt() {
        Char chr = fighter(true);
        Summon.startAttackCooldown(chr, FirePoison.ELEMENTAL_FURY);
        verify(chr, never()).setSkillCooldown(anyInt(), anyInt());
    }

    @Test
    public void otherSummonAttacksAreLeftAlone() {
        Char chr = fighter(false);
        Summon.startAttackCooldown(chr, FirePoison.IFRIT);
        verify(chr, never()).setSkillCooldown(anyInt(), anyInt());
    }
}
