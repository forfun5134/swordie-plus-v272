package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.common.SixthJobSkills;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class HexaBoostSubCastTest {
    private static final int HEXA_DELUGE = 500061019;
    private static final int HEXA_BURST = 500061020;
    private static final int HEXA_TORRENT = 500061021;

    private void castRunsAsBase(int hexaId, int baseId) {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        Job job = mock(Job.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getJobHandler()).thenReturn(job);
        when(job.acceptsCast(anyInt())).thenReturn(true);
        when(chr.getSixthJobState()).thenReturn(new SixthJobSkills.State()); // a cooldown skill's cast is noted there
        when(chr.hasSkill(Pathfinder.OBSIDIAN_BARRIER_NONE)).thenReturn(true);
        when(chr.getSkillLevel(Pathfinder.OBSIDIAN_BARRIER_NONE)).thenReturn(7);
        when(chr.payForSkill(eq(hexaId), anyInt(), any(), any(), eq(SkillUseSource.SkillUseRequest))).thenReturn(true);
        SkillHandler.useSkill(client, chr, null, hexaId, 7, new SkillUseInfo());
        verify(job).handleSkill(eq(chr), eq(tsm), eq(baseId), eq(7), any(), any());
    }

    @Test
    public void boostedSubCastsRunAsTheBaseSubSkillsWithTheFamilySkillHeld() {
        castRunsAsBase(HEXA_DELUGE, Pathfinder.OBSIDIAN_BARRIER_DELUGE);
        castRunsAsBase(HEXA_BURST, Pathfinder.OBSIDIAN_BARRIER_BURST);
        castRunsAsBase(HEXA_TORRENT, Pathfinder.OBSIDIAN_BARRIER_TORRENT);
    }
}
