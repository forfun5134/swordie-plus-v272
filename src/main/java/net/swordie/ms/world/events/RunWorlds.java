package net.swordie.ms.world.events;

import net.swordie.ms.Server;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.registry.WorldRules.Shown;
import net.swordie.ms.world.settings.WorldFeatureService;

/**
 * Which registry worlds a run may include: open worlds only, that is live (open and running now) with game settings
 * in effect. A run that already includes a world that has since closed keeps it; only a new or changed schedule is
 * checked.
 */
public final class RunWorlds {

    /** A live world without game settings in effect. */
    public static final String NO_PROFILE = "NO_PROFILE";

    @FunctionalInterface
    public interface Gate {
        /** @return why a run can't include the world now, or null when it can */
        String closedReason(WorldRecord record);
    }

    /** The server's worlds as they run now. */
    public static final Gate SERVER = record -> closedReason(record,
            Server.getInstance().getWorldById(record.worldId()) != null, hasGameSettings(record.worldId()));

    /** Every registry world counts as open: for tests and tools without running worlds. */
    public static final Gate REGISTERED = record -> null;

    private RunWorlds() {
    }

    /**
     * @param running      whether this server runs the world now
     * @param gameSettings whether the world has game settings in effect
     * @return the world's shown state when it isn't live, {@link #NO_PROFILE} for a live world without game settings,
     * null for an open world
     */
    public static String closedReason(WorldRecord record, boolean running, boolean gameSettings) {
        Shown shown = WorldRules.shown(record, running);
        if (shown != Shown.LIVE) {
            return shown.name();
        }
        return gameSettings ? null : NO_PROFILE;
    }

    private static boolean hasGameSettings(int worldId) {
        WorldFeatureService service;
        try {
            service = ServerFeatures.getWorldFeatures();
            service.state(worldId);
        } catch (IllegalStateException | IllegalArgumentException e) {
            return false;
        }
        return service.configured().containsKey(worldId);
    }
}
