package net.swordie.ms.connection.db;

import org.junit.Test;

import java.sql.Connection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class BackgroundWritesTest {

    private static final int WRITES = 20;
    private static final int FAILING = 7;
    private static final int THROWING = 13;
    private static final long WAIT_SECONDS = 10;

    @Test
    public void writesRunLaterOnTheirOwnThreadInTheOrderGivenPastFailures() throws Exception {
        List<Integer> done = new CopyOnWriteArrayList<>();
        List<String> threads = new CopyOnWriteArrayList<>();
        CountDownLatch gate = new CountDownLatch(1);
        BackgroundWrites.submit("held", () -> {
            try {
                gate.await(WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        for (int i = 0; i < WRITES; i++) {
            int n = i;
            BackgroundWrites.submit("write " + n, () -> {
                threads.add(Thread.currentThread().getName());
                if (n == FAILING) {
                    throw new DatabaseException("write " + n);
                }
                if (n == THROWING) {
                    throw new IllegalStateException("write " + n);
                }
                done.add(n);
            });
        }

        assertTrue(done.isEmpty());
        gate.countDown();
        assertTrue(BackgroundWrites.flush(WAIT_SECONDS, TimeUnit.SECONDS));
        assertEquals(IntStream.range(0, WRITES).filter(n -> n != FAILING && n != THROWING).boxed().toList(), done);
        assertEquals(WRITES, threads.size());
        threads.forEach(t -> assertNotEquals(Thread.currentThread().getName(), t));
    }

    @Test
    public void insideAUnitOfWorkTheWriteRunsNowInTheUnitAndAFailureThrows() {
        List<Thread> ran = new CopyOnWriteArrayList<>();
        List<Boolean> inUnit = new CopyOnWriteArrayList<>();
        UnitOfWork.run(() -> mock(Connection.class), () -> BackgroundWrites.submit("in a unit", () -> {
            ran.add(Thread.currentThread());
            inUnit.add(UnitOfWork.active());
        }));
        assertEquals(List.of(Thread.currentThread()), ran);
        assertEquals(List.of(true), inUnit);
        assertThrows(DatabaseException.class, () -> UnitOfWork.run(() -> mock(Connection.class),
                () -> BackgroundWrites.submit("failing in a unit", () -> {
                    throw new DatabaseException("write refused");
                })));
    }
}
