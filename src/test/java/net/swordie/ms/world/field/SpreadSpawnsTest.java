package net.swordie.ms.world.field;

import net.swordie.ms.enums.FieldOption;
import org.junit.Test;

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
}
