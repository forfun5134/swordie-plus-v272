package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.life.drop.EquipDropCatalog.Entry;
import net.swordie.ms.life.drop.EquipDropCatalog.Kind;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;

/**
 * A kill drops at most one item of the monster's equipment band, at the world's chance, from the classes the world
 * allows.
 */
public class EquipCatalogDropsTest {

    private static final int MOB_LEVEL = 60;
    private static final int WARRIOR = 1;
    private static final int MAGICIAN = 2;
    private static final Entry WARRIOR_ROW = new Entry(1_302_011, Kind.WEAPON, 60, WARRIOR);
    private static final Entry MAGICIAN_ROW = new Entry(1_382_009, Kind.WEAPON, 60, MAGICIAN);
    private static final Entry ALL_CLASS_ROW = new Entry(1_002_019, Kind.ARMOR, 60, 0);
    private static final Entry FAR_ROW = new Entry(1_302_020, Kind.WEAPON, 100, WARRIOR);
    private static final List<Entry> ENTRIES = List.of(WARRIOR_ROW, MAGICIAN_ROW, ALL_CLASS_ROW, FAR_ROW);
    private static final List<Entry> BAND = List.of(WARRIOR_ROW, MAGICIAN_ROW, ALL_CLASS_ROW);

    private static FeatureValues settings(boolean on, int chance, boolean classOnly) {
        Map<Feature, Object> m = new EnumMap<>(Feature.class);
        ServerFeatures.Preset.SWORDIE_PLUS.getValues().forEach((f, v) -> {
            if (f.getScope() == ServerFeatures.Scope.WORLD) {
                m.put(f, v);
            }
        });
        m.put(Feature.EQUIP_DROP_CATALOG, on);
        m.put(Feature.EQUIP_DROP_CHANCE, chance);
        m.put(Feature.EQUIP_DROPS_FOR_KILLER_ONLY, classOnly);
        return new FeatureValues(m);
    }

    @Test
    public void aPickComesFromThePool() {
        OptionalInt pick = EquipCatalogDrops.pick(BAND, new Random(1));

        Assert.assertTrue(pick.isPresent());
        Assert.assertTrue(BAND.stream().anyMatch(e -> e.item() == pick.getAsInt()));
    }

    @Test
    public void anEmptyPoolPicksNothing() {
        Assert.assertTrue(EquipCatalogDrops.pick(List.of(), new Random(1)).isEmpty());
    }

    /** A level 200 killing a level 10 monster, and a level 10 killing a level 30 one, both get the monster's band. */
    @Test
    public void theKillersLevelDoesNotMatter() {
        for (int[] kill : new int[][]{{10, 200}, {30, 10}}) {
            Char killer = Mockito.mock(Char.class);
            Mockito.when(killer.getLevel()).thenReturn((short) kill[1]);
            Set<DropInfo> drops = new HashSet<>();

            EquipCatalogDrops.add(drops, kill[0], killer, List.of(killer), settings(true,
                    EquipCatalogDrops.DEFAULT_CHANCE, false));

            Assert.assertEquals("monster " + kill[0] + ", killer " + kill[1], 1, drops.size());
            int tier = EquipCatalogDrops.tierOf(drops.iterator().next().getItemID()).orElseThrow();
            Assert.assertTrue("tier " + tier, Math.abs(tier - kill[0]) <= EquipDropCatalog.BRACKET_RANGE);
        }
    }

    @Test
    public void classOnlyKeepsUsableRows() {
        Assert.assertEquals(List.of(WARRIOR_ROW),
                EquipCatalogDrops.pool(ENTRIES, MOB_LEVEL, true, id -> id == WARRIOR_ROW.item()));
    }

    @Test
    public void everyClassKeepsAllBracketRows() {
        Assert.assertEquals(BAND, EquipCatalogDrops.pool(ENTRIES, MOB_LEVEL, false, id -> false));
    }

    @Test
    public void aBeginnerGetsOnlyAllClassRows() {
        Assert.assertEquals(List.of(ALL_CLASS_ROW), EquipCatalogDrops.pool(ENTRIES, MOB_LEVEL, true,
                id -> id == ALL_CLASS_ROW.item()));
        Assert.assertTrue(EquipCatalogDrops.pool(ENTRIES, MOB_LEVEL, true, id -> false).isEmpty());
    }

    @Test
    public void theAddedDropUsesTheWorldsChance() {
        Set<DropInfo> drops = new HashSet<>();

        EquipCatalogDrops.add(drops, MOB_LEVEL, id -> true, settings(true, EquipCatalogDrops.DEFAULT_CHANCE,
                false), ENTRIES, new Random(1));

        Assert.assertEquals(1, drops.size());
        DropInfo drop = drops.iterator().next();
        Assert.assertEquals(EquipCatalogDrops.DEFAULT_CHANCE, drop.getChance());
        Assert.assertTrue(BAND.stream().anyMatch(e -> e.item() == drop.getItemID()));
    }

    @Test
    public void offOrZeroAddsNothing() {
        Set<DropInfo> drops = new HashSet<>();

        EquipCatalogDrops.add(drops, MOB_LEVEL, id -> true, settings(false, EquipCatalogDrops.DEFAULT_CHANCE,
                false), ENTRIES, new Random(1));
        EquipCatalogDrops.add(drops, MOB_LEVEL, id -> true, settings(true, 0, false), ENTRIES,
                new Random(1));

        Assert.assertTrue(drops.isEmpty());
    }

    @Test
    public void aMonstersBandSpansItsBracketsTiers() {
        EquipCatalogDrops.Band band = EquipCatalogDrops.band(ENTRIES, MOB_LEVEL).orElseThrow();

        Assert.assertEquals(60, band.lowest());
        Assert.assertEquals(60, band.highest());
        EquipCatalogDrops.Band above = EquipCatalogDrops.band(ENTRIES, 155).orElseThrow();
        Assert.assertEquals("a monster above the top tier gets the top tier", 100, above.lowest());
        Assert.assertEquals(100, above.highest());
    }

    @Test
    public void anItemsTierComesFromTheCatalog() {
        Assert.assertEquals(100, EquipCatalogDrops.tierOf(ENTRIES, FAR_ROW.item()).orElseThrow());
        Assert.assertTrue(EquipCatalogDrops.tierOf(ENTRIES, 1).isEmpty());
    }

    @Test
    public void theDefaultIsTheGmsRate() {
        Assert.assertEquals(119, EquipCatalogDrops.DEFAULT_CHANCE);
    }
}
