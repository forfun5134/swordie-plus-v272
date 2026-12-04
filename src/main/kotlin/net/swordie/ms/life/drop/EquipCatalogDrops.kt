package net.swordie.ms.life.drop

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.EquipDropFilter
import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.ServerFeatures.Feature
import java.util.IntSummaryStatistics
import java.util.Optional
import java.util.OptionalInt
import java.util.concurrent.ThreadLocalRandom
import java.util.function.IntPredicate
import java.util.random.RandomGenerator

/**
 * The catalog equipment of a kill ([EquipDropCatalog]): one item of the monster's band, picked evenly from the
 * classes the world allows, added at the world's equip_drop_chance. The field's drop roll then applies the drop rate,
 * drop-rate gear, buffs and the rune curse once, as for every other drop.
 */
object EquipCatalogDrops {

    /** GMS: about 1.19% of kills drop equipment at 1x without drop-rate gear. */
    const val DEFAULT_CHANCE: Int = 119

    /** @param users the killer and the party members on its map: who a class-only drop may be for */
    @JvmStatic
    fun add(drops: MutableSet<DropInfo>, mobLevel: Int, killer: Char?, users: List<Char>, settings: FeatureValues) {
        if (killer == null) {
            return
        }
        add(drops, mobLevel, IntPredicate { id -> EquipDropFilter.isUsableByAny(id, users) }, settings,
            EquipDropCatalog.all(), ThreadLocalRandom.current())
    }

    @JvmStatic
    fun add(
        drops: MutableSet<DropInfo>,
        mobLevel: Int,
        usable: IntPredicate,
        settings: FeatureValues,
        entries: List<EquipDropCatalog.Entry>,
        random: RandomGenerator
    ) {
        val chance = settings.getInt(Feature.EQUIP_DROP_CHANCE)
        if (chance <= 0) {
            return
        }
        val classOnly = settings.on(Feature.EQUIP_DROPS_FOR_KILLER_ONLY)
        val picked = pick(pool(entries, mobLevel, classOnly, usable), random)
        if (picked.isPresent) {
            drops.add(DropInfo(picked.asInt, chance))
        }
    }

    /** @return the entries a kill of a monster of this level may drop, whatever the killer's level */
    @JvmStatic
    fun pool(
        entries: List<EquipDropCatalog.Entry>,
        mobLevel: Int,
        classOnly: Boolean,
        usable: IntPredicate
    ): List<EquipDropCatalog.Entry> {
        val res = ArrayList<EquipDropCatalog.Entry>()
        for (e in EquipDropCatalog.bracket(entries, mobLevel)) {
            if (!classOnly || usable.test(e.item)) {
                res.add(e)
            }
        }
        return res
    }

    /** The tiers a monster's catalog equipment spans. */
    @JvmRecord
    data class Band(val lowest: Int, val highest: Int)

    @JvmStatic
    fun band(mobLevel: Int): Optional<Band> = band(EquipDropCatalog.all(), mobLevel)

    @JvmStatic
    fun band(entries: List<EquipDropCatalog.Entry>, mobLevel: Int): Optional<Band> {
        val tiers: IntSummaryStatistics = EquipDropCatalog.bracket(entries, mobLevel).stream()
            .mapToInt { it.tier }.summaryStatistics()
        return if (tiers.count == 0L) Optional.empty() else Optional.of(Band(tiers.min, tiers.max))
    }

    /** @return the catalog tier of an item, empty if monsters don't drop it from the catalog */
    @JvmStatic
    fun tierOf(itemId: Int): OptionalInt = tierOf(EquipDropCatalog.all(), itemId)

    @JvmStatic
    fun tierOf(entries: List<EquipDropCatalog.Entry>, itemId: Int): OptionalInt =
        entries.stream().filter { it.item == itemId }.mapToInt { it.tier }.findFirst()

    @JvmStatic
    fun pick(pool: List<EquipDropCatalog.Entry>, random: RandomGenerator): OptionalInt =
        if (pool.isEmpty()) OptionalInt.empty() else OptionalInt.of(pool[random.nextInt(pool.size)].item)
}
