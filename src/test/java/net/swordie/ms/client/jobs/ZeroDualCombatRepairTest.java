package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A Zero owns one Dual Combat (the one with the right-click lock); the hidden one is taken back at login. */
public class ZeroDualCombatRepairTest {

    @Test
    public void hiddenDualCombatIsRemovedThroughTheSkillPacketPath() {
        Char chr = mock(Char.class);
        when(chr.hasSkill(Zero.DUAL_COMBAT)).thenReturn(true);
        Zero.repairDualCombat(chr);
        verify(chr).removeSkillAndSendPacket(Zero.DUAL_COMBAT);
        verify(chr, never()).removeSkillAndSendPacket(Zero.DUAL_COMBAT_2);
    }

    @Test
    public void aZeroWithoutItIsLeftAlone() {
        Char chr = mock(Char.class);
        when(chr.hasSkill(Zero.DUAL_COMBAT_2)).thenReturn(true);
        Zero.repairDualCombat(chr);
        verify(chr, never()).removeSkillAndSendPacket(Zero.DUAL_COMBAT);
    }
}
