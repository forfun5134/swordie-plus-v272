package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Monster drops that go to every class even where equips drop only for the killer's class
 * (resources/data/equip-drop-all-classes.tsv: the Showa and Ninja Castle items documented as such in Heroic).
 */
public final class AllClassDrops {

    private static final Supplier<Set<Long>> TABLE = DataTable.cached("equip-drop-all-classes", t -> {
        Set<Long> keys = new HashSet<>();
        for (DataTable.Row r : t.rows()) {
            keys.add(key(r.i("mob"), r.i("item")));
        }
        return Set.copyOf(keys);
    });

    private AllClassDrops() {
    }

    private static long key(int mob, int item) {
        return ((long) mob << Integer.SIZE) | (item & 0xFFFFFFFFL);
    }

    public static boolean allows(int mobTemplateId, int itemId) {
        return TABLE.get().contains(key(mobTemplateId, itemId));
    }
}
