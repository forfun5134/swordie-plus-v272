package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.info.ZeroInfo;
import org.junit.Assert;
import org.junit.Test;

public class ZeroRegenTest {

    private static ZeroInfo idle(int hp, int mhp, int mp, int mmp) {
        ZeroInfo zi = new ZeroInfo();
        zi.setSubHP(hp);
        zi.setSubMHP(mhp);
        zi.setSubMP(mp);
        zi.setSubMMP(mmp);
        return zi;
    }

    @Test
    public void idleFormGainsTheActiveFormsAmounts() {
        ZeroInfo zi = idle(1000, 6500, 10, 100);
        Zero.regenerate(zi, 200, 5);
        Assert.assertEquals(1200, zi.getSubHP());
        Assert.assertEquals(15, zi.getSubMP());
    }

    @Test
    public void idleFormStopsAtItsMax() {
        ZeroInfo zi = idle(6400, 6500, 98, 100);
        Zero.regenerate(zi, 500, 50);
        Assert.assertEquals(6500, zi.getSubHP());
        Assert.assertEquals(100, zi.getSubMP());
    }

    @Test
    public void deadFormStaysDead() {
        ZeroInfo zi = idle(0, 6500, 0, 100);
        Zero.regenerate(zi, 500, 0);
        Assert.assertEquals(0, zi.getSubHP());
    }
}
