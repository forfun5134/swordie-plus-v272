package net.swordie.ms.life.movement;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class MovementInfoDecodeTest {

    private static OutPacket path(int keyPadState, int keyPadBytes) {
        OutPacket out = new OutPacket();
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeShort(0);
        out.encodeShort(0);
        out.encodeShort(0);
        out.encodeShort(0);
        out.encodeShort(0);
        out.encodeByte(keyPadState);
        out.encodeArr(new byte[keyPadBytes]);
        return out;
    }

    @Test
    public void keyPadCountAbove127IsReadAsUnsigned() {
        InPacket in = new InPacket(path(0xFF, 128).getData());
        new MovementInfo(in);
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void keyPadCountLongerThanThePacketIsRefused() {
        assertThrows(IndexOutOfBoundsException.class, () -> new MovementInfo(new InPacket(path(0xFF, 3).getData())));
    }
}
