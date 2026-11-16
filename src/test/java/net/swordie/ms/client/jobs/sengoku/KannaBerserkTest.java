package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieCalcDamageStat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class KannaBerserkTest {

    private static final int ONI_TIME_MS = 55000;
    private static final int STARTING_STACKS = 10;

    private final Char chr = mock(Char.class);
    private final TemporaryStatManager tsm = new TemporaryStatManager(chr);

    private KannaBerserk berserk() {
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        return new KannaBerserk(chr, () -> System.currentTimeMillis() + ONI_TIME_MS);
    }

    @Test
    public void theSummonGivesTenStacksForTheTimeLeft() {
        KannaBerserk berserk = berserk();
        berserk.start();
        assertEquals(STARTING_STACKS, tsm.getOptByCTSAndSkill(IndieCalcDamageStat, KannaBerserk.BERSERK).nOption);
        berserk.stop();
    }

    @Test
    public void anOniAttackAtTheMaximumKeepsTheStacks() {
        KannaBerserk berserk = berserk();
        berserk.start();
        berserk.onOniAttack();
        assertEquals(STARTING_STACKS, tsm.getOptByCTSAndSkill(IndieCalcDamageStat, KannaBerserk.BERSERK).nOption);
        berserk.stop();
    }

    @Test
    public void onlyOnisSkillsCount() {
        assertTrue(KannaBerserk.isOniAttack(Kanna.HEXA_CELESTIAL_STRIKE));
        assertTrue(KannaBerserk.isOniAttack(Kanna.HEXA_ORDER_SPINNING_STRIKE_ATTACK));
        assertFalse(KannaBerserk.isOniAttack(Kanna.SOUL_SHATTER_DANCE));
    }

    @Test
    public void withoutAnOniNothingIsGained() {
        KannaBerserk berserk = berserk();
        berserk.onOniAttack();
        assertNull(tsm.getOptByCTSAndSkill(IndieCalcDamageStat, KannaBerserk.BERSERK));
    }
}
