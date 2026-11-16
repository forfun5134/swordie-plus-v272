package net.swordie.ms;

import java.util.function.Function;

/**
 * Settings from environment variables (for containers): any key can be set as SWORDIE_ + the key in capitals with
 * underscores, e.g. net.loginPort as SWORDIE_NET_LOGIN_PORT, data.wzDir as SWORDIE_DATA_WZ_DIR; database.properties'
 * keys take SWORDIE_DB_ (url as SWORDIE_DB_URL). A set variable wins over the files; an empty one is ignored.
 */
public final class EnvOverrides {

    public static final String PREFIX = "SWORDIE_";
    public static final String DB_PREFIX = PREFIX + "DB_";

    private EnvOverrides() {
    }

    /** The variable for a key: dots and dashes become underscores, and so does each lower-to-upper case change. */
    public static String name(String prefix, String key) {
        StringBuilder sb = new StringBuilder(prefix);
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '.' || c == '-' || c == '_') {
                sb.append('_');
            } else {
                if (Character.isUpperCase(c) && i > 0 && Character.isLetterOrDigit(key.charAt(i - 1))
                        && !Character.isUpperCase(key.charAt(i - 1))) {
                    sb.append('_');
                }
                sb.append(Character.toUpperCase(c));
            }
        }
        return sb.toString();
    }

    /** The key's value from the environment, or null when its variable isn't set (or is blank). */
    public static String get(String prefix, String key) {
        return get(prefix, key, System::getenv);
    }

    public static String get(String prefix, String key, Function<String, String> env) {
        String value = env.apply(name(prefix, key));
        return value == null || value.isBlank() ? null : value.trim();
    }
}
