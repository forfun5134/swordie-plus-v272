package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The equipment ordinary monsters drop (resources/data/equip-drop-catalog.tsv): armor and weapons by their nominal
 * tier. A monster drops the tiers within {@link #BRACKET_RANGE} levels of its own, to a killer within
 * {@link #LEVEL_GAP} levels of it.
 */
public final class EquipDropCatalog {

    public static final int BRACKET_RANGE = 10;
    public static final int LEVEL_GAP = 10;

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

    /** @return the entries a monster of this level drops */
    public static List<Entry> bracket(List<Entry> entries, int mobLevel) {
        List<Entry> res = new ArrayList<>();
        for (Entry e : entries) {
            if (Math.abs(e.tier() - mobLevel) <= BRACKET_RANGE) {
                res.add(e);
            }
        }
        return res;
    }

    /** @return whether a killer of this level gets the equipment of a monster of that level */
    public static boolean inLevelGap(int killerLevel, int mobLevel) {
        return Math.abs(killerLevel - mobLevel) <= LEVEL_GAP;
    }
}
