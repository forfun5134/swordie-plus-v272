package net.swordie.ms.client.jobs.jianghu;

import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class MoXuanQiProjectionTest {

    @Test
    public void everyEnemyInRangeIsListedOncePerHit() {
        List<Integer> targets = MoXuan.afterimageTargets(List.of(7, 8, 9), 4);
        Assert.assertEquals(12, targets.size());
        for (int mob : List.of(7, 8, 9)) {
            Assert.assertEquals(4, Collections.frequency(targets, mob));
        }
    }

    @Test
    public void activationsCountUpToTheDuration() {
        Assert.assertEquals(133334, MoXuan.activations(200_000_000, 1500));
        Assert.assertEquals(14, MoXuan.activations(20_000, 1500));
        Assert.assertEquals(0, MoXuan.activations(20_000, 0));
    }
}
