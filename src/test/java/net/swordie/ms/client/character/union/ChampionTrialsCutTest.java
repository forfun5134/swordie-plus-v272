package net.swordie.ms.client.character.union;

import net.swordie.ms.constants.BossConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** v272 Champion Mode: Final Damage -30% (Lotus H, Verus Hilla H, Seren H, Kalos N), -25% (Black Mage H), BM clock 20 min. */
public class ChampionTrialsCutTest {
    @Test
    public void cutPercentPerTrial() {
        assertEquals(700, ChampionTrials.cutDamage(1000, 0));
        assertEquals(700, ChampionTrials.cutDamage(1000, 1));
        assertEquals(750, ChampionTrials.cutDamage(1000, 2));
        assertEquals(700, ChampionTrials.cutDamage(1000, 3));
        assertEquals(700, ChampionTrials.cutDamage(1000, 4));
    }

    @Test
    public void smallAndEmptyHits() {
        assertEquals(1, ChampionTrials.cutDamage(1, 0));
        assertEquals(0, ChampionTrials.cutDamage(0, 0));
        assertEquals(500, ChampionTrials.cutDamage(500, -1));
    }

    @Test
    public void onlyTheTrialMapsCut() {
        assertEquals(0, ChampionTrials.trialOfField(BossConstants.LOTUS_V265_FIELD_BASE[1] + 100));
        assertEquals(-1, ChampionTrials.trialOfField(BossConstants.LOTUS_V265_FIELD_BASE[0] + 100));
        assertEquals(1, ChampionTrials.trialOfField(BossConstants.VERUS_HILLA_HARD_FIELD));
        assertEquals(-1, ChampionTrials.trialOfField(BossConstants.VERUS_HILLA_FIELD));
        assertEquals(2, ChampionTrials.trialOfField(BossConstants.BLACK_MAGE_FIELDS[0][0]));
        assertEquals(-1, ChampionTrials.trialOfField(BossConstants.BLACK_MAGE_FIELDS[1][0]));
        assertEquals(3, ChampionTrials.trialOfField(BossConstants.SEREN_FIELD_BASE[1]));
        assertEquals(4, ChampionTrials.trialOfField(BossConstants.KALOS_P1_FIELDS[1]));
        assertEquals(-1, ChampionTrials.trialOfField(BossConstants.KALOS_P1_FIELDS[2]));
    }

    @Test
    public void blackMageClockIs20Minutes() {
        assertEquals(20 * 60 * 1000L, ChampionTrials.timeLimitMs(2));
    }
}
