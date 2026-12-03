package net.swordie.ms.enums

/**
 * The field lighting command a FIELD_LIGHT packet carries (272 0x1438e02d0).
 */
enum class FieldLightType(private val v: Int) {

    On(1),
    Off(2),
    Color(5),
    Fade(6),
    LightObject(7);

    fun getVal(): Int = v
}
