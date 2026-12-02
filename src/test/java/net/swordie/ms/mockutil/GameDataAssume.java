package net.swordie.ms.mockutil;

import net.swordie.ms.ServerConstants;
import org.junit.Assume;

import java.nio.file.Files;
import java.nio.file.Path;

/** Skips a test whose game data the test data folders (SWORDIE_DATA_WZ_DIR, SWORDIE_DATA_DAT_DIR) don't have. */
public final class GameDataAssume {

    private GameDataAssume() {
    }

    public static void wz() {
        Assume.assumeTrue("no WZ data in " + ServerConstants.WZ_DIR, Files.isDirectory(Path.of(ServerConstants.WZ_DIR)));
    }

    public static void skills() {
        Assume.assumeTrue("no skills.dat in " + ServerConstants.DAT_DIR, Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
    }

    /** Skips a test that builds its field from fields.dat, which the full-dats build doesn't make (it comes from the DB build). */
    public static void fields() {
        dat("fields.dat");
    }

    /** Skips a test that reads mobs.dat, which the full-dats build doesn't make (it comes from the DB build). */
    public static void mobs() {
        dat("mobs.dat");
    }

    private static void dat(String name) {
        Assume.assumeTrue("no " + name + " in " + ServerConstants.DAT_DIR, Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, name)));
    }

    /** Skips a test that reads the item names or set item data, which the test dat folder may lack. */
    public static void itemStringsAndSets() {
        dat("strings/items.dat");
        dat("setItemInfos.dat");
    }

    /** Skips a test that reads the generated item, skill and V Matrix data when the dat folder (SWORDIE_DATA_DAT_DIR) lacks it. */
    public static void dats() {
        for (String dat : new String[]{"items.dat", "equips.dat", "skills.dat", "vcore_data.dat"}) {
            Assume.assumeTrue("no " + dat + " in " + ServerConstants.DAT_DIR, Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, dat)));
        }
    }
}
