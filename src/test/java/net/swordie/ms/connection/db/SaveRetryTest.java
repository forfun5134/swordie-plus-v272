package net.swordie.ms.connection.db;

import org.apache.logging.log4j.Level;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SaveRetryTest {

    private final List<SaveRetry.Entry> logged = new ArrayList<>();

    @Test
    public void failedSaveIsLoggedAndRetriedOnce() {
        int[] calls = {0};
        boolean ok = SaveRetry.run("Logout", "Tester (7)", () -> {
            calls[0]++;
            throw new DatabaseException("batch failed");
        }, 0, (entry, e) -> logged.add(entry));
        Assert.assertFalse(ok);
        Assert.assertEquals(2, calls[0]);
        Assert.assertEquals(2, logged.size());
        Assert.assertEquals(Level.WARN, logged.get(0).level());
        Assert.assertEquals(Level.ERROR, logged.get(1).level());
        Assert.assertTrue(logged.get(1).message().contains("Tester (7)"));
        Assert.assertTrue(logged.get(1).message().contains("batch failed"));
    }

    @Test
    public void retrySucceeds() {
        int[] calls = {0};
        boolean ok = SaveRetry.run("AutoSave", "Tester (7)", () -> {
            if (calls[0]++ == 0) {
                throw new DatabaseException("first try");
            }
        }, 0, (entry, e) -> logged.add(entry));
        Assert.assertTrue(ok);
        Assert.assertEquals(2, calls[0]);
        Assert.assertEquals(1, logged.size());
    }

    @Test
    public void goodSaveRunsOnceAndLogsNothing() {
        int[] calls = {0};
        Assert.assertTrue(SaveRetry.run("AutoSave", "Tester (7)", () -> calls[0]++, 0, (entry, e) -> logged.add(entry)));
        Assert.assertEquals(1, calls[0]);
        Assert.assertTrue(logged.isEmpty());
    }
}
