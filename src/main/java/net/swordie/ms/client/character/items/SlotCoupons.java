package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.TrunkSlotIncResult;
import net.swordie.ms.loaders.DataTable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Coupons that widen an inventory tab or the Storage Room by a few slots (resources/data/slot-coupons.tsv), used by
 * the item script slot_coupon.
 */
public final class SlotCoupons {

    private static final String STORAGE = "STORAGE";
    private static final String SELECT = "SELECT";
    private static final List<InvType> SELECTABLE_TABS = List.of(InvType.EQUIP, InvType.CONSUME, InvType.INSTALL, InvType.ETC);
    private static final Supplier<Map<Integer, Coupon>> COUPONS = DataTable.cached("slot-coupons", t -> {
        Map<Integer, Coupon> m = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("item"), new Coupon(r.str("tab").trim(), r.i("slots")));
        }
        return m;
    });

    private record Coupon(String tab, int slots) {
    }

    private SlotCoupons() {
    }

    public static boolean handles(int itemId) {
        return COUPONS.get().containsKey(itemId);
    }

    /** A coupon (Item.wz slotExpand -1) that widens the tab the player picks, to its maximum when its slots are 0. */
    public static boolean isSelect(int itemId) {
        Coupon c = COUPONS.get().get(itemId);
        return c != null && SELECT.equals(c.tab());
    }

    /** The tabs a selecting coupon can still widen. */
    public static List<InvType> selectableTabs(Char chr) {
        return SELECTABLE_TABS.stream().filter(t -> chr.getInventoryByType(t).getSlots() < Inventory.MAX_SLOTS).toList();
    }

    /** Widens the picked tab by the coupon's slots (to its maximum for 0), then takes one coupon. */
    public static boolean useOn(Char chr, int itemId, InvType type) {
        Inventory inv = chr.getInventoryByType(type);
        if (!isSelect(itemId) || !SELECTABLE_TABS.contains(type) || inv == null) {
            return false;
        }
        int slots = slots(itemId) == 0 ? Inventory.MAX_SLOTS - inv.getSlots() : slots(itemId);
        return slots > 0 && useOn(chr, itemId, type, slots);
    }

    public static boolean isStorage(int itemId) {
        Coupon c = COUPONS.get().get(itemId);
        return c != null && STORAGE.equals(c.tab());
    }

    public static int slots(int itemId) {
        Coupon c = COUPONS.get().get(itemId);
        return c == null ? 0 : c.slots();
    }

    /** The tab's name as the coupon's text calls it (Equip, Use, Set-up, Etc). */
    public static String tabName(int itemId) {
        return switch (invType(itemId)) {
            case EQUIP -> "Equip";
            case CONSUME -> "Use";
            case INSTALL -> "Set-up";
            case ETC -> "Etc";
            default -> "";
        };
    }

    private static InvType invType(int itemId) {
        Coupon c = COUPONS.get().get(itemId);
        return c == null || STORAGE.equals(c.tab()) || SELECT.equals(c.tab()) ? null : InvType.valueOf(c.tab());
    }

    public static boolean isFull(Char chr, int itemId) {
        if (isStorage(itemId)) {
            return chr.getAccount().getTrunk().getSlotCount() >= GameConstants.MAX_TRUNK_SIZE;
        }
        if (isSelect(itemId)) {
            return selectableTabs(chr).isEmpty();
        }
        InvType type = invType(itemId);
        return type == null || chr.getInventoryByType(type).getSlots() >= Inventory.MAX_SLOTS;
    }

    /** A selective coupon's tab grows first, then one coupon goes, as GMS v272 sends a Selective 8-slot Coupon's use. */
    public static boolean useOn(Char chr, int itemId, InvType type, int slots) {
        Inventory inv = chr.getInventoryByType(type);
        if (inv == null || inv.getSlots() + slots > Inventory.MAX_SLOTS || !chr.hasItem(itemId)) {
            return false;
        }
        inv.increaseSlots(slots);
        chr.write(WvsContext.inventoryGrow(type, inv.getSlots()));
        chr.consumeItem(itemId, 1);
        return true;
    }

    /** Takes one coupon and widens the tab or the Storage Room; false when the coupon isn't one or nothing is left to widen. */
    public static boolean use(Char chr, int itemId) {
        if (!handles(itemId) || isSelect(itemId) || isFull(chr, itemId) || !chr.hasItem(itemId)) {
            return false;
        }
        chr.consumeItem(itemId, 1);
        if (isStorage(itemId)) {
            var trunk = chr.getAccount().getTrunk();
            int before = trunk.getSlotCount();
            trunk.addSlotCount(slots(itemId));
            chr.write(WvsContext.trunkSlotIncResult(TrunkSlotIncResult.EXPANDED, trunk.getSlotCount() - before));
        } else {
            InvType type = invType(itemId);
            Inventory inv = chr.getInventoryByType(type);
            inv.increaseSlots(slots(itemId));
            chr.write(WvsContext.inventoryGrow(type, inv.getSlots()));
        }
        return true;
    }
}
