package net.swordie.ms.connection.db

import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import java.util.function.BiConsumer

/**
 * Runs a character save; a failure is logged and the save is tried once more, a second failure is logged as an error.
 *
 * [Entry] and the five-argument [run] were package-private in the Java; they are public here because the Java test in
 * this package calls them, and Kotlin `internal` members get their names mangled on the JVM.
 */
object SaveRetry {

    private val log = LogManager.getLogger()
    private const val RETRY_PAUSE_MS = 100L

    /** What a failed attempt logs: one level, one message. Public because the tests collect these. */
    class Entry(val level: Level, val message: String)

    @JvmStatic
    fun run(when: String, who: String, save: Runnable): Boolean =
        run(when, who, save, RETRY_PAUSE_MS) { entry, e -> log.log(entry.level, entry.message, e) }

    /** As [run] with the pause and the log sink handed in; the tests use it to see the entries. */
    @JvmStatic
    fun run(
        when: String,
        who: String,
        save: Runnable,
        pauseMs: Long,
        sink: BiConsumer<Entry, Throwable>,
    ): Boolean {
        try {
            save.run()
            return true
        } catch (first: Exception) {
            sink.accept(
                Entry(Level.WARN, "[$when] save failed for $who, retrying once: ${first.message}"), first,
            )
        }
        if (pauseMs > 0) {
            try {
                Thread.sleep(pauseMs)
            } catch (ie: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        try {
            save.run()
            return true
        } catch (second: Exception) {
            sink.accept(
                Entry(
                    Level.ERROR,
                    "[$when] save failed for $who after retry, progress since the last good save is not written: " +
                        second.message,
                ),
                second,
            )
            return false
        }
    }
}
