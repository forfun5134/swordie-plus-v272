package net.swordie.ms.connection.db.converters

import net.swordie.ms.util.FileTime
import java.sql.Timestamp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.persistence.AttributeConverter

/**
 * Stores a [FileTime] as a DATETIME.
 *
 * The two sentinels get dates of their own ([MAX_LDT], [MIN_LDT]) because the real "never" value has five year
 * digits and does not fit; both are recognised again by their year on the way back.
 */
class FileTimeConverter : AttributeConverter<FileTime, Timestamp> {

    override fun convertToDatabaseColumn(fileTime: FileTime?): Timestamp? = toDbColumn(fileTime)

    override fun convertToEntityAttribute(ts: Timestamp?): FileTime? = fromDbColumn(ts)

    companion object {
        // create "custom" LDTs for our own min/max filetime values (max FT value is invalid, as it has 5 year digits)
        private val MAX_LDT: LocalDateTime = LocalDateTime.of(LocalDate.of(9999, 1, 1), LocalTime.of(0, 0, 1))
        private val MIN_LDT: LocalDateTime = LocalDateTime.of(LocalDate.of(1970, 1, 1), LocalTime.of(0, 0, 1))

        // the range a MySQL DATETIME holds; anything outside it fails the whole save ("Data truncated for column")
        private val DATETIME_MIN: LocalDateTime = LocalDateTime.of(LocalDate.of(1000, 1, 1), LocalTime.MIDNIGHT)
        private val DATETIME_MAX: LocalDateTime =
            LocalDateTime.of(LocalDate.of(9999, 12, 31), LocalTime.of(23, 59, 59, 999_000_000))

        @JvmStatic
        fun toDbColumn(fileTime: FileTime?): Timestamp? {
            if (fileTime == null) {
                return null
            }
            var ldt: LocalDateTime
            if (fileTime.isMaxTime()) {
                ldt = MAX_LDT
            } else if (fileTime.isMinTime()) {
                ldt = MIN_LDT
            } else {
                // a client-format FileTime with a small raw value decodes far past the year 9999
                ldt = fileTime.toLocalDateTime()
                if (ldt.isBefore(DATETIME_MIN)) {
                    ldt = DATETIME_MIN
                } else if (ldt.isAfter(DATETIME_MAX)) {
                    ldt = DATETIME_MAX
                }
            }
            return Timestamp.valueOf(ldt)
        }

        @JvmStatic
        fun fromDbColumn(ts: Timestamp?): FileTime? {
            val ldt = ts?.toLocalDateTime() ?: return null
            return when {
                ldt.year == MAX_LDT.year -> FileTime.fromType(FileTime.Type.MAX_TIME)
                ldt.year == MIN_LDT.year -> FileTime.fromType(FileTime.Type.ZERO_TIME)
                else -> FileTime.fromDate(ldt)
            }
        }
    }
}
