package net.swordie.ms.util

import org.apache.logging.log4j.LogManager
import java.security.SecureRandom
import java.util.Random

/**
 * A shared RNG plus a few one-line conveniences, all static for the Java call sites (`Randomizer.isSuccess(rate)`).
 *
 * New code should prefer [Util.random] and [java.util.concurrent.ThreadLocalRandom]: this is the historical wrapper.
 */
object Randomizer {

    private val rand: Random = Random()

    @JvmStatic
    fun nextInt(): Int = rand.nextInt()

    @JvmStatic
    fun nextInt(arg0: Int): Int = rand.nextInt(arg0)

    @JvmStatic
    fun nextBytes(bytes: ByteArray) {
        rand.nextBytes(bytes)
    }

    @JvmStatic
    fun nextBoolean(): Boolean = rand.nextBoolean()

    @JvmStatic
    fun nextDouble(): Double = rand.nextDouble()

    @JvmStatic
    fun nextFloat(): Float = rand.nextFloat()

    @JvmStatic
    fun nextLong(): Long = rand.nextLong()

    /** A random int in `lbound..ubound`, both included. */
    @JvmStatic
    fun rand(lbound: Int, ubound: Int): Int = nextInt(ubound - lbound + 1) + lbound

    /** True when a rate out of 100 passes. */
    @JvmStatic
    fun isSuccess(rate: Int): Boolean = rate > nextInt(100)

    @JvmStatic
    fun secureRandomInt(max: Int): Int = SecureRandom().nextInt(max)

    /** A random "unsigned" int: a random long, cast down. */
    @JvmStatic
    fun secureRandomInt(): Int = SecureRandom().nextLong().toInt()
}
