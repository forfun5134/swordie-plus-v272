package net.swordie.ms.connection.netty;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A login after RETURN_TO_TITLE waits for its old connection's logout instead of being refused as still in. */
public class LogoutsInProgressTest {

    @Test
    public void aLoginWithNoLogoutRunningDoesNotWait() {
        assertEquals(0, LogoutsInProgress.INSTANCE.await(9101, 1000));
    }

    @Test
    public void aLoginWaitsUntilTheLogoutHasRun() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        boolean[] removed = {false};
        Thread closing = new Thread(() -> LogoutsInProgress.INSTANCE.run(9102, () -> {
            started.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            removed[0] = true;
        }));
        closing.start();
        assertTrue(started.await(5, TimeUnit.SECONDS));
        new Thread(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            release.countDown();
        }).start();
        long waited = LogoutsInProgress.INSTANCE.await(9102, 5000);
        assertTrue(waited >= 150);
        assertTrue(removed[0]);
        closing.join();
        assertEquals(0, LogoutsInProgress.INSTANCE.await(9102, 1000));
    }

    @Test
    public void aLogoutThatNeverEndsLetsTheLoginGoOnAfterTheLimit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread closing = new Thread(() -> LogoutsInProgress.INSTANCE.run(9103, () -> {
            started.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));
        closing.start();
        assertTrue(started.await(5, TimeUnit.SECONDS));
        assertEquals(-1, LogoutsInProgress.INSTANCE.await(9103, 100));
        release.countDown();
        closing.join();
    }
}
