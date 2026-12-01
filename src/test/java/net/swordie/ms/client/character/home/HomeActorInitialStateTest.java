package net.swordie.ms.client.character.home;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Byte-level regression for the documented v271 housing wstr16 serialization. */
public class HomeActorInitialStateTest {

    @Test
    public void wideNameUsesCompactLengthAndUtf16Le() {
        OutPacket out = new OutPacket();
        HomeActors.encodeWideShortString(out, "Home");
        InPacket in = new InPacket(out.getData());
        try {
            assertEquals(4, in.decodeCompactInt());
            assertEquals('H', in.decodeUShort());
            assertEquals('o', in.decodeUShort());
            assertEquals('m', in.decodeUShort());
            assertEquals('e', in.decodeUShort());
            assertEquals(0, in.getUnreadAmount());
        } finally {
            in.release();
        }
    }

    @Test
    public void wideNameDoesNotTruncateAUnicodeCodeUnitIntoBytes() {
        OutPacket out = new OutPacket();
        HomeActors.encodeWideShortString(out, "집");
        InPacket in = new InPacket(out.getData());
        try {
            assertEquals(1, in.decodeCompactInt());
            assertEquals((int) '집', in.decodeUShort());
            assertEquals(0, in.getUnreadAmount());
        } finally {
            in.release();
        }
    }

    @Test
    public void wideNameHonorsFifteenCodeUnitLimit() {
        OutPacket out = new OutPacket();
        HomeActors.encodeWideShortString(out, "12345678901234567890");
        InPacket in = new InPacket(out.getData());
        try {
            assertEquals(15, in.decodeCompactInt());
            for (char c : "123456789012345".toCharArray()) {
                assertEquals((int) c, in.decodeUShort());
            }
            assertEquals(0, in.getUnreadAmount());
        } finally {
            in.release();
        }
    }
}
