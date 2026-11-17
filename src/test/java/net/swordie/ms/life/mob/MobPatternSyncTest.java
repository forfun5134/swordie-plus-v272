package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class MobPatternSyncTest {

    private static final int MOB = 1000001;
    private static final int CHAR = 1000002;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void mobPatternSyncMatchesGmsLayout() {
        OutPacket p = MobPatternDriver.sync(MOB, CHAR, CHAR, 4, 0, List.of(
                new MobPatternDriver.SyncEntry(107000000, -1, 0, 0),
                new MobPatternDriver.SyncEntry(107000001, -1, 0, 0)));
        assertEquals((int) OutHeader.MOB_PATTERN_SYNC.getValue(), p.getHeader());
        assertEquals("EB03" + "41420F00" + "42420F00" + "42420F00" + "04000000" + "00000000" + "00000000"
                + "00000000" + "FFFFFFFF" + "02000000"
                + "C0B06006" + "41420F00" + "C0B06006" + "FFFFFFFF" + "00000000" + "00000000" + "00000000"
                + "64000000" + "0000" + "00000000"
                + "C1B06006" + "41420F00" + "C1B06006" + "FFFFFFFF" + "00000000" + "00000000" + "00000000"
                + "64000000" + "0000" + "00000000", hex(p));
    }

    @Test
    public void cooltimeAndSharedDelayLeftGoInEveryEntry() {
        OutPacket p = MobPatternDriver.sync(MOB, CHAR, CHAR, 8, 3000, List.of(
                new MobPatternDriver.SyncEntry(106900003, 0, 55000, 3)));
        assertEquals("EB03" + "41420F00" + "42420F00" + "42420F00" + "08000000" + "00000000" + "00000000"
                + "00000000" + "FFFFFFFF" + "01000000"
                + "232A5F06" + "41420F00" + "232A5F06" + "00000000" + "D8D60000" + "B80B0000" + "03000000"
                + "64000000" + "0000" + "00000000", hex(p));
    }

    @Test
    public void runNumberGoesOutAfterEachUse() {
        OutPacket p = MobPatternDriver.runNumber(0x13950129, 1);
        assertEquals("ED03" + "29019513" + "01000000", hex(p));
    }

    /** GMS v272, 272 End Bosses.txt 18:36:19.616: First Adversary Easy's first sync on entering 410020100, 340 bytes. */
    @Test
    public void firstAdversarySyncMatchesGmsV272() {
        OutPacket p = MobPatternDriver.sync(0x008E252B, 0x00CB60E8, 0, 0, 2999, List.of(
                new MobPatternDriver.SyncEntry(106900000, 0, 0, 0),
                new MobPatternDriver.SyncEntry(106900001, 0, 0, 0),
                new MobPatternDriver.SyncEntry(106900002, 0, 0, 0),
                new MobPatternDriver.SyncEntry(106900003, 0, 54999, 3),
                new MobPatternDriver.SyncEntry(106900004, 0, 0, 0),
                new MobPatternDriver.SyncEntry(106900005, 0, 0, 1),
                new MobPatternDriver.SyncEntry(106900006, 0, 37686, 5),
                new MobPatternDriver.SyncEntry(106900007, 0, 131686, 0)));
        assertEquals("EB03" + "2B258E00E860CB000000000000000000000000000000000000000000FFFFFFFF08000000"
                + "202A5F062B258E00202A5F060000000000000000B70B00000000000064000000000000000000"
                + "212A5F062B258E00212A5F060000000000000000B70B00000000000064000000000000000000"
                + "222A5F062B258E00222A5F060000000000000000B70B00000000000064000000000000000000"
                + "232A5F062B258E00232A5F0600000000D7D60000B70B00000300000064000000000000000000"
                + "242A5F062B258E00242A5F060000000000000000B70B00000000000064000000000000000000"
                + "252A5F062B258E00252A5F060000000000000000B70B00000100000064000000000000000000"
                + "262A5F062B258E00262A5F060000000036930000B70B00000500000064000000000000000000"
                + "272A5F062B258E00272A5F060000000066020200B70B00000000000064000000000000000000", hex(p));
    }
}
