package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The items that land with the client's reward light and give their monster's reward burst
 * (resources/data/rare-drop-effect.tsv).
 */
public final class RareDropEffect {
    private static final Logger log = LogManager.getLogger(RareDropEffect.class);
    static final String TABLE = "rare-drop-effect";

    private static final Supplier<Set<Integer>> ITEMS = DataTable.cached(TABLE, RareDropEffect::items);

    private RareDropEffect() {
    }

    /** @return every item id the table names; a row's to is inclusive, an empty to names from alone */
    static Set<Integer> items(DataTable table) {
        Set<Integer> ids = new HashSet<>();
        for (DataTable.Row r : table.rows()) {
            int from = r.i("from");
            int to = r.has("to") ? r.i("to") : from;
            if (to < from) {
                log.error("{}.tsv line {}: to {} is below from {}", table.name(), r.line(), to, from);
                continue;
            }
            for (int id = from; id <= to; id++) {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    public static boolean shows(int itemId) {
        return ITEMS.get().contains(itemId);
    }
}
