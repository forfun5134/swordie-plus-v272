package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.ScheduledFuture;

import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class LetheTimersTest {

    @Test
    public void logoutCancelsTheCovenantCheck() throws Exception {
        Lethe lethe = new Lethe(mock(Char.class));
        ScheduledFuture<?> check = mock(ScheduledFuture.class);
        Field field = Lethe.class.getDeclaredField("covenantCheck");
        field.setAccessible(true);
        field.set(lethe, check);
        lethe.stopTimers();
        verify(check).cancel(false);
        assertNull(field.get(lethe));
    }
}
