package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;

import java.util.List;

/**
 * Chosen Seren's field packets (fieldType 270/271).
 */
public class SerenFieldPacket {

    /** The sun gauge window: current and max. */
    public static OutPacket sunGauge(int cur, int max) {
        OutPacket outPacket = new OutPacket(OutHeader.SEREN_SUN_GAUGE);

        outPacket.encodeInt(max);
        outPacket.encodeInt(cur);

        return outPacket;
    }

    /** Phase 2: the sun's segment (1 noon, 2 dusk, 3 midnight, 4 dawn) for its music and effect. */
    public static OutPacket sunPhase(int phase) {
        OutPacket outPacket = new OutPacket(OutHeader.SEREN_SUN_PHASE);

        outPacket.encodeInt(phase);

        return outPacket;
    }

    public static OutPacket sunClock(SerenSunClock clock) {
        OutPacket outPacket = new OutPacket(OutHeader.SEREN_SUN_CLOCK);

        clock.encode(outPacket);

        return outPacket;
    }

    /** Clears the sword strike lines still waiting to strike. */
    public static OutPacket fieldReset() {
        return new OutPacket(OutHeader.SEREN_FIELD_RESET);
    }

    /** Ray of Light under way for ms; the client answers SEREN_RAY_OF_LIGHT_END with the key when it is over. */
    public static OutPacket rayOfLight(int key, int ms) {
        OutPacket outPacket = new OutPacket(OutHeader.SEREN_RAY_OF_LIGHT);

        outPacket.encodeInt(key);
        outPacket.encodeInt(ms);

        return outPacket;
    }

    /** A line of Seren's sword strike, from start to end, both relative to her position. */
    public record Line(Position start, Position end) {
    }

    /** Seren's sword strike (mob skill 264): the lines the client draws, striking delayMs after this. */
    public static OutPacket skillPositions(int mobId, int level, int delayMs, List<Line> lines) {
        OutPacket outPacket = new OutPacket(OutHeader.SEREN_SKILL_POSITIONS);

        outPacket.encodeInt(mobId);
        outPacket.encodeInt(level);
        outPacket.encodeInt(delayMs);
        outPacket.encodeInt(lines.size());
        for (Line line : lines) {
            outPacket.encodePositionInt(line.start());
            outPacket.encodePositionInt(line.end());
        }

        return outPacket;
    }
}
