package net.swordie.ms.connection

import net.swordie.ms.ServerSettings
import org.apache.logging.log4j.LogManager
import java.io.ByteArrayOutputStream
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CharsetEncoder

/**
 * Text bytes as the client reads and writes them, in the code page set by text.codePage.
 * Windows-1252 (the default) is one byte per character; bytes 1252 leaves undefined (0x81, 0x8D, 0x8F, 0x90, 0x9D)
 * map to U+0080+n so every byte survives a round trip. Any other code page (GBK, Big5, MS949...) goes through
 * the Java charset, and lengths on the wire are byte counts.
 */
object ClientText {

    private val log = LogManager.getLogger(ClientText::class.java)

    private val HIGH = charArrayOf(
        '\u20AC', '\u0081', '\u201A', '\u0192', '\u201E', '\u2026', '\u2020', '\u2021',
        '\u02C6', '\u2030', '\u0160', '\u2039', '\u0152', '\u008D', '\u017D', '\u008F',
        '\u0090', '\u2018', '\u2019', '\u201C', '\u201D', '\u2022', '\u2013', '\u2014',
        '\u02DC', '\u2122', '\u0161', '\u203A', '\u0153', '\u009D', '\u017E', '\u0178'
    )

    /** The first character past Latin-1, so past one byte of its own. */
    private const val PAST_LATIN1 = '\u0100'

    private const val WESTERN = "windows-1252"

    private val BY_NUMBER: Map<String, String> = mapOf(
        "1252" to WESTERN,
        "936" to "GBK",
        "950" to "x-windows-950",
        "949" to "x-windows-949",
        "932" to "windows-31j",
        "65001" to "UTF-8"
    )

    /** null while on Windows-1252, which this class maps itself; otherwise the Java charset for the code page. */
    @Volatile
    private var wide: Charset? = charsetFor(ServerSettings.getString("text.codePage", WESTERN))

    /** Switches the code page, by Java charset name (GBK, Big5, MS949...) or Windows number (936). */
    @JvmStatic
    fun setCodePage(name: String?) {
        wide = charsetFor(name)
    }

    @JvmStatic
    fun codePage(): String = wide?.name() ?: WESTERN

    private fun charsetFor(name: String?): Charset? {
        if (name == null || name.isBlank()) {
            return null
        }
        val key = BY_NUMBER[name.trim()] ?: name.trim()
        return try {
            val c = Charset.forName(key)
            if (c.name().equals(WESTERN, ignoreCase = true)) null else c
        } catch (e: IllegalArgumentException) {
            log.error("text.codePage: $name is not a code page Java knows; using $WESTERN")
            null
        }
    }

    @JvmStatic
    fun decode(b: Byte): Char {
        val v = b.toInt() and 0xFF
        return if (v >= 0x80 && v < 0xA0) HIGH[v - 0x80] else v.toChar()
    }

    @JvmStatic
    fun encode(c: Char): Byte {
        if (c < PAST_LATIN1) {
            return c.code.toByte()
        }
        if (c >= '\uFF80') {
            // older decoding sign-extended each byte (0xB3 -> U+FFB3); scripts still carry raw bytes that way
            return c.code.toByte()
        }
        for (i in HIGH.indices) {
            if (HIGH[i] == c) {
                return (0x80 + i).toByte()
            }
        }
        return '?'.code.toByte()
    }

    @JvmStatic
    fun bytes(s: String?): ByteArray = bytes(s, Int.MAX_VALUE)

    /** At most max bytes of s; a character that does not fit whole is left out, with everything after it. */
    @JvmStatic
    fun bytes(s: String?, max: Int): ByteArray {
        if (s == null || s.isEmpty() || max <= 0) {
            return ByteArray(0)
        }
        val c = wide
        if (c == null) {
            val n = Math.min(s.length, max)
            val out = ByteArray(n)
            for (i in 0 until n) {
                out[i] = encode(s[i])
            }
            return out
        }
        val all = s.toByteArray(c)
        if (all.size <= max) {
            return all
        }
        val out = ByteArrayOutputStream(max)
        var i = 0
        while (i < s.length) {
            val end = i + Character.charCount(s.codePointAt(i))
            val one = s.substring(i, end).toByteArray(c)
            if (out.size() + one.size > max) {
                break
            }
            out.writeBytes(one)
            i = end
        }
        return out.toByteArray()
    }

    @JvmStatic
    fun string(b: ByteArray): String {
        val c = wide
        if (c != null) {
            return String(b, c)
        }
        val chars = CharArray(b.size)
        for (i in b.indices) {
            chars[i] = decode(b[i])
        }
        return String(chars)
    }

    /** s, or its longest start that fits in max bytes, cut at a whole character. */
    @JvmStatic
    fun cut(s: String?, max: Int): String? {
        if (s == null) {
            return null
        }
        return if (byteLength(s) <= max) s else string(bytes(s, max))
    }

    /** How many bytes s takes on the wire. */
    @JvmStatic
    fun byteLength(s: String?): Int {
        if (s == null) {
            return 0
        }
        val c = wide ?: return s.length
        return s.toByteArray(c).size
    }

    /** @return true if every character is one a player can type and the client can draw */
    @JvmStatic
    fun isPrintable(s: String?): Boolean {
        if (s == null) {
            return false
        }
        val page = wide
        if (page != null) {
            val enc = page.newEncoder()
            return s.codePoints().allMatch { cp ->
                !Character.isISOControl(cp) && Character.isDefined(cp) &&
                        Character.getType(cp) != Character.SURROGATE.toInt() &&
                        canEncode(enc, Character.toString(cp))
            }
        }
        for (i in s.indices) {
            val c = s[i]
            if (c.code >= 0x20 && c.code < 0x7F || c.code >= 0xA0 && c.code <= 0xFF) {
                continue
            }
            // the bytes 1252 leaves undefined are lead bytes of other code pages' text, e.g. a translated emoticon name
            if (!isHigh(c)) {
                return false
            }
        }
        return true
    }

    /** Letters and digits only, as names need: A-Z, a-z and 0-9 on 1252, any letter the code page has otherwise. */
    @JvmStatic
    fun isNameText(s: String?): Boolean {
        if (s == null || s.isEmpty()) {
            return false
        }
        val c = wide
        if (c == null) {
            return s.chars().allMatch { ch ->
                ch >= 'a'.code && ch <= 'z'.code || ch >= 'A'.code && ch <= 'Z'.code || ch >= '0'.code && ch <= '9'.code
            }
        }
        val enc = c.newEncoder()
        return s.codePoints().allMatch { cp -> Character.isLetterOrDigit(cp) && canEncode(enc, Character.toString(cp)) }
    }

    /** A character the encoder cannot represent makes canEncode throw rather than answer false. */
    private fun canEncode(enc: CharsetEncoder, s: String): Boolean = try {
        enc.canEncode(s)
    } catch (e: CharacterCodingException) {
        false
    }

    private fun isHigh(c: Char): Boolean {
        for (h in HIGH) {
            if (h == c) {
                return true
            }
        }
        return false
    }
}
