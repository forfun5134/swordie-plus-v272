package net.swordie.ms;

import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class TestDataDirTest {

    @Test
    public void testsReadNoLiveGameData() {
        assertEquals("test-dat", Path.of(ServerConstants.DAT_DIR).getFileName().toString());
        assertEquals("test-wz", Path.of(ServerConstants.WZ_DIR).getFileName().toString());
    }

    @Test
    public void theTestDatFolderHoldsNothing() {
        Assume.assumeFalse("the full-dats profile reads its own made dats", Boolean.getBoolean("test.fullDats"));
        assertFalse(Path.of(ServerConstants.DAT_DIR, "skills.dat").toFile().exists());
    }
}
