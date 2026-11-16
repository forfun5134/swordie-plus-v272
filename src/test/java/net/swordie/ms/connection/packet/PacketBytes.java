package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;

/** Golden-byte checks: a packet's bytes (opcode first, little endian) against hex text written in the test. */
public final class PacketBytes {

    private PacketBytes() {
    }

    public static String hex(OutPacket packet) {
        StringBuilder sb = new StringBuilder();
        for (byte b : packet.getData()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    /**
     * Spaces and case in the expected text don't matter. An empty expected text prints the packet's bytes (to fill a
     * new test from the current writer) and fails unless the golden.record property is set.
     */
    public static void assertBytes(String expectedHex, OutPacket packet) {
        if (expectedHex.isEmpty()) {
            System.out.println("GOLDEN " + hex(packet).replace(" ", ""));
            Assert.assertNotNull("no expected bytes", System.getProperty("golden.record"));
            return;
        }
        String expected = expectedHex.replaceAll("\s+", "").toUpperCase();
        Assert.assertEquals(expected, hex(packet).replace(" ", ""));
    }

    private static final int INDIE_CLOCK_CHARS = 16;
    private static final int CLOSING_INT_CHARS = 8;
    private static final int COUNT_CHARS = 2;

    /** The skill id and value an Indie entry starts with, as {@link #assertStatSet} takes it. */
    public static String indieEntry(int skillId, int value) {
        return String.format("%08X%08X", Integer.reverseBytes(skillId), Integer.reverseBytes(value));
    }

    /**
     * A stat set with no moving stat against GMS's, with what the skill does not decide blanked on both sides: the
     * random key and elapsed time after each given Indie entry start and the count of active stats before the closing
     * int.
     */
    public static void assertStatSet(String expectedHex, OutPacket packet, String... indieEntries) {
        Assert.assertEquals(blankStatSet(expectedHex.replaceAll("\s+", "").toUpperCase(), indieEntries),
                blankStatSet(hex(packet).replace(" ", ""), indieEntries));
    }

    private static String blankStatSet(String hex, String... indieEntries) {
        for (String entry : indieEntries) {
            hex = hex.replaceAll(entry + "[0-9A-F]{" + INDIE_CLOCK_CHARS + "}", entry + "X".repeat(INDIE_CLOCK_CHARS));
        }
        int end = hex.length() - CLOSING_INT_CHARS;
        return hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
    }
}
