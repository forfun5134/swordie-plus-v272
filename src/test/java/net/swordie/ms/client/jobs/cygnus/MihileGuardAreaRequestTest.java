package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.sengoku.Hayato;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RoyalGuardPrepare;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * While a guard is up the client sends USER_GUARD_AREA_REQUEST (In 703, client 0x1458e0780) instead of USER_HIT, so
 * Mihile's guard has to succeed from that request. The guard's effects need game data; they are in MihileRoyalGuardTest.
 */
public class MihileGuardAreaRequestTest {

    private Char chr;
    private TemporaryStatManager tsm;
    private Mihile mihile;

    @Before
    public void aMihile() {
        chr = mock(Char.class);
        when(chr.getField()).thenReturn(mock(Field.class));
        tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        mihile = spy(new Mihile(chr));
        doNothing().when(mihile).successfulGuard();
    }

    private void request(Job handler) {
        when(chr.getJobHandler()).thenReturn(handler);
        JobSkillHandler.handleUserGuardAreaRequest(chr, new InPacket(new byte[4 + 16]));
    }

    @Test
    public void theRequestWhileTheGuardIsUpSucceedsTheGuardOnce() {
        when(tsm.hasStat(RoyalGuardPrepare)).thenReturn(true);
        request(mihile);
        verify(mihile).successfulGuard();
    }

    @Test
    public void theRequestWithoutTheGuardDoesNothing() {
        when(tsm.hasStat(RoyalGuardPrepare)).thenReturn(false);
        request(mihile);
        verify(mihile, never()).successfulGuard();
    }

    @Test
    public void godModeAndTheDeadDoNotGuard() {
        when(tsm.hasStat(RoyalGuardPrepare)).thenReturn(true);
        when(chr.isGodMode()).thenReturn(true);
        request(mihile);
        when(chr.isGodMode()).thenReturn(false);
        when(chr.isDead()).thenReturn(true);
        request(mihile);
        verify(mihile, never()).successfulGuard();
    }

    @Test
    public void aHayatoKeepsItsOwnGuardAreaPath() throws Exception {
        Hayato hayato = mock(Hayato.class);
        request(hayato);
        verify(hayato).handleGuardAreaRequest();
        verify(mihile, never()).successfulGuard();
        assertEquals(Hayato.class, Hayato.class.getDeclaredMethod("handleGuardAreaRequest").getDeclaringClass());
    }
}
