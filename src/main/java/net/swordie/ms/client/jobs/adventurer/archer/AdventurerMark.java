package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.connection.OutPacket;

import java.util.List;

/**
 * A SET_MOB_ADVENTURER_MARK (0x1454f05d0): int mark skill, byte set; when set, n x (mob, int, ms since marked, int,
 * int, byte, int). markSkill is the mark object's key: the client's factory only builds one for 3221007 (Snipe), not
 * for the skill that hits.
 */
public class AdventurerMark {

    /** Each packet marks one mob. */
    private static final int MOBS_PER_MARK = 1;
    /** The entry's int before the time (meaning not mapped). */
    private static final int ENTRY_FIRST = 1;
    /** An int every mark entry carries, also in ATTACK_ADVENTURER_MARK (meaning not mapped). */
    public static final int ENTRY_UNMAPPED = 659;
    /** The three ints of a vassal entry that are 0 in every Assize mark of GMS v272. */
    private static final int VASSAL_ENTRY_FIXED = 0;
    /** The byte of a vassal entry, 1 in all of them. */
    private static final boolean VASSAL_ENTRY_SET = true;

    /** One marked mob of a stacked mark (Wild Hunter's Another Bite): its stacks and the ms since it last gained one. */
    public record Stacked(int mobObjectId, int stacks, int elapsedMs) {
    }

    /** One mob a mark's bonus attack hits, delayMs after the first. */
    public record Hit(int mobObjectId, int delayMs) {
    }

    /**
     * One mob under Lethe's Assize: the ms since a vassal last hit it, the hit delay of the attack that first marked
     * it (0 once shown), the vassal kind of its magical mark (-1 = none) and its stacked Edict / Dominus marks by
     * vassal kind (null = none).
     */
    public record Vassal(int mobObjectId, int elapsedMs, int hitDelayMs, int kind, int[] stacks) {
    }

    private final int markSkillId;
    private final boolean set;
    private List<Vassal> vassals;
    private int mobObjectId, elapsedMs, durationMs;
    private boolean timed;
    private List<Stacked> stacked;

    private AdventurerMark(int markSkillId, boolean set) {
        this.markSkillId = markSkillId;
        this.set = set;
    }

    /** Marks one mob. */
    public static AdventurerMark set(int markSkillId, int mobObjectId, int elapsedMs) {
        AdventurerMark m = new AdventurerMark(markSkillId, true);
        m.mobObjectId = mobObjectId;
        m.elapsedMs = elapsedMs;
        return m;
    }

    /** Marks one mob for a time (Wild Hunter's Predator's Pounce): the entry carries the duration, not the elapsed time. */
    public static AdventurerMark timed(int markSkillId, int mobObjectId, int durationMs) {
        AdventurerMark m = new AdventurerMark(markSkillId, true);
        m.mobObjectId = mobObjectId;
        m.durationMs = durationMs;
        m.timed = true;
        return m;
    }

    /** Every marked mob in one packet, each with its stacks and the time since its last gain. */
    public static AdventurerMark stacked(int markSkillId, List<Stacked> entries, int durationMs) {
        AdventurerMark m = new AdventurerMark(markSkillId, true);
        m.stacked = entries;
        m.durationMs = durationMs;
        return m;
    }

    /** Every mob Lethe's vassals have marked, in mob order: the common entries, the magical marks, the stacked marks. */
    public static AdventurerMark vassals(int markSkillId, List<Vassal> entries) {
        AdventurerMark m = new AdventurerMark(markSkillId, true);
        m.vassals = entries;
        return m;
    }

    /** Clears every mark of the skill. */
    public static AdventurerMark clear(int markSkillId) {
        return new AdventurerMark(markSkillId, false);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(markSkillId);
        outPacket.encodeByte(set);
        if (!set) {
            return;
        }
        if (vassals != null) {
            encodeVassals(outPacket);
            return;
        }
        if (stacked != null) {
            outPacket.encodeInt(stacked.size());
            for (Stacked entry : stacked) {
                outPacket.encodeInt(entry.mobObjectId());
                outPacket.encodeInt(entry.stacks());
                outPacket.encodeInt(entry.elapsedMs());
                outPacket.encodeInt(durationMs);
                outPacket.encodeInt(0);
                outPacket.encodeByte(true);
                outPacket.encodeInt(0);
            }
            return;
        }
        outPacket.encodeInt(MOBS_PER_MARK);
        outPacket.encodeInt(mobObjectId);
        outPacket.encodeInt(ENTRY_FIRST);
        if (timed) {
            outPacket.encodeInt(0);
            outPacket.encodeInt(durationMs);
            outPacket.encodeInt(0);
            outPacket.encodeByte(true);
            outPacket.encodeInt(0);
            return;
        }
        outPacket.encodeInt(elapsedMs);
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(ENTRY_UNMAPPED);
        outPacket.encodeByte(true); // meaning not mapped
        outPacket.encodeInt(0); // meaning not mapped
    }

    private void encodeVassals(OutPacket outPacket) {
        outPacket.encodeInt(vassals.size());
        for (Vassal v : vassals) {
            outPacket.encodeInt(v.mobObjectId());
            outPacket.encodeInt(VASSAL_ENTRY_FIXED);
            outPacket.encodeInt(v.elapsedMs());
            outPacket.encodeInt(VASSAL_ENTRY_FIXED);
            outPacket.encodeInt(v.hitDelayMs());
            outPacket.encodeByte(VASSAL_ENTRY_SET);
            outPacket.encodeInt(VASSAL_ENTRY_FIXED);
        }
        List<Vassal> marked = vassals.stream().filter(v -> v.kind() >= 0).toList();
        outPacket.encodeInt(marked.size());
        for (Vassal v : marked) {
            outPacket.encodeInt(v.mobObjectId());
            outPacket.encodeInt(v.kind());
        }
        List<Vassal> stackedMobs = vassals.stream().filter(v -> v.stacks() != null).toList();
        outPacket.encodeInt(stackedMobs.size());
        for (Vassal v : stackedMobs) {
            outPacket.encodeInt(v.mobObjectId());
            for (int stack : v.stacks()) {
                outPacket.encodeInt(stack);
            }
        }
    }
}
