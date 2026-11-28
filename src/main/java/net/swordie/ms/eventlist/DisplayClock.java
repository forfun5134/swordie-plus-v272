package net.swordie.ms.eventlist;

import net.swordie.ms.util.FileTime;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The numbers a display list carries for a time: {@code yyyyMMddHHmm} on the client's clock (the reset zone). */
public final class DisplayClock {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT);

    private DisplayClock() {
    }

    /** @return the instant's wall time in the client's zone */
    public static long toClient(Instant at) {
        return toClient(LocalDateTime.ofInstant(at, FileTime.clientZone()));
    }

    /** @return a wall time already in the client's zone (Winter's moments), unchanged */
    public static long toClient(LocalDateTime wall) {
        return Long.parseLong(STAMP.format(wall));
    }

    /** @return the wall time a number stands for */
    public static LocalDateTime wall(long stamp) {
        return LocalDateTime.parse(String.valueOf(stamp), STAMP);
    }
}
