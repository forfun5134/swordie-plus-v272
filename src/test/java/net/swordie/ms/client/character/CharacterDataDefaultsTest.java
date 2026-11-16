package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The default sections, byte for byte as GMS's new Lethe login carries them (v272 2229 Channel 1, SET_FIELD at 22:29:34). */
public class CharacterDataDefaultsTest {
    private static final String NO_DATE = "0040E0FD3B374F01";

    private static OutPacket written(CharacterDataDefaults section) {
        OutPacket out = new OutPacket();
        section.write(out);
        return out;
    }

    private static String zeros(int bytes) {
        return "00".repeat(bytes);
    }

    @Test
    public void emptyListsAndFlags() {
        assertBytes(zeros(24), written(CharacterDataDefaults.ITEM_BOXES));
        assertBytes(zeros(4), written(CharacterDataDefaults.LONG_PAIR_LIST));
        assertBytes(zeros(4), written(CharacterDataDefaults.LONG_LONG_LIST));
        assertBytes("010000", written(CharacterDataDefaults.QUEST_KEYS));
        assertBytes(zeros(2), written(CharacterDataDefaults.ID_SHORT_LIST));
        assertBytes(zeros(4), written(CharacterDataDefaults.BLOCK16_LIST));
        assertBytes(zeros(4), written(CharacterDataDefaults.WIDE_RECORD_LIST));
        assertBytes("010000", written(CharacterDataDefaults.ABILITY_EXTRA));
        assertBytes("00", written(CharacterDataDefaults.RETURN_EFFECT));
        assertBytes("00", written(CharacterDataDefaults.FLAGGED_RECORD_36));
        assertBytes("00", written(CharacterDataDefaults.FLAGGED_RECORD_53));
        assertBytes(zeros(18), written(CharacterDataDefaults.BADGE_RECORD));
        assertBytes(zeros(2), written(CharacterDataDefaults.NAME_LIST));
        assertBytes("010000", written(CharacterDataDefaults.TWO_PART_LIST));
        assertBytes(zeros(2), written(CharacterDataDefaults.PAIR_LIST_49));
        assertBytes(zeros(4), written(CharacterDataDefaults.NESTED_LIST));
        assertBytes(zeros(2), written(CharacterDataDefaults.GRADE_LIST));
        assertBytes(zeros(6), written(CharacterDataDefaults.SLOT_SETS));
        assertBytes(zeros(4), written(CharacterDataDefaults.QUAD_LIST));
        assertBytes(zeros(9), written(CharacterDataDefaults.EQUIP_SLOTS_9));
        assertBytes(zeros(2), written(CharacterDataDefaults.SLOT_LIST_90));
    }

    @Test
    public void recordsWithTheNoDateTime() {
        assertBytes("00000000" + NO_DATE + "00000000", written(CharacterDataDefaults.TIMED_COUNTER));
        assertBytes(zeros(8) + "2800", written(CharacterDataDefaults.BYTE_LISTS_56));
        assertBytes("0100" + "01000000" + zeros(8) + NO_DATE + zeros(4), written(CharacterDataDefaults.NO_DATE_BLOCK));
        OutPacket rank = new OutPacket();
        CharacterDataDefaults.writeTimedRank(rank, 0x00C712AE);
        assertBytes("AE12C700" + zeros(12) + NO_DATE + "0A000000", rank);
        Assert.assertEquals(46, CharacterDataDefaults.TIMED_RANK_FLAG);
    }
}
