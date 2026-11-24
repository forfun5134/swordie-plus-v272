package net.swordie.ms.eventlist;

import net.swordie.ms.constants.FeatureDates;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.Assert.*;

/** A world's three Winter Countdown dates: what they move, and which ones a save refuses. */
public class WinterScheduleTest {

    private static FeatureValues dates(int start, int dday, int end) {
        return FeatureOverrides.worldValues(Map.of(Feature.WINTER_START, start, Feature.WINTER_DDAY, dday,
                Feature.WINTER_END, end));
    }

    @Test
    public void theDefaultsAreTheClientsDatesAndEveryPartEndsAtAMidnight() {
        WinterSchedule s = WinterSchedule.of(FeatureOverrides.worldValues(Map.of()));
        assertEquals(WinterSchedule.CLIENT, s);
        assertFalse(s.differsFromClient());
        assertEquals(LocalDateTime.of(2026, 11, 7, 0, 0), s.missionEndsBefore());
        assertEquals(LocalDate.of(2026, 11, 6), s.lastMissionDay());
        assertEquals(LocalDateTime.of(2026, 11, 7, 0, 0), s.specialGiftsFrom());
        assertEquals(LocalDateTime.of(2026, 11, 11, 0, 0), s.countdownEndsBefore());
        assertEquals(LocalDate.of(2026, 11, 10), s.lastCountdownDay());
        assertEquals(LocalDateTime.of(2026, 11, 11, 0, 0), s.winterGiftsFrom());
        assertEquals(LocalDateTime.of(2026, 11, 25, 0, 0), s.endsBefore());
        LocalDateTime lastNano = LocalDateTime.of(2026, 11, 24, 23, 59, 59, 999_999_999);
        assertTrue("no gap before midnight", s.inside(lastNano));
        assertFalse(s.inside(lastNano.plusNanos(1)));
        assertTrue(s.missionOpen(LocalDateTime.of(2026, 11, 6, 23, 59, 59, 999_999_999)));
        assertFalse(s.missionOpen(LocalDateTime.of(2026, 11, 7, 0, 0)));
    }

    @Test
    public void movedDatesMoveTheCountdownTheDdayNumberAndTheGiftDays() {
        WinterSchedule s = WinterSchedule.of(dates(20271201, 20271215, 20271231));
        assertTrue(s.differsFromClient());
        assertEquals(WinterSchedule.Phase.BEFORE, s.phase(LocalDateTime.of(2027, 11, 30, 23, 59)));
        assertEquals(WinterSchedule.Phase.COUNTDOWN, s.phase(LocalDateTime.of(2027, 12, 1, 0, 0)));
        assertEquals(WinterSchedule.Phase.COUNTDOWN, s.phase(LocalDateTime.of(2027, 12, 14, 23, 59)));
        assertEquals(WinterSchedule.Phase.WINTER_GIFTS, s.phase(LocalDateTime.of(2027, 12, 15, 0, 0)));
        assertEquals(WinterSchedule.Phase.ENDED, s.phase(LocalDateTime.of(2028, 1, 1, 0, 0)));
        assertEquals(14, s.daysToDday(LocalDate.of(2027, 12, 1)));
        assertEquals(0, s.daysToDday(LocalDate.of(2027, 12, 20)));
        assertEquals(1, s.giftDay(LocalDate.of(2027, 12, 15)));
        assertEquals(6, s.giftDay(LocalDate.of(2027, 12, 20)));
        assertEquals("the calendar stops at gift 14", 14, s.giftDay(LocalDate.of(2027, 12, 31)));
        assertEquals(LocalDate.of(2027, 12, 10), s.lastMissionDay());
        assertEquals(LocalDate.of(2027, 12, 14), s.lastCountdownDay());
    }

    @Test
    public void theStampFollowsTheStartAndTheDdayOnly() {
        long stamp = WinterSchedule.of(dates(20271201, 20271215, 20271231)).stamp();
        assertEquals(stamp, WinterSchedule.of(dates(20271201, 20271215, 20280115)).stamp());
        assertNotEquals(stamp, WinterSchedule.of(dates(20271202, 20271215, 20271231)).stamp());
        assertNotEquals(stamp, WinterSchedule.of(dates(20271201, 20271216, 20271231)).stamp());
    }

    @Test
    public void dateOrderIsRefusedNamingTheSetting() {
        assertNull(FeatureDates.winterRefusal(dates(20271201, 20271215, 20271228)));
        assertNull("six days is enough", FeatureDates.winterRefusal(dates(20271201, 20271207, 20271220)));
        FeatureDates.Refusal early = FeatureDates.winterRefusal(dates(20271201, 20271206, 20271231));
        assertEquals("the mission must have a day", Feature.WINTER_DDAY, early.feature());
        assertTrue(early.message(), early.message().contains(Feature.WINTER_START.getLabel())
                && early.message().contains("6 days"));
        FeatureDates.Refusal shortEnd = FeatureDates.winterRefusal(dates(20271201, 20271215, 20271227));
        assertEquals(Feature.WINTER_END, shortEnd.feature());
        assertTrue(shortEnd.message(), shortEnd.message().contains("13 days"));
        assertNull("out of order is no schedule", WinterSchedule.of(dates(20271215, 20271201, 20271231)));
    }

    @Test
    public void aDateSettingTakesOnlyCalendarDates() {
        assertEquals(20261007, Feature.WINTER_START.parse("20261007"));
        assertNull(Feature.WINTER_START.parse("20260230"));
        assertNull(Feature.WINTER_DDAY.parse("20261301"));
        assertNull(Feature.WINTER_END.parse("19991231"));
        assertTrue(Feature.WINTER_END.isDate());
        assertFalse(Feature.WINTER_PASS_PRICE.isDate());
        assertNull("fills per week stops at the window's 5", Feature.WINTER_FILLS_PER_WEEK.parse("6"));
        assertEquals(1_000_000, Feature.WINTER_PASS_PRICE.parse("1000000"));
        assertNull(Feature.WINTER_KILLS_PER_FILL.parse("0"));
    }
}
