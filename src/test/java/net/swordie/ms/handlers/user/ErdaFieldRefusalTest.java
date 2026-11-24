package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** Erda Fountain cast on a Mu Lung Dojo floor (GMS v271/v272 patch notes): refused before it is paid for, and unlocked. */
public class ErdaFieldRefusalTest {
    private static final int DOJO_FLOOR = 925070100;

    @Test
    public void erdaFountainInTheDojoIsRefusedAndUnlocked() {
        Field dojo = mock(Field.class);
        when(dojo.getId()).thenReturn(DOJO_FLOOR);
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(dojo);
        assertFalse(SkillHandler.useSkill(mock(Client.class), chr, null, Job.ERDA_FOUNTAIN, 1, new SkillUseInfo()));
        verify(chr, never()).payForSkill(anyInt(), anyInt(), any(), any(), any());

        Char answered = spy(new Char());
        SkillHandler.answerCast(answered, Job.ERDA_FOUNTAIN, false);
        ArgumentCaptor<OutPacket> packets = ArgumentCaptor.forClass(OutPacket.class);
        verify(answered, atLeast(0)).write(packets.capture());
        assertEquals(1, packets.getAllValues().size());
        assertEquals((int) OutHeader.EXCL_REQUEST.getValue(), packets.getAllValues().get(0).getHeader());
    }
}
