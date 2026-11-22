package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.UserStatHandler;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MenuAbilityHpMpTest {

    private static final int MAX_HP_ROW = 4;
    private static final int MAX_MP_ROW = 5;

    @Test
    public void apPageOffersMaxHpAndMp() {
        assertEquals(6, MenuModule.ABILITY_COUNT);
        assertEquals("Max HP", MenuModule.getAbilityName(MAX_HP_ROW));
        assertEquals("Max MP", MenuModule.getAbilityName(MAX_MP_ROW));
    }

    @Test
    public void maxHpTakesApUpToTheLimitAndNeverGivesItBack() {
        Char chr = mock(Char.class);
        when(chr.getStat(Stat.ap)).thenReturn(50);
        when(chr.getStat(Stat.mhp)).thenReturn(GameConstants.MAX_HP_MP - 10 * UserStatHandler.HP_MP_PER_AP);
        when(chr.getStat(Stat.mmp)).thenReturn(1000);

        assertEquals(10, MenuModule.getAddableAbility(chr, MAX_HP_ROW));
        assertEquals(50, MenuModule.getAddableAbility(chr, MAX_MP_ROW));
        assertEquals(0, MenuModule.getReturnableAbility(chr, MAX_HP_ROW));
        assertEquals(0, MenuModule.getReturnableAbility(chr, MAX_MP_ROW));
    }
}
