package net.swordie.ms.connection.db;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.BiConsumer;

/** Runs a character save; a failure is logged and the save is tried once more, a second failure is logged as an error. */
public final class SaveRetry {

    private static final Logger log = LogManager.getLogger();
    private static final long RETRY_PAUSE_MS = 100;

    private SaveRetry() {
    }

    public static boolean run(String when, String who, Runnable save) {
        return run(when, who, save, RETRY_PAUSE_MS, (entry, e) -> log.log(entry.level(), entry.message(), e));
    }

    record Entry(Level level, String message) {
    }

    static boolean run(String when, String who, Runnable save, long pauseMs, BiConsumer<Entry, Throwable> sink) {
        try {
            save.run();
            return true;
        } catch (Exception first) {
            sink.accept(new Entry(Level.WARN, "[" + when + "] save failed for " + who + ", retrying once: " + first.getMessage()), first);
        }
        if (pauseMs > 0) {
            try {
                Thread.sleep(pauseMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        try {
            save.run();
            return true;
        } catch (Exception second) {
            sink.accept(new Entry(Level.ERROR, "[" + when + "] save failed for " + who + " after retry, progress since the last good save is not written: " + second.getMessage()), second);
            return false;
        }
    }
}
