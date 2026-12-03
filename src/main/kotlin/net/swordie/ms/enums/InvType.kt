package net.swordie.ms.enums

import net.swordie.ms.constants.ItemConstants
import org.apache.logging.log4j.LogManager

/**
 * Created on 11/23/2017.
 */
enum class InvType(
    internal var v: Int
) {

    EQUIPPED(-1),
    EQUIP(1),
    CONSUME(2),
    ETC(4),
    INSTALL(3),
    CASH(5),
    DEC(6);

    fun getVal(): Byte = v.toByte()
    fun isStackable(): Boolean = this != EQUIP && this != EQUIPPED && this != DEC
    fun isStackable(itemId: Int): Boolean = isStackable() && !ItemConstants.isRechargable(itemId) && !ItemConstants.isPet(itemId) && !ItemConstants.isCashEffect(itemId)
    override fun toString(): String = when (this) {
        EQUIPPED -> "Equipped"
        EQUIP -> "Equip"
        CONSUME -> "Consume"
        ETC -> "Etc"
        INSTALL -> "Setup"
        CASH -> "Cash"
        DEC -> "Decoration"
        else -> "Unknown"
    }
    fun isEquipType(): Boolean = this == EQUIP || this == DEC

    companion object {
        @JvmStatic
        fun getInvTypeByVal(value: Int): InvType? = InvType.values().firstOrNull { it.v == value }
        @JvmStatic
        fun getInvTypeByString(subMap: String): InvType? {
            val lower = subMap.lowercase()
            return when (lower) {
                "cash", "pet" -> CASH
                "consume", "special", "use" -> CONSUME
                "etc" -> ETC
                "install", "setup" -> INSTALL
                "eqp", "equip" -> EQUIP
                "dec" -> DEC
                else -> {
                    LogManager.getLogger(InvType::class.java).error("Unknown InvType string " + lower)
                    null
                }
            }
        }
    }
}
