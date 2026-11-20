package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class RemoteEffectItemGoldenTest {

    @Test
    public void activeEffectItem() {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(0xCC319B);
        when(chr.getActiveEffectItemID()).thenReturn(0x4C73F2);
        assertBytes("A704 9B31CC00 F2734C00", UserRemote.setActiveEffectItem(chr));
    }
}
