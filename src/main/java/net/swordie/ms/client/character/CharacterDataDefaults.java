package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.FileTime;

import java.util.function.Consumer;

/**
 * The CharacterData sections of a v272 login that hold nothing for a character that never used the feature: GMS flags
 * each of them and sends the empty list or the no-date record (client 0x140829e90, section numbers as in
 * v272-chardata.tsv). Read order is the order of the calls in {@link CharEncoder}.
 */
public enum CharacterDataDefaults {
    ITEM_BOXES(75, out -> {
        for (int i = 0; i < 5; i++) {
            emptyList4(out);
        }
        emptyList4(out);
    }),
    LONG_PAIR_LIST(21, CharacterDataDefaults::emptyList4),
    LONG_LONG_LIST(27, CharacterDataDefaults::emptyList4),
    QUEST_KEYS(82, out -> {
        out.encodeByte(true);
        emptyList2(out);
    }),
    ID_SHORT_LIST(17, CharacterDataDefaults::emptyList2),
    BLOCK16_LIST(69, CharacterDataDefaults::emptyList4),
    WIDE_RECORD_LIST(70, CharacterDataDefaults::emptyList4),
    ABILITY_EXTRA(30, out -> {
        out.encodeByte(true);
        emptyList2(out);
    }),
    RETURN_EFFECT(31, out -> out.encodeByte(false)),
    FLAGGED_RECORD_36(36, out -> out.encodeByte(false)),
    FLAGGED_RECORD_53(53, out -> out.encodeByte(false)),
    TIMED_COUNTER(39, out -> {
        out.encodeInt(0);
        out.encodeFT(FileTime.MIN_TIME());
        out.encodeInt(0);
    }),
    BADGE_RECORD(48, out -> {
        emptyList4(out);
        out.encodeInt(0);
        out.encodeLong(0);
        out.encodeByte(false);
        out.encodeByte(false);
    }),
    NAME_LIST(47, CharacterDataDefaults::emptyList2),
    TWO_PART_LIST(65, out -> {
        out.encodeByte(true);
        emptyList2(out);
    }),
    PAIR_LIST_49(49, CharacterDataDefaults::emptyList2),
    NESTED_LIST(58, CharacterDataDefaults::emptyList4),
    GRADE_LIST(76, CharacterDataDefaults::emptyList2),
    SLOT_SETS(79, out -> {
        for (int i = 0; i < 3; i++) {
            emptyList2(out);
        }
    }),
    QUAD_LIST(80, CharacterDataDefaults::emptyList4),
    EQUIP_SLOTS_9(83, out -> {
        for (int i = 0; i < 9; i++) {
            out.encodeByte(false);
        }
    }),
    SLOT_LIST_90(90, CharacterDataDefaults::emptyList2),
    NO_DATE_BLOCK(85, out -> {
        out.encodeByte(true);
        out.encodeByte(false);
        out.encodeInt(Values.NO_DATE_BLOCK_HEAD);
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeFT(FileTime.MIN_TIME());
        emptyList2(out);
        emptyList2(out);
    }),
    BYTE_LISTS_56(56, out -> {
        emptyList4(out);
        emptyList4(out);
        out.encodeShort(Values.BYTE_LISTS_56_TAIL);
    });

    private final int flag;
    private final Consumer<OutPacket> writer;

    CharacterDataDefaults(int flag, Consumer<OutPacket> writer) {
        this.flag = flag;
        this.writer = writer;
    }

    public int flag() {
        return flag;
    }

    /** Flags every default section in the mask. */
    public static void flagAll(byte[] mask) {
        for (CharacterDataDefaults section : values()) {
            if (section.writer != null) {
                mask[section.flag] = 1;
            }
        }
    }

    public void write(OutPacket out) {
        writer.accept(out);
    }

    public static final int TIMED_RANK_FLAG = 46;

    /** F46: the character id, three zero ints, the no-date time, then 10. */
    public static void writeTimedRank(OutPacket out, int charId) {
        out.encodeInt(charId);
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeFT(FileTime.MIN_TIME());
        out.encodeInt(TIMED_RANK_VALUE);
    }

    private static final int TIMED_RANK_VALUE = 10;

    private static final class Values {
        static final int BYTE_LISTS_56_TAIL = 40;
        static final int NO_DATE_BLOCK_HEAD = 1;
    }

    private static void emptyList4(OutPacket out) {
        out.encodeInt(0);
    }

    private static void emptyList2(OutPacket out) {
        out.encodeShort(0);
    }
}
