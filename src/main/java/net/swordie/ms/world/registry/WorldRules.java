package net.swordie.ms.world.registry;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.world.registry.WorldRefusal.Reason;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the launcher shows for a world, and what may change about it, from its record and whether it runs. */
public final class WorldRules {

    public static final int MIN_CHANNELS = 1;
    /** The client's channel panel shows 30; the launcher's relay forwards Bera's first 20, so 20 stays the cap. */
    public static final int MAX_CHANNELS = 20;
    public static final int MAX_PORT = 65535;

    public enum Shown {
        NOT_LAUNCHED,
        OPENS_AT_RESTART,
        LIVE,
        CLOSES_AT_RESTART,
        CLOSED
    }

    private WorldRules() {
    }

    /** @param running whether this server process runs the world now */
    public static Shown shown(WorldRecord record, boolean running) {
        if (running) {
            return record.open() ? Shown.LIVE : Shown.CLOSES_AT_RESTART;
        }
        if (record.open()) {
            return Shown.OPENS_AT_RESTART;
        }
        return record.everOpened() ? Shown.CLOSED : Shown.NOT_LAUNCHED;
    }

    /** Only before the first launch: nothing refers to the world yet. */
    public static boolean nameEditable(WorldRecord record) {
        return !record.everOpened() && !record.hadCharacter();
    }

    /** Until a character is made there; a type the import guessed stays editable until the world is reopened. */
    public static boolean typeEditable(WorldRecord record) {
        return !record.hadCharacter() || record.typeUnverified();
    }

    public static boolean deletable(WorldRecord record, boolean running) {
        return !running && !record.hadCharacter();
    }

    /** @return the channel ports of the world, channel 1 first */
    public static List<Integer> ports(int loginPort, int worldId, int channels) {
        List<Integer> ports = new ArrayList<>(channels);
        for (int channel = 1; channel <= channels; channel++) {
            ports.add(loginPort + ServerConstants.CHANNEL_PORTS_PER_WORLD * worldId + channel);
        }
        return ports;
    }

    /**
     * @param reservedPorts the server's other ports (login, launcher API, web API)
     * @throws WorldRefusal the count is outside 1 to {@link #MAX_CHANNELS}, or a port would pass 65535 or be reserved
     */
    public static void checkChannels(int worldId, int channels, int loginPort, Set<Integer> reservedPorts)
            throws WorldRefusal {
        if (channels < MIN_CHANNELS || channels > MAX_CHANNELS) {
            throw new WorldRefusal(Reason.CHANNELS_OUT_OF_RANGE, String.format("A world has %d to %d channels, not %d",
                    MIN_CHANNELS, MAX_CHANNELS, channels),
                    Map.of("channels", channels, "min", MIN_CHANNELS, "max", MAX_CHANNELS));
        }
        for (int port : ports(loginPort, worldId, channels)) {
            if (port > MAX_PORT) {
                throw new WorldRefusal(Reason.PORT_PROBLEM, String.format("World %d's channel port %d would pass %d",
                        worldId, port, MAX_PORT), Map.of("worldId", worldId, "port", port, "max", MAX_PORT));
            }
            if (reservedPorts.contains(port)) {
                throw new WorldRefusal(Reason.PORT_PROBLEM, String.format("World %d's channel port %d is one of the "
                        + "server's other ports", worldId, port), Map.of("worldId", worldId, "port", port));
            }
        }
    }
}
