package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.DataTable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The inventory tabs a job advancement enlarges (resources/data/job-inventory-growth.tsv): each tab below the job's
 * size grows to it, one INVENTORY_GROW per tab in Equip, Use, Set-up, Etc order, as GMS sends them.
 */
public final class JobInventoryGrowth {

    private static final Map<InvType, String> COLUMNS = new LinkedHashMap<>();

    static {
        COLUMNS.put(InvType.EQUIP, "equip");
        COLUMNS.put(InvType.CONSUME, "use");
        COLUMNS.put(InvType.INSTALL, "setup");
        COLUMNS.put(InvType.ETC, "etc");
    }

    private static final Supplier<Map<Integer, Map<InvType, Integer>>> SIZES = DataTable.cached("job-inventory-growth",
            t -> {
                Map<Integer, Map<InvType, Integer>> res = new HashMap<>();
                for (DataTable.Row r : t.rows()) {
                    Map<InvType, Integer> sizes = new LinkedHashMap<>();
                    COLUMNS.forEach((type, column) -> {
                        int size = r.i(column, 0);
                        if (size > 0) {
                            sizes.put(type, size);
                        }
                    });
                    res.put(r.i("job"), sizes);
                }
                return res;
            });

    private JobInventoryGrowth() {
    }

    /** @return the tab sizes the advancement into this job raises the tabs to; empty when it raises none */
    static Map<InvType, Integer> sizesFor(int job) {
        return SIZES.get().getOrDefault(job, Map.of());
    }

    /** Grows the tabs the advancement into this job enlarges, never shrinking one. */
    static void onAdvance(Char chr, int job) {
        sizesFor(job).forEach((type, size) -> {
            Inventory inv = chr.getInventoryByType(type);
            if (inv != null && inv.getSlots() < Math.min(size, Inventory.MAX_SLOTS)) {
                inv.setSlots(Math.min(size, Inventory.MAX_SLOTS));
                chr.write(WvsContext.inventoryGrow(type, inv.getSlots()));
            }
        });
    }
}
