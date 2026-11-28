package net.swordie.ms.world.events;

import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class RunOverridesTest {
    private static final String MOMENT = "13:remind";
    private static final int LEVEL = 90;

    @Test
    public void dialogueIsCopiedAtConstruction() {
        List<String> lines = new ArrayList<>(List.of("Keep going."));
        RunOverrides overrides = RunOverrides.of(Map.of(), Map.of(MOMENT, lines), null);
        lines.add("More.");
        assertEquals(List.of("Keep going."), overrides.dialogue(13, "remind").orElseThrow());
    }

    @Test
    public void theSummonTableIsCopiedAndReadOnly() {
        NavigableMap<Integer, Stats> table = new TreeMap<>(Map.of(LEVEL, new Stats(1, 1)));
        RunOverrides overrides = RunOverrides.of(Map.of(), Map.of(), table);
        table.put(LEVEL + 1, new Stats(2, 2));
        assertEquals(1, overrides.summons().orElseThrow().size());
        assertThrows(UnsupportedOperationException.class,
                () -> overrides.summons().orElseThrow().put(LEVEL + 2, new Stats(3, 3)));
    }
}
