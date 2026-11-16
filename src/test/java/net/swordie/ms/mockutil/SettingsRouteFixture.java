package net.swordie.ms.mockutil;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.enums.AccountType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.registry.WorldRegistryService;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.settings.WorldFeatureBootstrap;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldInventory;
import net.swordie.ms.world.settings.WorldSettingsStartup;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.webapi.routes.FeaturesRoute;
import net.swordie.webapi.routes.SettingsRoute;
import net.swordie.webapi.routes.WorldsRoute;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.json.JSONObject;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The settings route tests' running server on the disposable database: world files set up and installed, admin and
 * player logins, the routes on chosen connections, row dumps, connection faults and log capture.
 */
public final class SettingsRouteFixture {
    public static final int BERA = WorldId.Bera.getVal();
    public static final int KRONOS = WorldId.Kronos.getVal();
    public static final int AURORA = WorldId.Aurora.getVal();
    /** A world only an account is in: its file is gone. */
    public static final int RETAINED = WorldId.Kradia.getVal();
    public static final Feature LIVE = Feature.MOB_SPAWN_RATE;
    public static final Feature RESTART = Feature.CUSTOM_EXP_CURVE;
    /** Applies to Heroic worlds only. */
    public static final Feature HEROIC_ONLY = Feature.STORY_SKIP;
    /** Named for Heroic, but every world uses it. */
    public static final Feature HEROIC_NAMED = Feature.HEROIC_MESO_FLAME;
    public static final long WAIT_SECONDS = 30;
    /** The channels each running world of a {@link Session} has. */
    public static final int RUNNING_CHANNELS = 2;
    private static final int FIXTURE_ACCOUNT = 2_000_000_400;
    private static final int ADMIN_USER = 2_000_000_300;
    private static final int PLAYER_USER = 2_000_000_301;
    private static final int OTHER_ADMIN_USER = 2_000_000_302;
    private static final long POLL_MILLIS = 10;

    private SettingsRouteFixture() {
    }

    // ---------------------------------------------------------------------------------------------- worlds

    /**
     * A started server's world settings: these world files imported into an emptied registry, the registry's worlds set
     * up on the database, loaded and installed; all committed.
     */
    public static WorldFeatureService install(HeroicTestDatabase db, File worlds,
                                              WorldFeatureService.Connections connections) throws Exception {
        Map<Integer, Profile> profiles;
        WorldInventory.Snapshot inventory;
        try (Connection con = transaction(db.open())) {
            inventory = inventory(con, worlds);
            profiles = WorldFeatureBootstrap.initialize(HeroicTestDatabase.callerTransaction(con), inventory, null);
            con.commit();
        }
        return install(profiles, inventory, connections);
    }

    /** A service with these profiles and this start's world files, installed. */
    public static WorldFeatureService install(Map<Integer, Profile> profiles, WorldInventory.Snapshot inventory,
                                              WorldFeatureService.Connections connections) {
        WorldFeatureService service = new WorldFeatureService(connections);
        service.load(profiles, inventory);
        FeatureOverrides.installWorldFeatures(service);
        return service;
    }

    /** What V273 leaves on a database, as the other tests expect it; quietly, as the migration runner would echo it. */
    public static void clearWorldSettings(HeroicTestDatabase db) throws Exception {
        db.migrate(WorldSettingsStartup.MIGRATION);
        db.sql("DELETE FROM " + WorldFeatureStore.VALUE_TABLE, "DELETE FROM " + WorldFeatureStore.LOG_TABLE,
                "DELETE FROM " + WorldFeatureStore.PROFILE_TABLE, "DELETE FROM " + WorldFeatureBootstrap.TABLE,
                "INSERT INTO " + WorldFeatureBootstrap.TABLE + " (id, install_origin) VALUES (1, '"
                        + WorldFeatureBootstrap.InstallOrigin.LEGACY.name() + "')",
                "DELETE FROM accounts WHERE id = " + FIXTURE_ACCOUNT);
    }

    /** What V275 leaves on a database: the registry's tables, empty, and its import not run yet. */
    public static void clearWorldRegistry(HeroicTestDatabase db) throws Exception {
        db.migrate(WorldRegistryImport.MIGRATION);
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE, "DELETE FROM " + WorldRegistryStore.FILES_TABLE,
                "UPDATE " + WorldRegistryStore.IMPORT_TABLE + " SET completed = FALSE, completed_at = NULL");
    }

    /**
     * A first start's import of these world files, and of the worlds the database's accounts are in, into an emptied
     * registry, committed.
     *
     * @return every record
     */
    public static Map<Integer, WorldRecord> importWorlds(HeroicTestDatabase db, File worlds) throws Exception {
        clearWorldRegistry(db);
        try (Connection con = transaction(db.open())) {
            WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds);
            Map<Integer, WorldRecord> records = WorldRegistryStore.readAll(con);
            con.commit();
            return records;
        }
    }

    /**
     * What a first start reads after importing these world files, in the caller's transaction: the registry emptied and
     * its import marked not run, the files and the accounts' worlds imported, and the registry's worlds read back.
     */
    public static WorldInventory.Snapshot inventory(Connection con, File worlds) throws Exception {
        try (Statement s = con.createStatement()) {
            s.execute("DELETE FROM " + WorldRegistryStore.TABLE);
            s.execute("DELETE FROM " + WorldRegistryStore.FILES_TABLE);
            s.execute("UPDATE " + WorldRegistryStore.IMPORT_TABLE + " SET completed = FALSE, completed_at = NULL");
        }
        WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds);
        return WorldInventory.read(con);
    }

    /** {@link #inventory(Connection, File)} in a transaction of its own, rolled back: the database keeps nothing. */
    public static WorldInventory.Snapshot inventory(HeroicTestDatabase db, File worlds) throws Exception {
        try (Connection con = transaction(db.open())) {
            WorldInventory.Snapshot inventory = inventory(con, worlds);
            con.rollback();
            return inventory;
        }
    }

    /** Bera (Interactive) and Kronos (Heroic) enabled, Aurora disabled, and an account in Kradia, which has no file. */
    public static File standardWorlds(HeroicTestDatabase db, TemporaryFolder folder) throws Exception {
        File worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"),
                List.of("world.enabled=true", "world.id=Kronos", "world.name=Kronos", "world.type=heroic",
                        "world.maxChannels=2"),
                List.of("world.enabled=false", "world.id=Aurora", "world.name=Aurora", "world.maxChannels=2"));
        db.sql("INSERT INTO accounts (id, worldid) VALUES (" + FIXTURE_ACCOUNT + ", " + RETAINED + ")");
        return worlds;
    }

    /** A fresh install's empty world settings and these world files, one per list of properties. */
    @SafeVarargs
    public static File freshWorlds(HeroicTestDatabase db, TemporaryFolder folder, List<String>... files)
            throws Exception {
        clearWorldSettings(db);
        db.sql("UPDATE " + WorldFeatureBootstrap.TABLE + " SET install_origin = '"
                + WorldFeatureBootstrap.InstallOrigin.FRESH.name() + "'");
        File directory = folder.newFolder();
        for (int i = 0; i < files.length; i++) {
            Files.writeString(new File(directory, "world" + i + ".properties").toPath(),
                    String.join("\n", files[i]) + "\n");
        }
        return directory;
    }

    /**
     * Login tokens for two Admins and a Player, the running worlds the server lists (each with
     * {@link #RUNNING_CHANNELS} channels on their ports), the shared settings in effect as a start reads them, and the
     * shared settings tables and features-active.json as they were, put back by close().
     */
    public static final class Session implements AutoCloseable {
        public final String admin;
        public final String otherAdmin;
        public final String player;
        private final HeroicTestDatabase db;
        private final List<User> users = new ArrayList<>();
        private final List<String> tokens = new ArrayList<>();
        private final List<World> running = new ArrayList<>();
        private final byte[] activeFile;
        private final List<List<Object>> sharedRows;
        private final List<List<Object>> rateRows;
        private final long lastLogId;

        private Session(HeroicTestDatabase db, int[] runningWorlds) throws Exception {
            this.db = db;
            activeFile = Files.exists(DefinitionsExport.ACTIVE) ? Files.readAllBytes(DefinitionsExport.ACTIVE) : null;
            try (Connection con = db.open()) {
                sharedRows = HeroicTestDatabase.rows(con, "SELECT name, value, updated_at, updated_by FROM "
                        + ServerFeatures.TABLE + " ORDER BY name");
                rateRows = HeroicTestDatabase.rows(con, "SELECT name, value, updated_at FROM " + ServerRates.TABLE
                        + " ORDER BY name");
            }
            lastLogId = db.scalar("SELECT COALESCE(MAX(id), 0) FROM " + ServerFeatures.LOG_TABLE);
            FeatureOverrides.set(Map.of());
            assertTrue(ServerFeatures.load());
            for (int worldId : runningWorlds) {
                World world = mock(World.class);
                when(world.getWorldId()).thenReturn(WorldId.fromVal(worldId));
                List<Channel> channels = new ArrayList<>();
                for (int port : WorldRules.ports(ServerConstants.LOGIN_PORT, worldId, RUNNING_CHANNELS)) {
                    Channel channel = mock(Channel.class);
                    when(channel.getChannelId()).thenReturn(channels.size() + 1);
                    when(channel.getPort()).thenReturn(port);
                    channels.add(channel);
                }
                when(world.getChannels()).thenReturn(channels);
                running.add(world);
                Server.getInstance().getWorlds().add(world);
            }
            admin = signIn(ADMIN_USER, AccountType.Admin, "settings-Admin");
            otherAdmin = signIn(OTHER_ADMIN_USER, AccountType.Admin, "settings-OtherAdmin");
            player = signIn(PLAYER_USER, AccountType.Player, "settings-Player");
        }

        public static Session open(HeroicTestDatabase db, int... runningWorlds) throws Exception {
            return new Session(db, runningWorlds);
        }

        private String signIn(int userId, AccountType type, String name) {
            User user = new User();
            user.setId(userId);
            user.setName(name);
            user.setAccountType(type);
            String token = UUID.randomUUID().toString();
            Server.getInstance().addUser(user);
            Server.getInstance().addAuthToken(token.getBytes(StandardCharsets.UTF_8), userId, false);
            users.add(user);
            tokens.add(token);
            return token;
        }

        @Override
        public void close() throws Exception {
            for (int i = 0; i < users.size(); i++) {
                Server.getInstance().removeUser(users.get(i));
                Server.getInstance().removeUserFromAuthToken(tokens.get(i));
            }
            Server.getInstance().getWorlds().removeAll(running);
            FeatureOverrides.clear();
            if (activeFile == null) {
                Files.deleteIfExists(DefinitionsExport.ACTIVE);
            } else {
                Files.write(DefinitionsExport.ACTIVE, activeFile);
            }
            try (Connection con = db.open(); Statement s = con.createStatement()) {
                s.execute("DELETE FROM " + ServerFeatures.TABLE);
                s.execute("DELETE FROM " + ServerFeatures.LOG_TABLE + " WHERE id > " + lastLogId);
                s.execute("DELETE FROM " + ServerRates.TABLE);
                put(con, "INSERT INTO " + ServerFeatures.TABLE + " (name, value, updated_at, updated_by) "
                        + "VALUES (?, ?, ?, ?)", sharedRows);
                put(con, "INSERT INTO " + ServerRates.TABLE + " (name, value, updated_at) VALUES (?, ?, ?)", rateRows);
            }
        }

        private static void put(Connection con, String sql, List<List<Object>> rows) throws SQLException {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (List<Object> row : rows) {
                    for (int i = 0; i < row.size(); i++) {
                        ps.setObject(i + 1, row.get(i));
                    }
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    // ------------------------------------------------------------------------------------------- records

    /** Every settings record: each world's profile, values and history, the shared settings and history, the rates. */
    public static List<List<Object>> settingsRows(HeroicTestDatabase db) throws SQLException {
        List<List<Object>> all = new ArrayList<>();
        try (Connection con = db.open()) {
            for (String sql : List.of(
                    "SELECT * FROM " + WorldFeatureStore.PROFILE_TABLE + " ORDER BY world_id",
                    "SELECT * FROM " + WorldFeatureStore.VALUE_TABLE + " ORDER BY world_id, name",
                    "SELECT * FROM " + WorldFeatureStore.LOG_TABLE + " ORDER BY id",
                    "SELECT * FROM " + ServerFeatures.TABLE + " ORDER BY name",
                    "SELECT * FROM " + ServerFeatures.LOG_TABLE + " ORDER BY id",
                    "SELECT * FROM " + ServerRates.TABLE + " ORDER BY name")) {
                all.addAll(HeroicTestDatabase.rows(con, sql));
            }
        }
        return all;
    }

    /** One world's profile, values and history rows, exactly as stored. */
    public static List<List<Object>> worldRows(HeroicTestDatabase db, int worldId) throws SQLException {
        List<List<Object>> all = new ArrayList<>();
        try (Connection con = db.open()) {
            all.addAll(HeroicTestDatabase.rows(con, "SELECT * FROM " + WorldFeatureStore.PROFILE_TABLE
                    + " WHERE world_id = " + worldId));
            all.addAll(HeroicTestDatabase.rows(con, "SELECT * FROM " + WorldFeatureStore.VALUE_TABLE
                    + " WHERE world_id = " + worldId + " ORDER BY name"));
            all.addAll(HeroicTestDatabase.rows(con, "SELECT * FROM " + WorldFeatureStore.LOG_TABLE
                    + " WHERE world_id = " + worldId + " ORDER BY id"));
        }
        return all;
    }

    public static List<List<Object>> worldHistory(HeroicTestDatabase db, int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT name, old_value, new_value, changed_by FROM "
                    + WorldFeatureStore.LOG_TABLE + " WHERE world_id = " + worldId + " ORDER BY id");
        }
    }

    public static Profile stored(HeroicTestDatabase db, int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return WorldFeatureStore.read(con, worldId);
        }
    }

    // -------------------------------------------------------------------------------------------- routes

    /** The routes as the server runs them, on these connections, as a live server or a test server. */
    public static FeaturesRoute features(AtomicBoolean testServer, WorldFeatureService.Connections connections) {
        return new FeaturesRoute() {
            @Override
            protected Connection connection() throws SQLException {
                return transaction(connections.open());
            }

            @Override
            protected boolean sharesLiveDatabase() {
                return testServer.get();
            }
        };
    }

    public static SettingsRoute settings(AtomicBoolean testServer, WorldFeatureService.Connections connections) {
        return new SettingsRoute() {
            @Override
            protected Connection connection() throws SQLException {
                return transaction(connections.open());
            }

            @Override
            protected boolean sharesLiveDatabase() {
                return testServer.get();
            }
        };
    }

    /** The Worlds tab's routes, on these connections, changing worlds through this registry service. */
    public static WorldsRoute worlds(AtomicBoolean testServer, WorldFeatureService.Connections connections,
                                     WorldRegistryService registry) {
        return new WorldsRoute() {
            @Override
            protected Connection connection() throws SQLException {
                return transaction(connections.open());
            }

            @Override
            protected boolean sharesLiveDatabase() {
                return testServer.get();
            }

            @Override
            protected WorldRegistryService registry() {
                return registry;
            }
        };
    }

    /** A registry service for this start's settings, on these connections; a world runs while the server lists it. */
    public static WorldRegistryService registry(WorldFeatureService.Connections connections,
                                                WorldFeatureService settings) {
        return new WorldRegistryService(connections, settings, worldId -> Server.getInstance().getWorldById(worldId)
                != null);
    }

    /** As the pool hands them out: no statement commits on its own. */
    public static Connection transaction(Connection con) throws SQLException {
        con.setAutoCommit(false);
        return con;
    }

    public static String worldSave(long revision, Map<Feature, ?> values) {
        return new JSONObject(values(values)).put("expectedRevision", revision).toString();
    }

    public static String values(Map<Feature, ?> values) {
        JSONObject sent = new JSONObject();
        values.forEach((feature, value) -> sent.put(feature.getKey(), value));
        return new JSONObject().put("values", sent).toString();
    }

    /** @return the answer a refused request gets: its status, and its body when it has one */
    public static Response refused(ThrowingRunnable call) {
        return assertThrows(WebApplicationException.class, call).getResponse();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> body(Response response) {
        return (Map<String, Object>) response.getEntity();
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> rows(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("features");
    }

    public static Map<String, Object> row(Map<String, Object> answer, Feature feature) {
        return rows(answer).stream().filter(r -> feature.getKey().equals(r.get("key"))).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> presets(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("presets");
    }

    public static String text(Feature feature, Object value) {
        return feature.format(value);
    }

    /** @return a valid live value other than the current one */
    public static int otherLiveValue(Profile profile) {
        return profile.saved().getInt(LIVE) == 150 ? 175 : 150;
    }

    /** What a world-aware editor met: the conflicts, the revisions its loads showed, and its save's answer. */
    public record Recovery(int conflicts, List<Object> revisionsShown, Map<String, Object> answer) {
    }

    /** A world-aware editor: loads the world, saves at its revision, and after a conflict loads and saves again. */
    public static Recovery loadAndSave(FeaturesRoute route, int worldId, Map<Feature, ?> values, String admin) {
        String id = String.valueOf(worldId);
        List<Object> shown = new ArrayList<>();
        int conflicts = 0;
        while (true) {
            Map<String, Object> view = route.features("world", id, admin);
            shown.add(view.get("revision"));
            try {
                return new Recovery(conflicts, shown, route.save(worldSave((long) view.get("revision"), values),
                        "world", id, admin));
            } catch (WebApplicationException e) {
                if (e.getResponse().getStatus() != Response.Status.CONFLICT.getStatusCode() || ++conflicts > 1) {
                    throw new AssertionError("the editor couldn't save after " + conflicts + " conflicts", e);
                }
            }
        }
    }

    // --------------------------------------------------------------------------------------- connections

    @FunctionalInterface
    public interface Wrapper {
        Connection wrap(Connection con);
    }

    private static Object invoke(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** A commit that goes through, then every statement fails: the database went away before the readback. */
    public static Connection failingAfterCommit(Connection con) {
        AtomicBoolean committed = new AtomicBoolean();
        return (Connection) Proxy.newProxyInstance(SettingsRouteFixture.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (committed.get() && method.getName().startsWith("prepare")) {
                        throw new SQLException("Injected: the database went away after the commit");
                    }
                    Object result = invoke(con, method, args);
                    if (method.getName().equals("commit")) {
                        committed.set(true);
                    }
                    return result;
                });
    }

    /** A commit that goes through but answers with an error: its acknowledgement was lost. */
    public static Connection lostCommitAcknowledgement(Connection con) {
        return (Connection) Proxy.newProxyInstance(SettingsRouteFixture.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    Object result = invoke(con, method, args);
                    if (method.getName().equals("commit")) {
                        throw new SQLException("Injected: the commit's acknowledgement was lost");
                    }
                    return result;
                });
    }

    /** A commit the database refuses: the transaction is rolled back and the commit throws. */
    public static Connection refusedCommit(Connection con) {
        return (Connection) Proxy.newProxyInstance(SettingsRouteFixture.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getName().equals("commit")) {
                        con.rollback();
                        throw new SQLException("Injected: the commit was refused");
                    }
                    return invoke(con, method, args);
                });
    }

    /** @return connections whose first one is made by first, and the rest plain or, while broken is set, refused */
    public static WorldFeatureService.Connections firstThen(HeroicTestDatabase db, Wrapper first,
                                                            AtomicBoolean broken) {
        AtomicInteger opened = new AtomicInteger();
        return () -> {
            if (opened.getAndIncrement() == 0) {
                return first.wrap(db.open());
            }
            return refusable(db, broken).open();
        };
    }

    /** @return plain connections, refused while broken is set */
    public static WorldFeatureService.Connections refusable(HeroicTestDatabase db, AtomicBoolean broken) {
        return () -> {
            if (broken.get()) {
                throw new SQLException("Injected: the database can't be reached");
            }
            return db.open();
        };
    }

    /** While open, the server's own pool refuses every connection, as when the database goes away. */
    public static AutoCloseable brokenPool() throws ReflectiveOperationException {
        Field pool = HikariCPDataSource.class.getDeclaredField("ds");
        pool.setAccessible(true);
        Object previous = pool.get(null);
        HikariDataSource closed = new HikariDataSource();
        closed.close();
        pool.set(null, closed);
        return () -> pool.set(null, previous);
    }

    // ------------------------------------------------------------------------------------------ locking

    public static long connectionId(Connection con) throws SQLException {
        try (Statement s = con.createStatement(); ResultSet rs = s.executeQuery("SELECT CONNECTION_ID()")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    /**
     * Waits, from another connection, until the database shows that connection running its revision lock (it waits
     * there while the lock is held), or until it got past that statement; fails after {@link #WAIT_SECONDS}.
     */
    public static void awaitRevisionLock(HeroicTestDatabase db, long connectionId, AtomicBoolean passed)
            throws SQLException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        try (Connection watcher = db.open(); PreparedStatement ps = watcher.prepareStatement("SELECT COUNT(*) FROM "
                + "information_schema.PROCESSLIST WHERE ID = ? AND INFO LIKE 'SELECT revision FROM %'")) {
            ps.setLong(1, connectionId);
            while (!passed.get()) {
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getLong(1) > 0) {
                        return;
                    }
                }
                if (System.nanoTime() > deadline) {
                    throw new AssertionError("Connection " + connectionId + " never reached its revision lock");
                }
                TimeUnit.MILLISECONDS.sleep(POLL_MILLIS);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- logs

    /** Takes these loggers' events while open, so expected failures are asserted instead of printed. */
    public static final class Logs implements AutoCloseable {
        private final List<LogEvent> events = new CopyOnWriteArrayList<>();
        private final LoggerContext context;
        private final List<String> loggers;
        private final AbstractAppender appender;

        private Logs(String... loggers) {
            this.loggers = List.of(loggers);
            context = (LoggerContext) LogManager.getContext(false);
            appender = new AbstractAppender("settings-test-" + UUID.randomUUID(), null, null, true,
                    Property.EMPTY_ARRAY) {
                @Override
                public void append(LogEvent event) {
                    events.add(event.toImmutable());
                }
            };
            appender.start();
            Configuration config = context.getConfiguration();
            for (String logger : this.loggers) {
                LoggerConfig captured = new LoggerConfig(logger, Level.ALL, false);
                captured.addAppender(appender, null, null);
                config.addLogger(logger, captured);
            }
            context.updateLoggers();
        }

        /** The settings routes' and the world settings' loggers. */
        public static Logs settings() {
            return new Logs("net.swordie.webapi.routes", "net.swordie.ms.world.settings");
        }

        public static Logs of(String... loggers) {
            return new Logs(loggers);
        }

        /** @return the messages logged at this level, in order */
        public List<String> messages(Level level) {
            return events.stream().filter(e -> e.getLevel() == level).map(e -> e.getMessage().getFormattedMessage())
                    .toList();
        }

        /** Fails unless a message at this level starts with this text. */
        public void assertLogged(Level level, String start) {
            assertTrue(level + " " + start + " in " + messages(level),
                    messages(level).stream().anyMatch(m -> m.startsWith(start)));
        }

        @Override
        public void close() {
            Configuration config = context.getConfiguration();
            for (String logger : loggers) {
                config.removeLogger(logger);
            }
            context.updateLoggers();
            appender.stop();
        }
    }
}
