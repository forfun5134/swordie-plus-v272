package net.swordie.ms.constants;

import net.swordie.ms.enums.BaseStat;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** Magnificent souls store the soul-specific Item.wz option ids, so the client draws the soul's values. */
public class MagnificentSoulLineTest {

    private static final int LUCID = 2591590; // SSS
    private static final int VICIOUS_HUNTER = 2591332; // S, HP line 1500
    private static final int ZAKUM = 2591163; // B+

    private static Set<Integer> rollAll(int soul) {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            seen.add(SoulWeaponData.getRandomMagnificentLine(soul));
        }
        return seen;
    }

    @Test
    public void sssSoulRollsTheSevenSoulOptions() {
        // ItemOption.img: HP 2000, All Stats 5%, ATT 3%, MATT 3%, Crit 12, IED 7, Boss 7
        assertEquals(Set.of(178, 391, 306, 307, 305, 404, 604), rollAll(LUCID));
    }

    @Test
    public void lineIdsGiveTheTierValues() {
        assertEquals(2000.0, SoulWeaponData.getSoulStats(LUCID, 178).get(BaseStat.mhp), 0);
        assertEquals(5.0, SoulWeaponData.getSoulStats(LUCID, 391).get(BaseStat.strR), 0);
        assertEquals(3.0, SoulWeaponData.getSoulStats(LUCID, 306).get(BaseStat.padR), 0);
        assertEquals(3.0, SoulWeaponData.getSoulStats(LUCID, 307).get(BaseStat.madR), 0);
        assertEquals(12.0, SoulWeaponData.getSoulStats(LUCID, 305).get(BaseStat.cr), 0);
        assertEquals(7.0, SoulWeaponData.getSoulStats(LUCID, 404).get(BaseStat.ied), 0);
        assertEquals(7.0, SoulWeaponData.getSoulStats(LUCID, 604).get(BaseStat.bd), 0);
    }

    @Test
    public void lowerTierAndSpecialLines() {
        assertEquals(Set.of(176, 206, 171, 172, 304, 401, 601), rollAll(ZAKUM));
        assertTrue(rollAll(VICIOUS_HUNTER).contains(142)); // HP 1500
        Map<BaseStat, Double> hp = SoulWeaponData.getSoulStats(VICIOUS_HUNTER, 142);
        assertEquals(1500.0, hp.get(BaseStat.mhp), 0);
    }

    @Test
    public void oldPotentialLineCodesStillWork() {
        assertEquals(2000.0, SoulWeaponData.getSoulStats(LUCID, SoulWeaponData.LINE_HP).get(BaseStat.mhp), 0);
        assertNull(SoulWeaponData.getSoulStats(LUCID, 1));
    }
}
