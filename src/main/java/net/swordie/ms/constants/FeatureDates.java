package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Feature;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** Settings that hold a date (a whole number yyyyMMdd), and the rule the Winter Countdown dates keep together. */
public final class FeatureDates {
    public static final int FIRST = 20000101, LAST = 20991231;
    /** the dates the client's Winter Countdown window has in its picture and its own conditions */
    public static final int WINTER_CLIENT_START = 20261007, WINTER_CLIENT_DDAY = 20261111, WINTER_CLIENT_END = 20261124;
    /** Winter Gifts 1-14 fall on the days from the D-day */
    public static final int WINTER_GIFT_DAYS = 14;
    /** the Special Mission ends five days before the D-day: the countdown needs at least a day of it */
    public static final int WINTER_MIN_DAYS_TO_DDAY = 6;
    public static final Set<Feature> WINTER_DATES = Collections.unmodifiableSet(
            EnumSet.of(Feature.WINTER_START, Feature.WINTER_DDAY, Feature.WINTER_END));
    private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ROOT);

    /** Why a world's settings can't be saved, and the one setting it is about. */
    public record Refusal(Feature feature, String message) {
    }

    private FeatureDates() {
    }

    /** @return the yyyyMMdd number as a date, or null when it isn't one */
    public static LocalDate date(int yyyyMMdd) {
        if (yyyyMMdd < FIRST || yyyyMMdd > LAST) {
            return null;
        }
        try {
            return LocalDate.parse(Integer.toString(yyyyMMdd), DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** @return why these Winter Countdown dates can't be a world's, naming the setting, or null when they can */
    public static Refusal winterRefusal(FeatureValues values) {
        for (Feature f : new Feature[]{Feature.WINTER_START, Feature.WINTER_DDAY, Feature.WINTER_END}) {
            if (date(values.getInt(f)) == null) {
                return new Refusal(f, f.getLabel() + " (" + values.getInt(f) + ") isn't a date. Nothing was saved.");
            }
        }
        LocalDate start = date(values.getInt(Feature.WINTER_START));
        LocalDate dday = date(values.getInt(Feature.WINTER_DDAY));
        LocalDate end = date(values.getInt(Feature.WINTER_END));
        if (dday.isBefore(start.plusDays(WINTER_MIN_DAYS_TO_DDAY))) {
            return new Refusal(Feature.WINTER_DDAY, String.format("%s (%s) must be at least %d days after %s (%s), "
                            + "so the Special Mission has a day before it ends. Nothing was saved.",
                    Feature.WINTER_DDAY.getLabel(), dday.format(SHOWN), WINTER_MIN_DAYS_TO_DDAY,
                    Feature.WINTER_START.getLabel(), start.format(SHOWN)));
        }
        if (end.isBefore(dday.plusDays(WINTER_GIFT_DAYS - 1))) {
            return new Refusal(Feature.WINTER_END, String.format("%s (%s) must be at least %d days after %s (%s), so "
                            + "the %d Winter Gift days fit. Nothing was saved.", Feature.WINTER_END.getLabel(),
                    end.format(SHOWN), WINTER_GIFT_DAYS - 1, Feature.WINTER_DDAY.getLabel(), dday.format(SHOWN),
                    WINTER_GIFT_DAYS));
        }
        return null;
    }
}
