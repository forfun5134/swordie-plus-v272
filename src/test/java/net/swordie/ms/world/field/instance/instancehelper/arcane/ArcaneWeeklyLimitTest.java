package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

public class ArcaneWeeklyLimitTest {

    @Test
    public void everyContentNamesItsWeeklyClearsAndTheSymbolsShareOverThem() {
        GameDataAssume.wz();
        for (int qid : ArcaneWeekly.CONTENTS) {
            int limit = ArcaneWeekly.limit(qid);
            assertTrue("content " + qid, limit == 1 || limit == 3);
            assertEquals(ArcaneWeekly.WEEKLY_SYMBOLS, ArcaneWeekly.symbolsPerClear(qid) * limit);
        }
    }

    @Test
    public void aWeekPaysThreeTimesTheOldWeeklyExpWhateverTheClearsAWeek() {
        GameDataAssume.wz();
        assertEquals(3, ArcaneWeekly.WEEKLY_EXP_CLEARS);
        for (int qid : ArcaneWeekly.CONTENTS) {
            assertEquals(3_000_000L, ArcaneWeekly.expPerClaim(qid, 1_000_000L) * ArcaneWeekly.limit(qid));
        }
        assertEquals(3_000_000L, ArcaneWeekly.expPerClaim(1, 1_000_000L));
    }

    @Test
    public void aContentTheDataDoesNotNameUsesTheDefault() {
        GameDataAssume.wz();
        assertEquals(ArcaneWeekly.WEEKLY_CLEARS, ArcaneWeekly.limit(1));
        assertEquals(ArcaneWeekly.WEEKLY_SYMBOLS / ArcaneWeekly.WEEKLY_CLEARS, ArcaneWeekly.symbolsPerClear(1));
    }

    @Test
    public void v272DataNamesOnceAWeek() {
        GameDataAssume.wz();
        int first = ArcaneWeekly.limit(ArcaneWeekly.CONTENTS[0]);
        assumeTrue(first == 1);
        for (int qid : ArcaneWeekly.CONTENTS) {
            assertEquals(1, ArcaneWeekly.limit(qid));
            assertEquals(240, ArcaneWeekly.symbolsPerClear(qid));
        }
    }

    @Test
    public void aV272ErdaSpectrumClaimPaysTheGmsWeekOfThreeClears() {
        GameDataAssume.wz();
        assumeTrue(ArcaneWeekly.limit(34170) == 1);
        assertEquals(563_178_660L, ArcaneWeekly.expPerClaim(34170, 187_726_220L));
    }
}
