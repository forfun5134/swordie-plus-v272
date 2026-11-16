package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;

import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** How often a map's entry repeats the death count after the window (resources/data/death-count-shown-once.tsv). */
public final class DeathCountMaps {

    private static final int ENTRY_COUNTS = 2;
    private static final int ENTRY_COUNTS_ONCE = 1;

    private static final Supplier<Set<Integer>> SHOWN_ONCE = DataTable.cached("death-count-shown-once",
            t -> t.rows().stream().map(r -> r.i("field")).collect(Collectors.toUnmodifiableSet()));

    private DeathCountMaps() {
    }

    public static int entryCounts(int fieldId) {
        return SHOWN_ONCE.get().contains(fieldId) ? ENTRY_COUNTS_ONCE : ENTRY_COUNTS;
    }
}
