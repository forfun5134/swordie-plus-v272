package net.swordie.ms.world.registry;

import java.util.Map;

/**
 * A world change the rules don't allow, or one made against an older record. Nothing was written, except by a refusal
 * whose details name the record's {@link #REVISION} now.
 */
public final class WorldRefusal extends Exception {

    /** The detail a refusal that still recorded something carries: the record's revision after it. */
    public static final String REVISION = "revision";

    public enum Reason {
        STALE_REVISION,
        WORLD_NOT_FOUND,
        NAME_TAKEN,
        NAME_NOT_OFFERED,
        NAME_LOCKED,
        TYPE_LOCKED,
        HAS_HAD_CHARACTER,
        WORLD_RUNNING,
        CHANNELS_OUT_OF_RANGE,
        PORT_PROBLEM
    }

    private final Reason reason;
    private final Map<String, Object> details;

    WorldRefusal(Reason reason, String message, Map<String, Object> details) {
        super(message);
        this.reason = reason;
        this.details = Map.copyOf(details);
    }

    /** A refusal about one world, with its id as the only detail. */
    static WorldRefusal of(Reason reason, int worldId, String message) {
        return new WorldRefusal(reason, message, Map.of("worldId", worldId));
    }

    public Reason reason() {
        return reason;
    }

    /** @return what the refusal is about (the world, the port, the limits), for the API's answer */
    public Map<String, Object> details() {
        return details;
    }
}
