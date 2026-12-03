package net.swordie.ms.enums

/**
 * Why a Masterpiece or Luna Crystal use failed; the client picks its notice from the low byte (272 0x14603b760).
 */
enum class MasterPieceFailReason(private val v: Int) {

    FAILED(0),
    NO_INVENTORY_SLOT(0x1A),
    IDENTICAL_ITEMS(0x36),
    WRONG_ITEM(0x39),
    CASH_INVENTORY_FULL(0x3F),
    CANNOT_FUSE(0x4D),
    CANNOT_USE_NOW(0x54);

    fun getVal(): Int = v
}
