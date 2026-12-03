package net.swordie.ms

import java.nio.file.Path

/**
 * The server's fixed settings: paths, ports and version. Created on 2/18/2017.
 *
 * `const val` where Java needs a compile-time constant (the `import static` call sites and annotations) and
 * `@JvmField val` where the value comes from `server.properties` or is built from [DIR]: both are real statics.
 */
object ServerConstants {

    @JvmField
    val DIR: String = System.getProperty("user.dir")

    const val LOCALE: Byte = 8

    @JvmField
    val BAT_DIR: String = DIR + "/bat"

    /**
     * Game data (data.wzDir in server.properties): a copy of the client's Data folder, an XML export with one folder
     * per .wz, or binary .wz files.
     */
    @JvmField
    val WZ_DIR: String = ServerSettings.getString("data.wzDir", DIR + "/wz")

    /** Caches built from the game data (data.datDir in server.properties). */
    @JvmField
    val DAT_DIR: String = ServerSettings.getString("data.datDir", DIR + "/dat")

    @JvmField
    val LOG_DIR: String = DIR + "/logs"
    @JvmField
    val SQL_DIR: String = DIR + "/sql"
    @JvmField
    val LOADINS_DIR: String = DIR + "/loadins"

    const val MAX_CHARACTERS: Int = 54

    @JvmField
    val SCRIPT_DIR: String = DIR + "/scripts"

    /** Journey bot data (bots.journeyDir in server.properties; relative paths are under DIR). */
    @JvmField
    val JOURNEY_DIR: String = Path.of(DIR).resolve(ServerSettings.getString("bots.journeyDir", "journey")).toString()

    /** Script probe data (bots.probeDir in server.properties; relative paths are under DIR). */
    @JvmField
    val PROBE_DIR: String = Path.of(DIR).resolve(ServerSettings.getString("bots.probeDir", "probe")).toString()

    @JvmField
    val RESOURCES_DIR: String = DIR + "/resources"
    @JvmField
    val HANDLERS_DIR: String = DIR + "/src/main/java/net/swordie/ms/handlers"
    const val BASE_API_PATH: String = "/api"

    const val VERSION: Short = 272
    const val VERSION_FOR_WZ: Short = 777
    const val MINOR_VERSION: String = "3"

    /** Opcode placeholder for packets with no known value in this version (see InHeader/OutHeader). */
    const val UNVERIFIED_OP: Short = -1

    /** Hotfix data sent to the client at login and laid over the .wz data; none if the file is missing. */
    @JvmField
    val HOTFIX_FILE: String = RESOURCES_DIR + "/Data" + VERSION + ".wz"

    // channel ports follow the login port (LOGIN_PORT + CHANNEL_PORTS_PER_WORLD * world + channel)
    @JvmField
    val LOGIN_PORT: Int = ServerSettings.getInt("net.loginPort", 8484)

    const val CHANNEL_PORTS_PER_WORLD: Int = 100

    @JvmField
    val CLIENT_API_PORT: Int = ServerSettings.getInt("net.clientApiPort", 8483)

    @JvmField
    val WEB_API_PORT: Int = ServerSettings.getInt("net.webApiPort", 3000) // Gets proxied via nginx

    /**
     * The launcher's TCP API on [CLIENT_API_PORT] (login, account creation, account overview; see
     * connection.api.ApiHandler). Off unless server.properties turns it on (net.clientApiEnabled).
     */
    @JvmField
    val CLIENT_API_ENABLED: Boolean = ServerSettings.getBoolean("net.clientApiEnabled", false)

    /** false: the launcher API refuses account creation (the web API has its own switch). */
    @JvmField
    val CLIENT_API_REGISTRATION: Boolean = ServerSettings.getBoolean("net.clientApiRegistration", true)

    /** Minutes a launcher login token may wait for the game to start with it (0 = the web Play now limit). */
    @JvmField
    val CLIENT_API_TOKEN_MINUTES: Int = ServerSettings.getInt("net.clientApiTokenMinutes", 60)

    /** Minutes without a request before a launcher connection is closed (0 = never). */
    @JvmField
    val CLIENT_API_IDLE_MINUTES: Int = ServerSettings.getInt("net.clientApiIdleMinutes", 60)

    /** Open launcher connections allowed per address. */
    @JvmField
    val CLIENT_API_MAX_PER_ADDRESS: Int = ServerSettings.getInt("net.clientApiMaxPerAddress", 4)

    const val SERVER_NAME: String = "Swordie Plus"

    /**
     * Leave staff accounts (GMs, admins, testers) and their characters out of public rankings, online lists and
     * totals.
     */
    const val WEB_HIDE_STAFF: Boolean = false

    /** Ask search engines not to index the web API: robots.txt and an X-Robots-Tag header. */
    const val WEB_NO_SEARCH_ENGINES: Boolean = true

    /** false (web.registration): nobody can create accounts through the web API or the launcher */
    @JvmField
    val WEB_REGISTRATION_ENABLED: Boolean = ServerSettings.getBoolean("web.registration", true)

    /** How many accounts one address may create per hour (web.accountsPerHour, 0: no limit). */
    @JvmField
    val WEB_ACCOUNTS_PER_ADDRESS_PER_HOUR: Int = ServerSettings.getInt("web.accountsPerHour", 3)

    const val CHAT_PORT: Short = 0

    /**
     * Timing log of packets, timer tasks, maps and database statements (slow ones right away, a summary every
     * 10 minutes in logs/perf.log). See net.swordie.ms.util.PerfLog.
     */
    const val PERF_LOG: Boolean = true

    /**
     * The Discord webhook for server announcements (first line: the webhook address; empty or missing: off).
     * See net.swordie.ms.world.DiscordRelay.
     */
    @JvmField
    val DISCORD_WEBHOOK_FILE: String = DIR + "/discord-webhook.txt"

    /** BCrypt cost (log2 of the rounds). Passwords hashed with a lower cost are re-hashed at their next login. */
    const val BCRYPT_ITERATIONS: Int = 12

    /**
     * true: logins, registrations and password changes through the web API are only accepted over HTTPS (from a
     * proxy such as Cloudflare Tunnel or nginx that says X-Forwarded-Proto: https), from programs on this PC, or
     * (WEB_ALLOW_HTTP_FROM_LAN) from the local network. Set in server.properties (web.requireHttps).
     */
    @JvmField
    val WEB_REQUIRE_HTTPS: Boolean = ServerSettings.getBoolean("web.requireHttps", true)

    @JvmField
    val WEB_ALLOW_HTTP_FROM_LAN: Boolean = ServerSettings.getBoolean("web.allowHttpFromLan", true)

    // Contributed by Arixal (from GitLab).
    /**
     * true only with a proxy on this PC in front of the web API (nginx, Cloudflare Tunnel): a request from this PC
     * then counts as the address the proxy appended to X-Forwarded-For. Off, any local program could pick the address
     * the login limits are kept for. Set in server.properties (web.trustForwardedFor).
     */
    @JvmField
    val WEB_TRUST_FORWARDED_FOR: Boolean = ServerSettings.getBoolean("web.trustForwardedFor", false)

    /**
     * IPs and CIDR ranges (comma separated) of proxies and websites that call the web API for their visitors: their
     * X-Forwarded-For is the visitor's address and their X-Forwarded-Proto: https counts as secure
     * (web.trustedProxies).
     */
    @JvmField
    val WEB_TRUSTED_PROXIES: String = ServerSettings.getString("web.trustedProxies", "")

    /**
     * The web API's own HTTPS port (web.httpsPort, 0: off); needs web.httpsKeystore or web.httpsCert and
     * web.httpsKey.
     */
    @JvmField
    val WEB_HTTPS_PORT: Int = ServerSettings.getInt("web.httpsPort", 0)

    @JvmField
    val WEB_HTTPS_KEYSTORE: String = ServerSettings.getString("web.httpsKeystore", "")

    @JvmField
    val WEB_HTTPS_KEYSTORE_PASSWORD: String = ServerSettings.getString("web.httpsKeystorePassword", "")

    @JvmField
    val WEB_HTTPS_CERT: String = ServerSettings.getString("web.httpsCert", "")

    @JvmField
    val WEB_HTTPS_KEY: String = ServerSettings.getString("web.httpsKey", "")

    @JvmField
    val WEB_SERVICE_KEY: String = ServerSettings.getString("web.serviceKey", "")

    @JvmField
    val WEB_REWARD_MAX_AMOUNT: Int = ServerSettings.getInt("web.rewardMaxAmount", 100_000)

    @JvmField
    val WEB_RENAME_COOLDOWN_DAYS: Int = ServerSettings.getInt("web.renameCooldownDays", 30)

    @JvmField
    val WEB_RENAME_COST_MAPLE_POINTS: Int = ServerSettings.getInt("web.renameCostMaplePoints", 0)

    @JvmField
    val WEB_GIVE_MAX_QUANTITY: Int = ServerSettings.getInt("web.giveMaxQuantity", 9999)

    const val TOKEN_EXPIRY_TIME: Long = 60 * 24 // 24h
    const val CLEAR_CACHE_RATE: Long = 4 // 24h

    @JvmField
    var CHECK_WZ_ON_LOGIN: Boolean = false

    // Tespia
    const val IS_TESPIA: Boolean = false // set true if Tespia instance of server.

    @JvmField
    val SCRIPT_DIR_TESPIA: String = SCRIPT_DIR + "_tespia"

    /** scripts a Heroic world runs in place of (or on top of) the ordinary ones */
    @JvmField
    val SCRIPT_DIR_HEROIC: String = SCRIPT_DIR + "/heroic"

    @JvmField
    val WZ_HASH: ByteArray = byteArrayOf(
        0x75, 0x8D.toByte(), 0xCC.toByte(), 0x19, 0xDA.toByte(), 0xE2.toByte(), 0x21, 0x8E.toByte(),
        0xDD.toByte(), 0x66, 0xA2.toByte(), 0x36, 0xD4.toByte(), 0xF5.toByte(), 0x64, 0x10,
    ) // generated by SHA1
}
