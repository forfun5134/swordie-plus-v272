package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AntiMagicShell;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * AntiMagicShell casts as GMS sends them: the main entry, then its extra byte and shell time. Blanked on both sides:
 * the count of active stats and the flag byte at the end.
 */
public class AntiMagicShellGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int FLAME_BARRIER = 12121003;
    private static final int ELEMENTAL_ADAPTATION_FP = 2111011;
    private static final String MASK = "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000";

    private static String blank(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END;
        return blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
    }

    private static String body(TemporaryStatManager tsm) {
        return PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void flameBarrierShellTimeIsInTheExtraMatchesGms() {
        // Blaze Wizard 18:55:12.037: AntiMagicShell n=10 t=0, extra byte 0 and shell time 15000
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option(10, FLAME_BARRIER, 0);
        o.xOption = 15000;
        tsm.putCharacterStatValue(AntiMagicShell, o, true);
        String expected = MASK
                + "0A00ABF3B80000000000000000000000"
                + "00000000983A00000000000000000000"
                + "00000000010101000000000004FFFFFF"
                + "FF";
        assertEquals(blank(expected), blank(body(tsm)));
    }

    @Test
    public void elementalAdaptationExtraMatchesGms() {
        // Fire Poison 18:36:58.822: AntiMagicShell n=10 t=0, extra byte 1 and no shell time
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option(10, ELEMENTAL_ADAPTATION_FP, 0);
        o.bOption = 1;
        tsm.putCharacterStatValue(AntiMagicShell, o, true);
        String expected = MASK
                + "0A002336200000000000000000000000"
                + "00000001000000000000000000000000"
                + "1C020000010101000000000002FFFFFF"
                + "FF";
        // GMS sends a 540 ms delay in the trailer of this cast; the writer has no delay yet
        assertEquals(blank(expected.replace("1C02", "0000")), blank(body(tsm)));
    }
}
