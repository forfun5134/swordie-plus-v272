package net.swordie.ms.enums

/**
 * Created on 3/19/2018.
 */
enum class AvatarModifiedMask(private val v: Byte) {

    AvatarLook(0x1),
    Speed(0x2),
    CarryItemEffect(0x4),
    SubAvatarLook(0x8);

    fun getVal(): Byte = v

    companion object {
        @JvmStatic
        fun getAvatarLookVal(): Byte = (AvatarLook.getVal() + SubAvatarLook.getVal()).toByte()
    }
}
