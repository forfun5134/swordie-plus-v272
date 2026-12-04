package net.swordie.ms.util

import io.netty.buffer.ByteBuf
import net.swordie.ms.life.Life
import net.swordie.ms.life.drop.DropInfo
import net.swordie.ms.util.container.Tuple
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.IOException
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.LinkedHashSet
import java.util.Locale
import java.util.Objects
import java.util.Random
import java.util.concurrent.ConcurrentModificationException
import java.util.concurrent.TimeUnit
import java.util.function.Predicate
import java.util.regex.Pattern
import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val log = LogManager.getLogger()

/**
 * The odds and ends the rest of the server needs: randomness, hex, padding, time differences, small geometry helpers.
 *
 * Everything is `@JvmStatic`, so the ~1700 Java call sites keep reading `Util.getRandom(3)`. That is the one place
 * this batch keeps a Java-friendly surface on purpose: a Kotlin `object` alone would have turned all of them into
 * `Util.INSTANCE.getRandom(3)`, which is a large mechanical diff that buys nothing.
 */
object Util {

    private val STACK_WALKER: StackWalker = StackWalker.getInstance()

    /**
     * The shared RNG, read as a static field by Java (`Collections.shuffle(order, Util.random)`,
     * `RangeScrolls.roll(range, Util.random::nextInt)`, `Option.keyRng = Util.random`), hence `@JvmField`: a property
     * would generate `getRandom()`, which collides with the functions of that name anyway.
     */
    @JvmField
    val random: Random = Random()

    /** The empty set dropped-in readers get when a field holds no life of a type. Never mutated. */
    @JvmField
    val EMPTY_SET: Set<Life> = LinkedHashSet()

    private val HEX_ARRAY: CharArray = "0123456789ABCDEF".toCharArray()

    private val boxedToPrimClasses: Map<Class<*>, Class<*>> = mapOf(
        java.lang.Boolean::class.java to java.lang.Boolean.TYPE,
        java.lang.Byte::class.java to java.lang.Byte.TYPE,
        java.lang.Short::class.java to java.lang.Short.TYPE,
        java.lang.Character::class.java to java.lang.Character.TYPE,
        java.lang.Integer::class.java to java.lang.Integer.TYPE,
        java.lang.Long::class.java to java.lang.Long.TYPE,
        java.lang.Float::class.java to java.lang.Float.TYPE,
        java.lang.Double::class.java to java.lang.Double.TYPE,
    )

    private val primToBoxedClasses: Map<Class<*>, Class<*>> =
        boxedToPrimClasses.entries.associate { (boxed, prim) -> prim to boxed }

    /** `$2a$`/`$2b$`/`$2y$` BCrypt hashes, 60 characters long. */
    private val regexPattern: Pattern = Pattern.compile("^\\\$2[a-z]\\\$.{56}$")

    private val numberPattern: Pattern = Pattern.compile("-?\\d+(\\.\\d+)?")

    private val isDigitLetterStringPattern: Pattern = Pattern.compile("[a-zA-Z0-9]+")

    private val isValidStringPattern: Pattern = Pattern.compile("[a-zA-Z0-9`~!@#\$%^&*()_+-={}|\\\\;':\",./<>?\\[ ]*")

    private val isIntegerPattern: Pattern = Pattern.compile("^-?[0-9]+")

    // --- collections ---------------------------------------------------------------------------------------------

    /**
     * A copy of a collection that game threads may be changing at the same time (e.g. while a character is saved).
     * Copying iterates the collection, which can throw a ConcurrentModificationException: then it is tried again.
     */
    @JvmStatic
    fun <T> snapshotSet(collection: Collection<T>?): Set<T> {
        if (collection == null) {
            return LinkedHashSet()
        }
        var attempt = 0
        while (true) {
            try {
                return LinkedHashSet(collection)
            } catch (e: ConcurrentModificationException) {
                if (attempt >= 9) {
                    throw e
                }
                attempt++
            }
        }
    }

    /** A random element of [list], or null if the list is null or empty. */
    @JvmStatic
    fun <T> getRandomFromCollection(list: List<T>?): T? {
        if (list != null && list.isNotEmpty()) {
            return list[getRandom(list.size - 1)]
        }
        return null
    }

    /** A random element of [coll] (first copied into a list, as the collection may not be indexable). */
    @JvmStatic
    fun <T> getRandomFromCollection(coll: Collection<T>): T? = getRandomFromCollection(ArrayList(coll))

    /** A random element of [list], or null if the array is null or empty. */
    @JvmStatic
    fun <T> getRandomFromCollection(list: Array<T>?): T? {
        if (list != null && list.isNotEmpty()) {
            return list[getRandom(list.size - 1)]
        }
        return null
    }

    /**
     * A set holding [elems].
     *
     * A HashSet, not a LinkedHashSet: the Java original was `new HashSet<>(Arrays.asList(elems))`, and the iteration
     * order of a HashSet is part of what the client sees wherever one of these sets is written out entry by entry.
     */
    @JvmStatic
    fun <T> makeSet(vararg elems: T): Set<T> = HashSet(elems.toList())

    /**
     * A set holding the ints of [elems].
     *
     * Java call sites pass an `int[]` (`Util.makeSet(templateIds)` with a `int...` parameter), which cannot go through
     * the vararg above without turning the set into one of `int[]` itself. Both live under the name `makeSet` on the
     * JVM (`makeSet([I)` next to `makeSet([Ljava/lang/Object;)`), so the Java call sites do not change.
     */
    @JvmStatic
    fun makeSet(elems: IntArray): MutableSet<Int> {
        val set = HashSet<Int>()
        for (e in elems) {
            set.add(e)
        }
        return set
    }

    /** A list holding [elems]. */
    @JvmStatic
    fun <T> makeList(vararg elems: T): MutableList<T> = ArrayList(elems.toList())

    /** An element of [collection] that satisfies [pred], or null if there is none. */
    @JvmStatic
    fun <T> findWithPred(collection: Collection<T>, pred: Predicate<T>): T? =
        collection.stream().filter(pred).findAny().orElse(null)

    /** An element of [arr] that satisfies [pred], or null if there is none. */
    @JvmStatic
    fun <T> findWithPred(arr: Array<T>, pred: Predicate<T>): T? = findWithPred(arr.toList(), pred)

    /** Whether [arr] contains [checkVal]. */
    @JvmStatic
    fun arrayContains(arr: IntArray, checkVal: Int): Boolean = IntStream.of(*arr).anyMatch { it == checkVal }

    /** Adds every file below [dir] to [toAdd] (depth first). */
    @JvmStatic
    fun findAllFilesInDirectory(toAdd: MutableSet<File>, dir: File?) {
        if (dir != null && dir.isDirectory) {
            for (file in Objects.requireNonNull(dir.listFiles())) {
                if (file.isDirectory) {
                    findAllFilesInDirectory(toAdd, file)
                } else {
                    toAdd.add(file)
                }
            }
        }
    }

    // --- files ---------------------------------------------------------------------------------------------------

    /** The contents of the file at [path], decoded with [encoding]. */
    @JvmStatic
    @Throws(IOException::class)
    fun readFile(path: String, encoding: Charset): String =
        String(Files.readAllBytes(Paths.get(path)), encoding)

    /**
     * Writes [text] as UTF-8 only when the file's bytes would change, in the file's own line endings (CRLF for a new
     * or empty file), so a generated file that git tracks stays untouched when its content is the same.
     *
     * @return true when the file was written
     */
    @JvmStatic
    @Throws(IOException::class)
    fun writeTextIfChanged(file: Path, text: String): Boolean {
        val old = if (Files.isRegularFile(file)) Files.readAllBytes(file) else null
        var lines = text.replace("\r\n", "\n")
        if (old == null || old.isEmpty() || hasCrLf(old)) {
            lines = lines.replace("\n", "\r\n")
        }
        val data = lines.toByteArray(StandardCharsets.UTF_8)
        if (old != null && old.contentEquals(data)) {
            return false
        }
        val dir = file.toAbsolutePath().parent
        if (dir != null) {
            Files.createDirectories(dir)
        }
        Files.write(file, data)
        return true
    }

    private fun hasCrLf(data: ByteArray): Boolean {
        for (i in 1 until data.size) {
            if (data[i] == '\n'.code.toByte()) {
                return data[i - 1] == '\r'.code.toByte()
            }
        }
        return false
    }

    /** Creates the directory [dir] if it does not exist yet. */
    @JvmStatic
    fun makeDirIfAbsent(dir: String) {
        val file = File(dir)
        if (!file.exists() && !file.mkdir() && !file.isDirectory) {
            log.error("Could not create directory $dir")
        }
    }

    // --- numbers and bits ----------------------------------------------------------------------------------------

    /** A bitwise OR of [arr1] and [arr2], as long as [arr1]. */
    @JvmStatic
    fun bitwiseOr(arr1: IntArray, arr2: IntArray): IntArray {
        val res = IntArray(arr1.size)
        for (i in res.indices) {
            res[i] = arr1[i] or arr2[i]
        }
        return res
    }

    /** The current time as an int, see [System.currentTimeMillis]. */
    @JvmStatic
    fun getCurrentTime(): Int = System.currentTimeMillis().toInt()

    /** The current time in millis since the unix epoch. */
    @JvmStatic
    fun getCurrentTimeLong(): Long = System.currentTimeMillis()

    /** A random number from 0 up to and **including** [inclBound]; 0 when the bound is not positive. */
    @JvmStatic
    fun getRandom(inclBound: Int): Int = if (inclBound <= 0) 0 else random.nextInt(inclBound + 1)

    /** A random number from [start] up to (not including) [end]; the bounds are swapped if they come in reversed. */
    @JvmStatic
    fun getRandom(startIn: Int, endIn: Int): Int {
        if (endIn - startIn == 0) {
            return startIn
        }
        val start = if (startIn > endIn) endIn else startIn
        val end = if (startIn > endIn) startIn else endIn
        return start + random.nextInt(end - start)
    }

    /** A random number from [start] up to and including [end]. */
    @JvmStatic
    fun getRandomInclUpperBound(start: Int, end: Int): Int = getRandom(start, end + 1)

    /** Whether an action with [chance] out of [max] succeeds. */
    @JvmStatic
    fun succeedProp(chance: Int, max: Int): Boolean {
        if (chance >= max) {
            return true
        }
        return random.nextInt(max) < chance
    }

    /** Whether an action with [chance] out of 100 succeeds. */
    @JvmStatic
    fun succeedProp(chance: Int): Boolean = succeedProp(chance, 100)

    @JvmStatic
    fun randBoolean(): Boolean = random.nextBoolean()

    /** Whether [getRandom] with a bound of 1 came up non-zero. */
    @JvmStatic
    fun getRandomBool(): Boolean = getRandom(1) != 0

    /** The bits of [n] in reverse order. */
    @JvmStatic
    fun reverseBits(nIn: Int): Int {
        var n = nIn
        for (i in 0 until 16) {
            n = swapBits(n, i, 32 - i - 1)
        }
        return n
    }

    private fun swapBits(nIn: Int, i: Int, j: Int): Int {
        var n = nIn
        val a = (n ushr i) and 1
        val b = (n ushr j) and 1
        if (a xor b != 0) {
            n = n xor ((1 shl i) or (1 shl j))
        }
        return n
    }

    /** [num] as an int, capped at [Int.MAX_VALUE]. */
    @JvmStatic
    fun maxInt(num: Long): Int = minOf(Int.MAX_VALUE.toLong(), num).toInt()

    /** The [number] as a number with English digit grouping (1,234,567). */
    @JvmStatic
    fun formatNumber(number: String): String = NumberFormat.getInstance(Locale.ENGLISH).format(number.toLong())

    // --- strings -------------------------------------------------------------------------------------------------

    /** Whether [string] is a (negative) natural number or decimal. */
    @JvmStatic
    fun isNumber(string: String?): Boolean = string != null && numberPattern.matcher(string).matches()

    /** The bytes [s] spells out in hex ("3A 00 89 BF", spaces and '|' ignored). */
    @JvmStatic
    fun getByteArrayByString(sIn: String): ByteArray {
        val s = sIn.replace("|", " ").replace(" ", "").replace("\n", "").replace("\r", "")
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    /** [arr] as a readable String (e.g. "3A 00 89 BF"). */
    @JvmStatic
    fun readableByteArray(arr: ByteArray): String {
        val hexChars = CharArray(arr.size * 3)
        for (i in arr.indices) {
            val v = arr[i].toInt() and 0xFF
            hexChars[i * 3 + 2] = ' '
            hexChars[i * 3] = HEX_ARRAY[v ushr 4]
            hexChars[i * 3 + 1] = HEX_ARRAY[v and 0x0F]
        }
        return String(hexChars)
    }

    /** The readable bytes of [buf], as [readableByteArray] shows them. */
    @JvmStatic
    fun readableByteArrayFromByteBuf(buf: ByteBuf): String {
        val bytes = ByteArray(buf.capacity())
        for (i in buf.readableBytes() until buf.capacity()) {
            bytes[i] = buf.getByte(i)
        }
        return readableByteArray(bytes)
    }

    /** [n] as four bytes, Little Endian. */
    @JvmStatic
    fun IntToByteArrayLE(n: Int): ByteArray = byteArrayOf(n.toByte(), (n ushr 8).toByte(), (n ushr 16).toByte(), (n ushr 24).toByte())

    /** [value] right padded with [c] to [totalLength] (or left as it is when it is longer). */
    @JvmStatic
    fun rightPaddedString(totalLength: Int, c: Char, value: String): String {
        val length = maxOf(totalLength, value.length)
        val chars = CharArray(length) { if (it < value.length) value[it] else c }
        return String(chars)
    }

    /** [value] left padded with [c] to [totalLength] (or left as it is when it is longer). */
    @JvmStatic
    fun leftPaddedString(totalLength: Int, c: Char, value: String): String {
        val length = maxOf(totalLength, value.length)
        val pad = length - value.length
        val chars = CharArray(length) { if (it < pad) c else value[it - pad] }
        return String(chars)
    }

    /** Whether [str] is purely made out of digits and/or letters. */
    @JvmStatic
    fun isDigitLetterString(str: String?): Boolean =
        str != null && isDigitLetterStringPattern.matcher(str).matches()

    /** Whether [str] is a string that will not crash other users when it is shown. */
    @JvmStatic
    fun isValidString(str: String?): Boolean = str != null && isValidStringPattern.matcher(str).matches()

    /** Whether [val] is an int (and fits one). */
    @JvmStatic
    fun isInteger(val2: String?): Boolean {
        if (val2 != null && isIntegerPattern.matcher(val2).matches() && val2.length <= 10) {
            val longVal = val2.toLong()
            return longVal in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()
        }
        return false
    }

    /** Whether [val] is a long. */
    @JvmStatic
    fun isLong(val2: String?): Boolean =
        val2 != null && isIntegerPattern.matcher(val2).matches() && val2.length <= 18

    /** Whether [str] is null or empty. */
    @JvmStatic
    fun isNullOrEmpty(str: String?): Boolean = str == null || "" == str

    /** Whether [password] looks like a BCrypt hash. */
    @JvmStatic
    fun isStringBCrypt(password: String): Boolean = regexPattern.matcher(password).matches()

    /** The current stack, after [preString]. */
    @JvmStatic
    fun getStackFrame(preString: String): String {
        val sb = StringBuilder(preString).append("\r\n")
        for (stackFrame in Thread.currentThread().stackTrace) {
            sb.append(stackFrame).append("\r\n")
        }
        return sb.toString()
    }

    /** The frame at the index [Thread.getStackTrace] would give it (1 = this method), without building the whole trace. */
    @JvmStatic
    fun getCallerMethod(stackFramePosition: Int): String =
        STACK_WALKER.walk { frames -> frames.skip(maxOf(0, stackFramePosition - 1).toLong()).findFirst() }
            .map { it.toString() }
            .orElse("Could not find caller?")

    // --- bytes and packets ---------------------------------------------------------------------------------------

    /** The four (or more) bytes of [val] packed into five bytes, as the client writes packed ints. */
    @JvmStatic
    fun toPackedInt(valIn: Int): ByteArray {
        var value = valIn
        val neg = value < 0
        if (neg) {
            value = -value - 1
        }
        // five bytes: idx 0 is 0b1nnn_nnnb (1 always set, six n bits, b = 1 when negative), the rest 0b1nnn_nnnn; the
        // last byte is left 0 as it always has been, and encodeArr writes all five
        val arr = ByteArray(5)
        arr[0] = (0x80 or ((value and 0b0011_1111) shl 1) or if (neg) 1 else 0).toByte()
        arr[1] = (0x80 or ((value shr 6) and 0b0111_1111)).toByte()
        arr[2] = (0x80 or ((value shr 13) and 0b0111_1111)).toByte()
        arr[3] = (0x80 or ((value shr 20) and 0b0111_1111)).toByte()
        return arr
    }

    /** A Little Endian int from the first four bytes of [arr]. */
    @JvmStatic
    fun toInt(arr: ByteArray): Int =
        (arr[0].toInt() and 0xFF) or ((arr[1].toInt() and 0xFF) shl 8) or
            ((arr[2].toInt() and 0xFF) shl 16) or ((arr[3].toInt() and 0xFF) shl 24)

    /** A Big Endian int from the first four bytes of [arr]. */
    @JvmStatic
    fun toIntBE(arr: ByteArray): Int =
        ((arr[0].toInt() and 0xFF) shl 24) or ((arr[1].toInt() and 0xFF) shl 16) or
            ((arr[2].toInt() and 0xFF) shl 8) or (arr[3].toInt() and 0xFF)

    /** XORs [arr] with [other] in place. */
    @JvmStatic
    fun xor(arr: ByteArray, other: ByteArray) {
        for (i in arr.indices) {
            arr[i] = (arr[i].toInt() xor other[i].toInt()).toByte()
        }
    }

    /** [value] rotated left by [rotateAmount] bits. */
    @JvmStatic
    fun rotateLeft(value: Int, rotateAmount: Byte): Int =
        (value shl rotateAmount.toInt()) or (value ushr (32 - rotateAmount.toInt()))

    // --- interning classes ---------------------------------------------------------------------------------------

    /** The primitive class of [clazz], or [clazz] itself when it is not a boxed primitive. */
    @JvmStatic
    fun convertBoxedToPrimitiveClass(clazz: Class<*>): Class<*> = boxedToPrimClasses.getOrDefault(clazz, clazz)

    /** The boxed class of [clazz], or [clazz] itself when it is not a primitive. */
    @JvmStatic
    fun convertPrimitiveToBoxedClass(clazz: Class<*>): Class<*> = boxedToPrimClasses.getOrDefault(clazz, clazz)

    /** Whether [clazz] is stored in a DB column as it is. */
    @JvmStatic
    fun isPrimitiveTypeForDB(clazz: Class<*>?): Boolean =
        boxedToPrimClasses.containsKey(clazz) || primToBoxedClasses.containsKey(clazz) ||
            clazz == FileTime::class.java || clazz == String::class.java

    // --- time ----------------------------------------------------------------------------------------------------

    /** The time between [past] and now, in [timeUnit]. */
    @JvmStatic
    fun getTimeSince(past: Long, timeUnit: TimeUnit): Int {
        val diff = abs(getCurrentTimeLong() - past)
        return timeUnit.convert(diff, TimeUnit.MILLISECONDS).toInt()
    }

    @JvmStatic
    fun getMinutesSince(past: Long): Int = getTimeSince(past, TimeUnit.MINUTES)

    @JvmStatic
    fun getSecondsSince(past: Long): Int = getTimeSince(past, TimeUnit.SECONDS)

    @JvmStatic
    fun getHoursSince(past: Long): Int = getTimeSince(past, TimeUnit.HOURS)

    /** The amount of seconds from now till [offsetDateTime]. */
    @JvmStatic
    fun getSecondsTill(offsetDateTime: OffsetDateTime): Long =
        getSecondsTill(OffsetDateTime.now(ZoneId.systemDefault()), offsetDateTime)

    /** The amount of seconds between [from] and [to]. */
    @JvmStatic
    fun getSecondsTill(from: OffsetDateTime, to: OffsetDateTime): Long =
        abs(to.toEpochSecond() - from.toEpochSecond())

    /** Midnight of the next day, in the offset of now. */
    @JvmStatic
    fun getStartNextDayAsOffsetDateTime(): OffsetDateTime {
        val now = OffsetDateTime.now()
        val nextDay = now.plusDays(1)
        return OffsetDateTime.of(nextDay.year, nextDay.monthValue, nextDay.dayOfMonth, 0, 0, 0, 0, now.offset)
    }

    /** Last monday's daily reset. */
    @JvmStatic
    fun getLastMonday(): FileTime = FileTime.fromEpochMillis(ResetClock.startOfDay(ResetClock.weekStart(DayOfWeek.MONDAY)))

    /** Next monday's weekly reset. */
    @JvmStatic
    fun getNextMonday(): FileTime = FileTime.fromEpochMillis(ResetClock.nextWeeklyReset(DayOfWeek.MONDAY))

    // --- drops and geometry --------------------------------------------------------------------------------------

    /** A random [DropInfo] of [dropInfos], weighted by their chance, or null when none fits. */
    @JvmStatic
    fun getRandomDropInfoByChance(dropInfos: Set<DropInfo>): DropInfo? {
        val total = dropInfos.stream().mapToInt { it.chance }.sum()
        val rng = getRandom(total)
        var currentChance = 0
        for (di in dropInfos) {
            currentChance += di.chance
            if (rng <= currentChance) {
                return di
            }
        }
        return null
    }

    /** The angle of the line from [originPosition] to [toPosition], counter-clockwise, 0 = 3 o'clock. */
    @JvmStatic
    fun getAngleOfTwoPositions(originPosition: Position, toPosition: Position): Double {
        val diffX = toPosition.x - originPosition.x // adjacent
        val diffY = toPosition.y - originPosition.y // opposite
        if (diffX == 0 && diffY == 0) {
            return 0.0
        }
        val posDiffX = abs(diffX)
        val posDiffY = abs(diffY)
        val hypotenuse = hypot(posDiffX.toDouble(), posDiffY.toDouble())
        var angle = acos(posDiffX / hypotenuse) * (180 / Math.PI)
        angle += when {
            diffX >= 0 && diffY >= 0 -> 0
            diffX >= 0 -> 90
            diffY < 0 -> 180
            else -> 270
        }
        return angle % 360
    }

    /** [origin] translated towards [angle] for [length] pixels (obstacle atom degrees: 0 is 6 o'clock). */
    @JvmStatic
    fun getPositionTranslation(origin: Position, angle: Int, length: Double): Position {
        val angleR = Math.toRadians(angle.toDouble())
        // sin is X here and cos is Y, as 6 o'clock is 0 degrees for Obstacle atoms
        val newX = origin.x + (length * sin(angleR))
        val newY = origin.y - (length * cos(angleR)) // Y is inverted
        return Position(newX.toInt(), newY.toInt())
    }

    /** The hypothenuse of a triangle with [angle] and [adjacent]. */
    @JvmStatic
    fun getHypothenuseViaCAH(angle: Int, adjacent: Int): Double = adjacent / cos(Math.toRadians(angle.toDouble()))

    /** Converts a real angle to the step-wise angle obstacle atoms use. */
    @JvmStatic
    fun convertDegreeToDumbFuckingNexonsWayOfDoingDegreesForObstacleAtoms(angle: Int): Int {
        val tuples = listOf(
            Tuple(45, 30),
            Tuple(90, 50),
            Tuple(135, 90),
            Tuple(180, 180),
            Tuple(225, 270),
            Tuple(270, 310),
            Tuple(315, 330),
            Tuple(360, 360),
        )
        for (t in tuples) {
            val cutOffAngle = t.left
            val angleTranslation = t.right
            if (angle <= cutOffAngle) {
                return ((angle.toDouble() / cutOffAngle) * angleTranslation).toInt()
            }
        }
        return 0
    }
}
