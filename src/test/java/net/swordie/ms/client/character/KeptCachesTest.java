package net.swordie.ms.client.character;

import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;

import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The caches of saved per-character rows: read once per character id, kept across logins as their maps were. */
public class KeptCachesTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int MANNEQUIN_HAIR = 0;
    private static final int HAIR = 30000;

    private static Char character(int id) {
        Char chr = new Char();
        chr.setId(id);
        return chr;
    }

    @Test
    public void theAppliedEquipPresetIsReadOnceAndKeptAcrossLogins() {
        int id = 777101;
        db.answer("char_equip_presets", Arrays.asList(2, null));
        assertEquals(2, EquipPresetModule.applied(character(id)));
        db.answer("char_equip_presets", Arrays.asList(1, null));
        assertEquals(2, EquipPresetModule.applied(character(id)));
        assertEquals(1, EquipPresetModule.applied(character(id + 1)));
    }

    @Test
    public void theAppliedLinkPresetIsReadOnceAndKeptAcrossLogins() {
        int id = 777201;
        db.answer("char_link_presets", Arrays.asList(1, null, null, null));
        assertEquals(1, LinkSkillsModule.appliedPreset(character(id)));
        db.answer("char_link_presets", Arrays.asList(2, null, null, null));
        assertEquals(1, LinkSkillsModule.appliedPreset(character(id)));
        assertEquals(2, LinkSkillsModule.appliedPreset(character(id + 1)));
    }

    @Test
    public void theSavedMannequinsAreReadOnceAndKeptAcrossLogins() {
        int id = 777301;
        db.answer("char_mannequins", Arrays.asList(MANNEQUIN_HAIR, 0, 1, HAIR, 0));
        String first = encoded(character(id));
        assertTrue(first, first.contains(intHex(Integer.reverseBytes(HAIR))));
        db.answer("char_mannequins");
        assertEquals(first, encoded(character(id)));
    }

    private static String encoded(Char chr) {
        OutPacket out = new OutPacket();
        MannequinModule.encode(chr, out, MANNEQUIN_HAIR);
        return hex(out).replace(" ", "");
    }

    private static String intHex(int value) {
        return String.format("%08X", value);
    }
}
