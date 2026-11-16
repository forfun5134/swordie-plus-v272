package net.swordie.ms.world.settings;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.MobExpConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MobGen;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.arcane.ArcaneWeekly;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.*;

/**
 * Two worlds share the base rates and one map template but have opposite EXP curve and monster density settings. A map
 * holds its own world's monsters and a character earns its own world's EXP; the template and the rates stay as they
 * were. The expected numbers are what the server gave for those settings.
 */
public class WorldFieldSettingsTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int MAP = 402000123;
    private static final int MOB = 100100;
    private static final int MAP_WIDTH = 2250;
    private static final int MAP_HEIGHT = 513;
    private static final double MAP_MOB_RATE = 2.4;
    private static final int SHARED_EXP_RATE = 100;
    private static final int SHARED_LOW_LEVEL_EXP_RATE = 5;
    private static final int LEVEL = 275;
    private static final int CASES = 200;
    private static final int THREADS = 8;

    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(Feature.CUSTOM_EXP_CURVE, false,
            Feature.MOB_SPAWN_RATE, 100, Feature.MOB_CAPACITY_MAX, 40, Feature.MOB_CAPACITY_MAX_BUSY, 80,
            Feature.ARCANE_WEEKLY_UNLIMITED, false, Feature.ARCANE_WEEKLY_MINIGAMES, true);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(Feature.CUSTOM_EXP_CURVE, true,
            Feature.MOB_SPAWN_RATE, 300, Feature.MOB_CAPACITY_MAX, 120, Feature.MOB_CAPACITY_MAX_BUSY, 200,
            Feature.ARCANE_WEEKLY_UNLIMITED, true, Feature.ARCANE_WEEKLY_MINIGAMES, false);

    private final Map<Rate, Double> ratesBefore = new EnumMap<>(Rate.class);
    /** The map's data as the loader holds it, shared by every copy of the map in every world. */
    private final FieldInfo sharedTemplate = new FieldInfo(MAP);

    /** A copy of the map: its data is the shared template, and it holds the monsters and players a case gives it. */
    private final class MapCopy extends Field {
        private final Set<Mob> mobs = new HashSet<>();
        private List<Char> players = List.of();

        MapCopy() {
            super(MAP);
        }

        @Override
        public FieldInfo getInfo() {
            return sharedTemplate;
        }

        @Override
        public Set<Mob> getMobs() {
            return mobs;
        }

        @Override
        public List<Char> getChars() {
            return players;
        }

        MapCopy players(int count) {
            players = Collections.nCopies(count, new Char());
            return this;
        }

        MapCopy monsters(int count) {
            for (int i = 0; i < count; i++) {
                Mob mob = new Mob(MOB);
                mob.setObjectId(mobs.size() + 1);
                mob.setPosition(new Position(i * 1000, 0));
                mobs.add(mob);
            }
            return this;
        }
    }

    @Before
    public void twoWorldsWithSharedRates() {
        for (Rate rate : Rate.values()) {
            ratesBefore.put(rate, ServerRates.get(rate));
        }
        ServerRates.putActive(Rate.EXP, SHARED_EXP_RATE);
        ServerRates.putActive(Rate.EXP_LOW, SHARED_LOW_LEVEL_EXP_RATE);
        FeatureOverrides.setWorld(BERA, BERA_SETTINGS);
        FeatureOverrides.setWorld(KRONOS, KRONOS_SETTINGS);
        sharedTemplate.setMobRate(MAP_MOB_RATE);
        sharedTemplate.setMobCapacity(MAP_WIDTH, MAP_HEIGHT);
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
        ratesBefore.forEach(ServerRates::putActive);
    }

    private static Map<Rate, Double> rates() {
        Map<Rate, Double> rates = new EnumMap<>(Rate.class);
        for (Rate rate : Rate.values()) {
            rates.put(rate, ServerRates.get(rate));
        }
        return rates;
    }

    private static Char character(int worldId, int level) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        Account account = new Account(0, worldId);
        chr.setAccount(account);
        return chr;
    }

    private MapCopy inChannel(WorldId world) {
        MapCopy map = new MapCopy();
        map.setChannelInstance(new Channel(world, 1));
        return map;
    }

    private static MobGen spawnPoint() {
        MobGen gen = new MobGen(MOB);
        gen.setPosition(new Position(0, 0));
        return gen;
    }

    @Test
    public void oneTemplateHoldsEachWorldsMonsters() {
        MapCopy bera = inChannel(WorldId.Bera);
        MapCopy kronos = inChannel(WorldId.Kronos);

        assertEquals(40, bera.players(1).getMobCapacity());
        assertEquals(120, kronos.players(1).getMobCapacity());
        assertEquals(80, bera.players(5).getMobCapacity());
        assertEquals(200, kronos.players(5).getMobCapacity());
        assertEquals("again, after the other world", 40, bera.players(1).getMobCapacity());

        assertEquals(MAP_MOB_RATE, sharedTemplate.getMobRate(), 0);
        assertEquals(0, sharedTemplate.getFixedMobCapacity());
        assertEquals(40, sharedTemplate.getMobCapacity(1, ServerFeatures.forWorld(BERA)));
        assertEquals(120, sharedTemplate.getMobCapacity(1, ServerFeatures.forWorld(KRONOS)));
    }

    @Test
    public void aMapCopyHasItsWorldsDensityFromItsFirstSpawn() {
        // a copy is built before its channel or instance takes it, and nothing spawns before that
        MapCopy beforeOwner = new MapCopy().players(1).monsters(60);
        assertEquals("no world yet: the server's own density, not another world's",
                beforeOwner.getInfo().getMobCapacity(1, ServerFeatures.forServer()), beforeOwner.getMobCapacity());

        beforeOwner.setChannelInstance(new Channel(WorldId.Kronos, 1));
        assertTrue("Kronos holds 120: a 61st monster spawns", spawnPoint().canSpawnOnField(beforeOwner));

        MapCopy beraCopy = new MapCopy().players(1).monsters(60);
        beraCopy.setChannelInstance(new Channel(WorldId.Bera, 1));
        assertFalse("Bera holds 40: the same template is full there", spawnPoint().canSpawnOnField(beraCopy));

        MapCopy instanceCopy = new MapCopy().players(1).monsters(60);
        instanceCopy.setInstance(new Instance(character(KRONOS, LEVEL)));
        assertEquals(120, instanceCopy.getMobCapacity());
        assertTrue(spawnPoint().canSpawnOnField(instanceCopy));
    }

    @Test
    public void monsterExpCombinesTheWorldsCurveWithTheSharedRate() {
        Char kronos = character(KRONOS, LEVEL);
        Char bera = character(BERA, LEVEL);
        int expectedKronosExp = 1344;

        int kronosCharacterExp = kronos.getCurrentLevelExpRate();

        assertEquals(expectedKronosExp, kronosCharacterExp);
        assertEquals(SHARED_EXP_RATE, bera.getCurrentLevelExpRate());
        assertEquals(SHARED_LOW_LEVEL_EXP_RATE, character(KRONOS, 9).getCurrentLevelExpRate());
        assertEquals(SHARED_LOW_LEVEL_EXP_RATE, character(BERA, 9).getCurrentLevelExpRate());
        assertEquals(167, MobExpConstants.getRateForCharacterLevel(200, ServerFeatures.forCharacter(kronos)));
        assertEquals(134_796, MobExpConstants.getRateForCharacterLevel(299, ServerFeatures.forCharacter(kronos)));
        assertEquals(SHARED_EXP_RATE, MobExpConstants.getRateForCharacterLevel(299, ServerFeatures.forCharacter(bera)));
        assertEquals(94, MobExpConstants.getExpRatesPerMinLevel(ServerFeatures.forWorld(KRONOS)).size());
        assertEquals(List.of(new MobExpConstants.MobExpRate(1, SHARED_LOW_LEVEL_EXP_RATE),
                        new MobExpConstants.MobExpRate(10, SHARED_EXP_RATE)),
                MobExpConstants.getExpRatesPerMinLevel(ServerFeatures.forWorld(BERA)));
        assertEquals("x5 (Lv. 1-9), x100 (Lv. 10-199), x115-x134,796 by level from Lv. 200 (gentler EXP curve)",
                MobExpConstants.describe(ServerFeatures.forWorld(KRONOS)));
        assertEquals("x5 (Lv. 1-9), x100 (Lv. 10+)", MobExpConstants.describe(ServerFeatures.forWorld(BERA)));
    }

    @Test
    public void weeklyContentLimitsAreTheCharactersWorlds() {
        Char bera = character(BERA, LEVEL);
        Char kronos = character(KRONOS, LEVEL);

        assertFalse(ArcaneWeekly.unlimited(bera));
        assertTrue(ArcaneWeekly.unlimited(kronos));
        assertTrue(ArcaneWeekly.isOpen(bera));
        assertFalse(ArcaneWeekly.isOpen(kronos));
        assertTrue("no weekly limit there", ArcaneWeekly.canClear(kronos, ArcaneWeekly.CONTENTS[0]));
    }

    @Test
    public void alternatingAndConcurrentReadsKeepTheirWorldAndTheRates() throws Exception {
        Map<Rate, Double> beforeRates = rates();
        MapCopy bera = inChannel(WorldId.Bera).players(1);
        MapCopy kronos = inChannel(WorldId.Kronos).players(1);
        Char beraPlayer = character(BERA, LEVEL);
        Char kronosPlayer = character(KRONOS, LEVEL);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Boolean>> reads = new ArrayList<>();
            for (int i = 0; i < CASES; i++) {
                boolean inBera = i % 2 == 0;
                reads.add(pool.submit(() -> inBera
                        ? bera.getMobCapacity() == 40 && MobExpConstants.getRateForCharacterLevel(LEVEL,
                        ServerFeatures.forCharacter(beraPlayer)) == SHARED_EXP_RATE
                        : kronos.getMobCapacity() == 120 && MobExpConstants.getRateForCharacterLevel(LEVEL,
                        ServerFeatures.forCharacter(kronosPlayer)) == 1344));
            }
            for (Future<Boolean> read : reads) {
                assertTrue(read.get());
            }
        } finally {
            pool.shutdownNow();
        }
        Map<Rate, Double> afterBothWorldsRates = rates();

        assertEquals(beforeRates, afterBothWorldsRates);
        assertEquals(40, bera.getMobCapacity());
        assertEquals(120, kronos.getMobCapacity());
        assertEquals(MAP_MOB_RATE, sharedTemplate.getMobRate(), 0);
    }
}
