package net.swordie.orm.migration;

import org.junit.Test;

import java.io.BufferedReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DatabaseSetupTest {
    private static final Path BASELINE = Path.of("sql", "init", "swordie271.sql");

    private static Connection database(String name, long tables) throws SQLException {
        ResultSet r = mock(ResultSet.class);
        when(r.next()).thenReturn(true);
        when(r.getString(1)).thenReturn(name);
        when(r.getLong(2)).thenReturn(tables);
        Statement s = mock(Statement.class);
        when(s.executeQuery(anyString())).thenReturn(r);
        Connection con = mock(Connection.class);
        when(con.createStatement()).thenReturn(s);
        return con;
    }

    @Test
    public void onlyADatabaseWithNoTablesIsSetUp() throws SQLException {
        assertEquals("swordie271", DatabaseSetup.emptyDatabase(database("swordie271", 0)));
        assertNull(DatabaseSetup.emptyDatabase(database("swordie271", 1)));
        assertNull(DatabaseSetup.emptyDatabase(database("swordie271", 172)));
    }

    @Test(expected = SQLException.class)
    public void aUrlWithoutADatabaseIsAnError() throws SQLException {
        DatabaseSetup.emptyDatabase(database(null, 0));
    }

    @Test
    public void theDatabaseNameComesFromTheUrl() {
        assertEquals("swordie271", DatabaseSetup.databaseName("jdbc:mysql://127.0.0.1:3306/swordie271"));
        assertEquals("swordie271", DatabaseSetup.databaseName("jdbc:mysql://db/swordie271?useSSL=false"));
        assertNull(DatabaseSetup.databaseName("jdbc:mysql://127.0.0.1:3306/"));
        assertNull(DatabaseSetup.databaseName("jdbc:mysql://127.0.0.1:3306"));
    }

    @Test
    public void statementsEndAtALineEndingInASemicolon() throws Exception {
        String dump = "/*!40101 SET NAMES utf8mb4 */;\r\n"
                + "-- a comment\n"
                + "\n"
                + "CREATE TABLE `a` (\n"
                + "  `x` varchar(9) DEFAULT 'a;b',\n"
                + "  PRIMARY KEY (`x`)\n"
                + ") ENGINE=InnoDB;  \n"
                + "INSERT INTO `a` VALUES ('1;\\n2'),('-- 3');\n";
        assertEquals(List.of("/*!40101 SET NAMES utf8mb4 */",
                        "CREATE TABLE `a` (\n  `x` varchar(9) DEFAULT 'a;b',\n  PRIMARY KEY (`x`)\n) ENGINE=InnoDB",
                        "INSERT INTO `a` VALUES ('1;\\n2'),('-- 3')"),
                DatabaseSetup.statements(new BufferedReader(new StringReader(dump))));
    }

    @Test
    public void theBaselineIsAPlainTableDumpOfAFreshInstall() throws Exception {
        List<String> statements;
        try (BufferedReader in = Files.newBufferedReader(BASELINE, StandardCharsets.UTF_8)) {
            statements = DatabaseSetup.statements(in);
        }
        assertTrue(statements.stream().filter(s -> s.startsWith("CREATE TABLE `")).count() > 100);
        assertTrue("the install marker the first start reads",
                statements.contains("INSERT INTO `world_feature_bootstrap` VALUES (1,'FRESH',0,0,NULL,NULL)"));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("INSERT INTO `migration_history` VALUES")));
        assertTrue(statements.stream().anyMatch(s -> s.startsWith("INSERT INTO `users` VALUES (1,")));
        for (String s : statements) {
            String upper = s.toUpperCase();
            assertFalse(s, upper.startsWith("DROP ") || upper.startsWith("USE ") || upper.startsWith("LOCK TABLES")
                    || upper.contains("CREATE DATABASE") || upper.contains("DEFINER="));
        }
    }
}
