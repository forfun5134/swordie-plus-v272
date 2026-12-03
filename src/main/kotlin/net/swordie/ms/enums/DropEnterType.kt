package net.swordie.ms.enums

/**
 * Created on 2/21/2018.
 */
enum class DropEnterType(private val v: Byte) {

    Default(0),
    Floating(1),
    Instant(2),
    FadeAway(3);

    fun getVal(): Byte = v
}
