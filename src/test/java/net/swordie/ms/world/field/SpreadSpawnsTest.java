package net.swordie.ms.world.field;

import net.swordie.ms.enums.FieldOption;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpreadSpawnsTest {

    @Test
    public void aWaveIsCutIntoGroupsOfTheBatchSize() {
        List<List<Integer>> groups = Field.spawnGroups(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12), 5);
        assertEquals(List.of(List.of(1, 2, 3, 4, 5), List.of(6, 7, 8, 9, 10), List.of(11, 12)), groups);
    }

    @Test
    public void aSmallWaveIsOneGroup() {
        assertEquals(List.of(List.of(1, 2, 3)), Field.spawnGroups(List.of(1, 2, 3), 5));
    }

    @Test
    public void aBatchSizeBelowOneSpawnsEverythingAtOnce() {
        assertEquals(1, Field.spawnGroups(List.of(1, 2, 3, 4, 5, 6), 0).size());
    }

    @Test
    public void nothingToSpawnIsNoGroups() {
        assertEquals(0, Field.spawnGroups(List.<Integer>of(), 5).size());
    }

    @Test
    public void aMapIsFullAtItsCapacity() {
        assertFalse(Field.atMobCapacity(0, 9, 10));
        assertTrue(Field.atMobCapacity(0, 10, 10));
    }

    @Test
    public void aMapWithNoMobCapacityLimitIsNeverFull() {
        long noLimit = FieldOption.NoMobCapacityLimit.getVal();
        assertFalse(Field.atMobCapacity(noLimit, 10, 10));
        assertFalse(Field.atMobCapacity(noLimit, 500, 10));
    }

    /** Erda Spectrum's collector turns the spawn points off: a wave group queued before must not spawn after. */
    @Test
    public void aQueuedGroupStopsOnceTheSpawnPointsAreOff() {
        assertTrue(Field.stopsWave(true, false, false));
        assertFalse(Field.stopsWave(false, false, false));
        assertTrue(Field.stopsWave(false, true, false));
        assertTrue(Field.stopsWave(false, false, true));
    }

    @Test
    public void aSpawnPointWaitingInAWaveIsNotPickedAgain() {
        MobGen mg = new MobGen(100100);
        mg.setSpawnPending(true);
        // pending is checked first, so no field is needed
        assertFalse(mg.canSpawnOnField(null));
    }

    @Test
    public void aGroupClearsPendingAndSpawnsEach() {
        MobGen a = new MobGen(1);
        MobGen b = new MobGen(2);
        a.setSpawnPending(true);
        b.setSpawnPending(true);
        List<MobGen> spawned = new ArrayList<>();
        Field.spawnGroup(List.of(a, b), () -> false, spawned::add);
        assertEquals(List.of(a, b), spawned);
        assertFalse(a.isSpawnPending());
        assertFalse(b.isSpawnPending());
    }

    @Test
    public void aGroupThatStopsReleasesTheSpawnPointsItDidNotSpawn() {
        MobGen a = new MobGen(1);
        MobGen b = new MobGen(2);
        a.setSpawnPending(true);
        b.setSpawnPending(true);
        List<MobGen> spawned = new ArrayList<>();
        Field.spawnGroup(List.of(a, b), () -> !spawned.isEmpty(), spawned::add);
        assertEquals(List.of(a), spawned);
        assertFalse(a.isSpawnPending());
        assertFalse(b.isSpawnPending());
    }
}
