package com.google.common.util.concurrent

import java.lang.Thread.UncaughtExceptionHandler
import java.util.concurrent.ThreadFactory

/** The only piece of Guava the executors use; the real jar is not part of the verification classpath. */
class ThreadFactoryBuilder {
    private var nameFormat: String? = null
    private var uncaught: UncaughtExceptionHandler? = null

    fun setNameFormat(format: String): ThreadFactoryBuilder {
        nameFormat = format
        return this
    }

    fun setUncaughtExceptionHandler(handler: UncaughtExceptionHandler?): ThreadFactoryBuilder {
        uncaught = handler
        return this
    }

    fun build(): ThreadFactory {
        val format = nameFormat
        val handler = uncaught
        val counter = java.util.concurrent.atomic.AtomicInteger(0)
        return ThreadFactory { r ->
            val t = Thread(r, if (format == null) null else String.format(format, counter.getAndIncrement()))
            if (handler != null) {
                t.setUncaughtExceptionHandler(handler)
            }
            t
        }
    }
}
