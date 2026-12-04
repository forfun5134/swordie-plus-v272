package net.swordie.ms.world

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.enums.InvType
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.ItemData
import java.util.function.Supplier

/** Additional world restrictions; callers must retain ordinary item/ownership checks. */
object HeroicRules {

    @JvmStatic
    fun type(chr: Char): WorldType {
        val world = chr.world
        return if (world == null) WorldType.Normal else world.worldType
    }

    private fun equipment(item: Item): Boolean {
        val invType = item.getInvType()
        return item is Equip || item.getItemId() / 1_000_000 == 1
                || invType == InvType.EQUIP || invType == InvType.EQUIPPED
                || invType == InvType.DEC
    }

    @JvmStatic
    fun allowsOrdinaryStorage(type: WorldType, item: Item?): Boolean {
        return item != null && (type != WorldType.Reboot || !equipment(item))
    }

    /** Cash flags on saved objects cannot turn combat gear into a cosmetic. */
    @JvmStatic
    fun allowsCashStorage(type: WorldType, item: Item?): Boolean {
        if (type != WorldType.Reboot) return true
        if (item == null) return false
        if (!equipment(item)) return item.isCash()
        val info = ItemData.getEquipInfoById(item.getItemId())
        return info != null && info.isCash && item.getInvType() == InvType.DEC
    }

    @JvmStatic
    fun allowsPlayerExchange(type: WorldType): Boolean = type != WorldType.Reboot

    @JvmStatic
    fun allowsMesoDrop(type: WorldType): Boolean = type != WorldType.Reboot

    /** Heroic items still go on the ground (GMS v272 world 52), but stay their dropper's. */
    @JvmStatic
    fun keepsDropsOwned(type: WorldType): Boolean = type == WorldType.Reboot

    @JvmField
    val MESO_DROP_REFUSED: String = "Mesos can't be dropped in a Heroic world."
    @JvmField
    val MINI_ROOM_REFUSED: String = "Mini-games, trades and shops aren't available in a Heroic world."

    enum class Enhancement {
        SLOT_SCROLL, HAMMER, BONUS_POTENTIAL, REGULAR_POTENTIAL, STAR_FORCE, FLAME
    }

    @JvmStatic
    fun allowsEnhancement(type: WorldType, action: Enhancement): Boolean {
        return type != WorldType.Reboot || when (action) {
            Enhancement.REGULAR_POTENTIAL, Enhancement.STAR_FORCE, Enhancement.FLAME -> true
            // v272 notes 47132.txt:3262-3266, 4927: Bonus Potential is an Interactive World feature
            Enhancement.SLOT_SCROLL, Enhancement.HAMMER, Enhancement.BONUS_POTENTIAL -> false
        }
    }

    // Named enhancement bundles verified in local v271 String.wz/Cash.img.xml.
    // Single-item coupons also need the restriction; package requests are separately disabled.
    private val NX_ENHANCEMENT_BUNDLES: Set<Int> = setOf(
        5530144, 5530245, 5530272, 5530344, 5530439, 5530543, 5530555, 5530557,
        5530621, 5530623, 5530624, 5530626, 5530628, 5530664, 5530777, 5530778,
        5530803, 5530809, 5530918, 5530919, 5530922, 5680332, 5680341, 5680382,
        5680387, 5680450, 5680451, 5680474, 5680475, 5680479, 5680481, 5680482,
        5530932, 5530933, 5532451, 5532463, 5532764, 5532950, 5532956, 5680768,
        5538674, 5681052, 5681055, 5681064, 5681065)

    @JvmStatic
    fun allowsNxPurchase(type: WorldType, itemId: Int): Boolean {
        if (type != WorldType.Reboot) return true
        if (itemId <= 0) return false
        if (itemId / 1_000_000 == 1) {
            val info = ItemData.getEquipInfoById(itemId)
            return info != null && info.isCash
        }
        return !ItemConstants.isCube(itemId)
                && !ItemConstants.isCirculatorItem(itemId)
                && itemId / 10_000 != 204 // equipment scrolls, Potential and Rebirth Flames
                && itemId / 10_000 != 247 // Golden Hammers
                && itemId / 10_000 != 253 // slot-protection assists
                && itemId / 100 != 50620 && itemId / 100 != 50625 // premium cube variants
                && itemId / 10_000 != 270 // ability circulators
                && itemId / 1000 != 5064 // Shielding/Shield/Guardian/Innocence/Return assists
                && !NX_ENHANCEMENT_BUNDLES.contains(itemId)
    }

    // Etc.wz SpecialServerInfo.img reboot/sellItemPrice and reboot/blockMakingRecipe (v272), as resources/data tables.
    private val SELL_PRICES: Supplier<Map<Int, Int>> =
        DataTable.cached("heroic-sell-prices") { t ->
            val m = HashMap<Int, Int>()
            for (r in t.rows()) m[r.i("item_id")] = r.i("price")
            java.util.Map.copyOf(m)
        }

    private val BLOCKED_RECIPES: Supplier<Set<Int>> =
        DataTable.cached("heroic-blocked-recipes") { t ->
            val s = HashSet<Int>()
            for (r in t.rows()) s.add(r.i("recipe_id"))
            java.util.Set.copyOf(s)
        }

    /** What an NPC shop pays per piece: a Heroic world's own price for the items that have one, else the normal one. */
    @JvmStatic
    fun sellPrice(type: WorldType, itemId: Int, normalPrice: Long): Long {
        if (type != WorldType.Reboot) return normalPrice
        val own = SELL_PRICES.get()[itemId]
        return if (own == null) normalPrice else own.toLong()
    }

    /** The Cubes, Flames, essence extractions and Extractors a Heroic world can't craft. */
    @JvmStatic
    fun blocksRecipe(type: WorldType, recipeId: Int): Boolean {
        return type == WorldType.Reboot && BLOCKED_RECIPES.get().contains(recipeId)
    }
}
