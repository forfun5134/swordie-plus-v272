package net.swordie.ms.enums;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;

/** The drop rate a temporary stat gives: the Battlesim's IndieDropPer counts as the drop buffs that were there before. */
public class BaseStatDropRateTest {

    private static int dropR(CharacterTemporaryStat cts, int n) {
        Option o = new Option(n, 0, 0);
        o.sOption = n;
        Map<BaseStat, Integer> stats = BaseStat.getFromCTS(null, cts, o);
        return stats.getOrDefault(BaseStat.dropR, 0);
    }

    @Test
    public void dropBuffsKeepTheirRate() {
        assertEquals(50, dropR(CharacterTemporaryStat.DropRate, 50));
        assertEquals(50, dropR(CharacterTemporaryStat.IndiePartyDrop, 50));
        assertEquals(50, dropR(CharacterTemporaryStat.ItemUpByItem, 50));
    }

    @Test
    public void indieDropPerIsADropRate() {
        assertEquals(40, dropR(CharacterTemporaryStat.IndieDropPer, 40));
        assertEquals(0, dropR(CharacterTemporaryStat.IndiePMdR, 40));
    }
}
