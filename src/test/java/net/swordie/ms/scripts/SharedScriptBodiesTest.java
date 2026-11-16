package net.swordie.ms.scripts;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Scripts that were the same code under different names run one shared body: each is only its notes and the execfile. */
public class SharedScriptBodiesTest {

    private static final Map<String, Integer> SHARED = new LinkedHashMap<>();

    static {
        Object[] counts = {
                "quest/_daily_morass.py", 19,
                "quest/_daily_chuchu.py", 16,
                "quest/_daily_arcana.py", 11,
                "quest/_daily_esfera.py", 10,
                "quest/_daily_vanishing_journey.py", 8,
                "quest/_daily_hotel_arcus.py", 6,
                "quest/_daily_cernium_flame.py", 6,
                "quest/_daily_cernium_dawn.py", 6,
                "quest/_daily_claim_vanishing_journey.py", 3,
                "quest/_daily_claim_chuchu.py", 3,
                "quest/_zarak_demon_orb.py", 11,
                "item/_sacred_symbol_selector.py", 10,
                "item/_mastery_book_20.py", 4,
                "item/_mastery_book_30.py", 3,
                "npc/_lens_colour.py", 7,
                "reactor/_moonflower.py", 6,
                "reactor/_glpq_sigil.py", 5,
                "reactor/_primrose_seed.py", 6,
                "reactor/_goo_stage3_switch.py", 9,
                "reactor/_moo_pq_switch.py", 9,
                "portal/_romeo_juliet_next.py", 10,
                "portal/_poison_haze_maze.py", 8,
                "portal/_pt_col.py", 2,
        };
        for (int i = 0; i < counts.length; i += 2) {
            SHARED.put((String) counts[i], (Integer) counts[i + 1]);
        }
    }

    private static List<String> code(Path script) throws IOException {
        return Files.readAllLines(script).stream().map(String::strip)
                .filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
    }

    @Test
    public void eachSharedBodyRunsForItsScriptsAndNothingElseIsLeftInThem() throws IOException {
        for (var e : SHARED.entrySet()) {
            Path shared = Path.of("scripts", e.getKey());
            assertTrue(shared.toString(), Files.isRegularFile(shared));
            String call = "execfile(\"scripts/" + e.getKey() + "\")";
            List<Path> users;
            try (Stream<Path> files = Files.list(shared.getParent())) {
                users = files.filter(p -> p.toString().endsWith(".py")).filter(p -> {
                    try {
                        return code(p).contains(call);
                    } catch (IOException ex) {
                        throw new IllegalStateException(ex);
                    }
                }).toList();
            }
            assertEquals(e.getKey(), (int) e.getValue(), users.size());
            for (Path user : users) {
                assertEquals(user.toString(), List.of(call), code(user));
            }
        }
    }
}
