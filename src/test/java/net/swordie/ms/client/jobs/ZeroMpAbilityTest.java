package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.UserStatHandler;
import org.junit.Assert;
import org.junit.Test;

/** Zero's Max MP takes no AP (the GMS v272 client's no-MP jobs), and AP put there before comes back. */
public class ZeroMpAbilityTest {

    @Test
    public void theClientsNoMpJobs() {
        for (int job : new int[]{3001, 3100, 3112, 3101, 3122, 10000, 10100, 10112, 12006, 12200}) {
            Assert.assertTrue(String.valueOf(job), JobConstants.isNoMpJob(job));
        }
        // Angelic Buster, Kanna, Kinesis, Hero, Battle Mage use MP in the client's check
        for (int job : new int[]{6512, 4212, 14212, 112, 3212, 2000, 0}) {
            Assert.assertFalse(String.valueOf(job), JobConstants.isNoMpJob(job));
        }
    }

    @Test
    public void noApIntoMaxMpForThoseJobsOnly() {
        Assert.assertFalse(UserStatHandler.canTakeAbilityPoints(10112, Stat.mmp));
        Assert.assertFalse(UserStatHandler.canTakeAbilityPoints(3112, Stat.mmp));
        Assert.assertTrue(UserStatHandler.canTakeAbilityPoints(10112, Stat.mhp));
        Assert.assertTrue(UserStatHandler.canTakeAbilityPoints(10112, Stat.str));
        Assert.assertTrue(UserStatHandler.canTakeAbilityPoints(112, Stat.mmp));
        Assert.assertTrue(UserStatHandler.canTakeAbilityPoints(6512, Stat.mmp));
        Assert.assertFalse(UserStatHandler.canTakeAbilityPoints(112, Stat.ap));
    }

    @Test
    public void apInMaxMpComesBackForBothForms() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxMp(141200);
        cs.setMp(46060);
        cs.setAp(10);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMMP(2100);
        zi.setSubMP(2100);
        Assert.assertEquals(7055 + 100, Zero.refundMpAbility(cs, zi, 100));
        Assert.assertEquals(100, cs.getMaxMp());
        Assert.assertEquals(100, cs.getMp());
        Assert.assertEquals(10 + 7155, cs.getAp());
        Assert.assertEquals(100, zi.getSubMMP());
        Assert.assertEquals(100, zi.getSubMP());
        // nothing left to give back the next time
        Assert.assertEquals(0, Zero.refundMpAbility(cs, zi, 100));
        Assert.assertEquals(10 + 7155, cs.getAp());
    }

    @Test
    public void aNormalZeroIsLeftAlone() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxMp(100);
        cs.setMp(60);
        cs.setAp(5);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMMP(100);
        zi.setSubMP(100);
        Assert.assertEquals(0, Zero.refundMpAbility(cs, zi, 100));
        Assert.assertEquals(100, cs.getMaxMp());
        Assert.assertEquals(60, cs.getMp());
        Assert.assertEquals(5, cs.getAp());
    }

    @Test
    public void onlyWhatUnspentApCanHoldComesBack() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxMp(100 + 20 * 50);
        cs.setMp(100);
        cs.setAp(Short.MAX_VALUE - 30);
        Assert.assertEquals(30, Zero.refundMpAbility(cs, null, 100));
        Assert.assertEquals(Short.MAX_VALUE, cs.getAp());
        Assert.assertEquals(100 + 20 * 20, cs.getMaxMp()); // the 20 AP that didn't fit stay in Max MP
    }

    @Test
    public void formPassivesCountInTheirOwnFormOnly() {
        int reinforceBody = 101100203; // Alpha's Max HP
        int solidBody = 101100102; // Beta's
        Assert.assertFalse(Zero.isPassiveOfOtherForm(reinforceBody, false));
        Assert.assertTrue(Zero.isPassiveOfOtherForm(reinforceBody, true));
        Assert.assertTrue(Zero.isPassiveOfOtherForm(solidBody, false));
        Assert.assertFalse(Zero.isPassiveOfOtherForm(solidBody, true));
        Assert.assertTrue(Zero.isPassiveOfOtherForm(101000103, false)); // Heavy Sword Mastery, Beta
        Assert.assertTrue(Zero.isPassiveOfOtherForm(101000203, true)); // Long Sword Mastery, Alpha
        Assert.assertFalse(Zero.isFormPassive(100000279)); // Resolution Time, both forms
        Assert.assertFalse(Zero.isFormPassive(1101213));
    }

    @Test
    public void idleFormHpAboveItsBaseIsNotLowered() {
        ZeroInfo zi = new ZeroInfo();
        zi.setSubHP(400000);
        zi.setSubMHP(60000);
        zi.setSubMP(100);
        zi.setSubMMP(100);
        Zero.regenerate(zi, 500, 5);
        Assert.assertEquals(400000, zi.getSubHP());
        Assert.assertEquals(100, zi.getSubMP());
    }
}
