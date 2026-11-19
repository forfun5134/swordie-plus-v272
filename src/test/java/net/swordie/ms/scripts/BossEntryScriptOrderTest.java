package net.swordie.ms.scripts;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A boss entry script sets the boss limit before the instance clock: the clock goes out when it is set, so a weekly
 * limit set after a longer clock sent a second CLOCK (1800, then 1200), where GMS sends one (BossEntryClockTest).
 */
public class BossEntryScriptOrderTest {

    private static final Path SCRIPTS = Path.of("scripts");

    @Test
    public void everyEntrySetsTheBossLimitBeforeTheClock() throws IOException {
        List<String> late = new ArrayList<>();
        int entries = 0;
        try (Stream<Path> files = Files.walk(SCRIPTS)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".py")).toList()) {
                boolean clockSet = false;
                int line = 0;
                for (String text : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    line++;
                    String code = text.strip();
                    if (code.startsWith("#")) {
                        continue;
                    }
                    if (code.contains("warpInstanceIn(")) {
                        clockSet = false;
                    } else if (code.contains("sm.setInstanceTime(")) {
                        clockSet = true;
                    } else if (code.contains("sm.setBossCooldown(")) {
                        entries++;
                        if (clockSet) {
                            late.add(SCRIPTS.relativize(file) + ":" + line);
                        }
                    }
                }
            }
        }
        assertTrue(entries > 0);
        assertEquals("setBossCooldown after setInstanceTime", List.of(), late);
    }
}
