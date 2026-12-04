package net.swordie.ms.handlers.executors

import org.apache.logging.log4j.LogManager
import java.util.concurrent.Callable
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Created on 12/12/2017.
 */
object EventManager {

    private val log = LogManager.getLogger(EventManager::class.java)

    private val scheduler = CatchingScheduledThreadPoolExecutor(50)

    /**
     * Adds and returns an event that executes after a given delay.
     *
     * @param callable The method that should be called
     * @param delay    The delay (in ms) after which the call should start
     * @param V        Return type of the given callable
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun <V> addEvent(callable: Callable<V>, delay: Long): ScheduledFuture<V> {
        return scheduler.schedule(callable, delay, TimeUnit.MILLISECONDS)
    }

    /**
     * Adds and returns an event that executes after a given delay.
     *
     * @param callable The method that should be called
     * @param delay    The delay after which the call should start
     * @param timeUnit The time unit of the delay
     * @param V        Return type of the given callable
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun <V> addEvent(callable: Callable<V>, delay: Long, timeUnit: TimeUnit): ScheduledFuture<V> {
        return scheduler.schedule(callable, delay, timeUnit)
    }

    /**
     * Adds and returns an event that executes after a given initial delay, and then after every delay.
     * See https://stackoverflow.com/questions/24649842/scheduleatfixedrate-vs-schedulewithfixeddelay for difference
     * between this method and addFixedDelayEvent.
     *
     * @param runnable     The method that should be run
     * @param initialDelay The time that it should take before the first execution should start
     * @param delay        The time it should (in ms) take between the start of execution n and execution n+1
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addFixedRateEvent(runnable: Runnable, initialDelay: Long, delay: Long): ScheduledFuture<*> {
        return scheduler.scheduleAtFixedRate(runnable, initialDelay, delay, TimeUnit.MILLISECONDS)
    }

    /**
     * Adds and returns an event that executes after a given initial delay, and then after every delay.
     * See https://stackoverflow.com/questions/24649842/scheduleatfixedrate-vs-schedulewithfixeddelay for difference
     * between this method and addFixedDelayEvent.
     *
     * @param runnable     The method that should be run
     * @param initialDelay The time that it should take before the first execution should start
     * @param delay        The time it should (in ms) take between the start of execution n and execution n+1
     * @param executes     How many times the runnable runs; the event is cancelled after the last run
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addFixedRateEvent(runnable: Runnable, initialDelay: Long, delay: Long, executes: Int): ScheduledFuture<*> {
        val counted = CountedRunnable(runnable, executes)
        val sf = scheduler.scheduleAtFixedRate(counted, initialDelay, delay, TimeUnit.MILLISECONDS)
        counted.start(sf)
        return sf
    }

    /** Runs its task at most [executes] times and cancels its own event after the last run. */
    private class CountedRunnable(private val runnable: Runnable, private val executes: Int) : Runnable {

        private val runs = AtomicInteger()

        @Volatile
        private var future: ScheduledFuture<*>? = null

        fun start(future: ScheduledFuture<*>) {
            this.future = future
            if (runs.get() >= executes) {
                future.cancel(false)
            }
        }

        override fun run() {
            val run = runs.incrementAndGet()
            if (run > executes) {
                cancel()
                return
            }
            try {
                runnable.run()
            } finally {
                if (run == executes) {
                    cancel()
                }
            }
        }

        private fun cancel() {
            val f = future
            if (f != null) {
                f.cancel(false)
            }
        }

        override fun toString(): String = runnable.toString()
    }

    /**
     * Adds and returns an event that executes after a given initial delay, and then after every delay.
     * See https://stackoverflow.com/questions/24649842/scheduleatfixedrate-vs-schedulewithfixeddelay for difference
     * between this method and addFixedDelayEvent.
     *
     * @param runnable     The method that should be run
     * @param initialDelay The time that it should take before the first execution should start
     * @param delay        The time it should take between the start of execution n and execution n+1
     * @param timeUnit     The time unit of the delays
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addFixedRateEvent(runnable: Runnable, initialDelay: Long, delay: Long, timeUnit: TimeUnit): ScheduledFuture<*> {
        return scheduler.scheduleAtFixedRate(runnable, initialDelay, delay, timeUnit)
    }

    /**
     * Adds and returns an event that executes after a given initial delay, and then after every delay after the task has finished.
     * See https://stackoverflow.com/questions/24649842/scheduleatfixedrate-vs-schedulewithfixeddelay for difference
     * between this method and addFixedDelayEvent.
     *
     * @param runnable     The method that should be run
     * @param initialDelay The time that it should take before the first execution should start
     * @param delay        The time it should (in ms) take between the start of execution n and execution n+1
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addFixedDelayEvent(runnable: Runnable, initialDelay: Long, delay: Long): ScheduledFuture<*> {
        return scheduler.scheduleWithFixedDelay(runnable, initialDelay, delay, TimeUnit.MILLISECONDS)
    }

    /**
     * Adds and returns an event that executes after a given initial delay, and then after every delay.
     * See https://stackoverflow.com/questions/24649842/scheduleatfixedrate-vs-schedulewithfixeddelay for difference
     * between this method and addFixedDelayEvent.
     *
     * @param runnable     The method that should be run
     * @param initialDelay The time that it should take before the first execution should start
     * @param delay        The time it should (in ms) take between the start of execution n and execution n+1
     * @param timeUnit     The time unit of the delay
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addFixedDelayEvent(runnable: Runnable, initialDelay: Long, delay: Long, timeUnit: TimeUnit): ScheduledFuture<*> {
        return scheduler.scheduleWithFixedDelay(runnable, initialDelay, delay, timeUnit)
    }

    /**
     * Adds and returns an event that executes after a given delay.
     *
     * @param runnable The method that should be run
     * @param delay    The delay (in ms) after which the call should start
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addEvent(runnable: Runnable, delay: Long): ScheduledFuture<*> {
        return scheduler.schedule(runnable, delay, TimeUnit.MILLISECONDS)
    }

    /**
     * Adds and returns an event that executes after a given delay.
     *
     * @param runnable The method that should be run
     * @param delay    The delay after which the call should start
     * @param timeUnit The time unit of the delay
     * @return The created event (ScheduledFuture)
     */
    @JvmStatic
    fun addEvent(runnable: Runnable, delay: Long, timeUnit: TimeUnit): ScheduledFuture<*> {
        return scheduler.schedule(runnable, delay, timeUnit)
    }

    @JvmStatic
    fun stopTimer(future: ScheduledFuture<*>?) {
        if (future != null && !future.isDone) {
            future.cancel(true)
        }
    }

    // Testing stuff

    private var i: Int = 0

    private fun a() {
        log.info("Banaan " + i++)
    }

    private fun fin() {
        log.info("Exit")
    }

    private fun startEndingTimer() {
        addEvent(Runnable { fin() }, 10000)
    }

    @JvmStatic
    fun main(args: Array<String>) {
        addEvent(Runnable { a() }, 1000)
        startEndingTimer()
        println("Exit") // hardcode-ok
    }
}
