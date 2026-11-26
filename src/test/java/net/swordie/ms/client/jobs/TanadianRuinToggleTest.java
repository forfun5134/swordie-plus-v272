package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.ToggleSkillMemory;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tanadian Ruin (Genesis weapons) turns on with the skill key and off with the next press, as on GMS. */
public class TanadianRuinToggleTest {

    @Test
    public void firstPressPutsTheStatWithoutAnEnd() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        Job.toggleTanadianRuin(tsm, Job.TANADIAN_RUIN);
        ArgumentCaptor<Option> put = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.TanadianRuin), put.capture(), eq(true));
        Assert.assertEquals(1, put.getValue().nOption);
        Assert.assertEquals(80002632, put.getValue().rOption);
        Assert.assertEquals(0, put.getValue().tOption);
        verify(tsm, never()).removeStatsBySkill(anyInt());
    }

    @Test
    public void nextPressTakesItOff() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(tsm.hasStatBySkillId(Job.TANADIAN_RUIN)).thenReturn(true);
        Job.toggleTanadianRuin(tsm, Job.TANADIAN_RUIN);
        verify(tsm).removeStatsBySkill(Job.TANADIAN_RUIN);
        verify(tsm, never()).putCharacterStatValue(any(CharacterTemporaryStat.class), any(Option.class), anyBoolean());
    }

    @Test
    public void stateIsKeptOverALogin() {
        ToggleSkillMemory.Row row = ToggleSkillMemory.rows().get(Job.TANADIAN_RUIN);
        Assert.assertNotNull(row);
        Assert.assertEquals(ToggleSkillMemory.Store.tsm, row.store());
        Assert.assertEquals(ToggleSkillMemory.Kind.onoff, row.kind());
    }
}
