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
                + "00000000" + "02000000"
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
                + "00000000" + "01000000"
                + "232A5F06" + "41420F00" + "232A5F06" + "00000000" + "D8D60000" + "B80B0000" + "03000000"
                + "64000000" + "0000" + "00000000", hex(p));
    }

    @Test
    public void runNumberGoesOutAfterEachUse() {
        OutPacket p = MobPatternDriver.runNumber(0x13950129, 1);
        assertEquals("ED03" + "29019513" + "01000000", hex(p));
    }
}
