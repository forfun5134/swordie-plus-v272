package net.swordie.ms.enums

/**
 * Rune types as the v265 client numbers them (Etc/RuneStone.img/runeStone/0). The client only has slots 0-8;
 * any other number reaches a null rune template and crashes it. Swiftness, Recovery and Riches are gone in v265.
 */
enum class RuneType(
    internal var v: Int
) {

    Destruction(0),
    Thunder(1),
    Might(2),
    Darkness(3),
    Skill(4),
    Purification(5),
    Contact(6),
    Ignition(7),
    Blessing(8),
    Swiftness(-1),
    Recovery(-1),
    Riches(-1);

    fun getVal(): Byte = v.toByte()
    fun isInClient(): Boolean = v >= 0

    companion object {
        @JvmStatic
        fun spawnable(): List<RuneType> = values().filter { it.isInClient() && it != Contact }
        @JvmStatic
        fun getByVal(value: Byte): RuneType? = if (value < 0) null else values().firstOrNull { it.v == value.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
    }
}
