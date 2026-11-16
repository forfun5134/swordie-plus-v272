package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Ignore;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RenSpiritSwordExStack;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * HEXA Wish Unending as GMS sends it: the landed count, its reset at y and the two blasts. Blanked on both sides: the
 * count of active stats (and the set's flag byte at the end).
 */
public class RenWishUnendingGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int RESET_COUNT_AT = 8;
    private static final String MASK = "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "01000000000000000000000000000000"
            + "00000000000000000000000000000000";

    private static String blankSet(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END;
        return blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
    }

    private static String blankReset(String hex) {
        return hex.substring(0, RESET_COUNT_AT) + "XX" + hex.substring(RESET_COUNT_AT + COUNT_CHARS);
    }

    private static String hex(OutPacket packet) {
        return PacketBytes.hex(packet).replace(" ", "");
    }

    @Test
    public void landedCountMatchesGms() {
        // Bosses later 19:40:16.042: RenSpiritSwordExStack n=2 r=161140005 t=0
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(RenSpiritSwordExStack, new Option(2, Ren.HEXA_WISH_UNENDING, 0), true);
        String expected = MASK
                + "020025CD9A0900000000000000000000"
                + "00000000000000000000000000000000"
                + "0101010000000004FFFFFFFF";
        assertEquals(blankSet(expected), blankSet(hex(WvsContext.temporaryStatSet(tsm)).substring(OPCODE_CHARS)));
    }

    @Test
    public void countResetMatchesGms() {
        // Bosses later 19:40:17.186: reset of index 1024 after the 8th landed technique
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.getRemovedStats().put(RenSpiritSwordExStack, new ArrayList<>(List.of(new Option(7, Ren.HEXA_WISH_UNENDING, 0))));
        String expected = "A6000101040100000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000001000000000000000000"
                + "00000000000000000000000000000000"
                + "000000000000FFFFFFFF";
        assertEquals(blankReset(expected), blankReset(hex(WvsContext.temporaryStatReset(tsm, false))));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void blastsMatchGms() {
        // Bosses later 19:40:17.186: two blasts, each naming its extraSkillInfo entry (Skill.wz delays 0 and 120)
        List<ExtraSkillInfo> blasts = List.of(
                ExtraSkillInfo.unplaced(Ren.HEXA_WISH_UNENDING_BLAST).withDataIndex(0),
                ExtraSkillInfo.unplaced(Ren.HEXA_WISH_UNENDING_BLAST).withDataIndex(1));
        String expected = "A1050ED19A090200000000000ED19A09"
                + "00000000000000000000000000000100"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000ED19A0900"
                + "00000000000000000000000000010000"
                + "00010000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "000000000000";
        assertEquals(expected, hex(FieldPacket.registerExtraSkill(Ren.HEXA_WISH_UNENDING_BLAST, blasts)));
    }
}
