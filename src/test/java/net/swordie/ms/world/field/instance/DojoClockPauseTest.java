package net.swordie.ms.world.field.instance;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A cleared Mu Lung Dojo floor stops the run's clock; the next floor goes on from there. */
public class DojoClockPauseTest {
    private Instance instance;

    @After
    public void stopTimer() {
        if (instance != null) {
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    private Char runner(boolean floorCleared) {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(Mockito.mock(Account.class));
        Field field = Mockito.mock(Field.class);
        Mockito.when(field.getProperty("cleared")).thenReturn(floorCleared);
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.doCallRealMethod().when(chr).sendInstanceClock(Mockito.any());
        instance = new Instance(chr);
        instance.setDojoTimer(901);
        return chr;
    }

    @Test
    public void theClearStopsTheCountAndTheNextFloorResumesIt() throws Exception {
        Char chr = runner(false);
        assertEquals(0, instance.getDojoElapsedSec());
        Thread.sleep(1100);
        instance.pauseTimer();
        assertEquals(1, instance.getDojoElapsedSec());
        Thread.sleep(1500); // the wait on the cleared floor
        assertEquals(1, instance.getDojoElapsedSec());
        chr.sendInstanceClock(instance); // entering the next floor
        assertFalse(instance.isTimerPaused());
        assertEquals(1, instance.getDojoElapsedSec());
        assertTrue(instance.getRemainingTime() > 899000);
    }

    @Test
    public void aClearedFloorKeepsItPausedWhenEnteredAgain() throws Exception {
        Char chr = runner(true);
        instance.pauseTimer();
        chr.sendInstanceClock(instance);
        assertTrue(instance.isTimerPaused());
    }

    @Test
    public void withoutADojoClockThereIsNoElapsedTime() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(Mockito.mock(Account.class));
        assertEquals(-1, new Instance(chr).getDojoElapsedSec());
    }
}
