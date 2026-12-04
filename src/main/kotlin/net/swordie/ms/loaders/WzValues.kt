package net.swordie.ms.loaders

import net.swordie.ms.jwzlib.WzObject
import net.swordie.ms.jwzlib.WzProperty
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Objects

/** Plain values read from WZ nodes for the loaders that walk Skill.wz/Etc.wz themselves. */
object WzValues {

    private const val SALE_HOUR_DIGITS = 10
    private const val SALE_MINUTE_DIGITS = 12
    private val SALE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm")

    /** The node's int (a number or a numeric string), or def when it has none. */
    @JvmStatic
    fun intOf(node: WzObject<*, *>?, def: Int): Int {
        if (node is WzProperty<*>) {
            val v = node.getValue()
            if (v is Number) {
                return v.toInt()
            }
            val parsed: Int? = if (v == null) null else parseInt(v.toString().trim())
            return parsed ?: def
        }
        return def
    }

    /** The node's number (a number or a numeric string), or 0. */
    @JvmStatic
    fun doubleOf(node: WzObject<*, *>?): Double {
        if (node is WzProperty<*>) {
            val v = node.getValue()
            if (v is Number) {
                return v.toDouble()
            }
            if (v != null && isDecimal(v.toString().trim())) {
                return v.toString().trim().toDouble()
            }
        }
        return 0.0
    }

    @JvmStatic
    fun stringOf(node: WzObject<*, *>?): String =
        if (node is WzProperty<*> && node.getValue() != null) node.getValue().toString() else ""

    /** The ints of the node's children, in order (empty for no node). */
    @JvmStatic
    fun intList(node: WzObject<*, *>?): IntArray {
        if (node == null) {
            return IntArray(0)
        }
        val res = ArrayList<Int>()
        for (c in node) {
            res.add(intOf(c as WzObject<*, *>, 0))
        }
        return res.stream().mapToInt { it }.toArray()
    }

    /** The numbers of a '/' list, such as a commodity's gameWorld. */
    @JvmStatic
    fun slashInts(s: String?): IntArray {
        return if (s == null || s.isBlank()) {
            IntArray(0)
        } else {
            s.split("/").stream().map { it.trim() }.map { parseInt(it) }.filter { Objects.nonNull(it) }
                .mapToInt { it!! }.toArray()
        }
    }

    /**
     * A commodity's termStart or termEnd ("2023100414" or "20261007/235900") as epoch millis; 0 for none. GMS writes
     * them in UTC.
     */
    @JvmStatic
    fun saleTime(s: String?): Long {
        val digits = if (s == null) "" else s.replace("/", "").trim()
        if (digits.length < SALE_HOUR_DIGITS || !digits.chars().allMatch { Character.isDigit(it) }) {
            return 0
        }
        try {
            val minutes = if (digits.length >= SALE_MINUTE_DIGITS)
                digits.substring(SALE_HOUR_DIGITS, SALE_MINUTE_DIGITS) else "00"
            return LocalDateTime.parse(digits.substring(0, SALE_HOUR_DIGITS) + minutes, SALE_TIME)
                .toInstant(ZoneOffset.UTC).toEpochMilli()
        } catch (e: DateTimeParseException) {
            return 0
        }
    }

    /** The node's name as an id (a level, a job, a skill), or null for names like "info". */
    @JvmStatic
    fun idOf(node: WzObject<*, *>?): Int? = if (node == null) null else parseInt(node.getName())

    /** An optional sign and up to 9 digits as an int, else null. */
    @JvmStatic
    fun parseInt(s: String?): Int? {
        if (s == null || s.isEmpty()) {
            return null
        }
        val start = if (s[0] == '-' || s[0] == '+') 1 else 0
        if (start == s.length || s.length - start > 9) {
            return null
        }
        for (i in start until s.length) {
            if (!Character.isDigit(s[i])) {
                return null
            }
        }
        return s.toInt()
    }

    @JvmStatic
    fun isDecimal(s: String?): Boolean =
        s != null && s.matches(Regex("[-+]?(\\d+\\.?\\d*|\\.\\d+)([eE][-+]?\\d+)?"))
}
