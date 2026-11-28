package net.swordie.ms.eventlist;

import net.swordie.ms.constants.FeatureDates;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * A world's Winter Countdown dates (its settings, in the server's time zone) and the phases they make. Each part ends
 * at a midnight, exclusive: the countdown runs from the start to the D-day, Winter Gifts 1 to 14 are one a day from
 * the D-day, the Special Mission runs until four days before the D-day and its rewards are claimed until the D-day.
 */
public record WinterSchedule(LocalDate start, LocalDate dday, LocalDate end) {
    public static final int WINTER_DAYS = FeatureDates.WINTER_GIFT_DAYS;
    static final int MISSION_ENDS_DAYS_BEFORE_DDAY = 4, SPECIAL_GIFT_DAYS_BEFORE_DDAY = 4;
    public static final DateTimeFormatter WIRE = DateTimeFormatter.BASIC_ISO_DATE;

    public static final WinterSchedule CLIENT = new WinterSchedule(FeatureDates.date(FeatureDates.WINTER_CLIENT_START),
            FeatureDates.date(FeatureDates.WINTER_CLIENT_DDAY), FeatureDates.date(FeatureDates.WINTER_CLIENT_END));

    public enum Phase { BEFORE, COUNTDOWN, WINTER_GIFTS, ENDED }

    public static int number(LocalDate date) {
        return Integer.parseInt(date.format(WIRE));
    }

    /** @return the world's schedule, or null when its dates break the rule (an edit in the database) */
    public static WinterSchedule of(FeatureValues values) {
        return FeatureDates.winterRefusal(values) != null ? null
                : new WinterSchedule(FeatureDates.date(values.getInt(Feature.WINTER_START)),
                FeatureDates.date(values.getInt(Feature.WINTER_DDAY)), FeatureDates.date(values.getInt(Feature.WINTER_END)));
    }

    public LocalDateTime startsAt() {
        return start.atStartOfDay();
    }

    public LocalDateTime endsBefore() {
        return end.plusDays(1).atStartOfDay();
    }

    /** the first moment the Special Mission no longer counts kills or offers Fill */
    public LocalDateTime missionEndsBefore() {
        return dday.minusDays(MISSION_ENDS_DAYS_BEFORE_DDAY).atStartOfDay();
    }

    public LocalDateTime specialGiftsFrom() {
        return dday.minusDays(SPECIAL_GIFT_DAYS_BEFORE_DDAY).atStartOfDay();
    }

    /** check-ins, Countdown Gifts and the mission's rewards end here */
    public LocalDateTime countdownEndsBefore() {
        return dday.atStartOfDay();
    }

    public LocalDateTime winterGiftsFrom() {
        return dday.atStartOfDay();
    }

    public LocalDate lastCountdownDay() {
        return dday.minusDays(1);
    }

    public LocalDate lastMissionDay() {
        return dday.minusDays(MISSION_ENDS_DAYS_BEFORE_DDAY + 1);
    }

    public boolean inside(LocalDateTime now) {
        return !now.isBefore(startsAt()) && now.isBefore(endsBefore());
    }

    public boolean missionOpen(LocalDateTime now) {
        return now.isBefore(missionEndsBefore());
    }

    public boolean countdownOpen(LocalDateTime now) {
        return now.isBefore(countdownEndsBefore());
    }

    public Phase phase(LocalDateTime now) {
        if (now.isBefore(startsAt())) {
            return Phase.BEFORE;
        }
        if (!now.isBefore(endsBefore())) {
            return Phase.ENDED;
        }
        return countdownOpen(now) ? Phase.COUNTDOWN : Phase.WINTER_GIFTS;
    }

    /** @return the calendar's Winter Gift for that day (1-14) */
    public int giftDay(LocalDate today) {
        long n = ChronoUnit.DAYS.between(dday, today) + 1;
        return (int) Math.max(1, Math.min(WINTER_DAYS, n));
    }

    /** @return the days left until the D-day, 0 from then on */
    public long daysToDday(LocalDate today) {
        return Math.max(0, ChronoUnit.DAYS.between(today, dday));
    }

    /** @return whether the world's dates aren't the ones the client's window shows and checks itself */
    public boolean differsFromClient() {
        return !equals(CLIENT);
    }

    /** @return the stamp an account's row carries for this run of the event: its start and D-day */
    public long stamp() {
        return (long) number(start) * 100_000_000L + number(dday);
    }
}
