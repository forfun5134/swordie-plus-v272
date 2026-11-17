package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** With no Programs owned nothing changes: Bytes, the offer and the stats stay as the run's own. */
public class BattlesimProgramEffectsTest {

    private static final BattlesimProgramEffects.RunState STATE = new BattlesimProgramEffects.RunState(140, 1, 0, 0,
            BattlesimProgramEffects.Injection.NONE);

    @Test
    public void noProgramsChangeNothing() {
        assertEquals(25, BattlesimProgramEffects.bytesGained(25, Map.of()));
        assertEquals(3, BattlesimProgramEffects.offered(3, Map.of()));
        assertEquals(0, BattlesimProgramEffects.potionBonus(Map.of()));
        assertTrue(BattlesimProgramEffects.stats(Map.of(), STATE).isEmpty());
    }

    @Test
    public void rubberDuckDoesNothing() {
        assertTrue(BattlesimProgramEffects.stats(Map.of(80013289, 1), STATE).isEmpty());
    }

    @Test
    public void anHpCostNeverRevivesTheDead() {
        assertEquals(0, BattlesimInstanceHelper.hpAfterLoss(0, 500));
        assertEquals(1, BattlesimInstanceHelper.hpAfterLoss(300, 500));
        assertEquals(700, BattlesimInstanceHelper.hpAfterLoss(1200, 500));
    }

    @Test
    public void programStatsComeOffTheClientToo() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        Option heart = new Option(10, 80013285, Integer.MAX_VALUE);
        List<BattlesimInstanceHelper.ProgramStat> stats = new ArrayList<>(List.of(
                new BattlesimInstanceHelper.ProgramStat(CharacterTemporaryStat.IndieHitDamageInclHPR, heart)));

        BattlesimInstanceHelper.removeAndReset(tsm, stats);

        verify(tsm).removeIndieStat(CharacterTemporaryStat.IndieHitDamageInclHPR, heart);
        verify(tsm).sendResetStatPacket();
        assertTrue(stats.isEmpty());
    }

    @Test
    public void noProgramStatsNoReset() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);

        BattlesimInstanceHelper.removeAndReset(tsm, new ArrayList<>());

        verify(tsm, never()).removeIndieStat(any(), any());
        verify(tsm, never()).sendResetStatPacket();
    }
}
