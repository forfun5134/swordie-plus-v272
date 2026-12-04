package net.swordie.ms.handlers.executors

import com.google.common.util.concurrent.ThreadFactoryBuilder
import org.apache.logging.log4j.LogManager
import java.util.concurrent.Callable
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * @author Sjonnie
 * Created on 7/27/2018.
 *
 * Class that wraps every callable/runnable inside a try/catch block to ensure that Throwables are caught and logged.
 * http://code.nomad-labs.com/2011/12/09/mother-fk-the-scheduledexecutorservice/
 */
class CatchingScheduledThreadPoolExecutor(corePoolSize: Int) : ScheduledThreadPoolExecutor(corePoolSize) {

    init {
        threadFactory = ThreadFactoryBuilder().setNameFormat("scheduled-executor-%d").build()
        removeOnCancelPolicy = true
    }

    override fun <V> schedule(callable: Callable<V>, delay: Long, timeUnit: TimeUnit): ScheduledFuture<V> {
        val wrapped = DebuggableCallable(wrapCallable(callable), STACKFRAME_FOR_DEBUG)
        return super.schedule(wrapped, delay, timeUnit)
    }

    override fun schedule(command: Runnable, delay: Long, unit: TimeUnit): ScheduledFuture<*> {
        val wrapped = DebuggableRunnable(wrapRunnable(command), STACKFRAME_FOR_DEBUG)
        return super.schedule(wrapped, delay, unit)
    }

    override fun scheduleAtFixedRate(
        command: Runnable,
        initialDelay: Long,
        period: Long,
        unit: TimeUnit,
    ): ScheduledFuture<*> {
        val wrapped = RepeatingRunnable(DebuggableRunnable(command, STACKFRAME_FOR_DEBUG))
        return super.scheduleAtFixedRate(wrapped, initialDelay, period, unit)
    }

    override fun scheduleWithFixedDelay(
        command: Runnable,
        initialDelay: Long,
        delay: Long,
        unit: TimeUnit,
    ): ScheduledFuture<*> {
        val wrapped = RepeatingRunnable(DebuggableRunnable(command, STACKFRAME_FOR_DEBUG))
        return super.scheduleWithFixedDelay(wrapped, initialDelay, delay, unit)
    }

    /**
     * A repeating task survives a failing run (an exception would otherwise cancel it for good, e.g. a boss timer
     * hitting a mob that just died); only one that keeps failing is stopped.
     */
    private class RepeatingRunnable(private val runnable: Runnable) : Runnable {

        private var failuresInARow: Int = 0

        override fun run() {
            try {
                runnable.run()
                failuresInARow = 0
            } catch (e: Throwable) {
                failuresInARow++
                if (failuresInARow == 1) {
                    log.warn(String.format("error in repeating task %s; it keeps running", runnable), e)
                }
                if (failuresInARow >= MAX_FAILURES_IN_A_ROW) {
                    log.warn(
                        String.format(
                            "repeating task %s failed %d times in a row. It will no longer be run!",
                            runnable, failuresInARow
                        ), e
                    )
                    throw RuntimeException(e)
                }
            }
        }

        override fun toString(): String = runnable.toString()
    }

    private fun wrapRunnable(command: Runnable): Runnable = LogOnExceptionRunnable(command)

    private fun <V> wrapCallable(command: Callable<V>): Callable<V> = LogOnExceptionCallable(command)

    private inner class LogOnExceptionRunnable(private val runnable: Runnable) : Runnable {

        override fun run() {
            try {
                runnable.run()
            } catch (e: Throwable) {
                log.warn(String.format("error in executing: %s. It will no longer be run!", runnable))
                log.error("CatchingScheduledThreadPoolExecutor.run", e)

                // and re throw it so that the Executor also gets this error so that it can do what it would
                // usually do
                throw RuntimeException(e)
            }
        }
    }

    private inner class LogOnExceptionCallable<V>(private val callable: Callable<V>) : Callable<V> {

        override fun call(): V {
            try {
                return callable.call()
            } catch (e: Throwable) {
                log.warn(String.format("error in executing: %s. It will no longer be run!", callable))
                log.error("CatchingScheduledThreadPoolExecutor.call", e)

                // and re throw it so that the Executor also gets this error so that it can do what it would
                // usually do
                throw RuntimeException(e)
            }
        }
    }

    companion object {
        private val log = LogManager.getLogger()
        private const val STACKFRAME_FOR_DEBUG = 5

        /** Failures in a row after which a repeating task is given up (it is broken, not unlucky). */
        private const val MAX_FAILURES_IN_A_ROW = 20
    }
}
