package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The equipment ordinary monsters drop (resources/data/equip-drop-catalog.tsv): armor and weapons by their nominal
 * tier. A monster drops the tiers within {@link #BRACKET_RANGE} levels of its own, to a killer of any level.
 */
public final class EquipDropCatalog {

    public static final int BRACKET_RANGE = 10;

    public enum Kind {
        ARMOR, WEAPON
    }

    /** @param job the item's required-job flags (0 = every class) */
    public record Entry(int item, Kind kind, int tier, int job) {
    }

    private static final Supplier<List<Entry>> TABLE = DataTable.cached("equip-drop-catalog", t -> {
        List<Entry> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new Entry(r.i("item"), Kind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT)), r.i("tier"),
                    r.i("job")));
        }
        return List.copyOf(rows);
    });

    private EquipDropCatalog() {
    }

    public static List<Entry> all() {
        return TABLE.get();
    }

    /**
     * @return the entries a monster of this level drops: its level ±10, and the top tier for every monster above it
     * (GMS: a level 168 Official Knight and a level 219 Patriarch Crilia drop the level 140 Pensalir and Utgard gear)
     */
    public static List<Entry> bracket(List<Entry> entries, int mobLevel) {
        int lowest = Math.min(mobLevel - BRACKET_RANGE, topTier(entries));
        int highest = mobLevel + BRACKET_RANGE;
        List<Entry> res = new ArrayList<>();
        for (Entry e : entries) {
            if (e.tier() >= lowest && e.tier() <= highest) {
                res.add(e);
            }
        }
        return res;
    }

    public static int topTier() {
        return topTier(all());
    }

    static int topTier(List<Entry> entries) {
        int top = 0;
        for (Entry e : entries) {
            top = Math.max(top, e.tier());
        }
        return top;
    }
}
