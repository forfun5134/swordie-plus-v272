package net.swordie.ms.world;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.nio.file.Files;
import static org.junit.Assert.*;

public class WorldConfigTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File config(String type) throws Exception {
        File file = tmp.newFile();
        Files.writeString(file.toPath(), "world.enabled=true\nworld.id=Bera\nworld.name=Bera\n"
                + "world.maxChannels=2\nworld.eventMessage=\nworld.mobExpMultiplier=500\n"
                + "world.nxExpMultiplier=300\n" + (type == null ? "" : "world.type=" + type + "\n"));
        return file;
    }

    @Test public void missingTypeRetainsInteractiveWorld() throws Exception {
        assertEquals(WorldType.Normal, WorldConfig.byConfigFile(config(null)).getWorldType());
    }
    @Test public void explicitTypeIsTrimmedAndCaseInsensitive() throws Exception {
        assertEquals(WorldType.Reboot, WorldConfig.byConfigFile(config(" HEROIC ")).getWorldType());
        assertEquals(WorldType.Normal, WorldConfig.byConfigFile(config("interactive")).getWorldType());
    }
    @Test public void invalidTypeNamesTheConfigurationAndAcceptedValues() throws Exception {
        File file = config("herioc");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> WorldConfig.byConfigFile(file));
        assertTrue(ex.getMessage().contains(file.getPath()));
        assertTrue(ex.getMessage().contains("herioc"));
        assertTrue(ex.getMessage().contains("interactive"));
        assertTrue(ex.getMessage().contains("heroic"));
    }
    @Test public void explicitBlankTypeDoesNotSilentlyBecomeInteractive() throws Exception {
        File file = config("");
        assertThrows(IllegalArgumentException.class, () -> WorldConfig.byConfigFile(file));
    }
    @Test public void disabledWorldIsStillIgnored() throws Exception {
        File file = tmp.newFile();
        Files.writeString(file.toPath(), "world.enabled=false\nworld.type=ignored\n");
        assertNull(WorldConfig.byConfigFile(file));
    }
    @Test public void nativeHeroicIdentityAndLegacyAliasResolveToKronos() throws Exception {
        for (String id : new String[]{"Kronos", "Reboot"}) {
            File file = config("heroic");
            Files.writeString(file.toPath(), Files.readString(file.toPath())
                    .replace("world.id=Bera", "world.id=" + id).replace("world.name=Bera", "world.name=Kronos"));
            var cfg = WorldConfig.byConfigFile(file);
            assertEquals(45, cfg.getWorldId().getVal());
            assertEquals("Kronos", cfg.getWorldId().name());
            assertEquals("Kronos", cfg.getName());
            assertEquals(WorldType.Reboot, cfg.getWorldType());
        }
    }

}
