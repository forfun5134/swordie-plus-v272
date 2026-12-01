package net.swordie.ms.connection;

import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OutPacketShapeTest {

    @Test
    public void eachEncodeCallIsOneTokenAndNestedCallsAreNot() {
        OutPacket out = new OutPacket(5).recordShape();
        out.encodeByte(1);
        out.encodeInt(2);
        out.encodeString("ab");
        out.encodePosition(new Position(3, 4));
        out.encodeLong(5L);
        out.encodeArr(new byte[3]);
        out.encodeDouble(1.5);
        out.encodeString("xy", 13);
        out.encodeCompactInt(300);
        out.encodeByte(true);
        assertEquals("14S228A3;dA13;c1", out.takeShape());
        assertNull(out.takeShape());
    }

    @Test
    public void noShapeUnlessAsked() {
        OutPacket out = new OutPacket(5);
        out.encodeInt(1);
        assertNull(out.takeShape());
    }
}
