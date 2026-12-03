package net.swordie.ms

import org.apache.logging.log4j.LogManager
import java.io.BufferedOutputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.regex.Pattern

/**
 * Contributed by Arixal (from GitLab).
 *
 * Copies everything the server prints to logs/console/console-yyyyMMdd-HHmm.log, the files the launcher's Logs page and
 * Server status read (LogTail, AdminRoute.controlStatus). The shipped start scripts (Start Server.bat, the launcher's
 * cog) leave the console in a window, so without this nothing writes that folder. log4j's console appender follows
 * System.out (log4j2.properties), so its lines are copied too. Only the newest [KEEP] console logs are kept. A start
 * script that copies the console itself sets PLUS_CONSOLE_LOG to its file, and then this does nothing.
 */
object ConsoleLog {

    private val log = LogManager.getLogger()

    const val KEEP: Int = 20
    const val SCRIPT_LOG_ENV: String = "PLUS_CONSOLE_LOG"

    private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")

    // a start script's own console logs (another stamp) are never pruned
    private val OWN_LOG: Pattern = Pattern.compile("console-\\d{8}-\\d{4}\\.log")

    /**
     * Sends System.out and System.err to the console and to a new console log as well; the console alone if it
     * fails.
     */
    @JvmStatic
    fun start() {
        if (System.getenv(SCRIPT_LOG_ENV) != null) {
            return
        }
        try {
            val file = open(Path.of(ServerConstants.LOG_DIR, "console"), LocalDateTime.now())
            val copy: OutputStream = BufferedOutputStream(FileOutputStream(file.toFile(), true))
            System.setOut(PrintStream(tee(System.out, copy), true, System.out.charset()))
            System.setErr(PrintStream(tee(System.err, copy), true, System.err.charset()))
        } catch (e: IOException) {
            log.error("Couldn't open the console log, so the launcher's Logs page stays empty", e)
        } catch (e: RuntimeException) {
            log.error("Couldn't open the console log, so the launcher's Logs page stays empty", e)
        }
    }

    /** Creates the folder and this start's console log (appended to on a second start in the same minute). */
    @JvmStatic
    @Throws(IOException::class)
    fun open(dir: Path, now: LocalDateTime): Path {
        Files.createDirectories(dir)
        val file = dir.resolve("console-" + now.format(STAMP) + ".log")
        if (!Files.exists(file)) {
            Files.createFile(file)
        }
        prune(dir, KEEP)
        return file
    }

    /** Deletes all but the newest keep of this class's console logs in dir; other files are left alone. */
    @JvmStatic
    @Throws(IOException::class)
    fun prune(dir: Path, keep: Int) {
        val logs: List<Path> = Files.list(dir).use { stream ->
            stream.filter { p -> OWN_LOG.matcher(p.fileName.toString()).matches() }
                .sorted(compareByDescending<Path> { it.toFile().lastModified() })
                .toList()
        }
        for (old in logs.subList(minOf(keep, logs.size), logs.size)) {
            Files.deleteIfExists(old)
        }
    }

    /** A stream that writes to both, as one: the server prints from many threads. */
    @JvmStatic
    fun tee(first: OutputStream, second: OutputStream): OutputStream {
        return object : OutputStream() {
            @Synchronized
            @Throws(IOException::class)
            override fun write(b: Int) {
                first.write(b)
                second.write(b)
            }

            @Synchronized
            @Throws(IOException::class)
            override fun write(b: ByteArray, off: Int, len: Int) {
                first.write(b, off, len)
                second.write(b, off, len)
            }

            @Synchronized
            @Throws(IOException::class)
            override fun flush() {
                first.flush()
                second.flush()
            }
        }
    }
}
