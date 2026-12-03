package net.swordie.ms.connection.db

import org.apache.logging.log4j.LogManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

/**
 * Writes nobody waits for (progress rows the server already holds in memory), run in the order given on one thread of
 * their own, so a packet handler never waits on the database for them. The queue is written out before the JVM exits.
 */
object BackgroundWrites {

    private val log = LogManager.getLogger()
    private const val EXIT_WAIT_SECONDS = 30L

    private val writer: ExecutorService = Executors.newSingleThreadExecutor { r ->
        val t = Thread(r, "BackgroundWrites")
        t.isDaemon = true
        t
    }

    init {
        Runtime.getRuntime().addShutdownHook(Thread(::onJvmExit, "BackgroundWrites-exit"))
    }

    /**
     * Runs `write` after the writes queued before it; a failure is logged and the next write still runs. Inside a
     * [UnitOfWork] it runs now, in that unit, and a failure throws; once the JVM is exiting it runs right away on the
     * calling thread.
     */
    @JvmStatic
    fun submit(what: String, write: Runnable) {
        if (UnitOfWork.active()) {
            write.run()
            return
        }
        val task = Runnable {
            try {
                write.run()
            } catch (e: DatabaseException) {
                log.debug("[DB] background write failed (logged above): $what")
            } catch (e: RuntimeException) {
                log.error("[DB] background write failed: $what", e)
            }
        }
        try {
            writer.execute(task)
        } catch (e: RejectedExecutionException) {
            task.run()
        }
    }

    /** Waits until the writes queued so far are done; false when they weren't within the time. */
    @JvmStatic
    @Throws(InterruptedException::class)
    fun flush(timeout: Long, unit: TimeUnit): Boolean {
        val done = CountDownLatch(1)
        writer.execute { done.countDown() }
        return done.await(timeout, unit)
    }

    private fun onJvmExit() {
        writer.shutdown()
        try {
            if (!writer.awaitTermination(EXIT_WAIT_SECONDS, TimeUnit.SECONDS)) {
                log.warn("[DB] background writes still queued at exit: ${writer.shutdownNow().size}")
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            log.warn("[DB] exit stopped before the background writes were done", e)
        }
    }
}
