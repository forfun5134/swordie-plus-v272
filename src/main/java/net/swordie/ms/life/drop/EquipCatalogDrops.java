package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntPredicate;
import java.util.random.RandomGenerator;

/**
 * The catalog equipment of a kill ({@link EquipDropCatalog}): one item of the monster's band, picked evenly from the
 * classes the world allows, added at the world's equip_drop_chance. The field's drop roll then applies the drop rate,
 * drop-rate gear, buffs and the rune curse once, as for every other drop.
 */
public final class EquipCatalogDrops {

    /** GMS: about 1.19% of kills drop equipment at 1x without drop-rate gear. */
    public static final int DEFAULT_CHANCE = 119;

    private EquipCatalogDrops() {
    }

    /** @param users the killer and the party members on its map: who a class-only drop may be for */
    public static void add(Set<DropInfo> drops, int mobLevel, Char killer, List<Char> users, FeatureValues settings) {
        if (killer == null) {
            return;
        }
        add(drops, mobLevel, killer.getLevel(), id -> EquipDropFilter.isUsableByAny(id, users), settings,
                EquipDropCatalog.all(), ThreadLocalRandom.current());
    }

    static void add(Set<DropInfo> drops, int mobLevel, int killerLevel, IntPredicate usable, FeatureValues settings,
                    List<EquipDropCatalog.Entry> entries, RandomGenerator random) {
        int chance = settings.getInt(Feature.EQUIP_DROP_CHANCE);
        if (!settings.on(Feature.EQUIP_DROP_CATALOG) || chance <= 0) {
            return;
        }
        boolean classOnly = settings.on(Feature.EQUIP_DROPS_FOR_KILLER_ONLY);
        pick(pool(entries, mobLevel, killerLevel, classOnly, usable), random)
                .ifPresent(item -> drops.add(new DropInfo(item, chance)));
    }

    /** @return the entries a kill by a killer of this level may drop */
    static List<EquipDropCatalog.Entry> pool(List<EquipDropCatalog.Entry> entries, int mobLevel, int killerLevel,
                                             boolean classOnly, IntPredicate usable) {
        if (!EquipDropCatalog.inLevelGap(killerLevel, mobLevel)) {
            return List.of();
        }
        List<EquipDropCatalog.Entry> res = new ArrayList<>();
        for (EquipDropCatalog.Entry e : EquipDropCatalog.bracket(entries, mobLevel)) {
            if (!classOnly || usable.test(e.item())) {
                res.add(e);
            }
        }
        return res;
    }

    /** The tiers a monster's catalog equipment spans. */
    public record Band(int lowest, int highest) {
    }

    public static Optional<Band> band(int mobLevel) {
        return band(EquipDropCatalog.all(), mobLevel);
    }

    static Optional<Band> band(List<EquipDropCatalog.Entry> entries, int mobLevel) {
        IntSummaryStatistics tiers = EquipDropCatalog.bracket(entries, mobLevel).stream()
                .mapToInt(EquipDropCatalog.Entry::tier).summaryStatistics();
        return tiers.getCount() == 0 ? Optional.empty() : Optional.of(new Band(tiers.getMin(), tiers.getMax()));
    }

    /** @return the catalog tier of an item, empty if monsters don't drop it from the catalog */
    public static OptionalInt tierOf(int itemId) {
        return tierOf(EquipDropCatalog.all(), itemId);
    }

    static OptionalInt tierOf(List<EquipDropCatalog.Entry> entries, int itemId) {
        return entries.stream().filter(e -> e.item() == itemId).mapToInt(EquipDropCatalog.Entry::tier).findFirst();
    }

    static OptionalInt pick(List<EquipDropCatalog.Entry> pool, RandomGenerator random) {
        return pool.isEmpty() ? OptionalInt.empty() : OptionalInt.of(pool.get(random.nextInt(pool.size())).item());
    }
}
