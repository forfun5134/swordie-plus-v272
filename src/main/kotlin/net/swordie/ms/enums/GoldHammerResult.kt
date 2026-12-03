package net.swordie.ms.enums

/**
 * @author Arnah
 * @since Jul 09, 2019
 */
enum class GoldHammerResult(private val v: Byte) {

    Success(0),
    Fail(1),
    Done(2),
    Error(3);

    fun getVal(): Byte = v
}
