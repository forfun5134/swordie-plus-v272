package net.swordie.ms.client.character.challenger;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.function.UnaryOperator;

/** The Challenger World season: the event.challenger.* settings (UTC). */
public record ChallengerSeason(int number, LocalDateTime start, LocalDateTime end, LocalDateTime leapStart,
                               LocalDateTime leapEnd, int maxCharacters, int inventorySlots) {

    private static final Logger log = LogManager.getLogger(ChallengerSeason.class);
    static final String PREFIX = "event.challenger.";

    /** @return the season the settings name, or null when one of them is missing or not a date */
    public static ChallengerSeason current() {
        return of(key -> ServerSettings.getString(key, null));
    }

    static ChallengerSeason of(UnaryOperator<String> settings) {
        try {
            return new ChallengerSeason(Integer.parseInt(need(settings, "season")), date(settings, "start"),
                    date(settings, "end"), date(settings, "leapStart"), date(settings, "leapEnd"),
                    Integer.parseInt(need(settings, "maxCharacters")), Integer.parseInt(need(settings, "inventorySlots")));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            log.error("The Challenger World season settings (" + PREFIX + "*) are missing or wrong: " + e.getMessage());
            return null;
        }
    }

    private static String need(UnaryOperator<String> settings, String key) {
        String value = settings.apply(PREFIX + key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(PREFIX + key + " is not set");
        }
        return value.trim();
    }

    private static LocalDateTime date(UnaryOperator<String> settings, String key) {
        return LocalDateTime.parse(need(settings, key));
    }

    /** @return now in UTC, on the server's clock (ResetClock, which tests can pin) */
    public static LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(ResetClock.now().toInstant(), ZoneOffset.UTC);
    }

    public boolean isRunning(LocalDateTime now) {
        return !now.isBefore(start) && !now.isAfter(end);
    }

    public boolean isLeapOpen(LocalDateTime now) {
        return !now.isBefore(leapStart) && !now.isAfter(leapEnd);
    }
}
