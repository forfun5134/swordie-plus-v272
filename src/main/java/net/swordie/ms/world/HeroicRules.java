package net.swordie.ms.world;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** Additional world restrictions; callers must retain ordinary item/ownership checks. */
public final class HeroicRules {
    private HeroicRules() {}
    public static WorldType type(Char chr) {
        return chr.getWorld() == null ? WorldType.Normal : chr.getWorld().getWorldType();
    }
    private static boolean equipment(Item item) {
        return item instanceof Equip || item.getItemId() / 1_000_000 == 1
                || item.getInvType() == InvType.EQUIP || item.getInvType() == InvType.EQUIPPED
                || item.getInvType() == InvType.DEC;
    }
    public static boolean allowsOrdinaryStorage(WorldType type, Item item) {
        return item != null && (type != WorldType.Reboot || !equipment(item));
    }
    /** Cash flags on saved objects cannot turn combat gear into a cosmetic. */
    public static boolean allowsCashStorage(WorldType type, Item item) {
        if (type != WorldType.Reboot) return true;
        if (item == null) return false;
        if (!equipment(item)) return item.isCash();
        var info = ItemData.getEquipInfoById(item.getItemId());
        return info != null && info.isCash() && item.getInvType() == InvType.DEC;
    }
    public static boolean allowsPlayerExchange(WorldType type) { return type != WorldType.Reboot; }
    public static boolean allowsMesoDrop(WorldType type) { return type != WorldType.Reboot; }
    /** Heroic items still go on the ground (GMS v272 world 52), but stay their dropper's. */
    public static boolean keepsDropsOwned(WorldType type) { return type == WorldType.Reboot; }
    public static final String MESO_DROP_REFUSED = "Mesos can't be dropped in a Heroic world.";
    public static final String MINI_ROOM_REFUSED = "Mini-games, trades and shops aren't available in a Heroic world.";
    public enum Enhancement { SLOT_SCROLL, HAMMER, BONUS_POTENTIAL, REGULAR_POTENTIAL, STAR_FORCE, FLAME }
    public static boolean allowsEnhancement(WorldType type, Enhancement action) {
        return type != WorldType.Reboot || switch (action) {
            case REGULAR_POTENTIAL, STAR_FORCE, FLAME -> true;
            // v272 notes 47132.txt:3262-3266, 4927: Bonus Potential is an Interactive World feature
            case SLOT_SCROLL, HAMMER, BONUS_POTENTIAL -> false;
        };
    }

    // Named enhancement bundles verified in local v271 String.wz/Cash.img.xml.
    // Single-item coupons also need the restriction; package requests are separately disabled.
    private static final Set<Integer> NX_ENHANCEMENT_BUNDLES = Set.of(
            5530144, 5530245, 5530272, 5530344, 5530439, 5530543, 5530555, 5530557,
            5530621, 5530623, 5530624, 5530626, 5530628, 5530664, 5530777, 5530778,
            5530803, 5530809, 5530918, 5530919, 5530922, 5680332, 5680341, 5680382,
            5680387, 5680450, 5680451, 5680474, 5680475, 5680479, 5680481, 5680482,
            5530932, 5530933, 5532451, 5532463, 5532764, 5532950, 5532956, 5680768,
            5538674, 5681052, 5681055, 5681064, 5681065);
    public static boolean allowsNxPurchase(WorldType type,int itemId) {
        if (type != WorldType.Reboot) return true;
        if (itemId<=0) return false;
        if (itemId/1_000_000==1) {
            var info=ItemData.getEquipInfoById(itemId);
            return info!=null && info.isCash();
        }
        return !ItemConstants.isCube(itemId)
                && !ItemConstants.isCirculatorItem(itemId)
                && itemId/10_000!=204 // equipment scrolls, Potential and Rebirth Flames
                && itemId/10_000!=247 // Golden Hammers
                && itemId/10_000!=253 // slot-protection assists
                && itemId/100!=50620 && itemId/100!=50625 // premium cube variants
                && itemId/10_000!=270 // ability circulators
                && itemId/1000!=5064 // Shielding/Shield/Guardian/Innocence/Return assists
                && !NX_ENHANCEMENT_BUNDLES.contains(itemId);
    }

    // Etc.wz SpecialServerInfo.img reboot/sellItemPrice and reboot/blockMakingRecipe (v272), as resources/data tables.
    private static final Supplier<Map<Integer, Integer>> SELL_PRICES =
            DataTable.cached("heroic-sell-prices", t -> {
                var m = new HashMap<Integer, Integer>();
                for (DataTable.Row r : t.rows()) m.put(r.i("item_id"), r.i("price"));
                return Map.copyOf(m);
            });
    private static final Supplier<Set<Integer>> BLOCKED_RECIPES =
            DataTable.cached("heroic-blocked-recipes", t -> {
                var s = new HashSet<Integer>();
                for (DataTable.Row r : t.rows()) s.add(r.i("recipe_id"));
                return Set.copyOf(s);
            });
    /** What an NPC shop pays per piece: a Heroic world's own price for the items that have one, else the normal one. */
    public static long sellPrice(WorldType type, int itemId, long normalPrice) {
        if (type != WorldType.Reboot) return normalPrice;
        Integer own = SELL_PRICES.get().get(itemId);
        return own == null ? normalPrice : own;
    }
    /** The Cubes, Flames, essence extractions and Extractors a Heroic world can't craft. */
    public static boolean blocksRecipe(WorldType type, int recipeId) {
        return type == WorldType.Reboot && BLOCKED_RECIPES.get().contains(recipeId);
    }

}
