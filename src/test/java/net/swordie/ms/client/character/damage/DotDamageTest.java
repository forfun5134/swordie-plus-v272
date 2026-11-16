package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.life.mob.ForcedMobStat;
import net.swordie.ms.life.mob.Mob;
import org.junit.Assert;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A damage-over-time tick takes the same bonuses as a hit: GMS ticks of Evan's Return Flame sit with the hits of the same logs, 1.6 to 1.8 times above the bare stat range x skill %. */
public class DotDamageTest {

    private static Char evan200() {
        Char chr = mock(Char.class);
        when(chr.getTotalStat(any(BaseStat.class))).thenReturn(0);
        when(chr.getTotalStat(BaseStat.damR)).thenReturn(24);
        when(chr.getTotalStat(BaseStat.nbd)).thenReturn(23);
        when(chr.getTotalStat(BaseStat.bd)).thenReturn(19);
        when(chr.getTotalStat(BaseStat.ied)).thenReturn(42);
        when(chr.getTotalStat(BaseStat.fd)).thenReturn(35);
        return chr;
    }

    private static Mob mob(boolean boss, int pdr) {
        Mob mob = mock(Mob.class);
        ForcedMobStat stat = mock(ForcedMobStat.class);
        when(stat.getPdr()).thenReturn(pdr);
        when(mob.getForcedMobStat()).thenReturn(stat);
        when(mob.isBoss()).thenReturn(boss);
        return mob;
    }

    @Test
    public void tickOnOrdinaryMonsterCarriesDamageAndFinalDamage() {
        DamageCalc calc = new DamageCalc(evan200(), 1, 2, 3);
        Assert.assertEquals(70404, calc.applyHitBonuses(mob(false, 10), 0, 1, 37661), 1);
    }

    @Test
    public void tickOnBossUsesBossDamageNotNormalDamage() {
        DamageCalc calc = new DamageCalc(evan200(), 1, 2, 3);
        double expected = 150179 * (100 - 100 * 0.58) / 100 * (1 + (24 + 19) / 100D) * 1.35;
        Assert.assertEquals((long) expected, calc.applyHitBonuses(mob(true, 100), 0, 1, 150179), 1);
    }
}
