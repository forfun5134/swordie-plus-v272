package net.swordie.webapi.site

import net.swordie.ms.ServerConstants
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.Locale
import java.util.Properties
import java.util.TreeSet
import java.util.regex.Matcher
import java.util.regex.Pattern

/** The end of the server's log files for the admin API, with secrets taken out. */
object LogTail {

    private const val MAX_BYTES = 8L shl 20
    private const val MAX_BYTES_FILTERED = 48L shl 20

    private val WEBHOOK = Pattern.compile(
        "https?://(?:\\w+\\.)?discord(?:app)?\\.com/api/webhooks/\\S+",
        Pattern.CASE_INSENSITIVE
    )
    private val JDBC_CREDS = Pattern.compile("(jdbc:[a-z]+://)[^/\\s:@]+:[^/\\s@]+@", Pattern.CASE_INSENSITIVE)
    private val KEY_VALUE = Pattern.compile(
        "((?:password|passwd|pwd|token|secret|api[_-]?key|authorization|webhook)\\w*[\"']?\\s*[:=]\\s*[\"']?)"
                + "(?:Bearer\\s+|Bot\\s+)?[^\\s\"',;&}]+", Pattern.CASE_INSENSITIVE
    )
    private val BOT_TOKEN = Pattern.compile("\\b[MNO][A-Za-z\\d_-]{23,27}\\.[\\w-]{6}\\.[\\w-]{27,}\\b")
    private val SECRET_KEY = Pattern.compile("(?i)pass|token|secret|webhook|apikey|api_key")

    /** The database login: its user name and URL are kept out of logs too. */
    private val DB_KEY = Pattern.compile("(?i)^(user|username|url)$")
    private val NEWLINE = Pattern.compile("\r?\n")

    private var literals: List<String> = listOf()
    private var literalsAt: Long = 0L

    @JvmStatic
    @Throws(IOException::class)
    fun newestConsoleLog(): Path? {
        val dir = Path.of(ServerConstants.DIR, "logs", "console")
        if (!Files.isDirectory(dir)) {
            return null
        }
        Files.list(dir).use { s ->
            return s.filter { p -> p.fileName.toString().startsWith("console-") }
                .max(Comparator.comparingLong { p -> p.toFile().lastModified() }).orElse(null)
        }
    }

    @JvmStatic
    fun buildLog(): Path = Path.of(ServerConstants.DIR, "logs", "build", "last.txt")

    /**
     * @param filter null/empty: every line; "errors", "warnings": those levels; anything else: lines containing it
     * (ignoring case)
     * @return {file, lines, truncated}
     */
    @JvmStatic
    @Throws(IOException::class)
    fun tail(file: Path?, lines: Int, filter: String?): MutableMap<String, Any?> {
        val res = LinkedHashMap<String, Any?>()
        res["file"] = file?.fileName?.toString()
        if (file == null || !Files.isRegularFile(file)) {
            res["lines"] = listOf<String>()
            res["truncated"] = false
            return res
        }
        val filtered = filter != null && filter.isNotBlank()
        val max = if (filtered) MAX_BYTES_FILTERED else MAX_BYTES
        val all: MutableList<String>
        val truncated: Boolean
        RandomAccessFile(file.toFile(), "r").use { f ->
            val size = f.length()
            val head = ByteArray(Math.min(3, size).toInt())
            f.readFully(head)
            var cs: Charset = StandardCharsets.UTF_8
            var bom = 0
            if (head.size >= 2 && (head[0].toInt() and 0xFF) == 0xFF && (head[1].toInt() and 0xFF) == 0xFE) {
                cs = StandardCharsets.UTF_16LE
                bom = 2
            } else if (head.size >= 2 && (head[0].toInt() and 0xFF) == 0xFE && (head[1].toInt() and 0xFF) == 0xFF) {
                cs = StandardCharsets.UTF_16BE
                bom = 2
            } else if (head.size == 3 && (head[0].toInt() and 0xFF) == 0xEF && (head[1].toInt() and 0xFF) == 0xBB
                && (head[2].toInt() and 0xFF) == 0xBF
            ) {
                bom = 3
            }
            var start = Math.max(bom.toLong(), size - max)
            if (bom == 2 && (start - bom) % 2 != 0L) {
                start++ // two-byte units start at even offsets after the mark
            }
            truncated = start > bom
            val buf = ByteArray((size - start).toInt())
            f.seek(start)
            f.readFully(buf)
            all = ArrayList(NEWLINE.split(String(buf, cs), -1).toMutableList())
            if (truncated && all.isNotEmpty()) {
                all.removeAt(0) // partial first line
            }
            if (all.isNotEmpty() && all[all.size - 1].isEmpty()) {
                all.removeAt(all.size - 1)
            }
        }
        if (filtered) {
            val q = filter!!.trim().lowercase(Locale.ROOT)
            all.removeAll { l -> !matches(l, q) }
        }
        val out = all.subList(Math.max(0, all.size - lines), all.size)
        val clean = ArrayList<String>(out.size)
        for (l in out) {
            clean.add(scrub(if (l.length > 2000) l.substring(0, 2000) + " ..." else l))
        }
        res["lines"] = clean
        res["truncated"] = truncated
        return res
    }

    private fun matches(line: String, q: String): Boolean = when (q) {
        "errors" -> line.contains("[ERROR]") || line.contains("Exception") || line.contains(" ERROR ")
        "warnings" -> line.contains("[WARN]") || line.contains(" WARN ") || line.contains("[ERROR]")
                || line.contains("Exception")
        else -> line.lowercase(Locale.ROOT).contains(q)
    }

    @JvmStatic
    fun scrub(text0: String): String {
        var text = text0
        for (s in secretValues()) {
            text = text.replace(s, "***")
        }
        text = WEBHOOK.matcher(text).replaceAll("***webhook***")
        text = JDBC_CREDS.matcher(text).replaceAll("$1***@")
        text = BOT_TOKEN.matcher(text).replaceAll("***")
        val m = KEY_VALUE.matcher(text)
        return m.replaceAll { r -> Matcher.quoteReplacement(r.group(1)) + "***" }
    }

    /**
     * Secret values from the server's .properties files (passwords, tokens, webhook URLs, DB login), re-read each
     * minute.
     *
     * `@Synchronized` keeps the Java's `static synchronized`.
     */
    @Synchronized
    private fun secretValues(): List<String> {
        if (System.currentTimeMillis() - literalsAt < 60_000) {
            return literals
        }
        val found = TreeSet(Comparator.comparingInt<String> { it.length }.reversed().thenComparing { s -> s })
        val files = ArrayList<Path>()
        for (dir in listOf(Path.of(ServerConstants.DIR), Path.of(ServerConstants.RESOURCES_DIR))) {
            try {
                Files.list(dir).use { s ->
                    s.filter { p -> p.fileName.toString().endsWith(".properties") }.forEach { files.add(it) }
                }
            } catch (ignored: IOException) {
                // no such folder
            }
        }
        for (p in files) {
            val props = Properties()
            try {
                Files.newInputStream(p).use { `in` -> props.load(`in`) }
            } catch (e: Exception) {
                continue
            }
            for (key in props.stringPropertyNames()) {
                val last = key.substring(key.lastIndexOf('.') + 1)
                val v = props.getProperty(key, "").trim()
                val db = p.fileName.toString().startsWith("database") && DB_KEY.matcher(last).find()
                if (v.length >= 5 && (db || SECRET_KEY.matcher(last).find())) {
                    found.add(v)
                }
            }
        }
        literals = java.util.List.copyOf(found)
        literalsAt = System.currentTimeMillis()
        return literals
    }
}
