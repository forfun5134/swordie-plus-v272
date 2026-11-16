package net.swordie.ms.architecture;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

public class LockMonitorRulesTest {
    private static final Pattern LOCK_FIELD = Pattern.compile(
            "(?m)^\\s*(?:(?:private|protected|public|static|final|volatile)\\s+)*(?:java\\.util\\.concurrent\\.locks\\.)?"
                    + "(?:Lock|ReentrantLock|ReadWriteLock|ReentrantReadWriteLock|StampedLock)\\s+(\\w+)\\s*[;=]");
    private static final Pattern MONITOR = Pattern.compile("synchronized\\s*\\(\\s*(\\w+)\\s*\\)");
    private static final Set<String> KNOWN = Set.of("MigrationHandler.java:transferLock");

    @Test
    public void noMonitorOnAConcurrentLock() throws IOException {
        List<String> bad = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java"))) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String src = Files.readString(p);
                Matcher fields = LOCK_FIELD.matcher(src);
                Set<String> locks = new HashSet<>();
                while (fields.find()) {
                    locks.add(fields.group(1));
                }
                if (locks.isEmpty()) {
                    continue;
                }
                Matcher m = MONITOR.matcher(src);
                while (m.find()) {
                    String id = p.getFileName() + ":" + m.group(1);
                    if (locks.contains(m.group(1)) && !KNOWN.contains(id)) {
                        bad.add(id);
                    }
                }
            }
        }
        assertTrue("synchronized on a java.util.concurrent lock locks the monitor, not the lock; call lock()/unlock() or use a plain Object: " + bad, bad.isEmpty());
    }
}
