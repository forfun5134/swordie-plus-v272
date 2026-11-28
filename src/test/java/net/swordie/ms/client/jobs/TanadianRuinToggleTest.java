package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.ToggleSkillMemory;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tanadian Ruin (Genesis weapons) turns on with the skill key and off with the next press, as on GMS. GMS sends no
 * summon for it: the client draws the ruin behind the character (the skill's repeat animation) while the TanadianRuin
 * stat is on, and drops it when the stat goes.
 */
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
    public void aChannelChangeSendsTheRuinAgain() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        Option on = new Option(1, Job.TANADIAN_RUIN, 0);
        tsm.getCurrentStats().put(CharacterTemporaryStat.TanadianRuin, new ArrayList<>(List.of(on)));

        tsm.resendAllToClient();

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        OutPacket set = sent.getAllValues().stream()
                .filter(p -> p.getHeader() == OutHeader.TEMPORARY_STAT_SET.getValue()).findFirst().orElseThrow();
        String hex = hex(set.getData());
        Assert.assertTrue("the ruin's n 1, skill and no end time", hex.contains("010048bec40400000000"));
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    @Test
    public void stateIsKeptOverALogin() {
        ToggleSkillMemory.Row row = ToggleSkillMemory.rows().get(Job.TANADIAN_RUIN);
        Assert.assertNotNull(row);
        Assert.assertEquals(ToggleSkillMemory.Store.tsm, row.store());
        Assert.assertEquals(ToggleSkillMemory.Kind.onoff, row.kind());
    }
}
