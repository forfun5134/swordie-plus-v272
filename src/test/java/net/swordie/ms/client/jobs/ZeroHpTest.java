package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.ZeroInfo;
import org.junit.Assert;
import org.junit.Test;

/** zero-stats.tsv: both forms start equal and gain the same per level; old Zeros catch up on login. */
public class ZeroHpTest {

    private static final int START_MHP = 6485;
    private static final int PER_LEVEL = 68;
    private static final int LEVEL_101_MHP = 6553;
    private static final int LEVEL_120_MHP = 7845;

    @Test
    public void tableMatchesTheLoggedValues() {
        Zero.HpMp h = Zero.hpMp();
        Assert.assertEquals(START_MHP, h.startMhp());
        Assert.assertEquals(PER_LEVEL, h.mhpPerLevel());
        Assert.assertEquals(0, h.mmpPerLevel());
        Assert.assertEquals(LEVEL_101_MHP, h.mhpAt(Zero.START_LEVEL + 1));
        Assert.assertEquals(LEVEL_120_MHP, h.mhpAt(120));
    }

    @Test
    public void backfillRaisesBothFormsAndNeverLowers() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxHp(5000);
        cs.setMaxMp(100);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(9000);
        zi.setSubMMP(100);
        Assert.assertTrue(Zero.raiseToLevel(cs, zi, 120));
        Assert.assertEquals(LEVEL_120_MHP, cs.getMaxHp());
        Assert.assertEquals(9000, zi.getSubMHP());
        Assert.assertFalse(Zero.raiseToLevel(cs, zi, 120));
    }

    @Test
    public void rebirthLevelNeedsNoRaise() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxHp(START_MHP);
        cs.setMaxMp(Zero.hpMp().startMmp());
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(START_MHP);
        zi.setSubMMP(Zero.hpMp().startMmp());
        Assert.assertFalse(Zero.raiseToLevel(cs, zi, Zero.START_LEVEL));
    }
}
