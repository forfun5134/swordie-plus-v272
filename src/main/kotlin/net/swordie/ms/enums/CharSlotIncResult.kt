package net.swordie.ms.enums

/**
 * The result code of CHAR_SLOT_INC_RESULT; the client shows a message for each.
 */
enum class CharSlotIncResult(private val v: Int) {

    USED_TOO_SOON_COUPON(-100),
    USED_TOO_SOON(-2),
    ALREADY_EXPANDED(-1),
    FAILED(0),
    EXPANDED(1);

    fun getVal(): Int = v
}
