package net.swordie.ms;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Settings from server.properties in the server folder (see server.properties.example), on top of
 * resources/server.defaults.properties: the tested setup every server starts with. An environment variable
 * ({@link EnvOverrides}, e.g. SWORDIE_NET_LOGIN_PORT) wins over both.
 */
public final class ServerSettings {

    private static final Logger log = LogManager.getLogger(ServerSettings.class);

    private static final Properties DEFAULTS = loadDefaults();
    private static final Properties PROPS = load(DEFAULTS);
    /** keys already logged as set from the environment */
    private static final Set<String> FROM_ENV = ConcurrentHashMap.newKeySet();

    private ServerSettings() {
    }

    private static Properties loadDefaults() {
        Properties defaults = new Properties();
        Path defaultsFile = Path.of(System.getProperty("user.dir"), "resources", "server.defaults.properties");
        if (Files.isRegularFile(defaultsFile)) {
            try (InputStream in = new FileInputStream(defaultsFile.toFile())) {
                defaults.load(in);
            } catch (IOException e) {
                log.error("Could not read " + defaultsFile + ": " + e.getMessage());
            }
        } else {
            log.error("Missing " + defaultsFile + ": the packet filter is off, unchecked packets can crash the game");
        }
        return defaults;
    }

    /** The server.properties file this server reads. */
    public static Path file() {
        return Path.of(System.getProperty("user.dir"), "server.properties");
    }

    private static Properties load(Properties defaults) {
        Properties props = new Properties(defaults);
        Path file = file();
        if (Files.isRegularFile(file)) {
            try (InputStream in = new FileInputStream(file.toFile())) {
                props.load(in);
            } catch (IOException e) {
                log.error("Could not read " + file + ": " + e.getMessage());
            }
        }
        return props;
    }

    /** The key's value: its environment variable, else server.properties, else the defaults file. */
    private static String value(String key) {
        String fromEnv = EnvOverrides.get(EnvOverrides.PREFIX, key);
        if (fromEnv != null) {
            if (FROM_ENV.add(key)) {
                log.info("Setting " + key + " from " + EnvOverrides.name(EnvOverrides.PREFIX, key));
            }
            return fromEnv;
        }
        return PROPS.getProperty(key);
    }

    /** The value the server uses now: the environment, else server.properties as read at start, else the defaults. */
    public static String current(String key) {
        return value(key);
    }

    /** @return the defaults file's value, or null */
    public static String defaultValue(String key) {
        return DEFAULTS.getProperty(key);
    }

    /** @return server.properties' own value as read at start (or set live since), or null */
    public static String fileValueInUse(String key) {
        Object own = PROPS.get(key);
        return own == null ? null : own.toString();
    }

    public static boolean isFromEnv(String key) {
        return EnvOverrides.get(EnvOverrides.PREFIX, key) != null;
    }

    /** Uses a new server.properties value now, for a setting read each time it is used; null goes back to the default. */
    public static void setLive(String key, String value) {
        if (value == null) {
            PROPS.remove(key);
        } else {
            PROPS.setProperty(key, value);
        }
    }

    public static String getString(String key, String def) {
        String value = value(key);
        return value == null || value.isBlank() ? def : value.trim();
    }

    /**
     * A comma-separated list from both files: the defaults' entries plus the ones server.properties adds, instead of
     * the live value replacing the default one.
     */
    public static String getMergedList(String key) {
        String base = DEFAULTS.getProperty(key, "");
        String fromEnv = EnvOverrides.get(EnvOverrides.PREFIX, key);
        Object own = fromEnv != null ? fromEnv : PROPS.get(key);
        return own == null ? base.trim() : (base + "," + own).trim();
    }

    public static boolean getBoolean(String key, boolean def) {
        String value = value(key);
        return value == null || value.isBlank() ? def : Boolean.parseBoolean(value.trim());
    }

    public static int getInt(String key, int def) {
        String value = value(key);
        try {
            return value == null || value.isBlank() ? def : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.error("server.properties: " + key + " is not a number: " + value);
            return def;
        }
    }

    public static long getLong(String key, long def) {
        String value = value(key);
        try {
            return value == null || value.isBlank() ? def : Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            log.error("server.properties: " + key + " is not a number: " + value);
            return def;
        }
    }
}
