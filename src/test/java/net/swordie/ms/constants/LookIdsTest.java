package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

public class LookIdsTest {

    @Test
    public void facesInEveryRange() {
        Assert.assertTrue(LookIds.isFace(20000));
        Assert.assertTrue(LookIds.isFace(55380)); // Angelo Face
        Assert.assertTrue(LookIds.isFace(80001));
        Assert.assertFalse(LookIds.isFace(30000));
    }

    @Test
    public void hairsInEveryRange() {
        Assert.assertTrue(LookIds.isHair(30000));
        Assert.assertTrue(LookIds.isHair(46000));
        Assert.assertTrue(LookIds.isHair(60000));
        Assert.assertTrue(LookIds.isHair(73000));
        Assert.assertFalse(LookIds.isHair(55380));
    }
}
