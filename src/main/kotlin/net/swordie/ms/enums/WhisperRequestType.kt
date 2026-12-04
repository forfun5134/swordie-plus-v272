package net.swordie.ms.enums

/**
 * The first byte of an In WHISPER / ITEM_LINKED_WHISPER request.
 */
enum class WhisperRequestType(private val v: Int) {

    Find(5), // the /find command
    Whisper(6),
    Unk68(68); // nothing is done for it

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): WhisperRequestType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
