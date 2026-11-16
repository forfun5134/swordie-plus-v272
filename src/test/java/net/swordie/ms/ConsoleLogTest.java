package net.swordie.ms;

import org.junit.Assert;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The server copies its console to logs/console/console-*.log, the files the launcher's Logs page and Server status
 * read (LogTail, AdminRoute), however it was started.
 */
public class ConsoleLogTest {

    @Test
    public void theConsoleLogIsWhereTheLogPageLooksForIt() throws IOException {
        Path dir = Files.createTempDirectory("consolelog").resolve("console");
        Path file = ConsoleLog.open(dir, LocalDateTime.of(2026, 11, 3, 11, 20));
        Assert.assertEquals(dir.resolve("console-20261103-1120.log"), file);
        Assert.assertTrue(Files.isRegularFile(file));
    }

    @Test
    public void onlyTheNewestConsoleLogsAreKept() throws IOException {
        Path dir = Files.createTempDirectory("consolelog");
        long t = System.currentTimeMillis() - 100_000;
        for (int i = 0; i < ConsoleLog.KEEP + 2; i++) {
            Path f = Files.createFile(dir.resolve(String.format("console-20261101-%04d.log", i)));
            f.toFile().setLastModified(t + i * 1000L);
        }
        Files.createFile(dir.resolve("notes.txt"));
        ConsoleLog.prune(dir, ConsoleLog.KEEP);
        List<String> left;
        try (Stream<Path> s = Files.list(dir)) {
            left = s.map(p -> p.getFileName().toString()).sorted().collect(Collectors.toList());
        }
        Assert.assertEquals(ConsoleLog.KEEP + 1, left.size()); // the newest KEEP logs and notes.txt
        Assert.assertFalse(left.contains("console-20261101-0000.log"));
        Assert.assertFalse(left.contains("console-20261101-0001.log"));
        Assert.assertTrue(left.contains("notes.txt"));
    }

    @Test
    public void whatTheServerPrintsReachesTheConsoleAndTheFile() {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(ConsoleLog.tee(console, file), true, StandardCharsets.UTF_8);
        out.println("[ERROR] boom");
        Assert.assertEquals("[ERROR] boom" + System.lineSeparator(), console.toString(StandardCharsets.UTF_8));
        Assert.assertEquals("[ERROR] boom" + System.lineSeparator(), file.toString(StandardCharsets.UTF_8));
    }
}
