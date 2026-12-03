package net.swordie.ms.enums

/**
 * The reason after a refused SET_USER_CUSTOM_TITLE (272 0x145f92540 picks the message by it).
 */
enum class CustomTitleFailReason(private val v: Int) {

    CannotBeUsed(1),
    FrameOnly(2),
    NotSetUp(3),
    SourceTitleExpired(4),
    Expired(5),
    TooSoon(6),
    WhileEquipped(7);

    fun getVal(): Int = v
}
