package net.swordie.ms.mockutil;

import com.zaxxer.hikari.*;
import net.swordie.ms.EnvOverrides;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.world.ServerEvents;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.Assume;
import org.junit.rules.ExternalResource;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Explicitly opted-in disposable native database; never loads database.properties. */
public final class HeroicTestDatabase extends ExternalResource {
    private static final Pattern DISPOSABLE_URL =
            Pattern.compile("jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):[0-9]+/(swordie_heroic_test_[a-zA-Z0-9_]+)(?:\\?.*)?");
    private static final long CHILD_TIMEOUT_SECONDS = 180;
    private static final String DATABASE_SETTINGS = "database.properties";
    private static final Set<String> JVM_OPTION_VARIABLES = Set.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS");
    private String url;private String schema;private Properties properties;private Object previous;private HikariDataSource pool;
    private java.lang.reflect.Field poolField;
    @Override protected void before()throws Exception{
        url=System.getenv("HEROIC_TEST_JDBC_URL");Assume.assumeTrue("Disposable JDBC required",url!=null);
        Matcher disposable=DISPOSABLE_URL.matcher(url);
        if(!disposable.matches())throw new IllegalArgumentException("Disposable local database only");
        schema=disposable.group(1);
        properties=new Properties();properties.setProperty("user",Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_USER")));
        properties.setProperty("password",Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_PASSWORD")));properties.setProperty("allowPublicKeyRetrieval","true");properties.setProperty("useSSL","false");
        var cfg=new HikariConfig();cfg.setJdbcUrl(url);cfg.setUsername(properties.getProperty("user"));cfg.setPassword(properties.getProperty("password"));
        cfg.addDataSourceProperty("allowPublicKeyRetrieval","true");cfg.addDataSourceProperty("useSSL","false");cfg.setAutoCommit(false);cfg.setMaximumPoolSize(4);
        poolField=HikariCPDataSource.class.getDeclaredField("ds");poolField.setAccessible(true);previous=poolField.get(null);pool=new HikariDataSource(cfg);poolField.set(null,pool);
        forgetMadeTables();
    }
    @Override protected void after(){try{poolField.set(null,previous);}catch(Exception e){throw new AssertionError(e);}finally{if(pool!=null)pool.close();}}
    public Connection open()throws SQLException{return DriverManager.getConnection(url,properties);}
    public void migrate(String... names)throws Exception{try(var c=open();var s=c.createStatement()){for(String name:names)for(String sql:Files.readString(Path.of("sql/migration",name)).replaceAll("(?m)^\\s*--[^\\r\\n]*", "").split(";"))if(!sql.isBlank())s.execute(sql);}}
    public void sql(String... statements)throws SQLException{try(var c=open();var s=c.createStatement()){for(String sql:statements)s.execute(sql);}}
    public long scalar(String sql)throws SQLException{try(var c=open();var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}

    /** the character tables a fixture writes with ids of its own choosing, parents last */
    private static final List<String> FIXTURE_TABLES = List.of("characters", "inventories", "accounts", "avatardata",
            "characterstats", "extendsp");
    private static final String CHARACTER_INVENTORIES = "c.equippedinventory = t.id OR c.equipinventory = t.id OR "
            + "c.consumeinventory = t.id OR c.etcinventory = t.id OR c.installinventory = t.id OR c.cashinventory = t.id "
            + "OR c.decinventory = t.id";

    /**
     * Deletes a fixture's characters with ids in [firstId, lastId] and their inventories in [firstInventory,
     * lastInventory], children before parents, leaving every row another class still refers to. Then each table's
     * counter goes back to just above its rows: an explicit id far above them would otherwise move it there, and the
     * next class's own new rows would land inside some fixture's range.
     */
    public void clearCharacters(int firstId, int lastId, int firstInventory, int lastInventory) throws SQLException {
        String ids = " BETWEEN " + firstId + " AND " + lastId;
        String inventories = " BETWEEN " + firstInventory + " AND " + lastInventory;
        sql("DELETE FROM items WHERE inventoryid" + inventories,
                "DELETE FROM characters WHERE id" + ids,
                "DELETE t FROM inventories t WHERE t.id" + inventories + " AND NOT EXISTS (SELECT 1 FROM characters c "
                        + "WHERE " + CHARACTER_INVENTORIES + ")",
                "DELETE t FROM accounts t WHERE t.id" + ids + " AND NOT EXISTS (SELECT 1 FROM characters c WHERE "
                        + "c.accid = t.id)",
                "DELETE t FROM avatardata t WHERE t.id" + ids + " AND NOT EXISTS (SELECT 1 FROM characters c WHERE "
                        + "c.avatardata = t.id)",
                "DELETE t FROM characterstats t WHERE t.id" + ids + " AND NOT EXISTS (SELECT 1 FROM avatardata a WHERE "
                        + "a.characterstat = t.id)",
                "DELETE t FROM extendsp t WHERE t.id" + ids + " AND NOT EXISTS (SELECT 1 FROM characterstats s WHERE "
                        + "s.extendsp = t.id)");
        for (String table : FIXTURE_TABLES) {
            sql("ALTER TABLE " + table + " AUTO_INCREMENT = 1");
        }
    }

    /** {@link #clearCharacters(int, int, int, int)} for a fixture without stored inventories. */
    public void clearCharacters(int firstId, int lastId) throws SQLException {
        clearCharacters(firstId, lastId, 0, -1);
    }

    /** Every column of every row the query returns, in order: exact records to compare before and after. */
    public static List<List<Object>> rows(Connection con, String sql) throws SQLException {
        List<List<Object>> rows = new ArrayList<>();
        try (var s = con.createStatement(); var r = s.executeQuery(sql)) {
            int columns = r.getMetaData().getColumnCount();
            while (r.next()) {
                List<Object> row = new ArrayList<>();
                for (int i = 1; i <= columns; i++) {
                    row.add(r.getObject(i));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    /** Drops this disposable schema (the URL guard admits only swordie_heroic_test_*) and makes it again, empty. */
    public void recreateSchema() throws SQLException {
        try (var c = open(); var s = c.createStatement()) {
            String charset;
            String collation;
            try (var r = s.executeQuery("SELECT DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME "
                    + "FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = '" + schema + "'")) {
                if (!r.next()) {
                    throw new IllegalStateException("No schema " + schema);
                }
                charset = r.getString(1);
                collation = r.getString(2);
            }
            s.execute("DROP DATABASE `" + schema + "`");
            s.execute("CREATE DATABASE `" + schema + "` CHARACTER SET " + charset + " COLLATE " + collation);
        }
        pool.getHikariPoolMXBean().softEvictConnections();
        forgetMadeTables();
    }

    /**
     * ServerEvents makes its table on first use and remembers that for the JVM; an earlier test may have dropped the
     * schema or the table since, so each test makes it again when it needs it, or the burn gifts read as unknown (-1).
     */
    private static void forgetMadeTables() {
        try {
            var ready = ServerEvents.class.getDeclaredField("ready");
            ready.setAccessible(true);
            ready.setBoolean(null, false);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Drops this disposable schema and leaves it gone, for a start that must make the database itself. */
    public void dropSchema() throws SQLException {
        try (var c = open(); var s = c.createStatement()) {
            s.execute("DROP DATABASE `" + schema + "`");
        }
        pool.getHikariPoolMXBean().softEvictConnections();
        forgetMadeTables();
    }

    /**
     * Runs each file the way the mysql client does: one session per file, autocommit, stopping at the first
     * error. The whole file goes to the server, whose parser splits the statements, comments and quoted text included.
     */
    public void runScripts(List<Path> files) throws SQLException, IOException {
        for (Path file : files) {
            runScript(file.getFileName().toString(), Files.readString(file));
        }
    }

    /** One script's text, as {@link #runScripts(List)} runs a file; the name is for the error. */
    public void runScript(String name, String sql) throws SQLException {
        Properties session = new Properties();
        session.putAll(properties);
        session.setProperty("allowMultiQueries", "true");
        try (var c = DriverManager.getConnection(url, session); var s = c.createStatement()) {
            s.setEscapeProcessing(false);
            boolean results = s.execute(sql);
            while (results || s.getUpdateCount() != -1) {
                results = s.getMoreResults();
            }
        } catch (SQLException e) {
            throw new SQLException(name + ": " + e.getMessage(), e);
        }
    }

    /** This database as the server's own connection settings (SWORDIE_DB_*), for a child JVM's environment. */
    public Map<String, String> serverDatabaseSettings() {
        return Map.of(EnvOverrides.name(EnvOverrides.DB_PREFIX, "url"), url,
                EnvOverrides.name(EnvOverrides.DB_PREFIX, "username"), properties.getProperty("user"),
                EnvOverrides.name(EnvOverrides.DB_PREFIX, "password"), properties.getProperty("password"));
    }

    /** {@link #runJava(Path, Class, Map, String...)} in the server folder (this JVM's working folder). */
    public static String runJava(Class<?> main, Map<String, String> environment, String... args)
            throws IOException, InterruptedException {
        return runJava(Path.of(System.getProperty("user.dir")), main, environment, args);
    }

    /**
     * Runs main in a new JVM on the test class path, with the folder as its working folder and user.dir, where the
     * server looks for database.properties: a folder that has one is refused, so a child never reads it. The
     * environment has none of this JVM's SWORDIE_ or HEROIC_TEST_ variables, only the given ones, and no JVM option
     * variables (they could move user.dir). A run that hangs is left running and fails the test.
     *
     * @return what it printed; a failed run fails the test
     */
    public static String runJava(Path directory, Class<?> main, Map<String, String> environment, String... args)
            throws IOException, InterruptedException {
        Path folder = directory.toAbsolutePath();
        if (Files.exists(folder.resolve(DATABASE_SETTINGS))) {
            throw new IllegalStateException("Not starting " + main.getSimpleName() + ": " + folder + " has a "
                    + DATABASE_SETTINGS + ", which it would read. Run these tests from a folder without one.");
        }
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Duser.dir=" + folder,
                "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                main.getName()));
        command.addAll(List.of(args));
        Path output = Files.createTempFile("swordie-test-jvm-", ".log");
        ProcessBuilder builder = new ProcessBuilder(command).directory(folder.toFile())
                .redirectErrorStream(true).redirectOutput(output.toFile());
        builder.environment().keySet().removeIf(k -> k.startsWith(EnvOverrides.PREFIX) || k.startsWith("HEROIC_TEST_"));
        builder.environment().putAll(environment);
        builder.environment().keySet().removeAll(JVM_OPTION_VARIABLES);
        Process process = builder.start();
        if (!process.waitFor(CHILD_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            throw new AssertionError(main.getSimpleName() + " is still running after " + CHILD_TIMEOUT_SECONDS
                    + " s; its output is in " + output);
        }
        String printed = Files.readString(output, StandardCharsets.UTF_8);
        Files.delete(output);
        if (process.exitValue() != 0) {
            throw new AssertionError(main.getSimpleName() + " exited with " + process.exitValue() + ":\n" + printed);
        }
        return printed;
    }

    /** Sees each statement's SQL before it runs, and may throw to make it fail. */
    @FunctionalInterface
    public interface StatementHook {
        void beforeExecute(String sql) throws SQLException;
    }

    /** The connection for code that must use its caller's transaction: commit, rollback, close or autocommit fail. */
    public static Connection callerTransaction(Connection con) {
        return callerTransaction(con, sql -> {
        });
    }

    public static Connection callerTransaction(Connection con, StatementHook hook) {
        Connection watched = watched(con, hook);
        return (Connection) Proxy.newProxyInstance(HeroicTestDatabase.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "commit", "rollback", "setAutoCommit", "close", "setSavepoint", "releaseSavepoint" ->
                                throw new AssertionError("The caller owns the transaction: " + method.getName());
                        default -> {
                        }
                    }
                    return invoke(watched, method, args);
                });
    }

    /** The connection for code that owns its transaction: everything passes through, each statement meets the hook. */
    public static Connection watched(Connection con, StatementHook hook) {
        return (Connection) Proxy.newProxyInstance(HeroicTestDatabase.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    Object result = invoke(con, method, args);
                    if (result instanceof PreparedStatement statement) {
                        return watched(PreparedStatement.class, statement, (String) args[0], hook);
                    }
                    if (result instanceof Statement statement) {
                        return watched(Statement.class, statement, null, hook);
                    }
                    return result;
                });
    }

    private static <T extends Statement> T watched(Class<T> type, T statement, String preparedSql, StatementHook hook) {
        return type.cast(Proxy.newProxyInstance(HeroicTestDatabase.class.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    if (method.getName().startsWith("execute")) {
                        hook.beforeExecute(preparedSql != null ? preparedSql
                                : args != null && args.length > 0 && args[0] instanceof String sql ? sql : "");
                    }
                    return invoke(statement, method, args);
                }));
    }

    private static Object invoke(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
    public Char player(int id,int account,int user,WorldType type)throws Exception{
        sql("SET FOREIGN_KEY_CHECKS=0",
            "REPLACE INTO characterstats(id,money,level,posMap) VALUES("+id+",5200000,200,100000000)",
            "REPLACE INTO avatardata(id,characterstat) VALUES("+id+","+id+")",
            "REPLACE INTO accounts(id,userid,worldid) VALUES("+account+","+user+",1)",
            "REPLACE INTO characters(id,userid,accid,avatardata) VALUES("+id+","+user+","+account+","+id+")",
            "SET FOREIGN_KEY_CHECKS=1");
        var chr=WorldTestUtil.player(type);chr.setId(id);chr.setUserId(user);chr.getAccount().setId(account);
        chr.getAvatarData().getCharacterStat().setId(id);chr.getAvatarData().getCharacterStat().setMoney(5_200_000);chr.getAvatarData().getCharacterStat().setLevel(200);return chr;
    }
}
