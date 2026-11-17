package net.swordie.ms.constants;

import net.swordie.ms.enums.EquipBaseStat;
import org.junit.Test;

import java.util.TreeMap;

import static org.junit.Assert.assertEquals;

public class ChaosScrollRollsTest {

    private static TreeMap<Integer, Integer> odds(boolean incredible, boolean noNegative) {
        TreeMap<Integer, Integer> counts = new TreeMap<>();
        for (int ticket = 0; ticket < 10_000; ticket++) {
            counts.merge(ChaosScrollRolls.change(EquipBaseStat.iStr, incredible, noNegative, ticket), 1, Integer::sum);
        }
        return counts;
    }

    @Test
    public void incredibleChaosOfGoodnessGivesZeroToSixAndNeverFive() {
        TreeMap<Integer, Integer> counts = odds(true, true);

        assertEquals("{0=1838, 1=3301, 2=2387, 3=1387, 4=494, 6=593}", counts.toString());
    }

    @Test
    public void chaosOfGoodnessTopsOutAtFive() {
        assertEquals("{0=1838, 1=3301, 2=2387, 3=1387, 4=494, 5=593}", odds(false, true).toString());
    }

    @Test
    public void chaosRunsFromMinusFiveToFiveWithTheGuideOdds() {
        assertEquals("{-5=494, -4=297, -3=365, -2=800, -1=1370, 0=1838, 1=1931, 2=1587, 3=1021, 4=198, 5=99}",
                odds(false, false).toString());
    }

    @Test
    public void incredibleChaosSwapsTheEndsForSix() {
        TreeMap<Integer, Integer> counts = odds(true, false);

        assertEquals(Integer.valueOf(494), counts.get(-6));
        assertEquals(Integer.valueOf(99), counts.get(6));
    }

    @Test
    public void maxHpAndMaxMpMoveTenTimesAsMuch() {
        assertEquals(60, ChaosScrollRolls.change(EquipBaseStat.iMaxHP, true, true, 9_999));
        assertEquals(60, ChaosScrollRolls.change(EquipBaseStat.iMaxMP, true, true, 9_999));
        assertEquals(6, ChaosScrollRolls.change(EquipBaseStat.iPAD, true, true, 9_999));
    }
}
