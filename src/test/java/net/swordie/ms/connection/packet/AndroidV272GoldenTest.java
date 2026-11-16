package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * The android as GMS v272 sends it (opcode 0x0468): each of the 14 equip records ends with two pairs of 32767
 * (client 272 0x141fa8bf0 calls 0x1407daf60 after the record's byte; ANDROID_MODIFIED 0x141fab170 does the same).
 */
public class AndroidV272GoldenTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int OWNER = 0x00D0D163;
    private static final int TEMPLATE = 333;
    private static final short SKIN = 3;
    private static final int HAIR = 37847;
    private static final int FACE = 24301;
    private static final int MOVE_ACTION = 4;
    private static final int INT_AFTER_FOOTHOLD_START = 34;
    private static final int INT_CHARS = 8;
    private static final int EQUIP_RECORD_BYTES = 29;
    private static final int MODIFIED_EQUIPS = 7;
    private static final int OPCODE_CHARS = 4;
    private static final int OWNER_AND_MASK_CHARS = 12;

    private static final String EMPTY_RECORD = "00000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000";
    private static final String INFO = "0300D7930000ED5E00000700416E64726F6964000000000040E0FD3B374F0100000000";

    private Android android() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setId(OWNER);
        Android android = new Android(TEMPLATE, chr, SKIN, (short) 0, (short) 0, "Android");
        android.setHair(HAIR);
        android.setFace(FACE);
        android.setPosition(new Position(0x0554, 0x003A));
        android.setMoveAction((byte) MOVE_ACTION);
        return android;
    }

    @Test
    public void createdWithNoEquips() {
        String gms = "680463D1D0004D01000054053A00040000720C0000" + INFO + EMPTY_RECORD.repeat(14) + "00000000";
        assertEquals(withoutIntAfterFoothold(gms),
                withoutIntAfterFoothold(PacketBytes.hex(AndroidPacket.created(android())).replace(" ", "")));
    }

    @Test
    public void modifiedGrowsBySixteenBytesPerEquipLikeCreated() {
        byte[] look = AndroidPacket.modifiedLook(android(), false).getData();
        byte[] equips = AndroidPacket.modified(android()).getData();
        assertEquals(look.length + MODIFIED_EQUIPS * EQUIP_RECORD_BYTES, equips.length);
    }

    @Test
    public void modifiedFlagsEveryEquipAfterTheOwner() {
        String hex = PacketBytes.hex(AndroidPacket.modified(android())).replace(" ", "");
        assertEquals("63D1D000" + "FF00", hex.substring(OPCODE_CHARS, OPCODE_CHARS + OWNER_AND_MASK_CHARS));
    }

    private static String withoutIntAfterFoothold(String hex) {
        return hex.substring(0, INT_AFTER_FOOTHOLD_START) + hex.substring(INT_AFTER_FOOTHOLD_START + INT_CHARS);
    }
}
