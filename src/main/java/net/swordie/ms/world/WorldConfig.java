package net.swordie.ms.world;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import net.swordie.ms.enums.WorldId;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class WorldConfig {

    private static final Logger log = LogManager.getLogger(WorldConfig.class);
    private static final int UNREADABLE_CHANNEL_COUNT = 0;
    private static final String INTERACTIVE = "interactive";
    private static final String HEROIC = "heroic";

    private WorldId worldId;
    private WorldType worldType = WorldType.Normal;

    private String name;

    private int maxChannels;

    private String eventMessage;

    private int mobExpMultiplier;

    private int nxExpMultiplier;

    /** @deprecated worlds come from the world registry, not world files; {@link World#getConfig} is always null */
    @Deprecated(forRemoval = true)
    public static WorldConfig byConfigFile(File file) {
        try (InputStream input = new FileInputStream(file)) {

            Properties prop = new Properties();

            // load a properties file
            prop.load(input);

            var cfg = new WorldConfig();
            var enabled = Boolean.parseBoolean(prop.getProperty("world.enabled"));
            if (!enabled) {
                return null;
            }
            try {
                cfg.worldType = parseWorldType(prop.getProperty("world.type"));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(file.getPath() + ": " + e.getMessage(), e);
            }
            cfg.worldId = WorldId.fromConfig(prop.getProperty("world.id"));
            cfg.name = prop.getProperty("world.name");
            cfg.maxChannels = Integer.parseInt(prop.getProperty("world.maxChannels"));
            cfg.eventMessage = prop.getProperty("world.eventMessage");
            cfg.mobExpMultiplier = Integer.parseInt(prop.getProperty("world.mobExpMultiplier"));
            cfg.nxExpMultiplier = Integer.parseInt(prop.getProperty("world.nxExpMultiplier"));

            return cfg;
        } catch (IOException ex) {
            log.error("WorldConfig.byConfigFile", ex);
        }

        return null;
    }

    /** What a world file says about its world, enabled or not. */
    public record Descriptor(int worldId, String name, WorldType type, boolean enabled, int maxChannels) {
    }

    /**
     * Reads a world file, disabled ones included, without creating its World. Its id goes through
     * {@link WorldId#fromConfig}, as in {@link #byConfigFile}. Only a file that names a world.id or is enabled is a
     * world file; any other file in the folder (desktop.ini, a README) is skipped with a log line.
     *
     * @return null for a file that isn't a world file
     * @throws IllegalArgumentException a world file's world.id or world.type is missing or invalid, it can't be read
     *                                  whole, or it is enabled and its world.maxChannels is invalid; the message names
     *                                  the file and the setting
     */
    public static Descriptor describe(File file) {
        Properties prop = new Properties();
        String unreadable = null;
        try (InputStream input = new FileInputStream(file)) {
            prop.load(input);
        } catch (IOException | IllegalArgumentException e) {
            unreadable = e.getMessage();
        }
        boolean enabled = Boolean.parseBoolean(prop.getProperty("world.enabled"));
        if (prop.getProperty("world.id") == null && !enabled) {
            if (unreadable == null) {
                log.info(file.getPath() + " names no world.id and isn't enabled: not a world file, skipped.");
            } else {
                log.warn(file.getPath() + " can't be read as a world file (" + unreadable + "): skipped.");
            }
            return null;
        }
        try {
            if (unreadable != null) {
                throw new IllegalArgumentException("can't be read as properties: " + unreadable);
            }
            return new Descriptor(parseWorldId(prop.getProperty("world.id")).getVal(), prop.getProperty("world.name"),
                    parseWorldType(prop.getProperty("world.type")), enabled,
                    maxChannels(file, prop.getProperty("world.maxChannels"), enabled));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(file.getPath() + ": " + e.getMessage(), e);
        }
    }

    private static WorldId parseWorldId(String value) {
        if (value == null) {
            throw new IllegalArgumentException("world.id is missing.");
        }
        try {
            return WorldId.fromConfig(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid world.id '" + value + "'; expected a world name such as Bera.", e);
        }
    }

    /** A disabled world's unreadable channel count only shows as 0; an enabled world needs a real one to start. */
    private static int maxChannels(File file, String value, boolean enabled) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            if (enabled) {
                throw new IllegalArgumentException("Invalid world.maxChannels '" + value + "'; expected a whole number.",
                        e);
            }
            log.warn(file.getPath() + ": " + (value == null ? "no world.maxChannels" : "invalid world.maxChannels '"
                    + value + "'") + " in a disabled world; listed with " + UNREADABLE_CHANNEL_COUNT + " channels.");
            return UNREADABLE_CHANNEL_COUNT;
        }
    }

    /** @deprecated worlds come from the world registry, not world files; {@link World#getConfig} is always null */
    @Deprecated(forRemoval = true)
    public World toWorld() {
        var world = new World(worldId, name, maxChannels, eventMessage, worldType);
        world.setConfig(this);
        return world;
    }

    public static WorldType parseWorldType(String value) {
        if (value == null) {
            return WorldType.Normal;
        }
        return switch (value.trim().toLowerCase(java.util.Locale.ROOT)) {
            case INTERACTIVE -> WorldType.Normal;
            case HEROIC -> WorldType.Reboot;
            default -> throw new IllegalArgumentException("Invalid world.type '" + value
                    + "'; expected interactive or heroic.");
        };
    }

    /** @return the world.type a world file gives this type: heroic or interactive */
    public static String typeName(WorldType type) {
        return type.isHeroic() ? HEROIC : INTERACTIVE;
    }

    public WorldId getWorldId() { return worldId; }

    public String getName() { return name; }

    public WorldType getWorldType() {
        return worldType;
    }

    public int getMobExpMultiplier() {
        return mobExpMultiplier;
    }

    public int getNxExpMultiplier() {
        return nxExpMultiplier;
    }
}
