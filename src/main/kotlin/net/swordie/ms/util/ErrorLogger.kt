package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import org.apache.logging.log4j.LogManager
import java.io.FileWriter
import java.io.IOException
import java.time.LocalDateTime

/**
 * The catch-all log for things that went wrong on a client (or in a handler) and that support asks about later:
 * `logs/clienterror.txt`.
 */
object ErrorLogger {

    private val log = LogManager.getLogger()

    @JvmStatic
    fun logAsClientError(toLog: String) {
        Util.makeDirIfAbsent(ServerConstants.LOG_DIR)
        log.error(toLog)
        try {
            FileWriter(ServerConstants.LOG_DIR + "/clienterror.txt", true).use { writer ->
                writer.write(String.format("[%s] %s", LocalDateTime.now(), toLog))
                writer.write("\r\n")
            }
        } catch (e: IOException) {
            log.error("ErrorLogger.logAsClientError", e)
        }
    }

    @JvmStatic
    fun logAsClientError(ex: Throwable) {
        Util.makeDirIfAbsent(ServerConstants.LOG_DIR)
        try {
            FileWriter(ServerConstants.LOG_DIR + "/clienterror.txt", true).use { writer ->
                log.error(ex.message)
                val sb = StringBuilder()
                for (st in ex.stackTrace) {
                    sb.append(String.format("%s: %s\r\n", ex.javaClass, st.toString()))
                }
                writer.write(String.format("[%s] %s", LocalDateTime.now(), sb.toString()))
                writer.write("\r\n")
            }
        } catch (e: IOException) {
            log.error("ErrorLogger.logAsClientError", e)
        }
    }
}
