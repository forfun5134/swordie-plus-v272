package net.swordie.orm.migration;

import net.swordie.ms.ServerConstants;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A brand new database: made when the server may and it doesn't exist yet, and filled from sql/init/swordie271.sql
 * when it has no tables at all. A database with any table is never touched here.
 */
public final class DatabaseSetup {
    private static final Logger log = LogManager.getLogger();

    public static final Path BASELINE = Path.of(ServerConstants.DIR, "sql", "init", "swordie271.sql");
    private static final int UNKNOWN_DATABASE = 1049;
    private static final Pattern URL = Pattern.compile("(jdbc:mysql://[^/?]+/)([^/?]+)(.*)");
    private static final Pattern CREATE_TABLE = Pattern.compile("^CREATE TABLE `([^`]+)`");

    private DatabaseSetup() {
    }

    /** The url's database name, or null when the url names none. */
    static String databaseName(String url) {
        Matcher m = URL.matcher(url);
        return m.matches() ? m.group(2) : null;
    }

    /**
     * Makes the url's database when the MySQL server says it doesn't exist. Anything else (a wrong password, no server)
     * is left for the connection pool to report.
     */
    public static void createIfMissing(String url, Properties login) {
        Matcher m = URL.matcher(url);
        if (!m.matches()) {
            return;
        }
        String name = m.group(2);
        try (Connection ignored = DriverManager.getConnection(url, login)) {
            return;
        } catch (SQLException e) {
            if (e.getErrorCode() != UNKNOWN_DATABASE) {
                return;
            }
        }
        try (Connection con = DriverManager.getConnection(m.group(1) + m.group(3), login);
             Statement s = con.createStatement()) {
            s.execute("CREATE DATABASE IF NOT EXISTS `" + name.replace("`", "``") + "` CHARACTER SET utf8mb4");
            log.info("[Database setup] The database " + name + " didn't exist, so it was made.");
        } catch (SQLException e) {
            log.error("[Database setup] The database " + name + " doesn't exist and couldn't be made ("
                    + e.getMessage() + "). Make it yourself (CREATE DATABASE " + name + ") or give "
                    + login.getProperty("user") + " the right to.");
        }
    }

    /** @return the name of the connection's database when it has no tables or views, else null */
    static String emptyDatabase(Connection con) throws SQLException {
        try (Statement s = con.createStatement();
             var r = s.executeQuery("SELECT DATABASE(), (SELECT COUNT(*) FROM information_schema.TABLES "
                     + "WHERE TABLE_SCHEMA = DATABASE())")) {
            if (!r.next() || r.getString(1) == null) {
                throw new SQLException("the connection has no database: add its name to the url in "
                        + "database.properties");
            }
            return r.getLong(2) == 0 ? r.getString(1) : null;
        }
    }

    /**
     * Fills an empty database from the baseline, so the migrations after it are all that run next.
     *
     * @return false when the start must stop
     */
    public static boolean setUpIfEmpty() {
        String name;
        try (Connection con = HikariCPDataSource.getConnection()) {
            name = emptyDatabase(con);
            con.commit();
        } catch (SQLException e) {
            log.error("[Database setup] Couldn't check the database: " + e.getMessage(), e);
            return false;
        }
        if (name == null) {
            return true;
        }
        if (!Files.isRegularFile(BASELINE)) {
            log.error("[Database setup] The database " + name + " is empty, and " + BASELINE + " to set it up from is "
                    + "missing.");
            return false;
        }
        log.info("[Database setup] The database " + name + " has no tables: setting it up from sql/init/"
                + BASELINE.getFileName() + ".");
        long start = System.currentTimeMillis();
        List<String> created = new ArrayList<>();
        try (Connection con = HikariCPDataSource.openUnpooled()) {
            con.setAutoCommit(true);
            try {
                load(con, created);
            } catch (SQLException | IOException e) {
                log.error("[Database setup] Setting up " + name + " failed: " + e.getMessage(), e);
                dropCreated(con, created, name);
                return false;
            }
        } catch (SQLException e) {
            log.error("[Database setup] Couldn't connect to set up " + name + ": " + e.getMessage(), e);
            return false;
        }
        log.info(String.format("[Database setup] Set up %s: %d tables in %.1f s, with the admin / admin account.",
                name, created.size(), (System.currentTimeMillis() - start) / 1000.0));
        return true;
    }

    private static void load(Connection con, List<String> created) throws SQLException, IOException {
        List<String> statements;
        try (BufferedReader in = Files.newBufferedReader(BASELINE, StandardCharsets.UTF_8)) {
            statements = statements(in);
        }
        try (Statement s = con.createStatement()) {
            s.setEscapeProcessing(false);
            for (String sql : statements) {
                s.execute(sql);
                Matcher m = CREATE_TABLE.matcher(sql);
                if (m.find()) {
                    created.add(m.group(1));
                }
            }
        }
    }

    /** Takes back what a failed setup made, so the next start finds the database empty again and retries. */
    private static void dropCreated(Connection con, List<String> created, String name) {
        try (Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String table : created) {
                s.execute("DROP TABLE IF EXISTS `" + table + "`");
            }
            log.error("[Database setup] The " + created.size() + " table(s) it made are dropped again; fix the cause "
                    + "and start again.");
        } catch (SQLException e) {
            log.error("[Database setup] Couldn't drop the tables it made (" + e.getMessage() + "). Drop the database "
                    + name + ", make it again empty and start again.");
        }
    }

    /**
     * Each statement of a mysqldump file, without its closing semicolon: a statement ends at the first line ending in
     * ';' (the dump writes each row list on one line, and line breaks inside values as \n). Comment lines are skipped.
     */
    static List<String> statements(BufferedReader in) throws IOException {
        List<String> out = new ArrayList<>();
        StringBuilder sql = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null) {
            String trimmed = line.strip();
            if (sql.isEmpty() && (trimmed.isEmpty() || trimmed.startsWith("--"))) {
                continue;
            }
            if (!trimmed.endsWith(";")) {
                sql.append(line).append('\n');
                continue;
            }
            String last = line.stripTrailing();
            out.add(sql.append(last, 0, last.length() - 1).toString());
            sql.setLength(0);
        }
        if (!sql.toString().isBlank()) {
            out.add(sql.toString().strip());
        }
        return out;
    }
}
