package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

public class ResetRuneStoneActionLayoutTest {

    @Test
    public void carriesTheHeaderAloneBecauseTheClientReaderDecodesNothing() {
        PacketBytes.assertBytes("6C05", FieldPacket.resetRuneStoneAction());
    }
}
