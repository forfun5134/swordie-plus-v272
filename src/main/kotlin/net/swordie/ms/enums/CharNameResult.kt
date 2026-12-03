package net.swordie.ms.enums

/**
 * Created on 11/17/2017.
 */
enum class CharNameResult(private val v: Byte) {

    Available(0),
    Unavailable_InUse(1),
    Unavailable_Invalid(2),
    Unavailable_CashItem(3);

    fun getVal(): Byte = v
}
