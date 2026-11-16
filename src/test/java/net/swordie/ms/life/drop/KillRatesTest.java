package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class KillRatesTest {
    private static final double NO_PENALTY = 1D;
    private static final double DEATH_PENALTY = (100 - GameConstants.DEATH_PENALTY_DROP_DEBUFF) / 100D;
    private static final double NO_CURSE = GameConstants.RUNE_CURSE_RATES[0];

    private static KillRates plain(int dropR, int mesoR, int coupon, int serverDrop, int serverMeso) {
        return KillRates.of(dropR, mesoR, coupon, serverDrop, serverMeso, NO_PENALTY, null, NO_CURSE);
    }

    private static int capped(int dropR) {
        return Math.min(dropR, KillRates.BASE + KillRates.DROP_BONUS_CAP);
    }

    private static Option treasure(int drop, int meso) {
        Option o = new Option();
        o.yOption = drop;
        o.zOption = meso;
        return o;
    }

    @Test
    public void aPlainKillAtOneTimesRollsEveryRowAtItsTableChance() {
        assertEquals(new KillRates(100, 100), plain(100, 100, 1, 1, 1));
    }

    @Test
    public void dropGearAndMesoGearEachRaiseOnlyTheirOwnRate() {
        assertEquals(new KillRates(130, 100), plain(130, 100, 1, 1, 1));
        assertEquals(new KillRates(100, 150), plain(100, 150, 1, 1, 1));
    }

    @Test
    public void aDropCouponAddsItsRateOnTopOfDropGearAndLeavesMesosAlone() {
        assertEquals(new KillRates(200, 100), plain(100, 100, 2, 1, 1));
        assertEquals(new KillRates(300, 100), plain(100, 100, 3, 1, 1));
        assertEquals(new KillRates(230, 100), plain(130, 100, 2, 1, 1));
    }

    @Test
    public void theServerDropRateMultipliesTheKillersDropRateOnly() {
        assertEquals(new KillRates(200, 100), plain(100, 100, 1, 2, 1));
        assertEquals(new KillRates(2000, 100), plain(100, 100, 1, 20, 1));
        assertEquals(new KillRates(260, 100), plain(130, 100, 1, 2, 1));
        assertEquals(new KillRates(460, 100), plain(130, 100, 2, 2, 1));
    }

    @Test
    public void theServerMesoRateMultipliesTheKillersMesoRateOnly() {
        assertEquals(new KillRates(100, 200), plain(100, 100, 1, 1, 2));
        assertEquals(new KillRates(100, 450), plain(100, 150, 1, 1, 3));
    }

    @Test
    public void theTwoServerRatesDoNotLeakIntoEachOther() {
        assertEquals(new KillRates(300, 500), plain(100, 100, 1, 3, 5));
    }

    @Test
    public void aServerRateOfZeroLeavesOnlyTheMonstersOwnBonus() {
        assertEquals(new KillRates(0, 0), plain(100, 100, 1, 0, 0));
        assertEquals(new KillRates(50, 100),
                KillRates.of(100, 100, 1, 0, 0, NO_PENALTY, treasure(50, 100), NO_CURSE));
    }

    @Test
    public void theDeathPenaltyCutsTheItemRateAndNotTheMesoRate() {
        assertEquals(new KillRates(20, 100), KillRates.of(100, 100, 1, 1, 1, DEATH_PENALTY, null, NO_CURSE));
        assertEquals(new KillRates(80, 300), KillRates.of(100, 150, 2, 2, 2, DEATH_PENALTY, null, NO_CURSE));
    }

    @Test
    public void theDeathPenaltyRoundsDown() {
        assertEquals(26, KillRates.of(133, 100, 1, 1, 1, DEATH_PENALTY, null, NO_CURSE).drop());
    }

    @Test
    public void treasureAddsItsDropOptionToItemsAndItsMesoOptionToMesos() {
        assertEquals(new KillRates(150, 300), KillRates.of(100, 100, 1, 1, 1, NO_PENALTY, treasure(50, 200), NO_CURSE));
    }

    @Test
    public void treasureIsNotMultipliedByTheServerRatesTheCouponOrTheDeathPenalty() {
        assertEquals(new KillRates(250, 500), KillRates.of(100, 100, 1, 2, 3, NO_PENALTY, treasure(50, 200), NO_CURSE));
        assertEquals(new KillRates(250, 300), KillRates.of(100, 100, 2, 1, 1, NO_PENALTY, treasure(50, 200), NO_CURSE));
        assertEquals(new KillRates(70, 300), KillRates.of(100, 100, 1, 1, 1, DEATH_PENALTY, treasure(50, 200), NO_CURSE));
    }

    @Test
    public void everyRuneCurseLevelScalesBothRates() {
        int[] curse = GameConstants.RUNE_CURSE_RATES;
        int[] wantDrop = {200, 100, 70, 40, 0};
        int[] wantMeso = {300, 150, 105, 60, 0};
        assertEquals(wantDrop.length, curse.length);
        for (int level = 0; level < curse.length; level++) {
            assertEquals("curse level " + level, new KillRates(wantDrop[level], wantMeso[level]),
                    KillRates.of(100, 100, 2, 1, 3, NO_PENALTY, null, curse[level]));
        }
    }

    @Test
    public void theRuneCurseAlsoCutsTheTreasureBonusAndRoundsDown() {
        assertEquals(new KillRates(75, 150), KillRates.of(100, 100, 1, 1, 1, NO_PENALTY, treasure(50, 200), 50));
        assertEquals(new KillRates(45, 36), KillRates.of(130, 103, 1, 1, 1, NO_PENALTY, null, 35));
    }

    @Test
    public void theRuneCurseNeverCostsAPointWhereTheExactResultIsWhole() {
        for (int curse : GameConstants.RUNE_CURSE_RATES) {
            for (int rate = 0; rate <= 20000; rate++) {
                KillRates got = KillRates.of(rate, rate, 1, 1, 1, NO_PENALTY, null, curse);
                assertEquals("drop " + rate + " at curse " + curse, capped(rate) * curse / 100, got.drop());
                assertEquals("meso " + rate + " at curse " + curse, rate * curse / 100, got.meso());
            }
        }
    }

    @Test
    public void theDeathPenaltyNeverCostsAPointWhereTheExactResultIsWhole() {
        for (int rate = 0; rate <= 20000; rate++) {
            int want = capped(rate) * (100 - GameConstants.DEATH_PENALTY_DROP_DEBUFF) / 100;
            assertEquals("drop " + rate, want, KillRates.of(rate, 100, 1, 1, 1, DEATH_PENALTY, null, NO_CURSE).drop());
        }
    }

    @Test
    public void aKillThatSkipsTheRuneCurseKeepsItsFullRates() {
        assertEquals(new KillRates(230, 350),
                KillRates.of(130, 150, 2, 1, 1, NO_PENALTY, treasure(0, 200), KillRates.BASE));
    }

    @Test
    public void everythingTogether() {
        // (130 + 100 coupon) x 2 server = 460, x 0.2 penalty = 92, + 50 treasure = 142, x 0.5 curse = 71
        // 150 x 3 server = 450, + 200 treasure = 650, x 0.5 curse = 325
        assertEquals(new KillRates(71, 325), KillRates.of(130, 150, 2, 2, 3, DEATH_PENALTY, treasure(50, 200), 50));
    }

    @Test
    public void theKillersDropBonusIsCapped() {
        assertEquals(600, plain(100 + 450, 100, 2, 1, 1).drop());
        assertEquals(600, plain(100 + 500, 100, 1, 1, 1).drop());
        assertEquals(1200, plain(100 + 700, 100, 1, 2, 1).drop());
        assertEquals(650, KillRates.of(100 + 700, 100, 1, 1, 1, NO_PENALTY, treasure(50, 0), NO_CURSE).drop());
    }
}
