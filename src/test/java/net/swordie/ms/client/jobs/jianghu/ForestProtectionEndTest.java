package net.swordie.ms.client.jobs.jianghu;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieEventForSkill;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ForestProtectionEndTest {

    private static final int LYNN = 1;
    private static final int OTHER_LYNN = 2;

    private static TemporaryStatManager holding(Char chr, Integer casterId) {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        if (casterId != null) {
            when(tsm.getOptByCTSAndSkill(IndieEventForSkill, Lynn.FOREST_PROTECTION))
                    .thenReturn(new Option(casterId, Lynn.FOREST_PROTECTION, 0));
        }
        return tsm;
    }

    @Test
    public void aZoneEndedEarlyTakesBackOnlyWhatItGave() {
        Char inside = mock(Char.class);
        Char inAnotherZone = mock(Char.class);
        Char outside = mock(Char.class);
        TemporaryStatManager insideTsm = holding(inside, LYNN);
        TemporaryStatManager anotherTsm = holding(inAnotherZone, OTHER_LYNN);
        TemporaryStatManager outsideTsm = holding(outside, null);

        Lynn.endForestProtection(List.of(inside, inAnotherZone, outside), LYNN, Lynn.FOREST_PROTECTION);

        verify(insideTsm).removeStatsBySkill(Lynn.FOREST_PROTECTION);
        verify(anotherTsm, never()).removeStatsBySkill(anyInt());
        verify(outsideTsm, never()).removeStatsBySkill(anyInt());
    }
}
