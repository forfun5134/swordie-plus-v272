package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.shine.SiaAstelle;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Sirius's howl comes when the wolf leaves: a request for it while the wolf is out gives nothing. */
public class SiaHowlCastRefusalTest {

    private static void assertRefused(int howlId) {
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getJobHandler()).thenReturn(mock(SiaAstelle.class, CALLS_REAL_METHODS));
        assertFalse(SkillHandler.useSkill(mock(Client.class), chr, null, howlId, 20, new SkillUseInfo()));
        verify(chr, never()).payForSkill(anyInt(), anyInt(), any(), any(), any());
    }

    @Test
    public void aRequestForTheHowlIsRefusedBeforeItGivesAnything() {
        assertRefused(SiaAstelle.SIRIUS_HOWL);
        assertRefused(SiaAstelle.SIRIUS_HOWL_FUSION);
    }
}
