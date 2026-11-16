package net.swordie.ms.mockutil;

import net.swordie.ms.ServerConstants;
import org.junit.Assume;

import java.nio.file.Files;
import java.nio.file.Path;

/** Skips a test that reads the client's WZ data when the test data folder (SWORDIE_DATA_WZ_DIR) has none. */
public final class GameDataAssume {

    private GameDataAssume() {
    }

    public static void wz() {
        Assume.assumeTrue("no WZ data in " + ServerConstants.WZ_DIR, Files.isDirectory(Path.of(ServerConstants.WZ_DIR)));
    }

    public static void skills() {
        Assume.assumeTrue("no skills.dat in " + ServerConstants.DAT_DIR, Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
    }
}
