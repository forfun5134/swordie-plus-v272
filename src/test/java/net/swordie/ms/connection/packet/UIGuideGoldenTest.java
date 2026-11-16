package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * The guide highlights of the Quest Board tour in Quanah's Proving Fields (693100006), Quanah World Start.txt
 * 21:49:57.373: the clear, then the Random tab of window 140134; and Libae's whole Equipment Enhancement window, 21:52:50.053.
 */
public class UIGuideGoldenTest {

    private static final int OPCODE_BYTES = 2;

    private static String hex(OutPacket packet) {
        byte[] data = packet.getData();
        assertEquals(OutHeader.FIELD_UI_GUIDE.getValue(), (data[0] & 0xff) | (data[1] & 0xff) << 8);
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void clear() {
        assertEquals("E6DD4F2904000000", hex(UIGuidePacket.clear(693100006)));
    }

    @Test
    public void questBoardRandomTab() {
        assertEquals("E6DD4F2903000000" + "02006C74" + "66230200" + "0C000000" + "21000000" + "56000000" + "35000000",
                hex(UIGuidePacket.highlight(693100006, 140134, 12, 33, 86, 53)));
    }

    /** World Inside the Hat, lethe-friend 1928 Channel 1 19:33:23.598-.680: the inventory, then the potion watch. */
    @Test
    public void hatPotionGuide() {
        assertEquals("4297333B03000000" + "02006C74" + "00000000" + "14000000" + "5E000000" + "DD000000" + "D8010000",
                hex(UIGuidePacket.highlight(993236802, 0, 20, 94, 221, 472)));
        assertEquals("4297333B01000000" + "1D900100" + "0600706F74696F6E" + "010031",
                hex(UIGuidePacket.watch(993236802, 102429, "potion", "1")));
    }

    /** 19:35:22.796: the pet mission's watch on equipping the pet. */
    @Test
    public void hatPetEquipWatch() {
        assertEquals("4297333B01000000" + "1F900100" + "0800" + "7065744571756970" + "010031",
                hex(UIGuidePacket.watch(993236802, 102431, "petEquip", "1")));
    }

    @Test
    public void wholeEnhancementWindow() {
        assertEquals("E3DD4F2903000000" + "02006C74" + "C9000000" + "00000000" + "00000000" + "00000000" + "00000000",
                hex(UIGuidePacket.highlight(693100003, 201, 0, 0, 0, 0)));
    }
}
