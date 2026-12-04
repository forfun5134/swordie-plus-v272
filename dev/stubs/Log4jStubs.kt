// Signature-only stand-in for the org.apache.logging.log4j API the ported code calls.
//
// The real build takes log4j from Maven; the sandbox has none, so only the shapes the call sites use are declared.
// A signature that drifts shows up at the call site.
package org.apache.logging.log4j

object LogManager {
    @JvmStatic
    fun getLogger(): Logger = Logger()

    @JvmStatic
    fun getLogger(name: String): Logger = Logger()

    @JvmStatic
    fun getLogger(clazz: Class<*>): Logger = Logger()

    @JvmStatic
    fun getRootLogger(): Logger = Logger()
}

open class Logger {
    fun error(message: Any?, vararg params: Any?) {}
    fun error(message: Any?, throwable: Throwable?) {}
    fun warn(message: Any?, vararg params: Any?) {}
    fun warn(message: Any?, throwable: Throwable?) {}
    fun info(message: Any?, vararg params: Any?) {}
    fun info(message: Any?, throwable: Throwable?) {}
    fun debug(message: Any?, vararg params: Any?) {}
    fun debug(message: Any?, throwable: Throwable?) {}
    fun trace(message: Any?, vararg params: Any?) {}
    fun trace(message: Any?, throwable: Throwable?) {}
    fun isDebugEnabled(): Boolean = false
    fun isInfoEnabled(): Boolean = false
}
