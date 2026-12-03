package net.swordie.ms.eventlist

import net.swordie.ms.util.FileTime
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The numbers a display list carries for a time: `yyyyMMddHHmm` on the client's clock (the reset zone).
 */
object DisplayClock {

    private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT)

    /** @return the instant's wall time in the client's zone */
    @JvmStatic
    fun toClient(at: Instant): Long = toClient(LocalDateTime.ofInstant(at, FileTime.clientZone()))

    /** @return a wall time already in the client's zone (Winter's moments), unchanged */
    @JvmStatic
    fun toClient(wall: LocalDateTime): Long = STAMP.format(wall).toLong()

    /** @return the wall time a number stands for */
    @JvmStatic
    fun wall(stamp: Long): LocalDateTime = LocalDateTime.parse(stamp.toString(), STAMP)
}
