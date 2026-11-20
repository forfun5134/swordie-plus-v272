package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class UserPetsRefreshGoldenTest {

    /** 2026-11-08 0733 Channel 1.txt 07:34:05.955: after a field entry, for the character itself, with 0. */
    @Test
    public void sentOnFieldEntryWithZero() {
        assertBytes("4E04 41420F00 00", UserLocal.userPetsRefresh(1000001));
    }
}
