package net.swordie.ms.mockutil;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.Assert.*;

/** The child JVMs the database tests start can never read a database.properties. */
public class HeroicTestDatabaseTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    public static class WhereAmI {
        public static void main(String[] args) {
            System.out.println("DIR=" + System.getProperty("user.dir"));
            System.out.println("TOOL_OPTIONS=" + System.getenv("JAVA_TOOL_OPTIONS"));
        }
    }

    public static class Touch {
        public static void main(String[] args) throws IOException {
            Files.createFile(Path.of(args[0]));
        }
    }

    @Test
    public void childRunsInTheGivenFolderWithoutInheritedJvmOptions() throws Exception {
        File server = folder.newFolder("server");
        File elsewhere = folder.newFolder("elsewhere");
        String printed = HeroicTestDatabase.runJava(server.toPath(), WhereAmI.class,
                Map.of("JAVA_TOOL_OPTIONS", "-Duser.dir=" + elsewhere.getAbsolutePath()));
        assertTrue(printed, printed.contains("DIR=" + server.getAbsolutePath() + System.lineSeparator()));
        assertTrue(printed, printed.contains("TOOL_OPTIONS=null"));
    }

    @Test
    public void aFolderWithDatabasePropertiesIsRefused() throws Exception {
        File server = folder.newFolder("server");
        Files.createFile(server.toPath().resolve("database.properties"));
        File started = new File(server, "started");
        IllegalStateException refused = assertThrows(IllegalStateException.class,
                () -> HeroicTestDatabase.runJava(server.toPath(), Touch.class, Map.of(), started.getAbsolutePath()));
        assertTrue(refused.getMessage(), refused.getMessage().contains("database.properties"));
        assertFalse("the child never started", started.exists());
    }
}
