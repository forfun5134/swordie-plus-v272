package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.UserStatHandler;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Max HP from AP counts for both Alpha and Beta. */
public class ZeroHpAbilityTest {

    private static final short ZERO = 10112;

    @Test
    public void apIntoMaxHpRaisesTheFormNotInUseToo() {
        Char chr = mock(Char.class);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(30000);
        when(chr.getJob()).thenReturn(ZERO);
        when(chr.getZeroInfo()).thenReturn(zi);
        when(chr.getStat(Stat.ap)).thenReturn(10);
        when(chr.getStat(Stat.mhp)).thenReturn(30000);

        Assert.assertTrue(UserStatHandler.assignAbilityPoints(chr, Map.of(Stat.mhp, 5)));

        verify(chr).addStat(Stat.mhp, 5 * GameConstants.HP_MP_PER_AP);
        Assert.assertEquals(30000 + 5 * GameConstants.HP_MP_PER_AP, zi.getSubMHP());
    }

    @Test
    public void otherStatsLeaveTheIdleFormAlone() {
        Char chr = mock(Char.class);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(30000);
        when(chr.getJob()).thenReturn(ZERO);
        when(chr.getZeroInfo()).thenReturn(zi);
        when(chr.getStat(Stat.ap)).thenReturn(10);
        when(chr.getStat(Stat.str)).thenReturn(100);

        Assert.assertTrue(UserStatHandler.assignAbilityPoints(chr, Map.of(Stat.str, 5)));

        Assert.assertEquals(30000, zi.getSubMHP());
    }

    @Test
    public void theIdleFormStopsAtTheClientLimit() {
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(GameConstants.MAX_HP_MP - 10);
        Zero.addHpAbility(zi, 100);
        Assert.assertEquals(GameConstants.MAX_HP_MP, zi.getSubMHP());
        Zero.addHpAbility(null, 100);
    }

    @Test
    public void onLoginTheLowerFormTakesTheHigherMax() {
        CharacterStat cs = new CharacterStat(false);
        cs.setMaxHp(30100);
        ZeroInfo zi = new ZeroInfo();
        zi.setSubMHP(30000);
        Assert.assertTrue(Zero.evenFormMaxHp(cs, zi));
        Assert.assertEquals(30100, zi.getSubMHP());
        Assert.assertEquals(30100, cs.getMaxHp());

        zi.setSubMHP(30500);
        Assert.assertTrue(Zero.evenFormMaxHp(cs, zi));
        Assert.assertEquals(30500, cs.getMaxHp());
        Assert.assertEquals(30500, zi.getSubMHP());

        Assert.assertFalse(Zero.evenFormMaxHp(cs, zi));
        Assert.assertFalse(Zero.evenFormMaxHp(cs, null));
    }
}
