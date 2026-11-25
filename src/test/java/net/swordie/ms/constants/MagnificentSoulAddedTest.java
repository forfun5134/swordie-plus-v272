package net.swordie.ms.constants;

import net.swordie.ms.enums.BaseStat;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/** The Magnificent souls added since the first 36: fixed-line, repeat and new-boss souls. */
public class MagnificentSoulAddedTest {

    private static Set<Integer> rollAll(int soul) {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            seen.add(SoulWeaponData.getRandomMagnificentLine(soul));
        }
        return seen;
    }

    /** Group a: each soul's String.wz desc fixes its line at 3% Attack Power (even ids) or 3% Magic ATT (odd). */
    @Test
    public void fixedLineSoulsAlwaysGiveTheirLine() {
        int[] attack = {2591802, 2591804, 2591806, 2591808, 2591810, 2591812, 2591814, 2591849, 2591885, 2591887};
        int[] magic = {2591803, 2591805, 2591807, 2591809, 2591811, 2591813, 2591815, 2591850, 2591886, 2591888};
        for (int id : attack) {
            assertTrue(SoulWeaponData.isMagnificentSoul(id));
            assertEquals(Set.of(306), rollAll(id)); // ItemOption 306 = incPADr 3
            assertEquals(3.0, SoulWeaponData.getSoulStats(id, 306).get(BaseStat.padR), 0);
        }
        for (int id : magic) {
            assertTrue(SoulWeaponData.isMagnificentSoul(id));
            assertEquals(Set.of(307), rollAll(id)); // ItemOption 307 = incMADr 3
            assertEquals(3.0, SoulWeaponData.getSoulStats(id, 307).get(BaseStat.madR), 0);
        }
    }

    /** Group b: the repeat Lucid and Verus Hilla souls roll the seven SSS lines like the first ones. */
    @Test
    public void repeatSoulsAreSss() {
        for (int id : new int[]{2591735, 2591753}) {
            assertEquals(Set.of(178, 391, 306, 307, 305, 404, 604), rollAll(id));
        }
    }

    /** Group c: Baldrix, First Adversary, Malefic Star and Jupiter are SSS. */
    @Test
    public void newBossSoulsAreSss() {
        for (int id : new int[]{2591779, 2591826, 2591859, 2591876}) {
            assertTrue(SoulWeaponData.isMagnificentSoul(id));
            assertEquals(Set.of(178, 391, 306, 307, 305, 404, 604), rollAll(id));
            assertEquals(2000.0, SoulWeaponData.getSoulStats(id, 178).get(BaseStat.mhp), 0);
        }
        // Kalos, Kaling, Annihilation Weapon Lotus, Limbo and Bellona have no source yet
        for (int id : new int[]{2591709, 2591726, 2591744, 2591762, 2591897}) {
            assertFalse(SoulWeaponData.isMagnificentSoul(id));
        }
    }
}
