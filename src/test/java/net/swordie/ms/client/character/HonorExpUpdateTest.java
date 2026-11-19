package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;

/**
 * KB163: Medals of Honor picked up within 10 s of the last Honor EXP update reached the client only on the next map
 * change. The held-back total is now sent once those 10 s are up, by one timer, and a map change still sends it at
 * once.
 */
public class HonorExpUpdateTest {

    private MockedStatic<EventManager> events;
    private final List<Runnable> timers = new ArrayList<>();
    private final List<Long> delays = new ArrayList<>();
    private final AtomicInteger honor = new AtomicInteger();
    private Char chr;

    @Before
    public void setUp() {
        events = Mockito.mockStatic(EventManager.class);
        events.when(() -> EventManager.addEvent(any(Runnable.class), anyLong())).thenAnswer(inv -> {
            timers.add(inv.getArgument(0));
            delays.add(inv.getArgument(1));
            return Mockito.mock(ScheduledFuture.class);
        });
        chr = Mockito.mock(Char.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(inv -> honor.get()).when(chr).getHonorExp();
        Mockito.doAnswer(inv -> {
            honor.set(inv.getArgument(0));
            return null;
        }).when(chr).setHonorExp(Mockito.anyInt());
        Mockito.doNothing().when(chr).write(any(OutPacket.class));
    }

    @After
    public void tearDown() {
        events.close();
    }

    private List<Integer> sentTotals() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        List<Integer> totals = new ArrayList<>();
        for (OutPacket p : sent.getAllValues()) {
            if (p.getHeader() == OutHeader.CHARACTER_HONOR_EXP.getValue()) {
                byte[] b = p.getData();
                totals.add((b[2] & 0xFF) | (b[3] & 0xFF) << 8 | (b[4] & 0xFF) << 16 | (b[5] & 0xFF) << 24);
            }
        }
        return totals;
    }

    @Test
    public void theFirstMedalIsSentAtOnce() {
        chr.addHonorExpQuietly(100);
        assertEquals(List.of(100), sentTotals());
        assertEquals(0, timers.size());
    }

    @Test
    public void medalsRightAfterAnUpdateAreSentWhenTheTenSecondsAreUp() {
        chr.addHonorExpQuietly(100);
        chr.addHonorExpQuietly(50);
        chr.addHonorExpQuietly(25);
        assertEquals("held back, not sent yet", List.of(100), sentTotals());
        assertEquals("one timer for all of them", 1, timers.size());
        long delay = delays.get(0);
        assertEquals("due when the ten seconds since the last update are up, delay " + delay, true,
                delay > 9_000 && delay <= 10_000);

        timers.get(0).run();

        assertEquals(List.of(100, 175), sentTotals());
    }

    @Test
    public void aMapChangeBeforeTheTimerSendsItOnceAndTheTimerSendsNothingMore() {
        chr.addHonorExpQuietly(100);
        chr.addHonorExpQuietly(50);
        chr.flushHonorExp();
        assertEquals(List.of(100, 150), sentTotals());

        timers.get(0).run();

        assertEquals(List.of(100, 150), sentTotals());
    }

    @Test
    public void aNewTimerIsSetForMedalsAfterTheTimerSentTheLastOnes() {
        chr.addHonorExpQuietly(100);
        chr.addHonorExpQuietly(50);
        timers.get(0).run();
        chr.addHonorExpQuietly(10);

        assertEquals(List.of(100, 150), sentTotals());
        assertEquals(2, timers.size());
        timers.get(1).run();
        assertEquals(List.of(100, 150, 160), sentTotals());
    }
}
