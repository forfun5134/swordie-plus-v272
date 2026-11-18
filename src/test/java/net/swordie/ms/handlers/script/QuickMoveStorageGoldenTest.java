package net.swordie.ms.handlers.script;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class QuickMoveStorageGoldenTest {

    private static byte[] hex(String s) {
        String[] t = s.split(" ");
        byte[] b = new byte[t.length];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(t[i], 16);
        }
        return b;
    }

    @Test
    public void quickMoveReplyIsOneZeroByte() {
        // GMS v272: 0x0283 USER_OPEN_QUICK_MOVE (1 byte body): 00 (getData adds the 2-byte opcode) (11 of 11 replies in the v272 logs)
        assertArrayEquals(hex("83 02 00"), FieldPacket.userOpenQuickMove().getData());
    }

    @Test
    public void storageButtonTypesAreTheV272Ones() {
        // GMS v272: 0x0355 USER_RUN_SCRIPT (20 bytes): salt, type 0x71 (menu Storage), int field 262030000
        InPacket in = new InPacket(hex("40 28 51 01 B4 8B 23 1E 2C CF E0 AE 27 6F 71 00 B0 42 9E 0F"));
        assertTrue(in.skipClientSalt(2, 0xFF));
        assertEquals((int) ScriptHandler.RUN_SCRIPT_MENU_STORAGE_ROOM, (int) in.decodeShort());
        assertEquals(262030000, in.decodeInt());
        // inventory button: client 0x145f84e40 sends type 0x70
        assertEquals(0x70, (int) ScriptHandler.RUN_SCRIPT_STORAGE_ROOM);
    }
}
