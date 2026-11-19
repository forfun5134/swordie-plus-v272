package net.swordie.ms.connection.db;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Writes nobody waits for (progress rows the server already holds in memory), run in the order given on one thread of
 * their own, so a packet handler never waits on the database for them. The queue is written out before the JVM exits.
 */
public final class BackgroundWrites {

    private static final Logger log = LogManager.getLogger();
    private static final long EXIT_WAIT_SECONDS = 30;

    private static final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "BackgroundWrites");
        t.setDaemon(true);
        return t;
    });

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(BackgroundWrites::onJvmExit, "BackgroundWrites-exit"));
    }

    private BackgroundWrites() {
    }

    /**
     * Runs {@code write} after the writes queued before it; a failure is logged and the next write still runs. Inside a
     * {@link UnitOfWork} it runs now, in that unit, and a failure throws; once the JVM is exiting it runs right away on
     * the calling thread.
     */
    public static void submit(String what, Runnable write) {
        if (UnitOfWork.active()) {
            write.run();
            return;
        }
        Runnable task = () -> {
            try {
                write.run();
            } catch (DatabaseException e) {
                log.debug("[DB] background write failed (logged above): " + what);
            } catch (RuntimeException e) {
                log.error("[DB] background write failed: " + what, e);
            }
        };
        try {
            writer.execute(task);
        } catch (RejectedExecutionException e) {
            task.run();
        }
    }

    /** Waits until the writes queued so far are done; false when they weren't within the time. */
    public static boolean flush(long timeout, TimeUnit unit) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        writer.execute(done::countDown);
        return done.await(timeout, unit);
    }

    private static void onJvmExit() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(EXIT_WAIT_SECONDS, TimeUnit.SECONDS)) {
                log.warn("[DB] background writes still queued at exit: " + writer.shutdownNow().size());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("[DB] exit stopped before the background writes were done", e);
        }
    }
}
