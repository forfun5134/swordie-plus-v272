package net.swordie.ms.enums

enum class TextEffectType(private val v: Byte) {

    None(0),
    BlackFadedBrush(1),
    BurningField(2),
    TextNoBackground(3);

    fun getVal(): Byte = v
}
