package net.swordie.ms.connection.packet;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * The boss window's header for bosses with plain entries: the boss, the entry count and each entry. The tables behind
 * it are the same for every boss (the Zakum and Balrog tests carry them whole).
 */
public class BossUiWindowHeaderGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int ENTRY_BYTES = 30;
    private static final int TAIL_BYTES_PER_ENTRY = 8;
    private static final int CLOSING_BYTES = 5;
    /** The window bytes outside the entries: the 9 header bytes and the tables. */
    private static final int FIXED_BYTES = 1188;

    private static byte[] hex(String text) {
        byte[] out = new byte[text.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(text.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static void assertWindow(String gmsHeader, int boss, List<BossUiPacket.Entry> entries) {
        byte[] data = BossUiPacket.open(boss, entries).getData();
        byte[] header = hex(gmsHeader);
        Assert.assertEquals(OPCODE_BYTES + (ENTRY_BYTES + TAIL_BYTES_PER_ENTRY) * entries.size() + FIXED_BYTES
                + CLOSING_BYTES, data.length);
        Assert.assertArrayEquals(header, Arrays.copyOfRange(data, OPCODE_BYTES, OPCODE_BYTES + header.length));
    }

    @Test
    public void horntailWindow() {
        assertWindow("020000000003000000000000000700000000000000000000000000000000000000000000000000010000000700"
                + "000000000000000000000000000000000000000000000000030000000700000000000000000000000000000000000000000000000000", 2, List.of(
                new BossUiPacket.Entry(0, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(1, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(3, BossUiPacket.EntryState.ENTERABLE)));
    }

    @Test
    public void ranmaruWindow() {
        assertWindow("110000000002000000010000000700000000000000000000000000000000000000000000000000020000000700"
                + "000000000000000000000000000000000000000000000000", 17, List.of(
                new BossUiPacket.Entry(1, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(2, BossUiPacket.EntryState.ENTERABLE)));
    }

    @Test
    public void pinkBeanWindow() {
        assertWindow("0B0000000002000000010000000700000000000000000000000000000000000000000000000000030000000700"
                + "000000000000000000000000000000000000000000000000", 11, List.of(
                new BossUiPacket.Entry(1, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(3, BossUiPacket.EntryState.ENTERABLE)));
    }

    @Test
    public void papulatusWindow() {
        assertWindow("160000000003000000000000000700000000000000000000000000000000000000000000000000010000000700"
                + "000000000000000000000000000000000000000000000000030000000700000000000000010700000000000000000000000000000000", 22, List.of(
                new BossUiPacket.Entry(0, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(1, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(3, BossUiPacket.EntryState.ENTERABLE, true)));
    }

    private static final int V272_ENTRY_BYTES = 30;
    private static final int V272_TAIL_BYTES = 4 + 8 * 2 + 1;

    @Test
    public void entriesAndTailFollowTheV272ClientReadOrder() {
        List<BossUiPacket.Entry> entries = List.of(
                new BossUiPacket.Entry(1, BossUiPacket.EntryState.ENTERABLE),
                new BossUiPacket.Entry(3, BossUiPacket.EntryState.ENTERABLE, true));
        byte[] data = BossUiPacket.open(11, entries).getData();
        byte[] header = hex("0B0000000002000000"
                + "01000000" + "07000000" + "00000000" + "00" + "00000000" + "00000000" + "00" + "00000000" + "00000000"
                + "03000000" + "07000000" + "00000000" + "01" + "07000000" + "00000000" + "00" + "00000000" + "00000000");
        Assert.assertEquals(OPCODE_BYTES + V272_ENTRY_BYTES * entries.size() + FIXED_BYTES + V272_TAIL_BYTES, data.length);
        Assert.assertArrayEquals(header, Arrays.copyOfRange(data, OPCODE_BYTES, OPCODE_BYTES + header.length));
        Assert.assertArrayEquals(hex("02000000" + "01000000" + "00000000" + "03000000" + "00000000" + "00"),
                Arrays.copyOfRange(data, data.length - V272_TAIL_BYTES, data.length));
    }
}
