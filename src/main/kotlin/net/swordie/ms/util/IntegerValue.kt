package net.swordie.ms.util

/**
 * Stores an integer-typed value behind a get/set pair, so an object or enum member can be read as a number.
 *
 * Artifact from Invictus; kept as an interface for the Java code that may implement it.
 */
interface IntegerValue {

    /** The value. */
    fun getValue(): Int

    /** Sets the value. */
    fun setValue(value: Int)
}
