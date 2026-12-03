package net.swordie.ms

import java.io.IOException
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.LinkedHashMap
import java.util.LinkedHashSet
import java.util.Properties

/**
 * Changes single keys in server.properties and keeps everything else as written: other lines, comments, their order
 * and the file's line ends. The file is read and written as ISO-8859-1, as [Properties.load] reads it.
 */
object ServerPropertiesFile {

    @JvmField
    val BACKUP_SUFFIX: String = ".bak-launcher"

    private const val CRLF = "\r\n"

    /** @return the file's values, or none when it doesn't exist */
    @JvmStatic
    @Throws(IOException::class)
    fun read(file: Path): Properties {
        val props = Properties()
        if (Files.isRegularFile(file)) {
            props.load(StringReader(Files.readString(file, StandardCharsets.ISO_8859_1)))
        }
        return props
    }

    /**
     * Writes the changes (a null value removes the key's line) through a temp file and a move; the first write keeps
     * the old file as server.properties.bak-launcher.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun write(file: Path, changes: Map<String, String?>) {
        // the class's monitor, as the Java static synchronized method had: ServerPropertiesRoute locks it while it
        // reads the file, writes these changes and reads it back
        synchronized(ServerPropertiesFile::class.java) {
            writeLocked(file, changes)
        }
    }

    @Throws(IOException::class)
    private fun writeLocked(file: Path, changes: Map<String, String?>) {
        val old = if (Files.isRegularFile(file)) Files.readString(file, StandardCharsets.ISO_8859_1) else ""
        val text = apply(old, changes)
        if (text == old) {
            return
        }
        val backup = file.resolveSibling(file.fileName.toString() + BACKUP_SUFFIX)
        if (Files.isRegularFile(file) && !Files.exists(backup)) {
            Files.copy(file, backup)
        }
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        try {
            Files.writeString(tmp, text, StandardCharsets.ISO_8859_1)
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (e: AtomicMoveNotSupportedException) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: IOException) {
            try {
                Files.deleteIfExists(tmp)
            } catch (d: IOException) {
                e.addSuppressed(d)
            }
            throw e
        } catch (e: RuntimeException) {
            try {
                Files.deleteIfExists(tmp)
            } catch (d: IOException) {
                e.addSuppressed(d)
            }
            throw e
        }
    }

    /** @return the text with each changed key's line replaced in place, removed (null), or added at the end */
    @JvmStatic
    fun apply(text: String, changes: Map<String, String?>): String {
        val eol = if (text.contains(CRLF)) CRLF else if (text.contains("\n")) "\n" else CRLF
        val lines = splitKeepingEnds(text)
        val written = LinkedHashSet<String>()
        val out = StringBuilder(text.length + 64)
        var continued = false
        var dropping = false
        for (line in lines) {
            val body = stripEnd(line)
            if (continued) {
                continued = endsInContinuation(body)
                if (!dropping) {
                    out.append(line)
                }
                continue
            }
            dropping = false
            val key = keyOf(body)
            continued = endsInContinuation(body)
            if (key != null && changes.containsKey(key)) {
                dropping = true
                val value = changes[key]
                if (value != null && written.add(key)) {
                    out.append(entry(key, value)).append(line, body.length, line.length)
                }
                continue
            }
            out.append(line)
        }
        val added = LinkedHashMap<String, String>()
        for ((k, v) in changes) {
            if (v != null && !written.contains(k)) {
                added[k] = v
            }
        }
        if (added.isNotEmpty()) {
            if (out.isNotEmpty() && out[out.length - 1] != '\n') {
                out.append(eol)
            }
            for ((k, v) in added) {
                out.append(entry(k, v)).append(eol)
            }
        }
        return out.toString()
    }

    private fun splitKeepingEnds(text: String): List<String> {
        val lines = ArrayList<String>()
        var start = 0
        for (i in text.indices) {
            if (text[i] == '\n') {
                lines.add(text.substring(start, i + 1))
                start = i + 1
            }
        }
        if (start < text.length) {
            lines.add(text.substring(start))
        }
        return lines
    }

    private fun stripEnd(line: String): String {
        var end = line.length
        while (end > 0 && (line[end - 1] == '\n' || line[end - 1] == '\r')) {
            end--
        }
        return line.substring(0, end)
    }

    private fun endsInContinuation(body: String): Boolean {
        var slashes = 0
        var i = body.length - 1
        while (i >= 0 && body[i] == '\\') {
            slashes++
            i--
        }
        return slashes % 2 == 1 && keyOrComment(body)
    }

    private fun keyOrComment(body: String): Boolean {
        val s = body.trimStart()
        return !s.startsWith("#") && !s.startsWith("!")
    }

    /** @return the key a property line sets, or null for a comment or blank line */
    @JvmStatic
    fun keyOf(body: String): String? {
        val s = body.trimStart()
        if (s.isEmpty() || s.startsWith("#") || s.startsWith("!")) {
            return null
        }
        val key = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                key.append(s[++i])
            } else if (c == '=' || c == ':' || c.isWhitespace()) {
                break
            } else {
                key.append(c)
            }
            i++
        }
        return key.toString()
    }

    /** @return key=value with the value escaped so [Properties.load] reads it back as given */
    @JvmStatic
    fun entry(key: String, value: String): String {
        val sb = StringBuilder(key).append('=')
        for (i in value.indices) {
            val c = value[i]
            if (c == '\\') {
                sb.append("\\\\")
            } else if (c == ' ' && i == 0) {
                sb.append("\\ ")
            } else if (c < ' ' || c > '~') {
                sb.append(String.format("\\u%04x", c.code))
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }
}
