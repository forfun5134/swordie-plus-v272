package net.swordie.ms.connection;

import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** Encode then decode gives the value back for every primitive and shared encoder; reading past the end throws. */
public class PacketRoundTripTest {

    private static final int ROUNDS = Integer.getInteger("fuzz.iterations", 2000);
    private static final long SEED = 271L;
    private static final long ONE_HOUR = 3_600_000L;
    private static final int TEXT_MAX = 300;
    private static final int COMPACT_INT_MAX_BYTES = 5;

    private static InPacket read(OutPacket out) {
        return new InPacket(out.getData());
    }

    private static String text(Random r) {
        char[] c = new char[r.nextInt(TEXT_MAX)];
        for (int i = 0; i < c.length; i++) {
            c[i] = ClientText.decode((byte) r.nextInt(256));
        }
        return new String(c);
    }

    private static void assertRect(Rect expected, Rect actual) {
        assertEquals(expected.getLeft(), actual.getLeft());
        assertEquals(expected.getTop(), actual.getTop());
        assertEquals(expected.getRight(), actual.getRight());
        assertEquals(expected.getBottom(), actual.getBottom());
    }

    @Test
    public void primitivesRoundTrip() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            byte b = (byte) r.nextInt();
            short s = (short) r.nextInt();
            int n = r.nextInt();
            long l = r.nextLong();
            double d = r.nextDouble() * r.nextInt();
            OutPacket out = new OutPacket();
            out.encodeByte(b);
            out.encodeShort(s);
            out.encodeInt(n);
            out.encodeLong(l);
            out.encodeDouble(d);
            out.encodeByte(n > 0);
            InPacket in = read(out);
            assertEquals(b, in.decodeByte());
            assertEquals(s, in.decodeShort());
            assertEquals(n, in.decodeInt());
            assertEquals(l, in.decodeLong());
            assertEquals(d, in.decodeDouble(), 0);
            assertEquals(n > 0 ? 1 : 0, in.decodeByte());
            assertEquals(0, in.getUnreadAmount());
        }
    }

    @Test
    public void unsignedReadsMatchTheBits() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            int b = r.nextInt(256);
            int s = r.nextInt(65536);
            OutPacket out = new OutPacket();
            out.encodeByte(b);
            out.encodeShort(s);
            InPacket in = read(out);
            assertEquals(b, in.decodeUByte());
            assertEquals(s, in.decodeUShort());
        }
    }

    @Test
    public void stringsRoundTrip() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            String s = text(r);
            OutPacket out = new OutPacket();
            out.encodeString(s);
            InPacket in = read(out);
            assertEquals(s, in.decodeString());
            assertEquals(0, in.getUnreadAmount());
        }
    }

    @Test
    public void paddedStringsKeepTheirText() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            String s = text(r);
            int len = s.length() + r.nextInt(20);
            OutPacket out = new OutPacket();
            out.encodeString(s, len);
            String back = read(out).decodeString(len);
            assertEquals(len, back.length());
            assertEquals(s, back.substring(0, s.length()));
        }
    }

    @Test
    public void compactIntsRoundTrip() {
        Random r = new Random(SEED);
        int[] edges = {0, 1, -1, 63, 64, -64, -65, Integer.MAX_VALUE, Integer.MIN_VALUE};
        for (int i = 0; i < ROUNDS + edges.length; i++) {
            int v = i < edges.length ? edges[i] : r.nextInt() >> r.nextInt(32);
            OutPacket out = new OutPacket();
            out.encodeCompactInt(v);
            InPacket in = read(out);
            assertEquals(v, in.decodeCompactInt());
            assertEquals(0, in.getUnreadAmount());
        }
    }

    @Test
    public void compactIntStopsAtTheEndAndAtFiveBytes() {
        InPacket open = new InPacket(new byte[]{(byte) 0xFF, (byte) 0xFF});
        open.decodeCompactInt();
        assertEquals(0, open.getUnreadAmount());
        byte[] all = new byte[64];
        Arrays.fill(all, (byte) 0xFF);
        InPacket endless = new InPacket(all);
        endless.decodeCompactInt();
        assertEquals(all.length - COMPACT_INT_MAX_BYTES, endless.getUnreadAmount());
        assertEquals(0, new InPacket(new byte[0]).decodeCompactInt());
    }

    @Test
    public void positionsAndRectsRoundTrip() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            Position p = new Position((short) r.nextInt(), (short) r.nextInt());
            Position q = new Position(r.nextInt(), r.nextInt());
            Rect rs = new Rect((short) r.nextInt(), (short) r.nextInt(), (short) r.nextInt(), (short) r.nextInt());
            Rect ri = new Rect(r.nextInt(), r.nextInt(), r.nextInt(), r.nextInt());
            OutPacket out = new OutPacket();
            out.encodePosition(p);
            out.encodePositionInt(q);
            out.encodeRectShort(rs);
            out.encodeRectInt(ri);
            InPacket in = read(out);
            assertEquals(p, in.decodePosition());
            assertEquals(q, in.decodePositionInt());
            assertRect(rs, in.decodeShortRect());
            assertRect(ri, in.decodeIntRect());
            assertEquals(0, in.getUnreadAmount());
        }
    }

    @Test
    public void fileTimesRoundTripWithinADstFold() {
        Random r = new Random(SEED);
        long from = 946_684_800_000L;
        long span = 40L * 365 * 24 * ONE_HOUR;
        for (int i = 0; i < ROUNDS; i++) {
            long millis = from + (long) (r.nextDouble() * span);
            OutPacket out = new OutPacket();
            out.encodeFT(FileTime.fromEpochMillis(millis));
            long back = read(out).decodeFT().toMillis();
            assertTrue(millis + " came back as " + back, Math.abs(back - millis) <= ONE_HOUR);
        }
    }

    @Test
    public void readingPastTheEndThrowsEveryTime() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            byte[] data = new byte[r.nextInt(8)];
            r.nextBytes(data);
            InPacket in = new InPacket(data);
            in.skip(data.length);
            assertThrows(IndexOutOfBoundsException.class, in::decodeByte);
            assertThrows(IndexOutOfBoundsException.class, in::decodeShort);
            assertThrows(IndexOutOfBoundsException.class, in::decodeInt);
            assertThrows(IndexOutOfBoundsException.class, in::decodeLong);
            assertThrows(IndexOutOfBoundsException.class, in::decodeString);
            assertThrows(IndexOutOfBoundsException.class, in::decodePositionInt);
            assertThrows(IndexOutOfBoundsException.class, in::decodeFT);
        }
    }

    @Test
    public void truncatedPacketsNeverReadPastTheirEnd() {
        Random r = new Random(SEED);
        for (int i = 0; i < ROUNDS; i++) {
            OutPacket out = new OutPacket();
            out.encodeInt(r.nextInt());
            out.encodeLong(r.nextLong());
            out.encodeString(text(r));
            byte[] full = out.getData();
            int cut = r.nextInt(full.length);
            InPacket in = new InPacket(Arrays.copyOf(full, cut));
            if (cut < full.length) {
                assertThrows(IndexOutOfBoundsException.class, () -> {
                    in.decodeInt();
                    in.decodeLong();
                    in.decodeString();
                });
            }
        }
    }

    @Test
    public void lengthsLargerThanThePacketAreRefused() {
        int[] lengths = {-1, Integer.MIN_VALUE, 1, 1_000_000, Integer.MAX_VALUE};
        for (int len : lengths) {
            assertThrows(IndexOutOfBoundsException.class, () -> new InPacket(new byte[0]).decodeArr(len));
            assertThrows(IndexOutOfBoundsException.class, () -> new InPacket(new byte[0]).decodeString(len));
        }
        OutPacket out = new OutPacket();
        out.encodeShort(Short.MAX_VALUE);
        assertThrows(IndexOutOfBoundsException.class, () -> read(out).decodeString());
    }

    @Test
    public void encryptedDataRefusesASizeBeyondThePacket() {
        OutPacket out = new OutPacket();
        out.encodeInt(7);
        out.encodeInt(Integer.MAX_VALUE);
        assertThrows(IndexOutOfBoundsException.class, () -> read(out).decodeEncryptedData());
    }
}
