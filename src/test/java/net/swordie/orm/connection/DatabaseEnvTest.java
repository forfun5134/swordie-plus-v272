package net.swordie.orm.connection;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;
import java.util.Properties;

/** database.properties keys from the environment. */
public class DatabaseEnvTest {

    private static Properties file() {
        Properties p = new Properties();
        p.setProperty("url", "jdbc:mysql://127.0.0.1:3306/swordie271");
        p.setProperty("username", "root");
        p.setProperty("password", "root");
        return p;
    }

    @Test
    public void nothingSetKeepsTheFile() {
        Properties p = file();
        HikariCPDataSource.applyEnvironment(p, Map.<String, String>of()::get);
        Assert.assertEquals(file(), p);
    }

    @Test
    public void hostPortAndNameMakeTheUrl() {
        Properties p = file();
        HikariCPDataSource.applyEnvironment(p, Map.of("SWORDIE_DB_HOST", "db", "SWORDIE_DB_NAME", "swordie271",
                "SWORDIE_DB_USERNAME", "swordie", "SWORDIE_DB_PASSWORD", "secret")::get);
        Assert.assertEquals("jdbc:mysql://db:3306/swordie271", p.getProperty("url"));
        Assert.assertEquals("swordie", p.getProperty("username"));
        Assert.assertEquals("secret", p.getProperty("password"));
        HikariCPDataSource.applyEnvironment(p, Map.of("SWORDIE_DB_HOST", "db", "SWORDIE_DB_PORT", "3307",
                "SWORDIE_DB_NAME", "plus")::get);
        Assert.assertEquals("jdbc:mysql://db:3307/plus", p.getProperty("url"));
    }

    @Test
    public void aFullUrlWinsOverTheParts() {
        Properties p = new Properties();
        HikariCPDataSource.applyEnvironment(p, Map.of("SWORDIE_DB_HOST", "db", "SWORDIE_DB_NAME", "a",
                "SWORDIE_DB_URL", "jdbc:mysql://other:3306/b")::get);
        Assert.assertEquals("jdbc:mysql://other:3306/b", p.getProperty("url"));
    }

    @Test(expected = IllegalStateException.class)
    public void aHostWithoutANameIsAnError() {
        HikariCPDataSource.applyEnvironment(new Properties(), Map.of("SWORDIE_DB_HOST", "db")::get);
    }
}
