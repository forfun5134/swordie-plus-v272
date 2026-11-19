package net.swordie.ms.client;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Every Maple Point change takes the login's lock, so the Cash Shop and the Meso Market can't lose each other's. */
public class UserMaplePointsTest {
    private static final int ROUNDS = 20_000;

    @Test
    public void cashShopAndMarketChangesAtOnceAllCount() throws Exception {
        User user = new User();
        user.setMaplePoints(1_000_000);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch go = new CountDownLatch(1);
        pool.submit(() -> repeat(go, () -> user.addMaplePoints(3)));
        pool.submit(() -> repeat(go, () -> user.deductMaplePoints(1)));
        pool.submit(() -> repeat(go, () -> user.takeMaplePoints(2)));
        pool.submit(() -> repeat(go, () -> user.returnMaplePoints(1)));
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));

        assertEquals(1_000_000 + ROUNDS * (3 - 1 - 2 + 1), user.getMaplePoints());
    }

    @Test
    public void takingMoreThanThereIsTakesNothing() {
        User user = new User();
        user.setMaplePoints(500);

        assertEquals(false, user.takeMaplePoints(501));
        assertEquals(500, user.getMaplePoints());
    }

    private static void repeat(CountDownLatch go, Runnable change) {
        try {
            go.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        for (int i = 0; i < ROUNDS; i++) {
            change.run();
        }
    }
}
