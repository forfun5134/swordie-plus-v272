package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Every Chaos Vellum stalactite drop comes with a screen shake in the same moment: CREATE_FALLING_CATCHER DropStone
 * then FIELD_EFFECT Tremble, every time in two GMS fights (24 of 24 in v272, 113 of 113 in 271).
 */
public class VellumRockTrembleTest {

    private static final String GMS_TREMBLE = "2F 03 01 01 00 00 00 00 1E 00";

    @Test
    public void rockDropShakesTheScreen() {
        Field field = mock(Field.class);
        Char chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(965, 443));
        when(field.getChars()).thenReturn(List.of(chr));

        new VellumInstanceHelper().spawnChaosRocks(field);

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, times(2)).broadcastPacket(sent.capture());
        assertEquals(OutHeader.CREATE_FALLING_CATCHER.getValue(), sent.getAllValues().get(0).getHeader());
        assertBytes(GMS_TREMBLE, sent.getAllValues().get(1));
    }
}
