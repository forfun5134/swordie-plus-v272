package net.swordie.ms.enums

/**
 * Created on 27/06/2020.
 *
 * @author Asura
 */
enum class WhisperType(private val v: Int) {

    Find(9), // /find command
    SaveName(10), // Save name in the Whisper Window
    In(18), // Chr receives message from another
    Unk19(19),
    Unk34(34),
    Find_2(72),
    SaveName_2(138),
    Unk146(146);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): WhisperType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
