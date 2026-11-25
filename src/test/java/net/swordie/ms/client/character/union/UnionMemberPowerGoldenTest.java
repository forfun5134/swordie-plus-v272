package net.swordie.ms.client.character.union;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Legion Power as the v272 client works it out. */
public class UnionMemberPowerGoldenTest {
    private static long power(int level, long cp) {
        return Union.memberPower(UnionMember.NORMAL_TYPE, level, cp, 0);
    }

    @Test
    public void level250With50MCombatPower() {
        assertEquals(32_826_249L, power(250, 50_000_000L));
    }

    @Test
    public void otherWorkedRows() {
        assertEquals(20_884_806L, power(250, 0));
        assertEquals(25_850_578L, power(250, 10_000_000L));
        assertEquals(39_002_755L, power(250, 100_000_000L));
        assertEquals(56_350_333L, power(250, 300_000_000L));
    }

    @Test
    public void levelAndCombatPowerClampAtTheTopKeys() {
        assertEquals(power(300, 100), power(400, 100));
        assertEquals(power(250, 1_999_999_999L), power(250, 5_000_000_000L));
        assertEquals(2.9, GameConstants.getUnionCpMultiplier(Long.MAX_VALUE), 1e-6);
    }

    @Test
    public void combatPowerMinusOneUsesStarForce() {
        long levelTerm = (long) (Math.pow(250, 3) * (float) 1.3 + 12500);
        // 0.1c^3+15c^2+750c at chuc 50 = 0.1*(100)^3 - 12500 in the client's form
        long sf = (long) (0.1 * 125000 + 15 * 2500 + 750 * 50);
        assertEquals(levelTerm + sf, Union.memberPower(UnionMember.NORMAL_TYPE, 250, -1, 50));
    }

    @Test
    public void mobileAndLabMembersCountZero() {
        assertEquals(0, Union.memberPower(UnionMember.MOBILE_TYPE, 250, 50_000_000L, 0));
        for (int t = 3; t <= 5; t++) {
            assertEquals(0, Union.memberPower(t, 250, 50_000_000L, 0));
        }
    }

    @Test
    public void starForce380To399IsTheNinteenthBracket() {
        assertEquals(0.19, GameConstants.getUnionChucMultiplier(380).firstMulti, 0);
        assertEquals(0.19, GameConstants.getUnionChucMultiplier(399).firstMulti, 0);
        assertEquals(0.2, GameConstants.getUnionChucMultiplier(400).firstMulti, 0);
        assertEquals(0.18, GameConstants.getUnionChucMultiplier(379).firstMulti, 0);
    }
}
