package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 7/21/2018.
 */
enum class GroupMessageType(
) {

    Buddy,
    Party,
    Guild,
    Alliance,
    None4,
    None5,
    Expedition;


    companion object {
        @JvmStatic
        fun getByVal(value: Int): GroupMessageType? = if (value >= 0 && value < values().size) values()[value] else null
    }
}
