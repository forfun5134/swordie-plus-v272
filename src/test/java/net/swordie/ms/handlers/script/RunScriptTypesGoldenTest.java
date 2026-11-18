package net.swordie.ms.handlers.script;

import net.swordie.ms.client.character.AutoAbilityModule;
import net.swordie.ms.client.character.AutoSkillPointModule;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RunScriptTypesGoldenTest {

    private static InPacket packet(String s) {
        String[] t = s.split(" ");
        byte[] b = new byte[t.length];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(t[i], 16);
        }
        return new InPacket(b);
    }

    private static void expect(String hex, int type, int... ints) {
        InPacket in = packet(hex);
        assertTrue(in.skipClientSalt(2, 0xFF));
        assertEquals(type, (int) in.decodeShort());
        for (int v : ints) {
            assertEquals(v, in.decodeInt());
        }
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void autoAssignApIsType116() {
        // GMS v272 0x0355 USER_RUN_SCRIPT (15 bytes), answered by the instant-AP question: salt, type 0x74, int field 993236802
        expect("C3 84 04 ED C6 DE 4F 48 AB 74 00 42 97 33 3B", AutoAbilityModule.RUN_SCRIPT_TOGGLE, 993236802);
    }

    @Test
    public void autoAssignSpIsType117() {
        // GMS v272 0x0355 (11 bytes), answered by the SP Auto-Assign question: salt, type 0x75, int field 993236802
        expect("F8 55 8F AB D5 75 00 42 97 33 3B", AutoSkillPointModule.RUN_SCRIPT_TOGGLE, 993236802);
    }

    @Test
    public void missionGearRequestIsType120() {
        // GMS v272 0x0355 (11 bytes), answered by every Item Burning Plus mission gear: salt, type 0x78, int 0
        expect("37 20 00 9C 0E 78 00 00 00 00 00", ItemBurningPlus.RUN_SCRIPT_MISSION_GEAR, 0);
    }
}
