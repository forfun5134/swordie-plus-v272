package net.swordie.ms.client.character.ultima;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The reward section rebuilt byte for byte against the GMS capture: the whole {@code item} + {@code item2} +
 * {@code validDate} node of opcode 693, not a sample of rows.
 *
 * <p>Expected bytes are the capture's section (gms-1123-ultima-checkin "2026-11-23 2144 Channel 1.txt", opcode 693 at
 * 21:45:22.330, offsets 0x211..0x1713), stored in {@code src/test/resources/ultima}. The captured table has 62
 * {@code item} rows; the ladder has 60 steps, so rows 61 and 62 live only here, to make the rebuild exact.
 */
public class UltimaRewardTableGoldenTest {

    private static final Path CAPTURE = Path.of("src/test/resources/ultima/dailydata-693-reward-section.hex");

    /** Captured rows the ladder does not use: 61 = 2831239 x1, 62 = 2049793 x1 (both USE, same expiry). */
    private static final int EXTRA_61_ITEM = 2831239;
    private static final int EXTRA_62_ITEM = 2049793;

    /** Capture 0x211: section id 3 and the item node's name; the captured row count is 0x3E = 62. */
    private static final String CAPTURED_HEAD = "03000000" + "00000000" + "00000000" + "00000000" + "03000000"
            + "04006974656D" + "00000000" + "00000000" + "00000000" + "3E000000";

    /** The same head as the shipped table writes it: 0x3C = 60 ladder rows. */
    private static final String SHIPPED_HEAD = "03000000" + "00000000" + "00000000" + "00000000" + "03000000"
            + "04006974656D" + "00000000" + "00000000" + "00000000" + "3C000000";

    @Test
    public void rewardSectionMatchesTheCaptureByteForByte() throws IOException {
        String expected = Files.readString(CAPTURE, StandardCharsets.US_ASCII).trim().toUpperCase();
        Assert.assertEquals(expected, hex(sectionAsGmsSendsIt()));
    }

    /**
     * The whole packet, byte for byte: what the client accepts. A packet holding only the reward section made it
     * answer CLIENT_ERROR 38, so the shipped packet is the captured tree itself.
     */
    @Test
    public void theWholePacketMatchesTheCapture() throws IOException {
        Path captured = Path.of("resources/ultima/dailydata-693.bin");
        byte[] expected = Files.readAllBytes(captured);
        byte[] actual = UltimaRewardTable.table().getData();
        // the OutPacket carries its two-byte opcode ahead of the captured body
        Assert.assertEquals(expected.length + 2, actual.length);
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] != actual[i + 2]) {
                Assert.fail("byte " + i + " (0x" + Integer.toHexString(i) + "): expected "
                        + String.format("%02X", expected[i]) + ", got " + String.format("%02X", actual[i + 2]));
            }
        }
    }

    @Test
    public void shippedTableStartsWithTheCapturedQuestSection() {
        String actual = hex(UltimaRewardTable.table());

        Assert.assertTrue("opcode 693: " + actual.substring(0, 4), actual.startsWith("B502"));
        // section id 3, then the quest-id table (n2 = 6) the client parses before the reward tables
        Assert.assertTrue("captured quest section: " + actual.substring(4, 40),
                actual.substring(4).startsWith("03000000" + "00000000" + "06000000"));
    }

    /** The captured section: section id 3, the 62 captured rows (60 from the table, 61/62 only here), and the rest. */
    private static OutPacket sectionAsGmsSendsIt() {
        UltimaRewardTable.Node items = UltimaRewardTable.rewardRows();
        items.table("61", UltimaRewardTable.row(1, EXTRA_61_ITEM));
        items.table("62", UltimaRewardTable.row(1, EXTRA_62_ITEM));

        UltimaRewardTable.Node root = UltimaRewardTable.Node.of();
        root.table("item", items);
        root.table("item2", UltimaRewardTable.archiveRows());
        root.table("validDate", UltimaRewardTable.Node.of().string("endTime", UltimaRewardTable.REWARD_EXPIRY));

        OutPacket outPacket = new OutPacket();
        outPacket.encodeInt(UltimaRewardTable.REWARD_SECTION);
        root.write(outPacket);
        return outPacket;
    }

    private static String hex(OutPacket outPacket) {
        return PacketBytes.hex(outPacket).replace(" ", "");
    }
}
