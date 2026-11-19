package net.swordie.ms;

import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.VCoreData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

/**
 * Makes the item, skill and V Matrix dats of the full-dats profile from bin/test-wz (the ones GameDataAssume.dats asks
 * for; the field dats also need the database and take far longer): run it alone first
 * ({@code mvn test -Pfull-dats -Dtest=FullTestDatsTest}). Without the profile, or with the dats already made, it skips.
 */
public class FullTestDatsTest {

    @Test
    public void makesTheDatsFromTheTestWzFolder() throws IOException {
        Assume.assumeTrue("only with -Pfull-dats", Boolean.getBoolean("test.fullDats"));
        GameDataAssume.wz();
        Assume.assumeFalse("the dats are made: delete " + ServerConstants.DAT_DIR + " to make them again",
                Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "equips.dat")));
        Files.createDirectories(Path.of(ServerConstants.DAT_DIR));
        ItemData.generateDatFiles();
        SkillData.generateDatFiles();
        VCoreData.generateDatFiles();
        for (String dat : new String[]{"items.dat", "equips.dat", "skills.dat", "vcore_data.dat"}) {
            assertTrue(dat + " was not made", Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, dat)));
        }
    }
}
