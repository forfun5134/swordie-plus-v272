package net.swordie.ms.life.drop;

import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.SoulWeaponData;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.*;

/**
 * Two worlds tune one monster's shared drop table with opposite drop settings. Each kill gets its own world's
 * values, the table's entries are never changed, and the expected rows are what the server gave for those settings.
 */
public class WorldDropTuningTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    /** a Chaos Root Abyss boss: its runes and piece boxes have their own settings */
    private static final int ROOT_ABYSS_BOSS = 8900003;
    private static final int GOLLUX_PENNY = 4310098;
    private static final int NODESTONE = 2435719;
    private static final int PIECE_BOX = 2434584;
    private static final int YGGDRASIL_RUNE = 4310064;
    private static final int RED_POTION = 2000000;
    private static final int ORDINARY_MOB = 100100;
    private static final int MOB_LEVEL = 150;
    private static final int SOUL_BOSS = 8800002;
    private static final String SOUL_BOSS_NAME = "Zakum";
    private static final int BEEFY_ZAKUM_SOUL = 2591010;
    private static final String BEEFY_ZAKUM_SOUL_NAME = "Beefy Zakum Soul";
    private static final long CRYSTAL_BASE = 200_000;
    private static final int CASES = 200;
    private static final int THREADS = 8;

    private static final Map<Feature, Object> BERA_SETTINGS = Map.ofEntries(
            Map.entry(Feature.SPELL_TRACE_DROP_CHANCE, 50), Map.entry(Feature.GOLLUX_PENNIES, 50),
            Map.entry(Feature.NODESTONE_DROPS, 3), Map.entry(Feature.PIECE_BOXES, 1),
            Map.entry(Feature.PIECE_BOX_CHANCE, 35), Map.entry(Feature.CRA_RUNES, 1),
            Map.entry(Feature.CUBE_FLAME_DROPS, true), Map.entry(Feature.MOB_CUBE_FLAME_CHANCE, 2),
            Map.entry(Feature.CRYSTAL_TOP_PRICE, 0), Map.entry(Feature.HEROIC_CRYSTAL_MULTIPLIER, 5),
            Map.entry(Feature.BOSS_SOUL_CHANCE, 0), Map.entry(Feature.FIELD_BOSS_SOUL_CHANCE, 0));
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.ofEntries(
            Map.entry(Feature.SPELL_TRACE_DROP_CHANCE, 300), Map.entry(Feature.GOLLUX_PENNIES, 300),
            Map.entry(Feature.NODESTONE_DROPS, 50), Map.entry(Feature.PIECE_BOXES, 5),
            Map.entry(Feature.PIECE_BOX_CHANCE, 100), Map.entry(Feature.CRA_RUNES, 4),
            Map.entry(Feature.CUBE_FLAME_DROPS, false), Map.entry(Feature.MOB_CUBE_FLAME_CHANCE, 2),
            Map.entry(Feature.CRYSTAL_TOP_PRICE, 500), Map.entry(Feature.HEROIC_CRYSTAL_MULTIPLIER, 7),
            Map.entry(Feature.BOSS_SOUL_CHANCE, 100), Map.entry(Feature.MAGNIFICENT_SOUL_CHANCE, 0));

    /** One drop table row as a kill sees it, its chance per 10,000 (the rolled quantity aside). */
    private record Row(int itemId, int chance, int minQuant, int maxQuant) {
        static Row of(DropInfo drop) {
            return new Row(drop.getItemID(), drop.getChance(), drop.getMinQuant(), drop.getMaxQuant());
        }
    }

    private static final Set<Row> BERA_DROPS = Set.of(new Row(RED_POTION, 500, 1, 1),
            new Row(PIECE_BOX, 3_500, 1, 1), new Row(NODESTONE, 30, 1, 1),
            new Row(ItemConstants.SPELL_TRACE_ID, 2_500, 1, 1), new Row(YGGDRASIL_RUNE, 10_000, 1, 1),
            new Row(GOLLUX_PENNY, 10_000, 2, 3));
    /** Spell Traces at 300% of a 50% row: capped at a sure drop. */
    private static final Set<Row> KRONOS_DROPS = Set.of(new Row(RED_POTION, 500, 1, 1),
            new Row(PIECE_BOX, 10_000, 5, 5), new Row(NODESTONE, 500, 1, 1),
            new Row(ItemConstants.SPELL_TRACE_ID, 15_000, 1, 1), new Row(YGGDRASIL_RUNE, 10_000, 4, 4),
            new Row(GOLLUX_PENNY, 10_000, 9, 18));

    /** The boss's drop table, shared by every kill in every world as the drop data holds it. */
    private final Set<DropInfo> sharedTable = new LinkedHashSet<>(List.of(
            new DropInfo(ItemConstants.SPELL_TRACE_ID, 5000, 1, 1), new DropInfo(GOLLUX_PENNY, 10000, 3, 6),
            new DropInfo(NODESTONE, 1000, 1, 1), new DropInfo(PIECE_BOX, 3500, 1, 1),
            new DropInfo(YGGDRASIL_RUNE, 10000, 1, 1), new DropInfo(RED_POTION, 500, 1, 1)));
    private List<DropInfo> tableEntries;
    private List<Row> tableRows;

    @Before
    public void twoWorlds() {
        FeatureOverrides.setWorld(BERA, BERA_SETTINGS);
        FeatureOverrides.setWorld(KRONOS, KRONOS_SETTINGS);
        tableEntries = new ArrayList<>(sharedTable);
        tableRows = rows(tableEntries);
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static List<Row> rows(List<DropInfo> drops) {
        List<Row> rows = new ArrayList<>();
        for (DropInfo drop : drops) {
            rows.add(Row.of(drop));
        }
        return rows;
    }

    private static Set<Row> rowSet(Collection<DropInfo> drops) {
        Set<Row> rows = new HashSet<>();
        for (DropInfo drop : drops) {
            rows.add(Row.of(drop));
        }
        return rows;
    }

    /** One kill of the boss in a world: a copy of the shared table, tuned as the mob's death tunes it. */
    private Set<Row> killIn(int worldId) {
        Set<DropInfo> kill = new HashSet<>(sharedTable);
        DropTuning.apply(kill, ROOT_ABYSS_BOSS, ServerFeatures.forWorld(worldId));
        return rowSet(kill);
    }

    private void assertTableUnchanged() {
        assertEquals("the same entries", tableEntries, new ArrayList<>(sharedTable));
        assertEquals("with the same values", tableRows, rows(new ArrayList<>(sharedTable)));
    }

    @Test
    public void eachWorldTunesTheSharedTableWithItsOwnSettings() {
        DropInfo spellTraces = tableEntries.get(0);
        Row originalDrop = Row.of(spellTraces);
        Set<Row> expectedBeraDrops = BERA_DROPS;

        assertEquals(expectedBeraDrops, killIn(BERA));
        assertEquals(KRONOS_DROPS, killIn(KRONOS));
        Set<Row> tuneAgainInBera = killIn(BERA);

        Row sharedDropTemplate = Row.of(spellTraces);
        assertEquals(originalDrop, sharedDropTemplate);
        assertEquals(expectedBeraDrops, tuneAgainInBera);
        assertEquals(KRONOS_DROPS, killIn(KRONOS));
        assertTableUnchanged();
    }

    @Test
    public void alternatingAndConcurrentKillsKeepTheirWorld() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Boolean>> kills = new ArrayList<>();
            for (int i = 0; i < CASES; i++) {
                int worldId = i % 2 == 0 ? BERA : KRONOS;
                Set<Row> expected = worldId == BERA ? BERA_DROPS : KRONOS_DROPS;
                kills.add(pool.submit(() -> expected.equals(killIn(worldId))));
            }
            for (Future<Boolean> kill : kills) {
                assertTrue(kill.get());
            }
        } finally {
            pool.shutdownNow();
        }
        assertTableUnchanged();
        assertEquals(BERA_DROPS, killIn(BERA));
        assertEquals(KRONOS_DROPS, killIn(KRONOS));
    }

    @Test
    public void cubesAndFlamesFollowTheWorldOfTheKill() {
        Set<DropInfo> bera = new HashSet<>();
        CubeDrops.add(bera, ORDINARY_MOB, MOB_LEVEL, false, false, ServerFeatures.forWorld(BERA));
        Set<DropInfo> kronos = new HashSet<>();
        CubeDrops.add(kronos, ORDINARY_MOB, MOB_LEVEL, false, false, ServerFeatures.forWorld(KRONOS));

        assertEquals(Set.of(new Row(CubeDrops.HARD_CUBE, 2, 1, 1), new Row(CubeDrops.POWERFUL_FLAME, 2, 1, 1)),
                rowSet(bera));
        assertEquals("cubes and flames are off there", Set.of(), rowSet(kronos));
    }

    @Test
    public void crystalPricesFollowTheWorldsCurveOverTheSharedTable() {
        FeatureValues bera = ServerFeatures.forWorld(BERA);
        FeatureValues kronos = ServerFeatures.forWorld(KRONOS);

        assertEquals(200_000, BossLootConstants.getPowerCrystalSellPrice(WorldType.Normal, CRYSTAL_BASE, bera));
        assertEquals(1_000_000, BossLootConstants.getPowerCrystalSellPrice(WorldType.Reboot, CRYSTAL_BASE, bera));
        assertEquals(6_441_032, BossLootConstants.getPowerCrystalSellPrice(WorldType.Normal, CRYSTAL_BASE, kronos));
        assertEquals(45_087_224, BossLootConstants.getPowerCrystalSellPrice(WorldType.Reboot, CRYSTAL_BASE, kronos));
        assertEquals(200_000, BossLootConstants.getPowerCrystalSellPrice(WorldType.Normal, CRYSTAL_BASE, bera));
    }

    @Test
    public void bossSoulsFollowTheWorldOfTheKill() throws ReflectiveOperationException {
        String mobName = StringData.getMobStrings().put(SOUL_BOSS, SOUL_BOSS_NAME);
        String soulName = StringData.getItemStrings().put(BEEFY_ZAKUM_SOUL, BEEFY_ZAKUM_SOUL_NAME);
        forgetSoulsByBoss();
        try {
            FeatureValues bera = ServerFeatures.forWorld(BERA);
            FeatureValues kronos = ServerFeatures.forWorld(KRONOS);
            for (int i = 0; i < CASES; i++) {
                assertEquals(0, SoulWeaponData.rollSoulDrop(SOUL_BOSS, true, true, bera));
                assertEquals(BEEFY_ZAKUM_SOUL, SoulWeaponData.rollSoulDrop(SOUL_BOSS, true, true, kronos));
            }
            assertEquals("an ordinary monster never drops souls", 0,
                    SoulWeaponData.rollSoulDrop(SOUL_BOSS, false, false, kronos));
        } finally {
            putBack(StringData.getMobStrings(), SOUL_BOSS, mobName);
            putBack(StringData.getItemStrings(), BEEFY_ZAKUM_SOUL, soulName);
            forgetSoulsByBoss();
        }
    }

    /** The souls-by-boss lookup is built once from the item names; build it again from the names this case gives. */
    private static void forgetSoulsByBoss() throws ReflectiveOperationException {
        Field cache = SoulWeaponData.class.getDeclaredField("soulsByBoss");
        cache.setAccessible(true);
        cache.set(null, null);
    }

    private static void putBack(Map<Integer, String> names, int id, String previous) {
        if (previous == null) {
            names.remove(id);
        } else {
            names.put(id, previous);
        }
    }
}
