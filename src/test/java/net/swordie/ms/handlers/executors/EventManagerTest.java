package net.swordie.ms.handlers.executors;

import org.junit.Test;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Timed skill effects run their task exactly as often as asked, and a failing repeating task keeps running. */
public class EventManagerTest {

    private static final long PERIOD_MS = 10;
    private static final long SETTLE_MS = 150;
    private static final long WAIT_MS = 5_000;

    private static void waitFor(IntSupplier count, int atLeast) throws InterruptedException {
        long until = System.currentTimeMillis() + WAIT_MS;
        while (count.getAsInt() < atLeast && System.currentTimeMillis() < until) {
            Thread.sleep(5);
        }
    }

    @Test
    public void countedEventRunsExactlyExecutesTimes() throws InterruptedException {
        for (int executes : new int[]{1, 3, 10}) {
            AtomicInteger runs = new AtomicInteger();
            ScheduledFuture sf = EventManager.addFixedRateEvent(runs::incrementAndGet, 0, PERIOD_MS, executes);
            waitFor(runs::get, executes);
            Thread.sleep(SETTLE_MS);
            assertEquals("executes " + executes, executes, runs.get());
            assertTrue(sf.isCancelled());
        }
    }

    @Test
    public void countedEventWithInitialDelayRunsExactlyExecutesTimes() throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        EventManager.addFixedRateEvent(runs::incrementAndGet, PERIOD_MS, PERIOD_MS, 4);
        waitFor(runs::get, 4);
        Thread.sleep(SETTLE_MS);
        assertEquals(4, runs.get());
    }

    @Test
    public void zeroExecutesNeverRuns() throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        ScheduledFuture sf = EventManager.addFixedRateEvent(runs::incrementAndGet, 0, PERIOD_MS, 0);
        Thread.sleep(SETTLE_MS);
        assertEquals(0, runs.get());
        assertTrue(sf.isCancelled());
    }

    @Test
    public void failingRunsCountTowardExecutes() throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        EventManager.addFixedRateEvent(() -> {
            runs.incrementAndGet();
            throw new IllegalStateException("tick failed");
        }, 0, PERIOD_MS, 3);
        waitFor(runs::get, 3);
        Thread.sleep(SETTLE_MS);
        assertEquals(3, runs.get());
    }

    @Test
    public void repeatingTaskKeepsRunningAfterAnError() throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        ScheduledFuture sf = EventManager.addFixedRateEvent(() -> {
            if (runs.incrementAndGet() == 1) {
                throw new AssertionError("first run fails");
            }
        }, 0, PERIOD_MS);
        waitFor(runs::get, 3);
        sf.cancel(false);
        assertTrue(runs.get() >= 3);
    }

    @Test
    public void debuggableTasksNameTheirCaller() throws Exception {
        String runnable = new DebuggableRunnable(() -> { }, 3).toString();
        String callable = new DebuggableCallable<>(() -> 1, 3).toString();
        assertTrue(runnable, runnable.contains("EventManagerTest.debuggableTasksNameTheirCaller"));
        assertTrue(callable, callable.contains("EventManagerTest.debuggableTasksNameTheirCaller"));
    }
}
