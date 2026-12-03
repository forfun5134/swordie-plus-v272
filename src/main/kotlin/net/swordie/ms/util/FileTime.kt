package net.swordie.ms.util

import net.swordie.ms.connection.OutPacket
import java.io.Serializable
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Objects

/**
 * A Windows FILETIME: 100-nanosecond ticks since 1601-01-01, kept as a low and a high int.
 *
 * The two flavours are:
 *  - plain: the two ints hold **epoch millis** (what the DB rows and [currentTime] give you);
 *  - "converted for client": the two ints already hold ticks, so the client reads them as-is.
 *
 * [encode] does the conversion on the way out, using the client's zone ([clientZone]), so a time sent to the client is
 * its wall clock, not ours. [Type.MAX_TIME] and [Type.ZERO_TIME] are the client's "never" and "beginning of time";
 * both are converted the moment they are made, and [toSqlFormat]/[toYYMMDD]/... print them as fixed strings because
 * their raw dates do not fit a calendar.
 *
 * The accessors are spelled out with their Java names (`getLowDateTime()`, `toMillis()`, ...) because the DB layer,
 * the packet code and the ORM converter call them; [id] is a mutable `var` for the same reason.
 */
class FileTime : Serializable, Comparable<FileTime> {

    private var lowDateTime: Int = 0
    private var highDateTime: Int = 0

    /** The row id; not part of equality, just carried along, and `getId()`/`setId()` for the Java that may want it. */
    var id: Int = 0

    private var isConvertedForClient: Boolean = false

    constructor()

    constructor(lowDateTime: Int, highDateTime: Int) {
        this.lowDateTime = lowDateTime
        this.highDateTime = highDateTime
        if (fromType(Type.MAX_TIME) == this || fromType(Type.ZERO_TIME) == this) {
            isConvertedForClient = true
        }
    }

    /** Creates a FileTime from a long, by splitting the long into a low and high part. */
    constructor(time: Long) {
        lowDateTime = time.toInt()
        highDateTime = (time ushr 32).toInt()
    }

    constructor(time: Long, isConvertedForClient: Boolean) : this(time) {
        this.isConvertedForClient = isConvertedForClient
    }

    /** sic: the old Java expression was `low + (long) high << 32`, i.e. `(low + high) << 32`; kept as it was. */
    fun getLongValue(): Long = (getLowDateTime() + getHighDateTime().toLong()) shl 32

    fun getLowDateTime(): Int = lowDateTime

    fun getHighDateTime(): Int = highDateTime

    fun isConvertedForClient(): Boolean = isConvertedForClient

    fun setConvertedForClient(convertedForClient: Boolean) {
        isConvertedForClient = convertedForClient
    }

    override fun compareTo(other: FileTime): Int = toLocalDateTime().compareTo(other.toLocalDateTime())

    /** A new copy of this FileTime. */
    fun deepCopy(): FileTime = FileTime(getLowDateTime(), getHighDateTime())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FileTime) return false
        return lowDateTime == other.lowDateTime && highDateTime == other.highDateTime
    }

    override fun hashCode(): Int = Objects.hash(lowDateTime, highDateTime)

    override fun toString(): String = toLocalDateTime().toString()

    fun toHumanString(): String = toLocalDateTime().format(FORMATTER)

    // --- reading the time ---------------------------------------------------------------------------------------

    /**
     * Returns this FileTime as a long, by adding up the low and high part.
     */
    fun toLong(): Long = (getLowDateTime().toLong() and 0xFFFFFFFFL) or (getHighDateTime().toLong() shl 32)

    /**
     * Returns the millis since epoch this FileTime corresponds to (converted ones are turned back first).
     */
    fun toMillis(): Long = if (isConvertedForClient()) (toLong() - UNIX_EPOCH_TICKS) / 10000L else toLong()

    /** The LocalDateTime this FileTime corresponds to. */
    fun toLocalDateTime(): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(toMillis()), ZoneId.systemDefault())

    /** This FileTime as an Instant. */
    fun toInstant(): Instant = toLocalDateTime().atZone(ZoneId.systemDefault()).toInstant()

    /** True if this FileTime is before the current time; the "never" sentinel never expires. */
    fun isExpired(): Boolean = !isPermanent() && toMillis() < System.currentTimeMillis()

    private fun isPermanent(): Boolean = this == fromType(Type.MAX_TIME)

    fun isBefore(localDateTime: LocalDateTime): Boolean = toLocalDateTime().isBefore(localDateTime)

    fun isBefore(fileTime: FileTime): Boolean = toLocalDateTime().isBefore(fileTime.toLocalDateTime())

    fun isAfter(fileTime: FileTime): Boolean = toLocalDateTime().isAfter(fileTime.toLocalDateTime())

    fun isAfter(localDateTime: LocalDateTime): Boolean = toLocalDateTime().isBefore(localDateTime) // sic, as before

    fun isMaxTime(): Boolean = this == fromType(Type.MAX_TIME)

    fun isMinTime(): Boolean = this == fromType(Type.ZERO_TIME)

    // --- the client's clock -------------------------------------------------------------------------------------

    /** The FILETIME the client reads for this time: its wall time in the client zone. */
    fun toClientFileTime(): Long = toClientWallMillis(toLong()) * 10000L + UNIX_EPOCH_TICKS

    /** Converts this FileTime (storing epoch millis) to the format the client expects. */
    fun toClientFormat(): FileTime {
        val ft = fromLong((toLong() - UNIX_EPOCH_TICKS) * 100_000L)
        ft.setConvertedForClient(true)
        return ft
    }

    /** The date and time as the client shows and compares it. */
    fun toClientDateTime(): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(toMillis()), clientZone())

    /** The date and time the client reads from the 8 bytes this FileTime is sent as, shown as UTC. */
    fun toWireDateTime(): LocalDateTime {
        val wire = if (isConvertedForClient()) {
            // sic: the low half is shifted, as the Java had it; toLong() does it the other way around
            (getLowDateTime().toLong() shl 32) or (getHighDateTime().toLong() and 0xFFFFFFFFL)
        } else {
            toClientFileTime()
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli((wire - UNIX_EPOCH_TICKS) / 10000L), ZoneOffset.UTC)
    }

    /** Encodes this FileTime to a packet. */
    fun encode(outPacket: OutPacket) {
        if (!isConvertedForClient()) {
            outPacket.encodeLong(toClientFileTime())
        } else {
            outPacket.encodeInt(getHighDateTime())
            outPacket.encodeInt(getLowDateTime())
        }
    }

    // --- printing -----------------------------------------------------------------------------------------------

    fun toSqlFormat(): String {
        if (isMaxTime()) {
            return "9999-01-01 00:00:01.000"
        } else if (isMinTime()) {
            return "1970-01-01 00:00:01.000"
        }
        val ldt = toLocalDateTime()
        return String.format(
            "%04d-%02d-%02d %02d:%02d:%02d.%03d", ldt.year, ldt.monthValue, ldt.dayOfMonth, ldt.hour, ldt.minute,
            ldt.second, 0,
        )
    }

    /** The date as YY/MM/DD. */
    fun toYYMMDD(): String {
        if (isMaxTime()) {
            return "99/01/01"
        } else if (isMinTime()) {
            return "70/01/01"
        }
        val ldt = toLocalDateTime()
        return String.format("%02d/%02d/%02d", ldt.year % 100, ldt.monthValue, ldt.dayOfMonth)
    }

    /** The date and time as YYMMDDHHMMSS. */
    fun toYYMMDDHHMMSS(): String {
        if (isMaxTime()) {
            return "990101010101"
        } else if (isMinTime()) {
            return "700101010101"
        }
        val ldt = toLocalDateTime()
        return String.format(
            "%02d%02d%02d%02d%02d%02d", ldt.year % 100, ldt.monthValue, ldt.dayOfMonth, ldt.hour, ldt.minute, ldt.second,
        )
    }

    /** The date and time as YYYYMMDDHHMMSS. */
    fun toYYYYMMDDHHMMSS(): String {
        if (isMaxTime()) {
            return "990101010101"
        } else if (isMinTime()) {
            return "700101010101"
        }
        val ldt = toLocalDateTime()
        return String.format(
            "%04d%02d%02d%02d%02d%02d", ldt.year, ldt.monthValue, ldt.dayOfMonth, ldt.hour, ldt.minute, ldt.second,
        )
    }

    /** The date and time as the client sees it, in YYYYMMDDHHMMSS. */
    fun toClientInYYYYMMDDHHMMSS(): String {
        if (isMaxTime()) {
            return "990101010101"
        } else if (isMinTime()) {
            return "700101010101"
        }
        val ldt = toClientDateTime()
        return String.format(
            "%04d%02d%02d%02d%02d%02d", ldt.year, ldt.monthValue, ldt.dayOfMonth, ldt.hour, ldt.minute, ldt.second,
        )
    }

    /**
     * The two sentinels the client uses, plus the tick counts they stand for.
     *
     * The constant names are the ones the call sites use (`FileTime.Type.MAX_TIME`); [value] keeps the old field name.
     */
    enum class Type(val `val`: Long) {
        MAX_TIME(35120710, -1157267456), // hardcode-ok
        ZERO_TIME(21968699, -35635200), // hardcode-ok
        FT_UT_OFFSET(116444592000000000L),
        QUEST_TIME(27111903), // hardcode-ok
        PLAIN_ZERO(0);

        constructor(lowPart: Int, highPart: Int) : this(lowPart + (highPart.toLong() shl 32))
    }

    companion object {
        /** 100-ns ticks between 1601-01-01 (the FILETIME epoch) and 1970-01-01 (the Unix epoch). */
        private const val UNIX_EPOCH_TICKS = 116444736000000000L

        private val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        private val YYMMDDHHMMSS: DateTimeFormatter = DateTimeFormatter.ofPattern("yyMMddHHmmss")

        @JvmStatic
        fun MAX_TIME(): FileTime = fromType(Type.MAX_TIME)

        @JvmStatic
        fun MIN_TIME(): FileTime = fromType(Type.ZERO_TIME)

        @JvmStatic
        fun fromType(type: Type): FileTime = FileTime(type.`val`, true)

        /** Creates a new FileTime from a long, by splitting the long into a low and high part. */
        @JvmStatic
        fun fromLong(value: Long): FileTime = FileTime(value.toInt(), (value ushr 32).toInt())

        /** A FileTime from the current time, with the client's conversion applied on encode. */
        @JvmStatic
        fun currentTime(): FileTime = fromEpochMillis(System.currentTimeMillis())

        /** A FileTime from a given time (millis since epoch). */
        @JvmStatic
        fun fromEpochMillis(time: Long): FileTime = fromLong(time)

        /** A FileTime from a given date, in the server's zone. */
        @JvmStatic
        fun fromDate(localDateTime: LocalDateTime): FileTime =
            fromEpochMillis(localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())

        /**
         * The client's clock zone: the reset zone ([ResetClock]). The client takes "now" from the server
         * (SELECT_WORLD_RESULT, SET_FIELD) and [encode] sends every time as its wall time in this zone, so the client's
         * day turns at the server's daily reset. Dates the client reads from strings (quest records) must use this
         * zone to match its clock.
         */
        @JvmStatic
        fun clientZone(): ZoneId = ResetClock.zone()

        /** @return epoch millis shifted to the client zone's wall time at that instant (what a FILETIME carries) */
        @JvmStatic
        fun toClientWallMillis(millis: Long): Long =
            millis + clientZone().rules.getOffset(Instant.ofEpochMilli(millis)).totalSeconds * 1000L

        /** @return the time the client reads as this date and time on its clock (its wall time in the client zone) */
        @JvmStatic
        fun fromClientDate(clientDateTime: LocalDateTime): FileTime =
            fromEpochMillis(clientDateTime.atZone(clientZone()).toInstant().toEpochMilli())

        /** @return the instant (epoch millis) of a FILETIME the client sent (its wall time in the client zone) */
        @JvmStatic
        fun fromClientFileTime(fileTime: Long): Long {
            val wall = (fileTime - UNIX_EPOCH_TICKS) / 10000L
            // the offset of the wall time itself (not of the instant "wall" read as UTC), so it's right around DST
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(wall), ZoneOffset.UTC)
                .atZone(clientZone()).toInstant().toEpochMilli()
        }

        /** @return now on the client's clock */
        @JvmStatic
        fun clientNow(): LocalDateTime = LocalDateTime.now(clientZone())

        @JvmStatic
        fun fromYYMMDDHHMMSS(date: String): FileTime =
            fromDate(LocalDateTime.parse(date, YYMMDDHHMMSS))

        @JvmStatic
        fun isExpired(time: Long): Boolean = time < System.currentTimeMillis()
    }
}
