package net.swordie.ms.scripts;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.Assert.assertTrue;

public class SharedGiftScriptsTest {

    private static final Map<String, String[]> SHARED = Map.of(
            "_eternal_flame_title", new String[]{"consume_2630124", "consume_2634979"},
            "_trait_boost_potion", new String[]{"consume_2439429", "consume_2633242"},
            "_fafnir_weapon_box", new String[]{"consume_2439180", "consume_2634981"},
            "_root_abyss_set_box", new String[]{"consume_2439179", "consume_2637177"});

    @Test
    public void eachItemOfAGiftKindRunsItsOneScript() throws Exception {
        for (var e : SHARED.entrySet()) {
            Path shared = Path.of("scripts/item", e.getKey() + ".py");
            assertTrue(shared.toString(), Files.isRegularFile(shared));
            for (String item : e.getValue()) {
                String script = Files.readString(Path.of("scripts/item", item + ".py"));
                assertTrue(item, script.contains("execfile(\"scripts/item/" + e.getKey() + ".py\")"));
            }
        }
    }
}
