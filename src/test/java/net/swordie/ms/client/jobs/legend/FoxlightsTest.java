package net.swordie.ms.client.jobs.legend;

import org.junit.Assert;
import org.junit.Test;

/** Fox God Flash's Foxlight time: cast, landed attacks, running out. */
public class FoxlightsTest {

    @Test
    public void castStartsTheTimeAndItRunsOut() {
        var f = new Foxlights();
        f.start(10_000, 4000, 60);
        Assert.assertEquals(4000, f.remaining(10_000));
        Assert.assertEquals(1500, f.remaining(12_500));
        Assert.assertEquals(0, f.remaining(20_000));
    }

    @Test
    public void attacksAddTimeOncePerGap() {
        var f = new Foxlights();
        f.start(0, 4000, 60);
        Assert.assertTrue(f.extend(500, 4000, 1000));
        Assert.assertEquals(8000, f.remaining(0));
        Assert.assertFalse(f.extend(900, 4000, 1000)); // under the 1 s gap
        Assert.assertTrue(f.extend(1500, 4000, 1000));
        Assert.assertEquals(58, f.extendsLeft());
    }

    @Test
    public void afterRunningOutAnAttackStartsFromNow() {
        var f = new Foxlights();
        f.start(0, 4000, 60);
        Assert.assertTrue(f.extend(10_000, 4000, 1000));
        Assert.assertEquals(4000, f.remaining(10_000));
    }

    @Test
    public void extensionsAreLimited() {
        var f = new Foxlights();
        f.start(0, 4000, 2);
        Assert.assertTrue(f.extend(1000, 4000, 1000));
        Assert.assertTrue(f.extend(2000, 4000, 1000));
        Assert.assertFalse(f.extend(3000, 4000, 1000));
    }

    @Test
    public void stopEndsIt() {
        var f = new Foxlights();
        f.start(0, 4000, 60);
        f.stop();
        Assert.assertEquals(0, f.remaining(0));
        Assert.assertFalse(f.extend(5000, 4000, 1000));
    }
}
