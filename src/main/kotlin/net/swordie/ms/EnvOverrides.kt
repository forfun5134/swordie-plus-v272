package net.swordie.ms

import java.util.function.Function

/**
 * Settings from environment variables (for containers): any key can be set as SWORDIE_ + the key in capitals with
 * underscores, e.g. net.loginPort as SWORDIE_NET_LOGIN_PORT, data.wzDir as SWORDIE_DATA_WZ_DIR; database.properties'
 * keys take SWORDIE_DB_ (url as SWORDIE_DB_URL). A set variable wins over the files; an empty one is ignored.
 */
object EnvOverrides {

    const val PREFIX: String = "SWORDIE_"
    const val DB_PREFIX: String = PREFIX + "DB_"

    /** The variable for a key: dots and dashes become underscores, and so does each lower-to-upper case change. */
    @JvmStatic
    fun name(prefix: String, key: String): String {
        val sb = StringBuilder(prefix)
        for (i in key.indices) {
            val c = key[i]
            if (c == '.' || c == '-' || c == '_') {
                sb.append('_')
            } else {
                if (Character.isUpperCase(c) && i > 0 && Character.isLetterOrDigit(key[i - 1]) &&
                    !Character.isUpperCase(key[i - 1])
                ) {
                    sb.append('_')
                }
                sb.append(Character.toUpperCase(c))
            }
        }
        return sb.toString()
    }

    /** The key's value from the environment, or null when its variable isn't set (or is blank). */
    @JvmStatic
    fun get(prefix: String, key: String): String? = clean(System.getenv(name(prefix, key)))

    /** The same over another environment (a test's map): the variable's name is the prefix plus the key. */
    @JvmStatic
    fun get(prefix: String, key: String, env: Function<String, String?>): String? =
        clean(env.apply(name(prefix, key)))

    private fun clean(value: String?): String? =
        if (value == null || value.isBlank()) null else value.trim()
}
