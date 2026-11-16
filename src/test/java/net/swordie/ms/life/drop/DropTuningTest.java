package net.swordie.ms.life.drop;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DropTuningTest {
    @Test
    public void fullScaleKeepsTheTableChance() {
        assertEquals(990, DropTuning.scaledChance(990, DropTuning.SCALE_FULL));
    }

    @Test
    public void percentScaleMatchesTheOldPercentSetting() {
        assertEquals(30, DropTuning.scaledChance(990, 3 * DropTuning.PERCENT));
    }

    @Test
    public void perTenThousandScaleReachesTheOfficialSymbolOdds() {
        // a 990/10,000 table row at 6/10,000 is 0.594/10,000, about 0.006% a kill
        assertEquals(0.594, 990 * 6 / 10_000D, 1e-9);
    }

    @Test
    public void oldSavedPercentConvertsToTheSameShare() {
        int oldPercent = 7;
        assertEquals(DropTuning.scaledChance(5000, oldPercent * DropTuning.PERCENT), DropTuning.scaledChance(5000, oldPercent * 100));
    }

    @Test
    public void aFixedRewardKeepsItsOddsWhateverTheKillersDropRate() {
        int atFiveTimes = DropTuning.chanceForRate(3966, 500, 100);
        assertEquals(793, atFiveTimes);
        assertEquals(3965, DropInfo.chanceAtRate(atFiveTimes, 500));
        assertEquals(3966, DropTuning.chanceForRate(3966, 100, 100));
        assertEquals(1, DropTuning.chanceForRate(1, 1000, 100));
        assertEquals(0, DropTuning.chanceForRate(0, 500, 100));
    }
}
