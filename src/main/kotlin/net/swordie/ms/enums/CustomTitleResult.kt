package net.swordie.ms.enums

/**
 * The int that closes SET_USER_CUSTOM_TITLE after the title record.
 */
enum class CustomTitleResult(private val v: Int) {

    Set(0),
    Refused(1);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): CustomTitleResult? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
