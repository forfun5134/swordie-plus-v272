package net.swordie.ms.world.field;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The "spawn point waits" setting: while it's on, a spawn point that respawns monsters waits until no monster is
 * within 100 pixels of it. While it's off, as by default, monsters can stack until the map is full.
 */
public class MobGenSpacingTest {

    private static final int X = 500;
    private static final int Y = 200;
    private static final WorldId WORLD = WorldId.Bera;

    /** A map of a channel of the world, holding the monsters a test puts in it, with room for more. */
    private static final class TestField extends Field {
        private final Set<Mob> mobs = new HashSet<>();

        TestField() {
            super(100000000);
            setChannelInstance(new Channel(WORLD, 1));
        }

        void addMobAt(int x, int y) {
            Mob mob = new Mob(100100);
            mob.setObjectId(mobs.size() + 1);
            mob.setPosition(new Position(x, y));
            mobs.add(mob);
        }

        @Override
        public Set<Mob> getMobs() {
            return mobs;
        }

        @Override
        public int getMobCapacity() {
            return 60;
        }
    }

    private final TestField field = new TestField();

    @Before
    public void defaults() {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of());
    }

    @After
    public void defaultsAgain() {
        FeatureOverrides.clear();
    }

    private static MobGen spawnPoint(int mobTime, boolean hasSpawned) {
        MobGen gen = new MobGen(100100);
        gen.setPosition(new Position(X, Y));
        gen.setMobTime(mobTime);
        gen.setHasSpawned(hasSpawned);
        return gen;
    }

    private static void waitingOn() {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.MOB_SPAWN_SPACING, true));
    }

    @Test
    public void byDefaultMonstersCanStackOnASpawnPoint() {
        field.addMobAt(X, Y);

        Assert.assertTrue(spawnPoint(0, true).canSpawnOnField(field));
    }

    @Test
    public void aSpawnPointWaitsWhileAMonsterIsOnIt() {
        waitingOn();
        field.addMobAt(X, Y);

        Assert.assertFalse(spawnPoint(0, true).canSpawnOnField(field));
    }

    @Test
    public void aMonsterExactly100PixelsAwayStillCounts() {
        waitingOn();
        field.addMobAt(X + 100, Y);

        Assert.assertFalse(spawnPoint(0, true).canSpawnOnField(field));
    }

    @Test
    public void aMonster101PixelsAwayDoesNotCount() {
        waitingOn();
        field.addMobAt(X + 101, Y);
        field.addMobAt(X, Y - 101);

        Assert.assertTrue(spawnPoint(0, true).canSpawnOnField(field));
    }

    @Test
    public void aSpawnPointInAnEmptyAreaSpawns() {
        waitingOn();

        Assert.assertTrue(spawnPoint(0, true).canSpawnOnField(field));
    }

    @Test
    public void aSpawnPointsFirstMonsterNeverWaits() {
        // maps that spawn each monster once (party quest stages, Gollux) must have them all out to be cleared
        waitingOn();
        field.addMobAt(X, Y);

        Assert.assertTrue(spawnPoint(0, false).canSpawnOnField(field));
    }

    @Test
    public void aTimedSpawnPointKeepsItsOwnTimer() {
        // an area boss isn't held back by a monster wandering past
        waitingOn();
        field.addMobAt(X, Y);

        Assert.assertTrue(spawnPoint(300, true).canSpawnOnField(field));
    }

    @Test
    public void theDistanceCountsFromWhereTheMonsterLands() {
        // a spawn point can sit well above its platform; its monsters drop onto the floor when they spawn
        waitingOn();
        MobGen gen = spawnPoint(0, true);
        gen.setLandingPosition(new Position(X, Y + 150));
        field.addMobAt(X, Y + 150);

        Assert.assertFalse(gen.canSpawnOnField(field));
    }
}
