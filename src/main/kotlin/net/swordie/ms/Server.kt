package net.swordie.ms

import net.swordie.ms.client.AuthInfo
import net.swordie.ms.client.User
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.MaxSlotsModule
import net.swordie.ms.client.character.SolHecateSkins
import net.swordie.ms.client.character.achievement.MapleAchievements
import net.swordie.ms.client.character.dailies.DailiesManager
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.items.SetBoxes
import net.swordie.ms.client.character.skills.info.SkillInfo
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord
import net.swordie.ms.client.friend.FriendshipRingService
import net.swordie.ms.client.rankings.RankingModule
import net.swordie.ms.connection.api.ApiAcceptor
import net.swordie.ms.connection.crypto.MapleCrypto
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.db.DbBackup
import net.swordie.ms.connection.db.IdAssigner
import net.swordie.ms.connection.db.QueuedAccountChanges
import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.connection.netty.ChannelAcceptor
import net.swordie.ms.connection.netty.ChannelHandler
import net.swordie.ms.connection.netty.LoginAcceptor
import net.swordie.ms.connection.netty.SendTrail
import net.swordie.ms.connection.netty.SendTrails
import net.swordie.ms.connection.packet.UserLocal
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.constants.DefinitionsExport
import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.GameConstants
import net.swordie.ms.constants.MobExpConstants
import net.swordie.ms.constants.ServerFeatures
import net.swordie.ms.constants.ServerRates
import net.swordie.ms.enums.ChatType
import net.swordie.ms.enums.WorldId
import net.swordie.ms.ext.ServerHooks
import net.swordie.ms.handlers.PatternHotfixHandler
import net.swordie.ms.handlers.executors.EventManager
import net.swordie.ms.handlers.header.HeaderCheck
import net.swordie.ms.life.Familiar
import net.swordie.ms.loaders.ArtifactData
import net.swordie.ms.loaders.DataClasses
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.DropData
import net.swordie.ms.loaders.ErdaLinkData
import net.swordie.ms.loaders.EtcData
import net.swordie.ms.loaders.EventListData
import net.swordie.ms.loaders.FamiliarData
import net.swordie.ms.loaders.FieldData
import net.swordie.ms.loaders.HexaCoreData
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.loaders.MobData
import net.swordie.ms.loaders.NpcData
import net.swordie.ms.loaders.QuestData
import net.swordie.ms.loaders.ReactorData
import net.swordie.ms.loaders.RidingSkillData
import net.swordie.ms.loaders.SkillData
import net.swordie.ms.loaders.StringData
import net.swordie.ms.loaders.SymbolTargetData
import net.swordie.ms.loaders.VCoreData
import net.swordie.ms.scripts.ScriptManagerImpl
import net.swordie.ms.util.ErrorLogger
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.Loader
import net.swordie.ms.util.PerfLog
import net.swordie.ms.util.ResetClock
import net.swordie.ms.util.Util
import net.swordie.ms.world.AutoSave
import net.swordie.ms.world.SeasonalEvents
import net.swordie.ms.world.ServerEvents
import net.swordie.ms.world.TransferInfo
import net.swordie.ms.world.World
import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.auction.AuctionItem
import net.swordie.ms.world.registry.WorldRegistryService
import net.swordie.ms.world.registry.WorldRegistryStore
import net.swordie.ms.world.shop.cashshop.CashItemInfo
import net.swordie.ms.world.shop.cashshop.CashShop
import net.swordie.ms.world.settings.WorldFeatureService
import net.swordie.ms.world.settings.WorldSettingsStartup
import net.swordie.orm.connection.HikariCPDataSource
import net.swordie.orm.dao.SworDaoFactory
import net.swordie.orm.dao.UserDao
import net.swordie.orm.migration.MigrationManager
import net.swordie.webapi.WebApi
import net.swordie.webapi.routes.TradeLogRoute
import org.apache.logging.log4j.LogManager
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.io.PrintWriter
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.sql.Connection
import java.sql.SQLException
import java.time.LocalDateTime
import java.util.LinkedHashMap
import java.util.Locale
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.function.IntPredicate
import java.util.function.Predicate

/**
 * Created on 2/18/2017.
 */
open class Server : Properties() {

    /**
     * The steps of a start once the database is connected, in the order [start] runs them; a test stands in for
     * each of them to watch that order without game data or sockets.
     */
    interface Startup {
        /** sql/migration (db.migrateOnStart): false stops the start, the migrations say why */
        fun migrate(): Boolean

        /** @return whether this start runs the migrations, for the advice when the world settings tables are missing */
        fun migratesOnStart(): Boolean

        /** @return test.readMostly: the database is the live server's, so this start may not write world settings */
        fun sharesLiveDatabase(): Boolean

        /** A connection for setting up the world settings, for their later saves and for recording first openings. */
        @Throws(SQLException::class)
        fun settingsConnection(): Connection

        /** The world files (resources/world): only the one-time import into the world registry reads them. */
        fun worldDirectory(): File

        /** The start stopped before anything opened. */
        fun stopped(reason: String?, cause: Exception?)

        /** The id assigners, rates, server-wide settings, exports and game data: false stops the start */
        fun loadData(): Boolean

        /**
         * Makes these worlds, each with its game settings.
         *
         * @param worlds the open worlds of the registry as the settings were made ready from it, in world order
         */
        fun buildWorlds(worlds: List<WorldConfig.Descriptor>)

        /** The launcher API and the login port. */
        fun openLogin()

        /** The worlds' data, their channel ports and the services. */
        fun openWorlds()
    }

    /** The start of this server process. */
    private inner class LiveStartup(private val startNow: Long) : Startup {

        override fun migrate(): Boolean = migrateDatabase()

        override fun migratesOnStart(): Boolean = migrationsEnabled()

        override fun sharesLiveDatabase(): Boolean = Server.sharesLiveDatabase()

        @Throws(SQLException::class)
        override fun settingsConnection(): Connection = HikariCPDataSource.getConnection()

        override fun worldDirectory(): File = File(ServerConstants.RESOURCES_DIR, WORLD_FOLDER)

        override fun stopped(reason: String?, cause: Exception?) {
            log.error("Stopped Server start: " + reason, cause)
        }

        override fun loadData(): Boolean = loadGameData()

        override fun buildWorlds(worlds: List<WorldConfig.Descriptor>) {
            loadAndAddWorlds(worlds)
        }

        override fun openLogin() {
            openLoginAcceptors()
        }

        override fun openWorlds() {
            openWorldsAndServices(startNow)
        }
    }

    private var shuttingDown = false
    private var minsRemaining = 0
    private var scheduledMinutes = 0

    private val worldList: MutableList<World> = ArrayList()
    private val sendTrails = SendTrails()
    private val users: MutableMap<Int, User> = ConcurrentHashMap() // also read by the web API's threads
    private var shop: CashShop? = null
    private val shutdownFutures: MutableSet<ScheduledFuture<*>> = HashSet()
    private var webApi: WebApi? = null
    private var itemExpiryFuture: ScheduledFuture<*>? = null
    private var clearCacheFuture: ScheduledFuture<*>? = null
    private var burningFieldsFuture: ScheduledFuture<*>? = null
    private var fieldUpdateFuture: ScheduledFuture<*>? = null
    private var fieldGenerateMobFuture: ScheduledFuture<*>? = null
    private var fieldSpawnHarvestFuture: ScheduledFuture<*>? = null
    private var charUpdateFuture: ScheduledFuture<*>? = null
    private var serverNewDayFuture: ScheduledFuture<*>? = null
    private var rankingRefreshFuture: ScheduledFuture<*>? = null
    private var surpriseMissionFuture: ScheduledFuture<*>? = null
    private var startedAt: LocalDateTime? = null
    private val dailyManager = DailiesManager()

    @Volatile
    private var registry: WorldRegistryService? = null

    open fun getSendTrail(userId: Int): SendTrail = sendTrails.get(userId, System.currentTimeMillis())

    open fun getWorlds(): MutableList<World> = worldList

    /** @return the world registry's changes for this start's worlds and settings; null until the settings are ready */
    open fun getWorldRegistry(): WorldRegistryService? = registry

    open fun getWorldById(id: Int): World? =
        Util.findWithPred(getWorlds(), Predicate { w: World -> w.getWorldId().getVal() == id })

    /**
     * Starts the server once the database is connected: the migrations, then the world registry and each world's game
     * settings, set up, committed and in effect before anything reads them, then the data, the registry's open worlds
     * and their ports, and last each world's first opening. When the world settings can't be set up, no world is made
     * and no port opens.
     *
     * @return false when the start stopped (the startup says why)
     */
    open fun start(startup: Startup): Boolean {
        if (!startup.migrate()) {
            return false
        }
        // the world settings' connections come from the startup, so a test can watch every statement they run
        val connections = WorldFeatureService.Connections { startup.settingsConnection() }
        val worldSettings: WorldFeatureService
        try {
            worldSettings = WorldSettingsStartup.prepare(
                connections, startup.worldDirectory(), ServerFeatures.configuredPreset(),
                startup.migratesOnStart(), startup.sharesLiveDatabase()
            )
        } catch (e: WorldSettingsStartup.NotReadyException) {
            startup.stopped(e.message, e)
            return false
        }
        ServerFeatures.installWorldFeatures(worldSettings)
        registry = WorldRegistryService(
            connections, worldSettings, IntPredicate { worldId -> getWorldById(worldId) != null }
        )
        if (!startup.loadData()) {
            return false
        }
        val worlds: List<WorldConfig.Descriptor>
        try {
            worlds = worldsToOpen(worldSettings)
            startup.buildWorlds(worlds)
        } catch (e: IllegalStateException) {
            startup.stopped(e.message, e)
            return false
        } catch (e: IllegalArgumentException) {
            startup.stopped(e.message, e)
            return false
        }
        startup.openLogin()
        startup.openWorlds()
        if (!startup.sharesLiveDatabase()) {
            recordFirstOpenings(startup, worlds)
        }
        return true
    }

    private fun init(args: Array<String>) {
        log.info(
            String.format("Starting server. Version: %s.%s", ServerConstants.VERSION, ServerConstants.MINOR_VERSION)
        )
        val startNow = System.currentTimeMillis()
        HeaderCheck.run()
        DatabaseManager.init()

        log.info("Initialized database in " + (System.currentTimeMillis() - startNow) + "ms.")
        start(LiveStartup(startNow))
    }

    private fun migrateDatabase(): Boolean {
        // sql/migration files above the newest one in migration_history (db.migrateOnStart, on unless test.readMostly)
        if (migrationsEnabled() && !MigrationManager.start()) {
            log.error("Stopped Server start due to Migration Failure.")
            return false
        }
        return true
    }

    private fun loadGameData(): Boolean {
        // Durable item identities include Heroic receipt tables created by startup migrations.
        initIdAssigners()
        ServerRates.load() // the rates in the server_rates table
        ServerFeatures.load() // the server-wide settings in the server_features table (re-read on reloadFeatures)
        ResetClock.init() // the reset time zone (reset_time_zone), before anything reads a day
        if (!TEST_READ_MOSTLY) {
            DefinitionsExport.writeAtBoot() // control/definitions.json + features-active.json for Server Control
            QueuedAccountChanges.applyAtBoot() // Server Control's queued account edits, before logins open
        }

        try {
            try {
                checkAndCreateDat()
            } catch (e: IllegalStateException) {
                log.error("Stopped Server start: " + e.message, e)
                return false
            }
            QuestData.ensureDatUpToDate() // before players can log in: rebuilding it while quests are read isn't safe
            NpcData.ensureDatUpToDate() // the same for npcs.dat
            loadWzData()
        } catch (e: IllegalAccessException) {
            log.error("Server.init", e)
        } catch (e: InvocationTargetException) {
            log.error("Server.init", e)
        }
        StringData.load()
        EventListData.load()
        FieldData.loadWorldMap()
        ChannelHandler.initHandlers(false)
        FriendshipRingService.initialize()

        MapleCrypto.initialize(ServerConstants.VERSION)
        return true
    }

    private fun openLoginAcceptors() {
        if (ServerConstants.CLIENT_API_ENABLED) {
            Thread(ApiAcceptor(), "launcher-api").start() // net.clientApiEnabled
        }
        Thread(LoginAcceptor()).start()
    }

    private fun openWorldsAndServices(startNow: Long) {
        val start = System.currentTimeMillis()
        VCoreData.loadVCoreData()
        log.info("Loaded VCore data in " + (System.currentTimeMillis() - start) + "ms")

        // read on first use otherwise, inside the first login (about 1.8 s) or the first fight (about 2 s)
        val startLazy = System.currentTimeMillis()
        HexaCoreData.preload()
        ArtifactData.preload()
        ErdaLinkData.preload()
        RidingSkillData.preload()
        PatternHotfixHandler.preload()
        log.info(
            "Preloaded HEXA, artifact, Erda Link, riding and boss pattern data in " +
                (System.currentTimeMillis() - startLazy) + "ms"
        )

        val startCashShop = System.currentTimeMillis()
        initCashShop()
        log.info("Loaded Cash Shop in " + (System.currentTimeMillis() - startCashShop) + "ms")

        val startFamData = System.currentTimeMillis()
        FamiliarData.loadFamiliarDataInfo()
        log.info("Loaded Familiar Data in " + (System.currentTimeMillis() - startFamData) + "ms")

        for (world in getWorlds()) {
            for (channel in world.getChannels()) {
                val ca = ChannelAcceptor()
                ca.channel = channel
                Thread(ca, channel.getName()).start()
            }
        }
        if (TEST_READ_MOSTLY) {
            // v271 test server: no extensions (bots, probe, Discord, Codex, website), no periodic writers; with
            // test.webApi only the launcher routes
            addTestLaunchToken()
            if (ServerSettings.getBoolean("test.webApi", false)) {
                // the launcher's sign up / log in / game token routes only, on test.bindAddress
                val api = WebApi()
                api.initLauncherOnly(ServerSettings.getString("test.bindAddress", ""))
                webApi = api
            }
            initFieldTimers()
            if (TEST_BOTS) {
                // journey bots and the probe only (test.bots): no Discord, sheet, Codex or website
                ServerHooks.loadOnly("net.swordie.ms.socialbot.SocialBotHooks")
            }
        } else {
            ServerHooks.load()
            val api = WebApi()
            api.init()
            webApi = api

            initTimers()
        }
        // test mode too: a test session's progress is real progress
        AutoSave.start()
        // event gifts that are due: now, for a date missed while the server was off, then every minute
        EventManager.addFixedRateEvent(
            safely(Runnable { ServerEvents.tick() }, "serverEvents"), 0, 60, TimeUnit.SECONDS
        )
        DbBackup.start() // db.backup.hours
        Thread({
            // starts the script engines in the background, so the first script, login or skill use after a restart
            // doesn't wait seconds for them (SCRIPT_ENGINE_NAME alone is a constant and never started anything)
            log.info(String.format("Starting %s script engine.", ScriptManagerImpl.SCRIPT_ENGINE_NAME))
            ScriptManagerImpl.warmUp()
            SkillInfo.warmUp()
            SetBoxes.warmUp()
            SymbolTargetData.warmUp()
            SolHecateSkins.warmUp()
        }, "script-warm-up").start()

        if (!TEST_READ_MOSTLY) {
            dailyManager.initialize()
            log.info("Initialized Dailies Manager")
        }
        log.info(
            String.format(
                "Finished loading server in %dms. Version: %s.%s", System.currentTimeMillis() - startNow,
                ServerConstants.VERSION, ServerConstants.MINOR_VERSION
            )
        )
        ServerHooks.serverStarted()

        setStartedTime(LocalDateTime.now())
        logStartupBanner(System.currentTimeMillis() - startNow)
    }

    /**
     * The last lines of startup, so it's easy to see in the console that the server is up and with which settings.
     */
    private fun logStartupBanner(startupMillis: Long) {
        var channels = 0
        for (world in getWorlds()) {
            channels += world.getChannels().size
        }
        val line = "=".repeat(64)
        log.info(line)
        log.info(
            String.format(
                "  %s is ONLINE (v%s.%s, started in %.1fs)", ServerConstants.SERVER_NAME,
                ServerConstants.VERSION, ServerConstants.MINOR_VERSION, startupMillis / 1000.0
            )
        )
        log.info(
            String.format(
                "  Worlds: %d   Channels: %d   Login port: %d", getWorlds().size, channels,
                ServerConstants.LOGIN_PORT
            )
        )
        // each world's settings read once, for both of its lines
        val settings = LinkedHashMap<World, FeatureValues>()
        for (world in getWorlds()) {
            val values = world.getFeatures()
            settings[world] = values
            log.info("  EXP rate (" + world.getName() + "):  " + MobExpConstants.describe(values))
        }
        log.info(
            String.format(
                "  Drop rate: x%d   Meso rate: x%d   NX rate: x%s", ServerRates.getDropRate(),
                ServerRates.getMesoRate(), ServerRates.getNxRate()
            )
        )
        settings.forEach { (world, values) ->
            log.info(
                "  Scrolls always succeed (" + world.getName() + "): " +
                    yesNo(values.on(ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED)) +
                    "   Star Force always succeeds: " +
                    yesNo(values.on(ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS))
            )
        }
        log.info(line)
    }

    private fun yesNo(on: Boolean): String = if (on) "yes" else "no"

    private fun loadAndAddWorlds(worlds: List<WorldConfig.Descriptor>) {
        for (record in worlds) {
            val world = World(
                WorldId.fromVal(record.worldId()), record.name(), record.maxChannels(),
                NO_EVENT_MESSAGE, record.type()
            )
            worldList.add(world)
            reportCrossWorldRecords(world)
        }
        reportRecordsInNoRunningWorld()
    }

    private fun reportCrossWorldRecords(world: World) {
        val counts = world.crossWorldRecords()
        if (counts.values.any { n -> n > 0 }) {
            log.warn(
                String.format(
                    "[Worlds] %s (%d) leaves out records of another world, kept as they are: %s",
                    world.getName(), world.getWorldId().getVal(), counts
                )
            )
        }
    }

    private fun reportRecordsInNoRunningWorld() {
        val running = worldList.map { w -> w.getWorldId().getVal() }
        val counts = World.recordsInNoRunningWorld(running)
        if (counts.values.any { n -> n > 0 }) {
            log.warn(
                "[Worlds] No running world loads these records (no world, or a world that isn't " +
                    "running), kept as they are: $counts"
            )
        }
    }

    /**
     * v271 test server: a fixed launch token (test.launchToken) for one login (test.launchUser), so the test launcher
     * can start the client without the web API. It is used up on first use like any launch token, then lasts as a login
     * token for this run.
     *
     * The keys are built from [TEST_PREFIX] so the launcher's table check, which looks for the literal key in the
     * sources, can split them at the dot (`test.` + `launchToken`): these are a test server's own settings and never a
     * row of the table a server owner may change.
     */
    private fun addTestLaunchToken() {
        val token = ServerSettings.getString(TEST_PREFIX + "launchToken", "")
        val name = ServerSettings.getString(TEST_PREFIX + "launchUser", "")
        if (token.isEmpty() || name.isEmpty()) {
            log.warn("[Test] test.launchToken / test.launchUser not set: no login possible")
            return
        }
        val dao = SworDaoFactory.getByClass(User::class.java) as UserDao
        var user = dao.getByName(name)
        if (user == null && ServerSettings.getBoolean(TEST_PREFIX + "createLaunchUser", false)) {
            // a fresh login made as the launcher's account creation makes it (no characters, no world accounts)
            val created = User(name)
            created.setCharacterSlots(MaxSlotsModule.START_CHARACTERS)
            created.setRegisterIp("127.0.0.1")
            dao.saveOrUpdate(created, null)
            log.info("[Test] created login " + name + " (test.createLaunchUser)")
            user = created
        }
        if (user == null) {
            log.warn("[Test] login " + name + " not found: no login possible")
            return
        }
        val login: User = user
        addLaunchToken(token, login.getId(), false, 24L * 60)
        log.info("[Test] launch token ready for login " + name + " (id " + login.getId() + ")")
    }

    private fun initFieldTimers() {
        fieldUpdateFuture = EventManager.addFixedRateEvent(
            safely(Runnable { updateFields() }, "updateFields"),
            GameConstants.FIELD_UPDATE_FREQ, GameConstants.FIELD_UPDATE_FREQ, TimeUnit.MILLISECONDS
        )
        fieldGenerateMobFuture = EventManager.addFixedRateEvent(
            safely(Runnable { generateMobs() }, "generateMobs"),
            GameConstants.BASE_MOB_RESPAWN_RATE.toLong(), GameConstants.BASE_MOB_RESPAWN_RATE.toLong(),
            TimeUnit.MILLISECONDS
        )
        charUpdateFuture = EventManager.addFixedRateEvent(
            safely(Runnable { updateChars() }, "updateChars"),
            GameConstants.CHAR_UPDATE_FREQ, GameConstants.CHAR_UPDATE_FREQ, TimeUnit.MILLISECONDS
        )
    }

    private fun initTimers() {
        // server
        clearCacheFuture = EventManager.addFixedRateEvent(
            safely(Runnable { clearCache() }, "clearCache"),
            ServerConstants.CLEAR_CACHE_RATE, ServerConstants.CLEAR_CACHE_RATE, TimeUnit.HOURS
        )

        // fields
        burningFieldsFuture = EventManager.addFixedRateEvent(
            safely(Runnable { updateBurningFieldLevel() }, "updateBurningFieldLevel"),
            GameConstants.BURNING_FIELD_TIMER.toLong(), GameConstants.BURNING_FIELD_TIMER.toLong(),
            TimeUnit.MINUTES
        )
        fieldUpdateFuture = EventManager.addFixedRateEvent(
            safely(Runnable { updateFields() }, "updateFields"),
            GameConstants.FIELD_UPDATE_FREQ, GameConstants.FIELD_UPDATE_FREQ, TimeUnit.MILLISECONDS
        )
        fieldGenerateMobFuture = EventManager.addFixedRateEvent(
            safely(Runnable { generateMobs() }, "generateMobs"),
            GameConstants.BASE_MOB_RESPAWN_RATE.toLong(), GameConstants.BASE_MOB_RESPAWN_RATE.toLong(),
            TimeUnit.MILLISECONDS
        )
        fieldSpawnHarvestFuture = EventManager.addFixedRateEvent(
            safely(Runnable { generateHarvests() }, "generateHarvests"),
            GameConstants.HARVEST_TIMER.toLong(), GameConstants.HARVEST_TIMER.toLong(),
            TimeUnit.MINUTES
        )

        // char
        charUpdateFuture = EventManager.addFixedRateEvent(
            safely(Runnable { updateChars() }, "updateChars"),
            GameConstants.CHAR_UPDATE_FREQ, GameConstants.CHAR_UPDATE_FREQ, TimeUnit.MILLISECONDS
        )
        scheduleNewDay()
        scheduleClockResend()
        itemExpiryFuture = EventManager.addFixedRateEvent(
            safely(Runnable { checkForItemExpiries() }, "checkForItemExpiries"),
            GameConstants.EXPIRY_TIME_CHECK, GameConstants.EXPIRY_TIME_CHECK, TimeUnit.MINUTES
        )

        // rankings
        rankingRefreshFuture = EventManager.addFixedRateEvent(
            safely(Runnable { RankingModule.refresh() }, "refresh"), 0,
            GameConstants.RANKING_REFRESH_FREQ.toLong(), TimeUnit.HOURS
        )
        MapleAchievements.preloadRanks()

        // surprise missions
        surpriseMissionFuture = EventManager.addFixedRateEvent(
            safely(Runnable { giveSurpriseMissions() }, "giveSurpriseMissions"),
            GameConstants.SURPRISE_MISSION_TRY_FREQUENCY.toLong(),
            GameConstants.SURPRISE_MISSION_TRY_FREQUENCY.toLong(), TimeUnit.MINUTES
        )

        // timed item replacements, every minute
        EventManager.addFixedRateEvent(
            safely(Runnable { SeasonalEvents.tick() }, "seasonalEvents"), 1, 1, TimeUnit.MINUTES
        )
    }

    /** Runs onNewDay at each daily reset (midnight in the reset time zone, ResetClock), rescheduled each time. */
    private fun scheduleNewDay() {
        val delay = Math.max(1000L, ResetClock.nextDailyReset() - System.currentTimeMillis() + 1000)
        val newDay = safely(Runnable { onNewDay() }, "onNewDay")
        serverNewDayFuture = EventManager.addEvent(
            Runnable {
                try {
                    newDay.run()
                } finally {
                    scheduleNewDay()
                }
            },
            delay, TimeUnit.MILLISECONDS
        )
    }

    /**
     * At each daylight-saving change of the reset zone, sends the clock again to everyone online: the client counts
     * forward from the wall time it was last given, so it would stay an hour off until its next map change.
     */
    private fun scheduleClockResend() {
        val at = ResetClock.nextOffsetChange()
        if (at <= 0) {
            return
        }
        val delay = Math.max(1000L, at - System.currentTimeMillis() + 1000)
        val resend = safely(Runnable { resendClock() }, "resendClock")
        EventManager.addEvent(
            Runnable {
                try {
                    resend.run()
                } finally {
                    scheduleClockResend()
                }
            },
            delay, TimeUnit.MILLISECONDS
        )
    }

    private fun resendClock() {
        var sent = 0
        for (world in getWorlds()) {
            for (chr in world.getChars()) {
                try {
                    chr.write(WvsContext.serverTime())
                    sent++
                } catch (e: RuntimeException) {
                    log.debug("clock resend to " + chr.getId() + " failed", e)
                }
            }
        }
        log.info("[Resets] Reset zone offset changed; clock sent again to " + sent + " characters.")
    }

    /**
     * Invoked on the start of each new day (ResetClock)
     */
    private fun onNewDay() {
        try {
            dailyManager.onNewDayGlobal()
        } finally {
            // Character quest resets must run even if the global account reset fails.
            for (world in getWorlds()) {
                world.onNewDay()
            }
        }
    }

    private fun updateChars() {
        getWorlds().forEach { it.updateChars() }
    }

    private fun updateFields() {
        getWorlds().forEach { it.updateFields() }
    }

    private fun generateMobs() {
        getWorlds().forEach { it.generateMobs() }
    }

    private fun generateHarvests() {
        getWorlds().forEach { it.generateHarvests() }
    }

    private fun checkForItemExpiries() {
        for (world in getWorlds()) {
            world.checkForItemExpiry()
        }
    }

    private fun updateBurningFieldLevel() {
        for (world in getWorlds()) {
            world.updateBurningFieldLevel()
        }
    }

    private fun giveSurpriseMissions() {
        for (world in getWorlds()) {
            world.giveSurpriseMissions()
        }
    }

    private fun initIdAssigners() {
        // the Java signatures are <T extends TrackedObject> void setIdAssigner(IdAssigner<X>): T shows up nowhere, so
        // the type argument is given here rather than left for the compiler to infer
        Item.setIdAssigner<TrackedObject>(IdAssigner<Item>(Item::class.java))
        CashItemInfo.setIdAssigner<TrackedObject>(IdAssigner<CashItemInfo>(CashItemInfo::class.java))
        MatrixRecord.setIdAssigner<TrackedObject>(IdAssigner<MatrixRecord>(MatrixRecord::class.java))
        AuctionItem.setIdAssigner(IdAssigner<AuctionItem>(AuctionItem::class.java))
        Familiar.setIdAssigner<TrackedObject>(IdAssigner<Familiar>(Familiar::class.java))
    }

    /**
     * Regenerates the dat parts that are outdated or whose generation failed before.
     *
     * @return whether anything was regenerated
     */
    private fun checkAndCreateDat() {
        val file = File(ItemData.EQUIPS_FILE)
        var exists = file.exists()
        val datsVersion = readDatsVersion()
        if (exists && datsVersion < DATS_VERSION) {
            // The dats were made by an older WZ reader. Keep them as a backup and let everything be regenerated
            // (including the dats that are made on first load, which only happens when their file is missing).
            val datDir = File(ServerConstants.DAT_DIR)
            val backup = File(
                datDir.absoluteFile.parentFile,
                datDir.name + "_old_" + System.currentTimeMillis()
            )
            if (datDir.renameTo(backup)) {
                log.warn(
                    String.format(
                        "The dat files are outdated (dats.version %d, expected %d). They were moved to %s " +
                            "and will be regenerated from the WZ files.", datsVersion, DATS_VERSION, backup.path
                    )
                )
                exists = false
            } else {
                log.error(
                    "The dat files are outdated, but the dat folder could not be moved. Delete it to regenerate them."
                )
            }
        }
        if (!exists) {
            log.info(
                "Dat files cannot be found (at least not the equip dats). All dats will now be generated. " +
                    "This may take a long while."
            )
            Util.makeDirIfAbsent(ServerConstants.DAT_DIR)
            val failed = ArrayList<String>()
            for (c in DataClasses.datCreators) {
                try {
                    val m: Method = c.getMethod("generateDatFiles")
                    m.invoke(null)
                } catch (e: NoSuchMethodException) {
                    failed.add(c.simpleName)
                    log.error("Server.checkAndCreateDat", e)
                } catch (e: IllegalAccessException) {
                    failed.add(c.simpleName)
                    log.error("Server.checkAndCreateDat", e)
                } catch (e: InvocationTargetException) {
                    failed.add(c.simpleName)
                    log.error("Server.checkAndCreateDat", e)
                }
            }
            val parts = Properties()
            for (c in DataClasses.datCreators) {
                val part = c.simpleName
                parts.setProperty(part, if (failed.contains(part)) "0" else requiredPartVersion(part).toString())
            }
            for ((key, value) in DAT_PART_VERSIONS) {
                if (!parts.containsKey(key)) {
                    // made on first load: remove an old one (the dat folder may have been kept) so it's made anew
                    val old = File(ServerConstants.DAT_DIR, "$key.dat")
                    if (old.exists() && !old.delete()) {
                        log.error("Could not delete " + old.path + "; delete it by hand.")
                    }
                    parts.setProperty(key, value.toString())
                }
            }
            writeDatParts(parts)
            if (failed.isNotEmpty()) {
                log.error(
                    "Generating the dat files of " + failed.joinToString(", ") + " failed (see the errors above). " +
                        "They are generated again on the next start."
                )
            }
            // only once they're all made, so an interrupted generation is redone on the next start
            try {
                PrintWriter(FileWriter(File(ServerConstants.DAT_DIR, DATS_VERSION_FILE))).use { pw ->
                    pw.print(DATS_VERSION)
                }
            } catch (e: IOException) {
                log.error("Could not write $DATS_VERSION_FILE", e)
            }
            // The generation leaves the data it read from the WZ files in the loaders' caches, and that isn't the
            // same as what's read back from the dats: the fields read from the WZ files have no MobGens (their mobs
            // are only made into MobGens when a field is read from fields.dat), so no mob would spawn until the
            // server restarts. Clear the caches so everything is read from the new dats, as on a normal start.
            clearDataCaches()
            log.info("Generated all dat files; the server now uses them.")
        } else if (updateDatParts()) {
            clearDataCaches()
            log.info("Regenerated the outdated dat files; the server now uses them.")
        }
        if (!File(StringData.NPC_DEFAULT_LINES_FILE).exists()) {
            try {
                StringData.saveNpcDefaultLines()
            } catch (e: RuntimeException) {
                log.error("Could not make the default NPC dialogue from the game data", e)
            }
        }
    }

    @Throws(IllegalAccessException::class, InvocationTargetException::class)
    open fun loadWzData() {
        val datFolder = ServerConstants.DAT_DIR
        for (c in DataClasses.dataClasses) {
            for (method in c.methods) {
                val annotation = method.getAnnotation(Loader::class.java) ?: continue
                val name = annotation.varName
                val file = File(datFolder, "$name.dat")
                val exists = file.exists()
                val start = System.currentTimeMillis()
                try {
                    method.invoke(c, file, exists)
                } catch (e: InvocationTargetException) {
                    // one bad loader shouldn't leave every loader after it unloaded
                    log.error("Could not load " + name + " with " + c.simpleName + "." + method.name, e.cause)
                    continue
                }
                val total = System.currentTimeMillis() - start
                if (exists) {
                    log.info(String.format("Took %dms to load from %s", total, file.name))
                } else {
                    log.info(String.format("Took %dms to load using %s", total, name))
                }
            }
        }
    }

    open fun getTransferInfo(charId: Int, worldId: Int): TransferInfo? {
        val world = getWorldById(worldId) ?: return null
        for (c in world.getChannels()) {
            if (c.getTransfers().containsKey(charId)) {
                return c.getTransfers()[charId]
            }
        }
        return null
    }

    open fun clearCache() {
        try {
            DropData.clear()
            FieldData.clear()
            ItemData.clear()
            MobData.clear()
            NpcData.clear()
            QuestData.clear()
            SkillData.clear()
            ReactorData.clear()
            EtcData.clear()
            DataTable.clear()
            ScriptManagerImpl.clear()
            for (world in getWorlds()) {
                world.clearCache()
            }
            purgeExpiredTokens()
            ChannelHandler.initHandlers(true)
            TradeLogRoute.usernames.clear()
        } catch (e: Exception) {
            ErrorLogger.logAsClientError(e)
        }
    }

    private fun purgeExpiredTokens() {
        val tokens = HashMap(tokenStore)
        val toRemove = HashSet<String>()
        for ((key, info) in tokens) {
            if (isExpired(info)) {
                toRemove.add(key)
            }
        }
        toRemove.forEach { removeUserFromAuthToken(it) }
    }

    open fun initCashShop() {
        shop = CashShop()
    }

    open fun getCashShop(): CashShop? = shop

    open fun addUser(user: User) {
        users[user.getId()] = user
    }

    open fun removeUser(user: User?) {
        if (user == null) {
            return
        }
        // Remove from transfer
        for (world in getWorlds()) {
            world.removeUserFromTransfer(user)
        }

        users.remove(user.getId())
        removeCharsByUser(user)
    }

    /** Whether the account is in the game now: logged in, and its connection (or the transfer it is in) still open. */
    open fun isPlaying(user: User): Boolean {
        if (!isUserLoggedIn(user)) {
            return false
        }
        var live = getUserById(user.getId())
        if (live == null) {
            live = getUserFromTransfer(user.getId())
        }
        return live != null && !live.isClientDisconnected()
    }

    open fun isUserLoggedIn(user: User): Boolean =
        users.containsKey(user.getId()) || isInTransfer(user)

    open fun isInShutdown(): Boolean = shuttingDown

    open fun setInShutdown(inShutdown: Boolean) {
        shuttingDown = inShutdown
    }

    open fun getMinutesRemaining(): Int = minsRemaining

    open fun setMinutesRemaining(minutesRemaining: Int) {
        this.minsRemaining = minutesRemaining
    }

    open fun getShutdownScheduledMinutes(): Int = scheduledMinutes

    open fun setShutdownScheduledMinutes(shutdownScheduledMinutes: Int) {
        this.scheduledMinutes = shutdownScheduledMinutes
    }

    open fun getStartedTime(): LocalDateTime? = startedAt

    open fun setStartedTime(startedTime: LocalDateTime?) {
        this.startedAt = startedTime
    }

    private fun getAuthTokens(): MutableMap<String, AuthInfo> = tokenStore

    open fun getAuthInfo(key: String?): AuthInfo? = if (key == null) null else getAuthTokens()[normalizeToken(key)]

    open fun addAuthToken(token: ByteArray, userID: Int, isPlayer: Boolean) {
        val tokenStr = String(token)
        val expiryDate = FileTime.fromDate(LocalDateTime.now().plusMinutes(ServerConstants.TOKEN_EXPIRY_TIME))
        val needsToVerifyWz = isPlayer && ServerConstants.CHECK_WZ_ON_LOGIN
        val entry = AuthInfo(userID, expiryDate, false, needsToVerifyWz)
        getAuthTokens()[normalizeToken(tokenStr)] = entry
    }

    /**
     * Adds a token from a launch token request. It only works for starting the game (not as a
     * web API login), and only within [LAUNCH_TOKEN_MINUTES] minutes; once the game has used it, it lasts as
     * long as a login token, so going back to the login screen in that game keeps working.
     */
    open fun addLaunchToken(token: String, userID: Int, isPlayer: Boolean) {
        val expiryDate = FileTime.fromDate(LocalDateTime.now().plusMinutes(LAUNCH_TOKEN_MINUTES))
        val needsToVerifyWz = isPlayer && ServerConstants.CHECK_WZ_ON_LOGIN
        val entry = AuthInfo(userID, expiryDate, false, needsToVerifyWz)
        entry.setLaunchToken(true)
        getAuthTokens()[normalizeToken(token)] = entry
    }

    /**
     * [addLaunchToken] with its own waiting time, for the launcher (which logs in first and starts the game later).
     *
     * @return false if the token is already in use (nothing added)
     */
    open fun addLaunchToken(token: String, userID: Int, isPlayer: Boolean, minutes: Long): Boolean {
        val expiryDate = FileTime.fromDate(LocalDateTime.now().plusMinutes(minutes))
        val needsToVerifyWz = isPlayer && ServerConstants.CHECK_WZ_ON_LOGIN
        val entry = AuthInfo(userID, expiryDate, false, needsToVerifyWz)
        entry.setLaunchToken(true)
        return getAuthTokens().putIfAbsent(normalizeToken(token), entry) == null
    }

    /**
     * @return the login id a token (launch or login) belongs to without using it up, or 0 if it's unknown or expired
     */
    open fun peekUserIdFromAuthToken(token: String): Int {
        val authInfo: AuthInfo = getAuthInfo(token) ?: return 0
        if (isExpired(authInfo)) {
            return 0
        }
        return authInfo.getUserId()
    }

    open fun getUserIdFromAuthToken(token: String?, needsWzVerified: Boolean): Int =
        getUserIdFromAuthToken(token, needsWzVerified, null)

    /**
     * @param address the game connection's address: a game token is tied to the address it was first used from, and
     *                lasts [ServerConstants.TOKEN_EXPIRY_TIME] minutes from its last use (the client sends it
     *                again whenever it goes back to the login screen)
     */
    open fun getUserIdFromAuthToken(token: String?, needsWzVerified: Boolean, address: String?): Int {
        if (token == null) {
            return 0
        }

        val authInfo: AuthInfo = getAuthTokens()[normalizeToken(token)] ?: return 0

        if (isExpired(authInfo)) {
            removeUserFromAuthToken(token)
            return 0
        }

        if (authInfo.isLaunchToken()) {
            if (!needsWzVerified) {
                return 0 // a launch token only starts the game; it's not a web API login
            }
            // first use by the game: from now on it lasts like a login token, from this address only
            authInfo.setLaunchToken(false)
            // Contributed by Arixal (from GitLab).
            authInfo.setGameOnly(true)
            authInfo.setGameAddress(address)
        } else if (!needsWzVerified && authInfo.isGameOnly()) {
            return 0 // a used launch token still only starts the game: it's never a web API login
        } else if (needsWzVerified && authInfo.getGameAddress() != null && address != null &&
            authInfo.getGameAddress() != address
        ) {
            return GAME_TOKEN_WRONG_ADDRESS
        }
        if (needsWzVerified) {
            authInfo.setExpiryTime(
                FileTime.fromDate(LocalDateTime.now().plusMinutes(ServerConstants.TOKEN_EXPIRY_TIME))
            )
        }

        var userId = 0
        if (!needsWzVerified || authInfo.isWzVerified() || !authInfo.isNeedsWzVerified()) {
            userId = authInfo.getUserId()
        }

        return userId
    }

    open fun getUserFromAuthToken(token: String): User? {
        val userId = getUserIdFromAuthToken(token, false)

        var user: User? = null
        if (userId > 0) {
            user = getUserById(userId)
            if (user == null) {
                user = userDao.getById(userId)
            }
        }

        return user
    }

    open fun removeUserFromAuthToken(token: String?) {
        if (token != null) {
            getAuthTokens().remove(normalizeToken(token))
        }
    }

    open fun shutdown(minutes: Int) {
        setShutdownScheduledMinutes(minutes)
        setInShutdown(true)
        saveTimeInfo()
        if (minutes != 0) {
            for (world in getWorlds()) {
                for (i in 0 until minutes) {
                    val minsLeft = minutes - i
                    val msg = "[Notice] Server is shutting down in $minsLeft minutes. " +
                        "Please log off safely before the server shuts down."
                    shutdownFutures.add(
                        EventManager.addEvent(
                            Runnable {
                                setMinutesRemaining(minsLeft)
                                world.broadcastPacket(UserLocal.chatMsg(ChatType.Notice2, msg))
                                log.warn(msg)
                            },
                            i.toLong(), TimeUnit.MINUTES
                        )
                    )
                }
            }
            shutdownFutures.add(
                EventManager.addEvent(Runnable { startWorldShutdown() }, minutes.toLong(), TimeUnit.MINUTES)
            )
        } else {
            startWorldShutdown()
        }
    }

    private fun saveTimeInfo() {
        log.info("Writing time info")
        try {
            FileWriter(ServerConstants.LOG_DIR + "/timeinfo.csv", true).use { writer ->
                writer.write("header;count;avgMs\r\n")
                for (info in ChannelHandler.timeInfo.values) {
                    writer.write(String.format("%s", info.toString()))
                    writer.write("\r\n")
                }
            }
        } catch (e: IOException) {
            log.error("Server.saveTimeInfo", e)
        }
        log.info("Wrote time info")
    }

    open fun cancelShutdown() {
        setInShutdown(false)
        if (shutdownFutures.isNotEmpty()) {
            for (sf in shutdownFutures) {
                sf.cancel(false)
            }
            for (world in getWorlds()) {
                world.broadcastPacket(UserLocal.chatMsg(ChatType.Notice2, "[Notice] Cancelled shutdown."))
            }
        }
    }

    open fun removeCharsByUser(user: User?) {
        if (user != null) {
            for (world in getWorlds()) {
                world.removeCharsOfUser(user)
            }
        }
    }

    open fun getUserById(userId: Int): User? = users[userId]

    open fun getPlayerCount(): Int {
        var total = 0
        for (world in getWorlds()) {
            total += world.getPlayerCount()
        }
        return total
    }

    open fun getAuctionsByAccountID(accountId: Int): Set<AuctionItem> {
        val items = HashSet<AuctionItem>()
        for (world in getWorlds()) {
            items.addAll(world.getAuctionsByAccountID(accountId))
        }
        return items
    }

    open fun getActiveUserByIdOrDb(userId: Int): User? {
        var user = getUserById(userId)
        if (user == null) {
            user = userDao.getById(userId)
        }
        return user
    }

    open fun isInTransfer(user: User): Boolean = getUserFromTransfer(user.getId()) != null

    open fun getUserFromTransfer(userId: Int): User? {
        for (w in getWorlds()) {
            val user = w.getUserFromTransfer(userId)
            if (user != null) {
                return user
            }
        }

        return null
    }

    open fun getDailiesManager(): DailiesManager = dailyManager

    open fun getAllOnlineCharacters(): Set<Char> {
        val chars = HashSet<Char>()
        for (world in getWorlds()) {
            chars.addAll(world.getChars())
        }
        return chars
    }

    private fun startWorldShutdown() {
        log.warn("Starting shutdown.")
        val start = System.currentTimeMillis()
        for (world in getWorlds()) {
            world.shutdown()
        }
        AutoSave.markShutdownSaved()
        log.warn(String.format("Shutdown complete, took %dms", System.currentTimeMillis() - start))
        System.exit(0)
    }

    companion object {
        private val userDao: UserDao = SworDaoFactory.getByClass(User::class.java) as UserDao

        private val log = LogManager.getRootLogger()

        private val server = Server()

        private val tokenStore: MutableMap<String, AuthInfo> = ConcurrentHashMap()

        /** The world files' folder in resources. */
        private const val WORLD_FOLDER = "world"

        /** The registry keeps no event message: the world select balloon shows only the buffed channels. */
        private val NO_EVENT_MESSAGE: String? = null

        @JvmField
        val SHOW_EXCEPTIONS: Boolean = true

        /**
         * Logs every packet in and out in hex (log.packets in server.properties, off by default: formatting a dump of
         * each packet slows logins and busy maps). A GM turns it on or off without a restart with !packetlog.
         */
        @Volatile
        @JvmField
        var DEBUG: Boolean = ServerSettings.getBoolean("log.packets", false)

        @JvmField
        var DEBUG_MOVEMENT: Boolean = false

        @JvmField
        var DEBUG_PACKET_TIMES: Boolean = true

        // v265: the reference server never sends the key; turn on only after testing with the client
        @JvmField
        var OPCODE_ENCRYPTION: Boolean = false

        /**
         * The server of this process. @JvmStatic for the callers; `Server()` is public because the start tests make a
         * new one per start (`new Server().start(startup)`), which the Java class allowed.
         */
        @JvmStatic
        fun getInstance(): Server = server

        /** The prefix of the test server's own settings: built up, so the table check can look past it. */
        private const val TEST_PREFIX = "test."

        /** v271 test server: shares the live database, so it runs nothing that writes much (server.properties). */
        @JvmField
        val TEST_READ_MOSTLY: Boolean = ServerSettings.getBoolean("test.readMostly", false)

        /** Test server: journey bots and the probe run in-process (test.bots; dirs bots.journeyDir / bots.probeDir). */
        @JvmField
        val TEST_BOTS: Boolean = TEST_READ_MOSTLY && ServerSettings.getBoolean("test.bots", false)

        /** How long a launch token (see [addLaunchToken]) may wait for the game to use it. */
        @JvmField
        val LAUNCH_TOKEN_MINUTES: Long = Math.max(1L, ServerSettings.getInt("web.launchTokenMinutes", 10).toLong())

        /** The login id a token started the game for, or [GAME_TOKEN_WRONG_ADDRESS] from another address. */
        const val GAME_TOKEN_WRONG_ADDRESS: Int = -1

        /**
         * Version of the dat files as a whole. Bump it when a change to the WZ reading affects every dat file (e.g. the
         * fix of the Unicode string decoding in WzInputStream, version 1), so they all get regenerated once.
         */
        private const val DATS_VERSION = 1
        private const val DATS_VERSION_FILE = "dats.version"

        /**
         * Versions of single parts of the dat files: a generator class of DataClasses.datCreators (its simple name),
         * or a dat that is made on first load (its Loader varName, e.g. setItemInfos). Raise a part's version when its
         * layout or the way it's read from the WZ files changes: on the next start only that part is regenerated
         * (instead of all dat files). Parts not listed are version 1. A part whose generation failed is stored as
         * version 0, so it's tried again on the next start.
         */
        private val DAT_PART_VERSIONS: Map<String, Int> = mapOf(
            // 3: every affectedOtherSkill of a mob skill; 4: SkillStat basicStatUp, w3, w4; 5: info/mes; 6: keyFlags;
            // 7: summon buff icon flag; 8: every delay of an extraSkillInfo node; 9: canNotStealableSkill;
            // 10: mob skill consumeItemCoolTime; 11: SkillStat s3, dummyStr-dummyStr6; 12: skillList, skillList2, ...
            // of each skill; 14: unleashCooltime
            "SkillData" to 14,
            // 8: v265 chair types; 9: ridingSkillID, damageSkinID, slotExpand, incHonorExp, meso, maplepoint;
            // 10: rate coupons, cash pet food pets; 11: equip exceptUpgrade; 12: addTime, maxDays, protectTime,
            // stateChangeItem, limitMin, spec cures; 13: info/exp, consumeItem (raise items); 14: equip Etuc;
            // 15: Bypass Key minusLevel, selectedSlot; 16: pet lifeWaterType; 17: equip incMHPr, incMMPr (an item's
            // own Max HP/MP %); 18: info/condition minGrade, maxGrade (Circulators); 19: info/nickSkill (the skill a
            // title carries); 20: pet consumeHP; 21: equip tucIgnoreForPotential, timeLimited, tutorial;
            // 22: info/successRates (scrolls); 23: equip undecomposable; 24: the game data's slotMax (23 kept the
            // 32,767 Spell Trace cap); 25: a bag's spec/type as its bag type; 26: equip unchangeable
            "ItemData" to 26,
            "VCoreData" to 3,
            "setItemInfos" to 3,
            // Rebuild map geometry and life placements from v272 WZ.
            "FieldData" to 5,
            "ReactorData" to 2,
            "StringData" to 3,
            // 3: info/ex; 4: HitParts; 5: info/ignoreMovable; 6: info/damagedByMob; 7: info/quanahExp; 8: frame box;
            // 9: revives in Mob.wz order
            "MobData" to 9,
            // 2: trunkGet/trunkPut -1 when absent (v265 keepers have 0); 3: info/forceMove; 4: refresh templates
            // from v272 WZ
            "NpcData" to 4,
            // 2: sessions, groups and mobs from Etc.wz/mobCollection.img (v1 had regions only)
            "mobCollectionRegions" to 2,
            "commodityItems" to 3,
            // 2: every EliteMobSkill.img row with its own level (v1 kept one level per skill)
            "eliteMobSkills" to 2,
        )
        private const val DAT_PARTS_FILE = "dats.parts"

        private fun requiredPartVersion(part: String): Int = DAT_PART_VERSIONS.getOrDefault(part, 1)

        private fun clearDataCaches() {
            DropData.clear()
            FieldData.clear()
            ItemData.clear()
            MobData.clear()
            NpcData.clear()
            QuestData.clear()
            SkillData.clear()
            ReactorData.clear()
            EtcData.clear()
        }

        private fun readDatsVersion(): Int {
            val versionFile = File(ServerConstants.DAT_DIR, DATS_VERSION_FILE)
            if (!versionFile.exists()) {
                return 0
            }
            return try {
                BufferedReader(FileReader(versionFile)).use { br -> br.readLine()?.trim()?.toInt() ?: 0 }
            } catch (e: IOException) {
                0
            } catch (e: NumberFormatException) {
                0
            }
        }

        /**
         * Whether this is a test server on the live server's database (test.readMostly), which writes no world
         * settings or registry.
         */
        @JvmStatic
        fun sharesLiveDatabase(): Boolean = TEST_READ_MOSTLY && !migrationsEnabled()

        /** db.migrateOnStart: on, unless this is a test server on the live database (test.readMostly). */
        private fun migrationsEnabled(): Boolean = ServerSettings.getBoolean("db.migrateOnStart", !TEST_READ_MOSTLY)

        private fun readDatParts(): Properties {
            val props = Properties()
            val file = File(ServerConstants.DAT_DIR, DAT_PARTS_FILE)
            if (file.exists()) {
                try {
                    FileReader(file).use { fr -> props.load(fr) }
                } catch (e: IOException) {
                    log.error("Could not read " + DAT_PARTS_FILE, e)
                }
            }
            return props
        }

        private fun writeDatParts(props: Properties) {
            try {
                FileWriter(File(ServerConstants.DAT_DIR, DAT_PARTS_FILE)).use { fw ->
                    props.store(fw, "Versions of the parts of the dat files (see Server.DAT_PART_VERSIONS)")
                }
            } catch (e: IOException) {
                log.error("Could not write " + DAT_PARTS_FILE, e)
            }
        }

        private fun storedPartVersion(props: Properties, part: String): Int {
            return try {
                props.getProperty(part, "1").trim().toInt() // dats made before the parts file: 1
            } catch (e: NumberFormatException) {
                0
            }
        }

        /**
         * Regenerates the dat parts that are outdated or whose generation failed before.
         *
         * @return whether anything was regenerated
         */
        @JvmStatic
        fun updateDatParts(): Boolean {
            val props = readDatParts()
            var changed = false
            val generators = HashSet<String>()
            for (c in DataClasses.datCreators) {
                val part = c.simpleName
                generators.add(part)
                val required = requiredPartVersion(part)
                val stored = storedPartVersion(props, part)
                if (stored >= required) {
                    continue
                }
                log.warn(
                    String.format(
                        "The %s dat files are outdated (part version %d, expected %d): regenerating them.",
                        part, stored, required
                    )
                )
                try {
                    c.getMethod("generateDatFiles").invoke(null)
                    props.setProperty(part, required.toString())
                } catch (e: ReflectiveOperationException) {
                    // its old dat files may have a different layout than the server now reads: don't start with them
                    props.setProperty(part, "0")
                    writeDatParts(props)
                    throw IllegalStateException(
                        "Regenerating the " + part + " dat files failed (see the error). " +
                            "The server can't start with the outdated ones; it tries again on the next start.", e
                    )
                }
                changed = true
            }
            for ((part, required) in DAT_PART_VERSIONS) {
                if (generators.contains(part) || storedPartVersion(props, part) >= required) {
                    continue
                }
                // a dat made on first load: deleting it makes loadWzData make it again from the WZ files
                val file = File(ServerConstants.DAT_DIR, part + ".dat")
                if (file.exists() && !file.delete()) {
                    log.error("Could not delete the outdated " + file.path + "; delete it by hand.")
                    continue
                }
                log.warn(String.format("%s.dat is outdated: it's made again from the WZ files.", part))
                props.setProperty(part, required.toString())
                changed = true
            }
            writeDatParts(props)
            return changed
        }

        /**
         * @param settings the world settings this start made ready, from the registry it read (every world known)
         * @return the registry's open worlds as that read found them, in world order
         * @throws IllegalStateException one isn't a world these settings run: no world may be made
         */
        @JvmStatic
        fun worldsToOpen(settings: WorldFeatureService): List<WorldConfig.Descriptor> {
            val open = settings.configured().values.filter { it.enabled() }
            requireWorldSettings(open, settings)
            return open
        }

        /**
         * @param worlds the worlds to make
         * @throws IllegalStateException one isn't a world this start's settings run
         */
        @JvmStatic
        fun requireWorldSettings(worlds: List<WorldConfig.Descriptor>, settings: WorldFeatureService) {
            for (world in worlds) {
                if (!settings.runs(world.worldId())) {
                    throw IllegalStateException(
                        "World " + world.worldId() + " (" + world.name() + ") isn't one the " +
                            "game settings were made ready to run for this start, so no world was made: start the " +
                            "server again."
                    )
                }
            }
        }

        /**
         * Wraps a timer task: an exception (or Error) escaping a periodic task cancels it for good, silently (e.g. no
         * more mob spawns, daily resets or ranking refreshes until a restart).
         */
        private fun safely(task: Runnable, name: String): Runnable = Runnable {
            val perf = PerfLog.start()
            try {
                task.run()
            } catch (t: Throwable) {
                log.error("Error in timer task $name", t)
            } finally {
                PerfLog.end("timer", name, perf)
            }
        }

        /**
         * Login tokens are compared without case and without anything but letters and digits: the game client can hand
         * the token ("WebStart <token>") back in another form (e.g. upper case, no dashes), and then the login fell
         * back to the first account on this PC.
         */
        @JvmStatic
        fun normalizeToken(token: String?): String =
            token?.replace(Regex("[^A-Za-z0-9]"), "")?.lowercase(Locale.ROOT) ?: ""

        /**
         * The token is unknown or used up: no AuthInfo for it, or one without an expiry date (which the Java treated
         * as invalid too), or one that is past its expiry date.
         */
        private fun isExpired(authInfo: AuthInfo?): Boolean {
            val expiry = authInfo?.getExpiryTime() ?: return true
            return expiry.isExpired()
        }

        /** Each world's first opening, once its channels are open; what can't be written now, the next start writes. */
        private fun recordFirstOpenings(startup: Startup, worlds: List<WorldConfig.Descriptor>) {
            val worldIds = worlds.map { it.worldId() }
            try {
                startup.settingsConnection().use { con ->
                    con.autoCommit = false
                    try {
                        WorldRegistryStore.markOpened(con, worldIds)
                        con.commit()
                    } catch (e: SQLException) {
                        try {
                            con.rollback()
                        } catch (rollback: SQLException) {
                            e.addSuppressed(rollback)
                        }
                        throw e
                    }
                }
            } catch (e: SQLException) {
                log.error(
                    String.format(
                        "[World registry] Couldn't record that world(s) %s opened; the next start records " +
                            "it.", worldIds
                    ), e
                )
            }
        }

        @JvmStatic
        fun main(args: Array<String>) {
            ConsoleLog.start() // logs/console, for the launcher's Logs page
            getInstance().init(args)
        }
    }
}
