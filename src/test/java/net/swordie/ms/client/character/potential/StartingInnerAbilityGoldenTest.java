package net.swordie.ms.client.character.potential;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The first Inner Ability, GMS v272 2026-11-13 2022 Channel 1 20:25:45.137 (quest 12396 start): one preset reset per
 * line added. Three other characters' GMS logs have the same three packets.
 */
public class StartingInnerAbilityGoldenTest {

    private static final String LINE_1 = "01 8F1D2C04 0F 01";
    private static final String LINE_2 = "02 8F1D2C04 05 00";
    private static final String LINE_3 = "03 8F1D2C04 05 00";

    private final List<OutPacket> sent = new ArrayList<>();

    private Char newChar() {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setPotentials(new HashSet<>());
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static String presets(String lines, int count) {
        String preset = String.format("%02X00 ", count) + lines;
        return preset + " " + preset + " " + preset;
    }

    @Test
    public void unlockSendsGmsLinesOneResetPerLine() {
        Char chr = newChar();

        assertTrue(chr.getPotentialMan().addStartingLines());

        assertEquals(3, sent.size());
        assertBytes("3F01 " + presets(LINE_1, 1), sent.get(0));
        assertBytes("3F01 " + presets(LINE_1 + " " + LINE_2, 2), sent.get(1));
        assertBytes("3F01 " + presets(LINE_1 + " " + LINE_2 + " " + LINE_3, 3), sent.get(2));
    }

    @Test
    public void linesAlreadyThereAreKept() {
        Char chr = newChar();
        CharacterPotential rolled = new CharacterPotential(0, (byte) 1, 70000039, 8, (byte) 2);
        chr.getPotentials().add(rolled);

        assertTrue(chr.getPotentialMan().addStartingLines());
        assertFalse(chr.getPotentialMan().addStartingLines());

        assertEquals(70000039, chr.getPotentialMan().getPotentialByKey((byte) 1).getSkillID());
        assertEquals(70000015, chr.getPotentialMan().getPotentialByKey((byte) 2).getSkillID());
        assertEquals(70000015, chr.getPotentialMan().getPotentialByKey((byte) 3).getSkillID());
    }
}
