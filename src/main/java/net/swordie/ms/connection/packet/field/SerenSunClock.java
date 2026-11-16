package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;

/**
 * Chosen Seren's phase 2 sun dial (Noon, Dusk, Midnight, Dawn arcs in degrees, the sun's angle on it).
 */
public class SerenSunClock implements Encodable {

    public enum Type {
        START(0),
        ARCS(1),
        PAUSE(2),
        ANGLE(3);

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    private static final int RUNNING = 0;
    private static final int PAUSED = 1;

    private final Type type;
    private int cycleMs;
    private int[] arcs;
    private int startShift;
    private boolean paused;
    private int angle;

    private SerenSunClock(Type type) {
        this.type = type;
    }

    /** The dial appears: one full turn takes cycleMs; arcs are Noon, Dusk, Midnight, Dawn. */
    public static SerenSunClock start(int cycleMs, int[] arcs) {
        SerenSunClock clock = new SerenSunClock(Type.START);
        clock.cycleMs = cycleMs;
        clock.arcs = arcs.clone();
        return clock;
    }

    /** New arc sizes; startShift moves the dial's starting angle. */
    public static SerenSunClock arcs(int[] arcs, int startShift) {
        SerenSunClock clock = new SerenSunClock(Type.ARCS);
        clock.arcs = arcs.clone();
        clock.startShift = startShift;
        return clock;
    }

    public static SerenSunClock pause(boolean paused) {
        SerenSunClock clock = new SerenSunClock(Type.PAUSE);
        clock.paused = paused;
        return clock;
    }

    public static SerenSunClock angle(int angle) {
        SerenSunClock clock = new SerenSunClock(Type.ANGLE);
        clock.angle = angle;
        return clock;
    }

    public Type getType() {
        return type;
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case START -> {
                outPacket.encodeInt(cycleMs);
                encodeArcs(outPacket);
            }
            case ARCS -> {
                encodeArcs(outPacket);
                outPacket.encodeInt(startShift);
            }
            case PAUSE -> outPacket.encodeInt(paused ? PAUSED : RUNNING);
            case ANGLE -> outPacket.encodeInt(angle);
        }
    }

    private void encodeArcs(OutPacket outPacket) {
        for (int arc : arcs) {
            outPacket.encodeInt(arc);
        }
    }
}
