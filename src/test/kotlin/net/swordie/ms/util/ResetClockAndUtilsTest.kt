package net.swordie.ms.util

import net.swordie.ms.handlers.header.InHeader
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The reset day, and the small utilities that had rules of their own: the reset clock's zone transitions, the login
 * name/password limits, the login attempt window and a few byte helpers.
 */
class ResetClockAndUtilsTest {

    private val utc = ZoneOffset.UTC
    private val systemClock = Clock.systemUTC()

    @BeforeTest
    fun defaultZone() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, systemClock)
    }

    @AfterTest
    fun restore() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, systemClock)
    }

    // --- ResetClock ----------------------------------------------------------------------------------------------

    @Test
    fun millisAndTodayComeFromTheGivenClock() {
        ResetClock.useForTest(utc, Clock.fixed(Instant.parse("2026-12-02T23:30:00Z"), utc))
        assertEquals(Instant.parse("2026-12-02T23:30:00Z").toEpochMilli(), ResetClock.millis())
        assertEquals(LocalDate.of(2026, 12, 2), ResetClock.today())
        assertEquals("26/12/02", ResetClock.todayYYMMDD())
        assertEquals("2026-12-02", ResetClock.today("yyyy-MM-dd"))
        assertTrue(ResetClock.isToday(Instant.parse("2026-12-02T00:00:01Z").toEpochMilli()))
        assertFalse(ResetClock.isToday(Instant.parse("2026-12-03T00:00:01Z").toEpochMilli()))
    }

    @Test
    fun resetsTurnAtMidnightInTheResetZone() {
        ResetClock.useForTest(utc, Clock.fixed(Instant.parse("2026-12-02T23:30:00Z"), utc))
        assertEquals(Instant.parse("2026-12-03T00:00:00Z").toEpochMilli(), ResetClock.nextDailyReset())
        assertEquals(Instant.parse("2026-12-07T00:00:00Z").toEpochMilli(), ResetClock.nextWeeklyReset(DayOfWeek.MONDAY))
        assertEquals(Instant.parse("2027-01-01T00:00:00Z").toEpochMilli(), ResetClock.nextMonthlyReset())
        assertEquals(LocalDate.of(2026, 11, 30), ResetClock.weekStart(DayOfWeek.MONDAY))
        assertEquals(Instant.parse("2026-12-02T00:00:00Z").toEpochMilli(), ResetClock.startOfDay(LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun wallTimeAndDayOfUseTheZone() {
        ResetClock.useForTest(ZoneId.of("Asia/Taipei"), Clock.fixed(Instant.parse("2026-12-02T15:30:00Z"), utc))
        assertEquals(LocalDate.of(2026, 12, 2), ResetClock.today())
        // 15:30 UTC is 23:30 in Taipei, still the 2nd
        assertEquals(java.time.LocalDateTime.of(2026, 12, 2, 23, 30), ResetClock.wallTime(Instant.parse("2026-12-02T15:30:00Z").toEpochMilli()))
        assertEquals(LocalDate.of(2026, 12, 3), ResetClock.dayOf(Instant.parse("2026-12-02T16:30:00Z").toEpochMilli()))
        assertEquals(ZoneId.of("Asia/Taipei"), ResetClock.zone())
    }

    @Test
    fun dayOfAFileTimeIsItsServerDay() {
        ResetClock.useForTest(utc, Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), utc))
        val ft = FileTime.fromEpochMillis(Instant.parse("2026-12-02T00:00:01Z").toEpochMilli())
        assertEquals(LocalDate.of(2026, 12, 2), ResetClock.dayOf(ft))
        assertNull(ResetClock.dayOf(null as FileTime?))
    }

    @Test
    fun zoneNamesAreParsedLeniently() {
        assertNull(ResetClock.parseZone(null))
        assertNull(ResetClock.parseZone("  "))
        assertNull(ResetClock.parseZone("Not/AZone"))
        assertEquals(ZoneId.of("UTC"), ResetClock.parseZone("UTC"))
        assertEquals(ZoneId.of("Asia/Taipei"), ResetClock.parseZone("asia/taipei"))
    }

    // --- UserUtil ------------------------------------------------------------------------------------------------

    @Test
    fun namesAreFourToTwentyLettersDigitsOrUnderscore() {
        assertNull(UserUtil.usernameProblem("Maple_123"))
        assertNotNull(UserUtil.usernameProblem("abc"))
        assertNotNull(UserUtil.usernameProblem("a".repeat(21)))
        assertNotNull(UserUtil.usernameProblem("has space"))
        assertNotNull(UserUtil.usernameProblem(null))
        assertTrue(UserUtil.isValidUsername("Maple"))
        assertFalse(UserUtil.isValidUsername("no!"))
    }

    @Test
    fun passwordsAreMeasuredInUtf8Bytes() {
        assertTrue(UserUtil.isValidPassword("123456"))
        assertFalse(UserUtil.isValidPassword("12345"))
        assertFalse(UserUtil.isValidPassword(null))
        // 24 three-byte characters is 72 bytes: the most BCrypt reads
        assertTrue(UserUtil.isValidPassword("密".repeat(24)))
        assertFalse(UserUtil.isValidPassword("密".repeat(25)))
        assertEquals(72, UserUtil.MAX_PASSWORD_BYTES)
    }

    @Test
    fun emailAndPicRules() {
        assertTrue(UserUtil.isValidEmail("a.b@example.com"))
        assertFalse(UserUtil.isValidEmail("nope"))
        assertNull(UserUtil.optionalEmail("   "))
        assertEquals("a@b.co", UserUtil.optionalEmail(" a@b.co "))
        assertTrue(UserUtil.isValidPic("123456"))
        assertFalse(UserUtil.isValidPic("12345"))
        assertFalse(UserUtil.isValidPic("1".repeat(17)))
    }

    // --- LoginAttemptLimiter -------------------------------------------------------------------------------------

    @Test
    fun theKeyIsTheAddressAndALowercasedName() {
        assertEquals("1.2.3.4|maple", LoginAttemptLimiter.key("1.2.3.4", "  Maple "))
        assertEquals("?|", LoginAttemptLimiter.key(null, null))
    }

    @Test
    fun tooManyFailuresBlockTheKeyUntilTheWindowIsOver() {
        val key = LoginAttemptLimiter.key("10.0.0.1", "someone")
        LoginAttemptLimiter.recordSuccess(key)
        assertEquals(0, LoginAttemptLimiter.minutesBlocked(key))
        repeat(9) { LoginAttemptLimiter.recordFailure(key) }
        assertEquals(0, LoginAttemptLimiter.minutesBlocked(key))
        LoginAttemptLimiter.recordFailure(key)
        assertTrue(LoginAttemptLimiter.minutesBlocked(key) in 1..LoginAttemptLimiter.WINDOW_MINUTES)
        LoginAttemptLimiter.recordSuccess(key)
        assertEquals(0, LoginAttemptLimiter.minutesBlocked(key))
    }

    // --- the small utilities -------------------------------------------------------------------------------------

    @Test
    fun randomizerStaysInsideItsBounds() {
        repeat(200) {
            val r = Randomizer.rand(3, 5)
            assertTrue(r in 3..5)
            assertTrue(Randomizer.nextInt(1) == 0)
            assertTrue(Randomizer.secureRandomInt(1) == 0)
        }
        assertTrue(Randomizer.isSuccess(100))
        assertFalse(Randomizer.isSuccess(0))
    }

    @Test
    fun handleTimeInfoAverages() {
        val info = HandleTimeInfo(InHeader.ALIVE_ACK)
        info.addInfo(10)
        info.addInfo(20)
        assertEquals("${InHeader.ALIVE_ACK};2;15", info.toString())
    }

    @Test
    fun systemTimeKeepsItsBeanAccessorsForTheOrm() {
        val st = SystemTime(2026, 12)
        assertEquals(2026, st.year)
        assertEquals(12, st.month)
        st.year = 2027
        assertEquals(2027, st.getYear())
        st.setMonth(1)
        assertEquals(1, st.getMonth())
        assertEquals(0, st.id)
    }

    @Test
    fun antiMacroCodesAreBytes() {
        assertEquals(9.toByte(), AntiMacro.AntiMacroResultType.AntiMacroRes_Fail.getVal())
        assertEquals(8.toByte(), AntiMacro.AntiMacroResultType.AntiMacroRes.getVal())
        assertEquals(6.toByte(), AntiMacro.AntiMacroType.AntiMacroGlobalRequest.getVal())
        assertEquals(5, AntiMacro.FONTS.size)
    }

    @Test
    fun md5AndSizeHelpers() {
        assertEquals(16, FileMd5.createChecksum(ByteArray(0)).size)
        assertTrue(ClassSizeChecker.sizeOf(SystemTime::class.java) >= 16)
        assertNotNull(ClassSizeChecker.UNSAFE)
    }
}
