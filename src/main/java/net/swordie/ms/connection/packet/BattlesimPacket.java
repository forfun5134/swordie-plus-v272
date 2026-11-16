package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/** Quanah's Battlesim packets that have no exported handler, as GMS v272 sends them (Quanah World Bosses 22:00-22:04). */
public final class BattlesimPacket {

    private static final int OBJECTIVE_TYPE = 3;

    private BattlesimPacket() {
    }

    /** The field skill and its uses a run starts with (the Battlesim potions, 80013271 and 5). */
    public static OutPacket fieldSkillCount(int skillId, int count) {
        OutPacket out = new OutPacket(OutHeader.UNK_FIELD_SKILL_COUNT_2428);
        out.encodeInt(skillId);
        out.encodeInt(count);
        return out;
    }

    /** A floor to survive and its time in ms (on), or survived (off, no time). */
    public static OutPacket objectiveTimer(boolean on, int ms) {
        OutPacket out = new OutPacket(OutHeader.UNK_OBJECTIVE_TIMER_2474);
        out.encodeByte(OBJECTIVE_TYPE);
        out.encodeByte(on);
        if (on) {
            out.encodeInt(ms);
        }
        return out;
    }

    /**
     * A skill on a temporary skill bar (client record 0x1413dd7a0). state 0 hides it, 1 shows it; count and cooltime
     * (ms) are the record's ints at 0x4c and 0x50, last its closing flag.
     */
    public record BarSkill(int skill, int state, int count, int cooltime, boolean last) {

        public BarSkill shown() {
            return new BarSkill(skill, SHOWN, 0, 0, false);
        }
    }

    public static final int SHOWN = 1;
    /** bar 0: no bar; the client reads nothing more (0x1438d1b10 case 0x974) */
    public static final int NO_BAR = 0;
    /** the bar's byte at +0xc and int at +0x10: 0 for bar 139 */
    private static final byte BAR_FLAG = 0;
    private static final int BAR_VALUE = 0;
    /** a bar without a time limit: the client starts the timer of key, text and seconds only for seconds above 0 */
    private static final int NO_TIMER_KEY = 0;
    private static final String NO_TIMER_TEXT = "";
    private static final int NO_TIMER_SECONDS = 0;
    /** a record's byte at +0x20, ints at +0x3c-+0x48 and byte at +0x58: 0 in all 70 lobby records and every update */
    private static final byte RECORD_HEAD = 0;
    private static final int RECORD_INTS_BEFORE_COUNT = 4;
    private static final int RECORD_INT = 0;
    private static final byte RECORD_BYTE = 0;
    private static final int RECORD_FLAGS = 3;
    /** a sub-record with no entries (0x1413dcbb0: four ints, then the entry count) */
    private static final int EMPTY_SUB_RECORD_INTS = 5;

    /**
     * The Battlesim's bar as the lobby is entered, its skills and the quest record of its loadout; {@link #NO_BAR}: no
     * bar.
     */
    public static OutPacket skillBar(int bar, int loadoutRecord, List<BarSkill> skills) {
        OutPacket out = new OutPacket(OutHeader.UPDATE_TEMPORARY_SKILL_BAR);
        out.encodeInt(bar);
        if (bar == NO_BAR) {
            return out;
        }
        out.encodeInt(bar);
        out.encodeByte(BAR_FLAG);
        out.encodeInt(BAR_VALUE);
        out.encodeInt(loadoutRecord);
        out.encodeInt(skills.size());
        for (BarSkill skill : skills) {
            encode(out, skill);
        }
        out.encodeInt(NO_TIMER_KEY);
        out.encodeString(NO_TIMER_TEXT);
        out.encodeInt(NO_TIMER_SECONDS);
        return out;
    }

    /** Skills of the bar shown or changed (a Program taken). */
    public static OutPacket skillBarRecords(int bar, List<BarSkill> skills) {
        OutPacket out = new OutPacket(OutHeader.TEMPORARY_SKILL_BAR_RECORDS);
        out.encodeInt(bar);
        for (BarSkill skill : skills) {
            out.encodeByte(true);
            encode(out, skill);
        }
        out.encodeByte(false);
        return out;
    }

    private static void encode(OutPacket out, BarSkill skill) {
        out.encodeByte(RECORD_HEAD);
        out.encodeInt(skill.skill());
        out.encodeByte(skill.state());
        for (int i = 0; i < RECORD_INTS_BEFORE_COUNT; i++) {
            out.encodeInt(RECORD_INT);
        }
        out.encodeInt(skill.count());
        out.encodeInt(skill.cooltime());
        out.encodeByte(RECORD_BYTE);
        for (int i = 0; i < RECORD_FLAGS; i++) {
            out.encodeByte(false);
        }
        for (int i = 0; i < EMPTY_SUB_RECORD_INTS; i++) {
            out.encodeInt(RECORD_INT);
        }
        out.encodeByte(skill.last());
    }
}
