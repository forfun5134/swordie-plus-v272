package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/** The v272 boss HP cuts of resources/data/boss-hp-cuts.tsv. */
public class BossHpCutsTest {

    @Test
    public void lotusNormalTakesItsPercent() {
        Assert.assertEquals(323_190_000_000L, BossConstants.LOTUS_NORMAL_HP_1);
        Assert.assertEquals(430_920_000_000L, BossConstants.LOTUS_NORMAL_HP_3);
    }

    @Test
    public void multiPhaseWillTakesTheCutOnEveryPhase() {
        Assert.assertEquals(14_091_000_000_000L, BossConstants.HARD_WILL_P1_HP);
        Assert.assertEquals(21_136_500_000_000L, BossConstants.HARD_WILL_P2_HP);
        Assert.assertEquals(35_227_500_000_000L, BossConstants.HARD_WILL_P3_HP);
        Assert.assertEquals(1_878_800_000_000L, BossConstants.EASY_WILL_P1_HP);
    }

    @Test
    public void arraysFollowTheirDifficultyNames() {
        Assert.assertEquals(BossHpCuts.cut("Seren", "Hard", 126_000_000_000_000L), BossConstants.SEREN_HP[1][0]);
        Assert.assertEquals(BossHpCuts.cut("Kalos", "Chaos", 1_066_000_000_000_000L), BossConstants.KALOS_P1_HP[2]);
        Assert.assertEquals(712_088_000_000_000L, BossConstants.KALOS_P1_HP[2]);
    }

    @Test
    public void blackMageHardAndExtremeHaveTheirOwnPercents() {
        Assert.assertEquals(BossHpCuts.cut("Black Mage", "Hard", 63_000_000_000_000L), BossConstants.BLACK_MAGE_HP[0][0]);
        Assert.assertEquals(22_113_000_000_000L, BossHpCuts.cut("Black Mage", "Hard", 63_000_000_000_000L));
        Assert.assertEquals(BossHpCuts.cut("Black Mage", "Extreme", 1_180_000_000_000_000L), BossConstants.BLACK_MAGE_HP[1][0]);
    }

    @Test
    public void zakumChaosAndPapulatusChaosAreCutWhereTheyAreHeld() {
        Assert.assertEquals(56_700_000_000L, BossConstants.getOfficialMaxHp(8800102));
        Assert.assertEquals(7_087_500_000L, BossConstants.getOfficialMaxHp(8800103));
        Assert.assertEquals(259_686_000_000L, BossConstants.getOfficialMaxHp(8500021));
    }

    @Test
    public void papulatusNormalTotalsTheDataAndSplitsLikeChaos() {
        // Mob.wz finalmaxHP 16.6b on 8500011 and 8500012; no cut row for Normal
        Assert.assertEquals(16_600_000_000L, BossConstants.getOfficialMaxHp(8500011) + BossConstants.getOfficialMaxHp(8500012));
        Assert.assertEquals(3 * BossConstants.getOfficialMaxHp(8500012), BossConstants.getOfficialMaxHp(8500011));
    }

    @Test
    public void ranmaruHardFinalBodyIsTheDataAndNothingIsCutTwice() {
        // Mob.wz finalmaxHP 84b on 9421589, the only body 9421583 revives into
        Assert.assertEquals(84_000_000_000L, BossConstants.RANMARU_HARD_FINAL_HP);
        Assert.assertEquals(84_000_000_000L, BossHpCuts.cut("Mori Ranmaru", "Hard", 84_000_000_000L));
    }

    @Test
    public void akechiSecondPhaseIsTheData() {
        // GMS v264 notes (32522.txt:2610): 700b total of phase 1 + phase 2; the 350b split is inferred
        Assert.assertEquals(350_000_000_000L, BossConstants.AKECHI_P2_HP);
        Assert.assertEquals(350_000_000_000L, BossConstants.AKECHI_P1_HP);
        Assert.assertEquals(700_000_000_000L, BossConstants.AKECHI_P1_HP + BossConstants.AKECHI_P2_HP);
    }

    @Test
    public void magnusHardFromTheDataIsCutOnce() {
        Assert.assertEquals(81_960_000_000L, BossHpCuts.cutMob(8880000, 120_000_000_000L));
        Assert.assertEquals(120_000_000_000L, BossHpCuts.cutMob(8880002, 120_000_000_000L));
    }

    @Test
    public void unlistedBossesKeepTheirNumber() {
        Assert.assertEquals(800_000_000_000L, BossHpCuts.cut("Von Bon", "Chaos", 800_000_000_000L));
        Assert.assertEquals(241_500_000_000_000L, BossConstants.KAI_HP[1]); // Kai Hard has no cut
        Assert.assertEquals(6_048_000_000_000L, BossConstants.KAI_HP[0]); // Kai Normal: v272 ~90.4%
        Assert.assertEquals(84_000_000_000L, BossHpCuts.cut("Zakum", "Normal", 84_000_000_000L));
        Assert.assertEquals(7L, BossHpCuts.cut("Nobody", "Hard", 7L));
    }
}
