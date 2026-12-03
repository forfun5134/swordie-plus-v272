package net.swordie.ms.enums

/**
 * What a FIELD_LIGHT packet does to one named light (272 0x142d75040).
 */
enum class FieldLightAction(private val v: Int) {

    Create(1),
    Remove(2),
    Position(3),
    Color(4),
    Radius(5),
    RadiusTween(11);

    fun getVal(): Int = v
}
