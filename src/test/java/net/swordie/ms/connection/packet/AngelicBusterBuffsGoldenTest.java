package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * Mighty Mascot is a key-down skill with no summon (the cast is buff stats only), and the end of Sparkle Burst gives
 * 10 s of IndieNotDamaged under 400051098. Each Indie option carries a random key and the time since it was made, and
 * the tail holds the count of active stats and a running counter: those bytes are blanked on both sides.
 */
public class AngelicBusterBuffsGoldenTest {

    private static final String BLANK = "XXXXXXXX";
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int COUNTER_FROM_END = 20;

    private static String blankOptionKeys(String hex, String... skillAndValue) {
        for (String head : skillAndValue) {
            for (int at = hex.indexOf(head); at >= 0; at = hex.indexOf(head, at + head.length())) {
                hex = hex.substring(0, at + head.length()) + BLANK + BLANK + hex.substring(at + head.length() + 16);
            }
        }
        return hex;
    }

    private static String blankTail(String hex, boolean counter) {
        int end = hex.length() - TERMINATOR_CHARS;
        hex = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        if (counter) {
            int at = hex.length() - COUNTER_FROM_END;
            hex = hex.substring(0, at) + "XX" + hex.substring(at + 2);
        }
        return hex;
    }

    private static String hex(TemporaryStatManager tsm) {
        return PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
    }

    @Test
    public void mightyMascotCastBuffsMatchGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option icon = new Option(1, 400051046, 1800);
        icon.setInMillis(true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
        Option damage = new Option(-50, 400051046, 3000);
        damage.setInMillis(true);
        tsm.putCharacterStatValue(IndieHitDamageInclHPR, damage, true);
        Option shell = new Option(1, 400051046, 3000);
        shell.setInMillis(true);
        tsm.putCharacterStatValue(IndieAntiMagicShell, shell, true);
        String expected = "A5000000000000000104000400000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000003"
                + "0000003000000001000000664BD81701"
                + "00000093BBBF69000000000807000000"
                + "0000000000000000000000000000003A"
                + "00000001000000664BD817CEFFFFFF93"
                + "BBBF6900000000B80B00000000000000"
                + "00000000000000000000004A00000001"
                + "000000664BD8170100000093BBBF6900"
                + "000000B80B0000000000000000000000"
                + "00000000000000000000000001010000"
                + "0000000BFFFFFFFF";
        String[] heads = {"664BD81701000000", "664BD817CEFFFFFF"};
        assertEquals(blankTail(blankOptionKeys(expected, heads), false), blankTail(blankOptionKeys(hex(tsm), heads), false));
    }

    @Test
    public void mightyMascotKeyDownStatMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option keyDown = new Option(1, 400051046, 0);
        keyDown.xOption = 1;
        tsm.putCharacterStatValue(KeyDownMoving, keyDown, true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000010000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000100664BD8170000000000000000"
                + "00000000000100000000000000000000"
                + "00000000000001010115000000000BFF"
                + "FFFFFF";
        assertEquals(blankTail(expected, true), blankTail(hex(tsm), true));
    }

    @Test
    public void sparkleBurstEndMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option(1, 400051098, 10000);
        o.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, o, true);
        String expected = "A5000000000000000400000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "00000032000000010000009A4BD81701"
                + "0000000FAABE69000000001027000000"
                + "00000000000000000000000000000000"
                + "000000000101000000000009FFFFFFFF";
        String[] heads = {"9A4BD81701000000"};
        assertEquals(blankTail(blankOptionKeys(expected, heads), false), blankTail(blankOptionKeys(hex(tsm), heads), false));
    }
}
