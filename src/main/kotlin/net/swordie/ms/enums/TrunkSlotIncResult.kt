package net.swordie.ms.enums

/**
 * The result code of TRUNK_SLOT_INC_RESULT; the client shows a message for each.
 */
enum class TrunkSlotIncResult(private val v: Int) {

    ALREADY_EXPANDED(-1),
    FAILED(0),
    EXPANDED(1);

    fun getVal(): Int = v
}
