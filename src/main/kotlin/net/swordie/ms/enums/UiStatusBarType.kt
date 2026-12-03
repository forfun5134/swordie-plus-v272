package net.swordie.ms.enums

/**
 * The modes of UI_STATUS_BAR_PACKET (272 client 0x1451868e0).
 */
enum class UiStatusBarType(private val v: Int) {

    SkillCooltimeReset(0);

    fun getVal(): Int = v
}
