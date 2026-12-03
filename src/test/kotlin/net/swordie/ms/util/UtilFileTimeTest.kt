package net.swordie.ms.util

import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The behaviour the server leans on: hex, padding, randomness bounds, packed ints and FILETIME round trips. */
class UtilFileTimeTest {

    // --- Util ---------------------------------------------------------------------------------------------------

    @Test
    fun hexBytesRoundTripIgnoringSpacesAndPipes() {
        val bytes = Util.getByteArrayByString("3A 00|89\nBF")
        assertContentEquals(byteArrayOf(0x3A, 0x00, 0x89.toByte(), 0xBF.toByte()), bytes)
        assertEquals("3A 00 89 BF ", Util.readableByteArray(bytes))
    }

    @Test
    fun intsAreLittleAndBigEndian() {
        val le = Util.IntToByteArrayLE(0x12345678)
        assertContentEquals(byteArrayOf(0x78, 0x56, 0x34, 0x12), le)
        assertEquals(0x12345678, Util.toInt(le))
        assertContentEquals(byteArrayOf(0x12, 0x34, 0x56, 0x78), Util.IntToByteArrayLE(0))
        assertEquals(0x12345678, Util.toIntBE(byteArrayOf(0x12, 0x34, 0x56, 0x78)))
    }

    @Test
    fun paddingKeepsLongValuesAsTheyAre() {
        assertEquals("ab  ", Util.rightPaddedString(4, ' ', "ab"))
        assertEquals("  ab", Util.leftPaddedString(4, ' ', "ab"))
        assertEquals("abcd", Util.rightPaddedString(2, ' ', "abcd"))
        assertEquals("abcd", Util.leftPaddedString(2, ' ', "abcd"))
    }

    @Test
    fun randomBoundsIncludeTheUpperOneOnlyWhenAsked() {
        repeat(200) {
            val inclusive = Util.getRandom(1)
            assertTrue(inclusive == 0 || inclusive == 1)
            val exclusive = Util.getRandom(0, 1)
            assertEquals(0, exclusive)
            val swapped = Util.getRandom(5, 1)
            assertTrue(swapped in 1..4)
            assertEquals(0, Util.getRandom(0))
            assertEquals(7, Util.getRandom(7, 7))
        }
    }

    @Test
    fun packedIntIsFiveBytesWithTheTopBitSet() {
        val packed = Util.toPackedInt(0)
        assertEquals(5, packed.size)
        assertEquals(0x80.toByte(), packed[0])
        val big = Util.toPackedInt(0x0FFFFFFF)
        assertTrue(big.take(4).all { (it.toInt() and 0x80) != 0 })
        // negative: the low bit of the first byte marks it, and the value is inverted
        assertEquals(0x81.toByte(), Util.toPackedInt(-1)[0])
    }

    @Test
    fun stringPredicatesMatchTheOldPatterns() {
        assertTrue(Util.isNumber("-12.5"))
        assertFalse(Util.isNumber("12.5.5"))
        assertTrue(Util.isInteger("2147483647"))
        assertFalse(Util.isInteger("2147483648"))
        assertTrue(Util.isLong("123456789012345678"))
        assertFalse(Util.isDigitLetterString("a b"))
        assertTrue(Util.isNullOrEmpty(""))
        assertNull(Util.getRandomFromCollection(emptyList<String>()))
        assertTrue(Util.getRandomBool() || !Util.getRandomBool())
    }

    @Test
    fun arrayAndSetHelpersKeepOrderAndRejectNothing() {
        assertEquals(setOf(1, 2, 3), Util.makeSet(intArrayOf(1, 2, 3)))
        assertEquals(listOf("a", "b"), Util.makeList("a", "b"))
        assertTrue(Util.arrayContains(intArrayOf(4, 5), 5))
        assertFalse(Util.arrayContains(intArrayOf(4, 5), 6))
        assertEquals(listOf(1, 3), Util.makeList(*Util.bitwiseOr(intArrayOf(1, 2), intArrayOf(0, 1))))
        assertSame(Util.EMPTY_SET, Util.EMPTY_SET)
    }

    @Test
    fun timeSinceIsAbsolute() {
        val now = Util.getCurrentTimeLong()
        assertEquals(0, Util.getMinutesSince(now))
        assertEquals(2, Util.getSecondsSince(now - 2_000))
        assertEquals(3, Util.getHoursSince(now + 3 * 3_600_000))
        assertEquals(90, Util.getTimeSince(now - 90_000, TimeUnit.SECONDS))
    }

    @Test
    fun writeTextIfChangedKeepsTheFilesOwnLineEndings() {
        val dir = Files.createTempDirectory("swordie-util")
        try {
            val file: Path = dir.resolve("Cash.txt")
            assertTrue(Util.writeTextIfChanged(file, "1 - Übel\n\n"))
            assertContentEquals("1 - Übel\r\n\r\n".toByteArray(Charsets.UTF_8), Files.readAllBytes(file))
            assertFalse(Util.writeTextIfChanged(file, "1 - Übel\r\n\r\n"))
        } finally {
            Files.deleteIfExists(dir.resolve("Cash.txt"))
            Files.deleteIfExists(dir)
        }
    }

    // --- FileTime ------------------------------------------------------------------------------------------------

    @Test
    fun plainFileTimeHoldsEpochMillis() {
        val millis = 1_700_000_000_000L
        val ft = FileTime.fromEpochMillis(millis)
        assertEquals(millis, ft.toMillis())
        assertEquals(millis, ft.toLong())
        assertEquals(millis, ft.toInstant().toEpochMilli())
        assertFalse(ft.isConvertedForClient())
    }

    @Test
    fun convertedFileTimeTurnsBackIntoEpochMillis() {
        val millis = 1_700_000_000_000L
        val converted = FileTime.fromLong(millis + 116444736000000000L, true)
        assertEquals(millis, converted.toMillis())
        assertTrue(converted.isConvertedForClient())
    }

    @Test
    fun maxAndMinTimeSurviveTheRoundTripThroughTheirRawTicks() {
        assertTrue(FileTime.MAX_TIME().isMaxTime())
        assertTrue(FileTime.MIN_TIME().isMinTime())
        assertTrue(FileTime.MAX_TIME().isConvertedForClient())
        assertFalse(FileTime.MAX_TIME().isMinTime())
        // the ctor marks the sentinels converted, even when they are built by hand
        assertTrue(FileTime(FileTime.Type.MAX_TIME.`val`).isConvertedForClient())
        assertEquals("9999-01-01 00:00:01.000", FileTime.MAX_TIME().toSqlFormat())
        assertEquals("1970-01-01 00:00:01.000", FileTime.MIN_TIME().toSqlFormat())
        assertEquals("99/01/01", FileTime.MAX_TIME().toYYMMDD())
        assertEquals("700101010101", FileTime.MIN_TIME().toYYMMDDHHMMSS())
        assertFalse(FileTime.MAX_TIME().isExpired())
    }

    @Test
    fun expiredComparesAgainstNow() {
        assertTrue(FileTime.fromEpochMillis(System.currentTimeMillis() - 60_000).isExpired())
        assertFalse(FileTime.fromEpochMillis(System.currentTimeMillis() + 60_000).isExpired())
        assertTrue(FileTime.isExpired(0))
    }

    @Test
    fun equalityAndOrderingIgnoreTheId() {
        val a = FileTime.fromEpochMillis(1_000)
        val b = FileTime.fromEpochMillis(1_000)
        b.id = 7
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertTrue(FileTime.fromEpochMillis(1_000).isBefore(FileTime.fromEpochMillis(2_000)))
        assertTrue(FileTime.fromEpochMillis(2_000).isAfter(FileTime.fromEpochMillis(1_000)))
        assertTrue(FileTime.fromEpochMillis(1_000) < FileTime.fromEpochMillis(2_000))
        assertEquals(FileTime.fromEpochMillis(1_000).toLocalDateTime(), a.deepCopy().toLocalDateTime())
    }

    @Test
    fun fromDateAndFromYYMMDDHHMMSSUseTheServerZone() {
        val ldt = LocalDateTime.of(2026, 12, 2, 13, 45, 30)
        val ft = FileTime.fromDate(ldt)
        assertEquals(ldt, ft.toLocalDateTime())
        assertEquals(ldt, FileTime.fromYYMMDDHHMMSS("261202134530").toLocalDateTime())
        assertEquals(
            ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            ft.toInstant().toEpochMilli(),
        )
    }

    @Test
    fun clientDateTimeIsTheWireTimeInTheClientZone() {
        assertEquals(FileTime.clientZone(), ResetClock.zone())
        val millis = 1_700_000_000_000L
        val wall = FileTime.toClientWallMillis(millis)
        // the shift is the zone's offset, and it goes back the same way through fromClientFileTime
        assertEquals(
            millis,
            FileTime.fromClientFileTime(wall * 10000L + 116444736000000000L),
        )
        val ft = FileTime.fromEpochMillis(millis)
        assertEquals(FileTime.clientNow().offset, ft.toClientDateTime().offset)
    }

    @Test
    fun encodeWritesConvertedTimesAsHighThenLow() {
        val out = OutPacket(0.toShort())
        val converted = FileTime.fromLong(0x1122334455667788L, true)
        converted.encode(out)
        assertEquals(8, out.getLength())
        val reader = InPacket(out.getData())
        assertEquals(0x11223344, reader.decodeInt())
        assertEquals(0x55667788, reader.decodeInt())
    }
}
