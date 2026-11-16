package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ElementalKnight;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * Elemental Knights is a buff stat with no end time and no summon: the stat packet GMS sends on the cast.
 * The tail holds the count of active stats, which is blanked on both sides.
 */
public class MercedesElementalKnightGoldenTest {

    private static final int ELEMENTAL_KNIGHTS = 23111008;
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;

    private static String blankCount(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        return hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
    }

    @Test
    public void castStatMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(ElementalKnight, new Option(1, ELEMENTAL_KNIGHTS, 0));
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000002000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "0000010060A560010000000000000000"
                + "00000000000000000000000000000000"
                + "00010101000000000003FFFFFFFF";
        String actual = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
        assertEquals(blankCount(expected), blankCount(actual));
    }
}
