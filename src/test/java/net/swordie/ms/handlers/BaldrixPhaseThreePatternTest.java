package net.swordie.ms.handlers;

import net.swordie.ms.handlers.PatternHotfixHandler.PatternInfo;
import net.swordie.ms.life.mob.MobPatternDriver;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

/** Godslayer Baldrix (phase 3, PatternSystem 1060): the skill13 zone and its blast. */
public class BaldrixPhaseThreePatternTest {

    private static Map<Integer, PatternInfo> godslayer() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, List<PatternInfo>> index = PatternHotfixHandler.buildIndex(Files.readAllBytes(blob));
        Map<Integer, PatternInfo> out = new HashMap<>();
        for (int set : new int[]{106000, 106001}) {
            for (PatternInfo p : index.get(set)) {
                out.put(p.id(), p);
            }
        }
        return out;
    }

    @Test
    public void theZoneStartsWithItsDeadline() throws Exception {
        Map<Integer, PatternInfo> all = godslayer();
        for (int id : new int[]{106000006, 106001006}) {
            assertEquals(String.valueOf(id), List.of(10000), MobPatternHandler.legacyDeadlines(id, all.get(id)));
        }
        for (int id : new int[]{106000000, 106000005, 106000009, 106000010}) {
            assertEquals(String.valueOf(id), List.of(), MobPatternHandler.legacyDeadlines(id, all.get(id)));
        }
    }

    @Test
    public void theZoneBlastIsNeverQueued() throws Exception {
        Map<Integer, PatternInfo> all = godslayer();
        assertFalse(MobPatternDriver.picked(all.get(106000009)));
        assertFalse(MobPatternDriver.picked(all.get(106001009)));
        for (int n = 0; n <= 10; n++) {
            if (n != 9) {
                assertTrue(String.valueOf(n), MobPatternDriver.picked(all.get(106000000 + n)));
            }
        }
    }
}
