package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.util.Util;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A client that can take the display packet appends 8 bytes (SPDS, format) to MIGRATE_IN; anything else is format 0. */
public class MigrateInAnnouncementTest {
    private static final String HEADER = "01000000" + "03000000" + "02000000";
    private static final String MACHINE_ID = "00112233445566778899AABBCCDDEEFF";
    // 66 bytes in the layout of a real 272.3 MIGRATE_IN (19, then the length 0x20, a 32-byte vector, 3, then 8), synthetic values
    private static final String TAIL_66 = "000000" + "28000000" + "A1A2A3A4" + "B1B2B3B4" + "C1C2C3C4"
            + "20000000" + "0102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F20"
            + "000000" + "C700000000000000";
    private static final String ANNOUNCEMENT = "53445053" + "01000000";

    private static InPacket afterMachineId(String hex) {
        InPacket in = new InPacket(Util.getByteArrayByString(HEADER + MACHINE_ID + hex));
        in.decodeInt();
        in.decodeInt();
        in.decodeInt();
        in.decodeArr(16);
        return in;
    }

    @Test
    public void tailFixtureIs66Bytes() {
        assertEquals(66, Util.getByteArrayByString(TAIL_66).length);
    }

    @Test
    public void migrateInWithAnnouncementSetsFormat1() {
        assertEquals(1, MigrationHandler.announcedDisplayFormat(afterMachineId(TAIL_66 + ANNOUNCEMENT)));
    }

    @Test
    public void migrateInWithoutAnnouncementLeavesFormat0() {
        InPacket in = afterMachineId(TAIL_66);
        assertEquals(0, MigrationHandler.announcedDisplayFormat(in));
        assertEquals(66, in.getUnreadAmount());
    }

    @Test
    public void wrongMagicLeavesFormat0() {
        assertEquals(0, MigrationHandler.announcedDisplayFormat(afterMachineId(TAIL_66 + "54445053" + "01000000")));
    }

    @Test
    public void shorterTailLeavesFormat0() {
        assertEquals(0, MigrationHandler.announcedDisplayFormat(afterMachineId(TAIL_66 + "53445053")));
        assertEquals(0, MigrationHandler.announcedDisplayFormat(afterMachineId("")));
    }

    @Test
    public void longerTailEndingWithTheAnnouncementStillAnnounces() {
        assertEquals(1, MigrationHandler.announcedDisplayFormat(afterMachineId(TAIL_66 + "00000000" + ANNOUNCEMENT)));
    }

    @Test
    public void longerTailWithWrongMagicLeavesFormat0() {
        assertEquals(0, MigrationHandler.announcedDisplayFormat(afterMachineId(TAIL_66 + "00000000" + "54445053" + "01000000")));
    }

    @Test
    public void announcementReadLeavesThePacketUnread() {
        InPacket in = afterMachineId(TAIL_66 + ANNOUNCEMENT);
        MigrationHandler.announcedDisplayFormat(in);
        assertEquals(74, in.getUnreadAmount());
    }
}
