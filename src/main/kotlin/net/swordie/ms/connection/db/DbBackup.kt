package net.swordie.ms.connection.db

import net.swordie.ms.ServerConstants
import net.swordie.ms.ServerSettings
import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.DirectoryStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Properties
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Backups of the game database with `mysqldump`: on a timer (`db.backup.hours`, 0 = off), before a start runs new
 * migrations (`db.backup.beforeMigration`) and on request. Each backup is one zip in `db.backup.dir` holding a plain
 * `.sql` dump, named `database-yyyyMMdd-HHmmss-kind.zip`; the newest `db.backup.keep` of each kind are kept. The dump
 * is one consistent snapshot (`--single-transaction`) and never locks tables. Restoring: SETUP.md, "Backups".
 *
 * The pieces a caller or the tests touch by name stay where they were: [Kind], [NotAvailableException], [dir],
 * [newest], [findMysqldump] (`@JvmStatic`), and [backups]/[DONE_MARK], which were package-private in the Java and are
 * public here because Kotlin `internal` members get their names mangled on the JVM.
 */
class DbBackup private constructor() {

    enum class Kind { TIMED, MIGRATION, MANUAL }

    /** No mysqldump to run: backups are off until `db.backup.mysqldump` points at one. */
    class NotAvailableException(msg: String) : IOException(msg)

    /** Where the game database is, from `database.properties`. */
    data class Db(
        val host: String,
        val port: Int,
        val name: String,
        val user: String,
        val password: String,
    ) {

        /** A `[client]` option file, so the password never shows on a command line. */
        fun optionFile(): String =
            "[client]\nuser=" + quote(user) + "\npassword=" + quote(password) + "\nhost=" + host + "\nport=" + port + "\n"

        private fun quote(v: String): String {
            val esc = v.replace("\\", "\\\\")
            return if (v.contains("\"")) "'" + esc + "'" else "\"" + esc + "\""
        }

        companion object {
            private const val DEFAULT_PORT = 3306

            @Throws(IOException::class)
            fun fromSettings(): Db {
                val p: Properties = try {
                    HikariCPDataSource.loadSettings()
                } catch (e: IllegalStateException) {
                    throw IOException(e.message, e)
                }
                val url = p.getProperty("url", "").trim()
                if (!url.startsWith("jdbc:")) {
                    throw IOException("database.properties url isn't a jdbc: url")
                }
                val uri = URI.create(url.substring("jdbc:".length))
                val name = if (uri.path == null) "" else uri.path.replaceFirst(Regex("^/"), "")
                val host = uri.host
                if (name.isEmpty() || host == null) {
                    throw IOException("database.properties url has no host or database name")
                }
                return Db(
                    host, if (uri.port > 0) uri.port else DEFAULT_PORT, name,
                    p.getProperty("username", "").trim(), p.getProperty("password", ""),
                )
            }
        }
    }

    companion object {

        private val log = LogManager.getLogger()

        /** The last line mysqldump writes: a dump without it was cut short. */
        const val DONE_MARK = "-- Dump completed"

        private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
        private val NAME: Pattern = Pattern.compile("(.+)-(\\d{8}-\\d{6})-([a-z]+)\\.zip")

        /** The first timed backup after a start waits at least this long, so it never lands on the start itself. */
        private const val MIN_FIRST_DELAY_MINUTES = 10L
        private const val DUMP_TIMEOUT_MINUTES = 30L
        private const val DEFAULT_HOURS = 6
        private const val DEFAULT_KEEP = 28
        private val DUMP_EXE: String = if (File.separatorChar == '\\') "mysqldump.exe" else "mysqldump"

        private val dumpLock = Any()

        @Volatile
        private var timer: ScheduledExecutorService? = null

        @JvmStatic
        @Synchronized
        fun start() {
            if (timer != null) {
                return
            }
            val hours = ServerSettings.getInt("db.backup.hours", DEFAULT_HOURS)
            if (hours <= 0) {
                log.info("[Backup] timer off (db.backup.hours=0)")
                return
            }
            if (findMysqldump() == null) {
                log.warn("[Backup] timer off: " + notFoundText())
                return
            }
            val period = hours * 60L
            val sinceLast = minutesSinceNewest(Kind.TIMED)
            val delay = maxOf(MIN_FIRST_DELAY_MINUTES, period - sinceLast)
            timer = Executors.newSingleThreadScheduledExecutor { r ->
                val t = Thread(r, "DbBackup")
                t.isDaemon = true
                t.priority = Thread.MIN_PRIORITY
                t
            }.also { executor ->
                executor.scheduleAtFixedRate({
                    try {
                        backup(Kind.TIMED)
                    } catch (t: Throwable) {
                        log.error("[Backup] timed backup failed: ${t.message}", t)
                    }
                }, delay, period, TimeUnit.MINUTES)
            }
            log.info("[Backup] every $hours h into ${dir()}, next in $delay min")
        }

        @JvmStatic
        fun dir(): Path = Path.of(ServerConstants.DIR).resolve(ServerSettings.getString("db.backup.dir", "backups/db"))

        /**
         * Dumps the database now and prunes the oldest backups of the same kind.
         *
         * @return the zip it wrote
         * @throws NotAvailableException no mysqldump was found
         * @throws IOException the dump failed; nothing was written and no backup was pruned
         */
        @JvmStatic
        @Throws(IOException::class)
        fun backup(kind: Kind): Path {
            val exe = findMysqldump() ?: throw NotAvailableException(notFoundText())
            synchronized(dumpLock) {
                val start = System.currentTimeMillis()
                val db = Db.fromSettings()
                val dir = dir()
                Files.createDirectories(dir)
                val base = db.name + "-" + LocalDateTime.now().format(STAMP) + "-" + kind.name.lowercase()
                val zip = dir.resolve("$base.zip")
                val part = dir.resolve("$base.zip.part")
                val err = dir.resolve("$base.err")
                val cnf = Files.createTempFile(dir, "dump", ".cnf")
                try {
                    Files.writeString(cnf, db.optionFile(), StandardCharsets.UTF_8)
                    val cmd = listOf(
                        exe.toString(),
                        "--defaults-extra-file=" + cnf.toAbsolutePath(),
                        "--single-transaction", "--quick", "--hex-blob", "--no-tablespaces",
                        "--default-character-set=utf8mb4", db.name,
                    )
                    val p = ProcessBuilder(cmd).redirectError(err.toFile()).start()
                    var complete = false
                    p.inputStream.use { input: InputStream ->
                        ZipOutputStream(Files.newOutputStream(part)).use { out: ZipOutputStream ->
                            out.putNextEntry(ZipEntry("$base.sql"))
                            complete = copyAndCheckEnd(input, out)
                            out.closeEntry()
                        }
                    }
                    if (!p.waitFor(DUMP_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                        p.destroyForcibly()
                        throw IOException("mysqldump took over $DUMP_TIMEOUT_MINUTES min")
                    }
                    if (p.exitValue() != 0 || !complete) {
                        val why = if (Files.exists(err)) Files.readString(err, StandardCharsets.UTF_8).trim() else ""
                        throw IOException(
                            "mysqldump exit " + p.exitValue() + (if (complete) "" else ", dump cut short") +
                                (if (why.isEmpty()) "" else ": $why"),
                        )
                    }
                    Files.move(part, zip, StandardCopyOption.ATOMIC_MOVE)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IOException("interrupted", e)
                } finally {
                    Files.deleteIfExists(cnf)
                    Files.deleteIfExists(err)
                    Files.deleteIfExists(part)
                }
                log.info(
                    String.format(
                        "[Backup] %s: %s (%.1f MB) in %d s", kind.name.lowercase(), zip,
                        Files.size(zip) / 1048576.0, (System.currentTimeMillis() - start) / 1000,
                    ),
                )
                prune(kind)
                return zip
            }
        }

        /** Copies the dump into the zip and says whether it ended with mysqldump's completion line. */
        @Throws(IOException::class)
        private fun copyAndCheckEnd(input: InputStream, out: OutputStream): Boolean {
            val buf = ByteArray(1 shl 16)
            val tail = ByteArray(256)
            var tailLen = 0
            while (true) {
                val n = input.read(buf)
                if (n <= 0) {
                    break
                }
                out.write(buf, 0, n)
                if (n >= tail.size) {
                    System.arraycopy(buf, n - tail.size, tail, 0, tail.size)
                    tailLen = tail.size
                } else {
                    val keep = minOf(tailLen, tail.size - n)
                    System.arraycopy(tail, tailLen - keep, tail, 0, keep)
                    System.arraycopy(buf, 0, tail, keep, n)
                    tailLen = keep + n
                }
            }
            return String(tail, 0, tailLen, StandardCharsets.UTF_8).contains(DONE_MARK)
        }

        private fun prune(kind: Kind) {
            val keep = maxOf(1, ServerSettings.getInt("db.backup.keep", DEFAULT_KEEP))
            val own = backups(kind)
            for (i in keep until own.size) {
                try {
                    Files.deleteIfExists(own[i])
                } catch (e: IOException) {
                    log.warn("[Backup] couldn't remove old backup ${own[i]}: ${e.message}")
                }
            }
        }

        /** This kind's backups in the backup folder, newest first. */
        fun backups(kind: Kind): List<Path> {
            val ret = ArrayList<Path>()
            val dir = dir()
            if (!Files.isDirectory(dir)) {
                return ret
            }
            val want = kind.name.lowercase()
            try {
                Files.newDirectoryStream(dir, "*.zip").use { ds: DirectoryStream<Path> ->
                    for (p in ds) {
                        val m = NAME.matcher(p.fileName.toString())
                        if (m.matches() && m.group(3) == want) {
                            ret.add(p)
                        }
                    }
                }
            } catch (e: IOException) {
                log.warn("[Backup] couldn't list $dir: ${e.message}")
            }
            ret.sortByDescending { stampOf(it) }
            return ret
        }

        /** The newest backup of any kind, or null. */
        @JvmStatic
        fun newest(): Path? {
            var best: Path? = null
            for (k in Kind.values()) {
                val own = backups(k)
                if (own.isNotEmpty() && (best == null || stampOf(own[0]) > stampOf(best))) {
                    best = own[0]
                }
            }
            return best
        }

        private fun stampOf(p: Path): String {
            val m = NAME.matcher(p.fileName.toString())
            return if (m.matches()) m.group(2) else ""
        }

        private fun minutesSinceNewest(kind: Kind): Long {
            val own = backups(kind)
            if (own.isEmpty()) {
                return Long.MAX_VALUE / 2
            }
            return try {
                val when0 = LocalDateTime.parse(stampOf(own[0]), STAMP)
                maxOf(0, Duration.between(when0, LocalDateTime.now()).toMinutes())
            } catch (e: RuntimeException) {
                Long.MAX_VALUE / 2
            }
        }

        private fun notFoundText(): String =
            "no $DUMP_EXE found; put MySQL's bin folder on PATH or set db.backup.mysqldump in server.properties"

        /**
         * `db.backup.mysqldump` (the program or its folder), else the first one on PATH, else the newest
         * "MySQL Server x.y" install under Program Files.
         */
        @JvmStatic
        fun findMysqldump(): Path? {
            val own = ServerSettings.getString("db.backup.mysqldump", "")
            if (!own.isEmpty()) {
                val p = Path.of(own)
                val exe = if (Files.isDirectory(p)) p.resolve(DUMP_EXE) else p
                return if (Files.isRegularFile(exe)) exe else null
            }
            val path = System.getenv("PATH")
            if (path != null) {
                for (d in path.split(File.pathSeparator)) {
                    if (d.isBlank()) {
                        continue
                    }
                    try {
                        val exe = Path.of(d.trim()).resolve(DUMP_EXE)
                        if (Files.isRegularFile(exe)) {
                            return exe
                        }
                    } catch (ignored: RuntimeException) {
                        // a PATH entry that isn't a valid path
                    }
                }
            }
            val programFiles = System.getenv("ProgramFiles") ?: return null
            val mysql = Path.of(programFiles, "MySQL")
            if (!Files.isDirectory(mysql)) {
                return null
            }
            var best: Path? = null
            try {
                Files.newDirectoryStream(mysql, "MySQL Server *").use { ds: DirectoryStream<Path> ->
                    for (d in ds) {
                        val exe = d.resolve("bin").resolve(DUMP_EXE)
                        if (Files.isRegularFile(exe) &&
                            (best == null || d.fileName.toString() > best.parent.parent.fileName.toString())
                        ) {
                            best = exe
                        }
                    }
                }
            } catch (e: IOException) {
                log.warn("[Backup] couldn't look in $mysql: ${e.message}")
            }
            return best
        }

    }
}
