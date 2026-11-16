package net.swordie.ms;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Start Server.bat, run for real by cmd in a temp folder with a small jar in place of the server: it brings the server
 * back when the server exits for a restart, and runs a copy of the jar, so a build can replace the one in bin\.
 */
public class StartServerScriptTest {

    /** Stands in for the server: records each start, and does what the test's marker files ask before it exits. */
    public static final class StubServer {
        public static void main(String[] args) throws IOException {
            String jar = System.getProperty("java.class.path");
            String line = "loop=" + System.getenv("PLUS_RESTART_LOOP") + " jar=" + jar + " size="
                    + Files.size(Path.of(jar)) + System.lineSeparator();
            Files.writeString(Path.of("runs.txt"), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            if (Files.deleteIfExists(Path.of("build-then-restart"))) {
                Files.copy(Path.of("next-build.jar"), Path.of("bin", "maplestory-1.0.jar"),
                        StandardCopyOption.REPLACE_EXISTING);
                Files.createDirectories(Path.of("control"));
                Files.writeString(Path.of("control", "restart.flag"), "by=test");
            }
        }
    }

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private Path dir;

    @Before
    public void setUp() throws IOException {
        Assume.assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        dir = temp.getRoot().toPath();
        Files.copy(Path.of("Start Server.bat"), dir.resolve("Start Server.bat"));
        Files.createDirectories(dir.resolve("bin"));
        writeJar(dir.resolve("bin").resolve("maplestory-1.0.jar"), 0);
    }

    private static void writeJar(Path file, int extraBytes) throws IOException {
        String name = StubServer.class.getName();
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, name);
        try (OutputStream out = Files.newOutputStream(file); JarOutputStream jar = new JarOutputStream(out, manifest);
             InputStream stub = StubServer.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            jar.putNextEntry(new JarEntry(name.replace('.', '/') + ".class"));
            stub.transferTo(jar);
            jar.closeEntry();
            jar.putNextEntry(new JarEntry("padding.txt"));
            jar.write(new byte[extraBytes]);
            jar.closeEntry();
        }
    }

    /** @return the script's exit code */
    private int runScript() throws IOException, InterruptedException {
        File output = dir.resolve("script-output.txt").toFile();
        // the full path, as the launcher and tools\start-server.ps1 give it: cmd reads a bare Start Server.bat as its
        // own start command
        ProcessBuilder script = new ProcessBuilder("cmd.exe", "/c", dir.resolve("Start Server.bat").toString())
                .directory(dir.toFile())
                .redirectInput(new File("NUL"))
                .redirectErrorStream(true)
                .redirectOutput(output);
        script.environment().put("SERVER_JAVA", Path.of(System.getProperty("java.home"), "bin", "java.exe").toString());
        script.environment().remove("PLUS_RESTART_LOOP");
        Process process = script.start();
        assertTrue("the script should end", process.waitFor(60, TimeUnit.SECONDS));
        return process.exitValue();
    }

    private List<String> runs() throws IOException {
        Path runs = dir.resolve("runs.txt");
        return Files.exists(runs) ? Files.readAllLines(runs) : List.of();
    }

    private static long sizeIn(String run) {
        return Long.parseLong(run.substring(run.indexOf("size=") + 5));
    }

    @Test
    public void withoutARestartFlagTheServerRunsOnceAndTheScriptEnds() throws Exception {
        runScript();

        assertEquals(runs().toString(), 1, runs().size());
    }

    @Test
    public void theServerIsToldItHasARestartLoop() throws Exception {
        runScript();

        assertTrue(runs().get(0), runs().get(0).contains("loop=1"));
    }

    @Test
    public void aRestartFlagStartsTheServerAgainAndIsUsedUp() throws Exception {
        writeJar(dir.resolve("next-build.jar"), 4096);
        Files.writeString(dir.resolve("build-then-restart"), "");

        runScript();

        assertEquals(runs().toString(), 2, runs().size());
        assertFalse(Files.exists(dir.resolve("control").resolve("restart.flag")));
    }

    @Test
    public void aBuildCanReplaceTheJarInBinWhileTheServerRunsAndTheRestartUsesIt() throws Exception {
        long oldSize = Files.size(dir.resolve("bin").resolve("maplestory-1.0.jar"));
        writeJar(dir.resolve("next-build.jar"), 4096);
        long newSize = Files.size(dir.resolve("next-build.jar"));
        Files.writeString(dir.resolve("build-then-restart"), "");

        runScript();

        assertEquals(runs().toString(), newSize, Files.size(dir.resolve("bin").resolve("maplestory-1.0.jar")));
        assertEquals(runs().toString(), oldSize, sizeIn(runs().get(0)));
        assertEquals(runs().toString(), newSize, sizeIn(runs().get(1)));
    }

    @Test
    public void theServerRunsACopyOfTheJar() throws Exception {
        runScript();

        assertTrue(runs().get(0), runs().get(0).contains("jar=run\\server.jar"));
    }

    @Test
    public void aFlagLeftFromBeforeTheStartDoesNotRestartTheServer() throws Exception {
        Files.createDirectories(dir.resolve("control"));
        Files.writeString(dir.resolve("control").resolve("restart.flag"), "by=an old run");

        runScript();

        assertEquals(runs().toString(), 1, runs().size());
        assertFalse(Files.exists(dir.resolve("control").resolve("restart.flag")));
    }

    @Test
    public void withNoJarTheScriptSaysSoAndFails() throws Exception {
        Files.delete(dir.resolve("bin").resolve("maplestory-1.0.jar"));

        int code = runScript();

        assertEquals(1, code);
        assertTrue(Files.readString(dir.resolve("script-output.txt")).contains("Build the server first"));
    }

    @Test
    public void aServerAlreadyRunningStopsASecondStart() throws Exception {
        Files.createDirectories(dir.resolve("run"));
        Path running = dir.resolve("run").resolve("server.jar");
        Files.copy(dir.resolve("bin").resolve("maplestory-1.0.jar"), running);

        int code;
        try (FileChannel jar = FileChannel.open(running, StandardOpenOption.WRITE); FileLock lock = jar.lock()) {
            code = runScript();
        }

        assertEquals(1, code);
        assertEquals(runs().toString(), 0, runs().size());
        assertTrue(Files.readString(dir.resolve("script-output.txt")).contains("already running"));
    }
}
