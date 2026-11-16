package net.swordie.webapi.routes;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.State;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A world as the launcher shows it: the fields every launcher reads, and the Worlds tab's row with the world's saved
 * and running state and what may change about it, so each route shows a world the same way.
 */
final class WorldViews {

    /**
     * Launcher 0.4.12 and older forward the login port they are set up for and world 1's first 20 channel ports from
     * it: 8585-8604 at the default 8484, moved with it by a host who changed the login port.
     */
    private static final int OLD_RELAY_WORLD = WorldId.Bera.getVal();
    private static final int OLD_RELAY_CHANNELS = 20;

    /** What may be done to a world, as lockedReasons names it. */
    enum Action {
        NAME, TYPE, DELETE, REOPEN;

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Why an action isn't open to a world now. */
    enum Lock {
        /** the world was launched, so its name stays */
        WAS_LAUNCHED,
        HAS_HAD_CHARACTER,
        WORLD_RUNNING,
        /** the client doesn't show the world's number, so it can't be opened */
        NAME_NOT_OFFERED,
        /** the world has no channel (an imported count), so it can't be opened */
        CHANNELS_OUT_OF_RANGE
    }

    private WorldViews() {
    }

    /** @return the first and last channel port launcher 0.4.12 forwards for a server on this login port */
    static List<Integer> oldRelayPorts(int loginPort) {
        List<Integer> ports = WorldRules.ports(loginPort, OLD_RELAY_WORLD, OLD_RELAY_CHANNELS);
        return List.of(ports.get(0), ports.get(ports.size() - 1));
    }

    /**
     * The fields launcher 0.4.12 reads, meaning what they always have: enabled is whether this start runs the world,
     * active whether it is up now, and profileAvailable whether the World settings tab can open its game settings.
     * An offered world is named by the client's label for it.
     */
    static Map<String, Object> identity(int worldId, String name, WorldType type, WorldFeatureService service) {
        State state;
        try {
            state = service.state(worldId);
        } catch (IllegalArgumentException e) {
            state = null;
        }
        String label = WorldNames.label(worldId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", worldId);
        m.put("name", label != null ? label : name);
        m.put("type", WorldConfig.typeName(type));
        m.put("enabled", state != null && state.enabled());
        m.put("active", Server.getInstance().getWorldById(worldId) != null);
        m.put("profileAvailable", state != null && service.configured().containsKey(worldId));
        return m;
    }

    /**
     * A world the Worlds tab lists: every world of the registry, and a world the import found only accounts in while
     * it has characters, so they can be found.
     */
    static boolean listed(WorldRecord record, int characters) {
        return !record.deleted() && (!record.typeUnverified() || record.open() || characters > 0);
    }

    /**
     * The world as the Worlds tab shows it: the saved channel count and its ports beside the running ones (null while
     * it doesn't run), and lockedReasons naming, by action, why one isn't open to it now; for an open world, its reopen
     * names why it couldn't be reopened once closed.
     *
     * @param characters the characters in it now; null when they couldn't be counted
     */
    static Map<String, Object> row(WorldRecord record, WorldFeatureService service, Integer characters) {
        int worldId = record.worldId();
        World world = Server.getInstance().getWorldById(worldId);
        boolean running = world != null;
        Map<Action, Lock> locks = locks(record, running, characters);
        Map<String, Object> m = identity(worldId, record.name(), record.type(), service);
        m.put("state", WorldRules.shown(record, running).name());
        m.put("channels", record.channels());
        m.put("runningChannels", running ? world.getChannels().size() : null);
        m.put("ports", WorldRules.ports(ServerConstants.LOGIN_PORT, worldId, record.channels()));
        m.put("runningPorts", running ? world.getChannels().stream().map(Channel::getPort).toList() : null);
        m.put("characters", characters);
        m.put("online", running ? world.getPlayerCount() : 0);
        m.put("nameEditable", !locks.containsKey(Action.NAME));
        m.put("typeEditable", !locks.containsKey(Action.TYPE));
        m.put("deletable", !locks.containsKey(Action.DELETE));
        m.put("reopenable", !record.open() && !locks.containsKey(Action.REOPEN));
        Map<String, String> reasons = new LinkedHashMap<>();
        locks.forEach((action, lock) -> reasons.put(action.key(), lock.name()));
        m.put("lockedReasons", reasons);
        m.put("pendingType", record.pendingType() == null ? null : WorldConfig.typeName(record.pendingType()));
        m.put("typeUnverified", record.typeUnverified());
        m.put("revision", record.revision());
        return m;
    }

    /** The registry service's rules, and a character found without the record saying so refuses a delete too. */
    private static Map<Action, Lock> locks(WorldRecord record, boolean running, Integer characters) {
        Map<Action, Lock> locks = new EnumMap<>(Action.class);
        if (running || !WorldRules.nameEditable(record)) {
            locks.put(Action.NAME, running || record.everOpened() ? Lock.WAS_LAUNCHED : Lock.HAS_HAD_CHARACTER);
        }
        if (!WorldRules.typeEditable(record)) {
            locks.put(Action.TYPE, Lock.HAS_HAD_CHARACTER);
        }
        if (running) {
            locks.put(Action.DELETE, Lock.WORLD_RUNNING);
        } else if (!WorldRules.deletable(record, false) || characters != null && characters > 0) {
            locks.put(Action.DELETE, Lock.HAS_HAD_CHARACTER);
        }
        // an open world gets the lock it would have once closed and stopped, so a Close can warn; a closing world
        // that still runs can be kept open
        if (record.open() || !running) {
            if (WorldNames.label(record.worldId()) == null) {
                locks.put(Action.REOPEN, Lock.NAME_NOT_OFFERED);
            } else if (record.channels() < WorldRules.MIN_CHANNELS) {
                locks.put(Action.REOPEN, Lock.CHANNELS_OUT_OF_RANGE);
            }
        }
        return locks;
    }
}
