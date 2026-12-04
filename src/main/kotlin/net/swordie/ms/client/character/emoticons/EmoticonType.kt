package net.swordie.ms.client.character.emoticons

/** The emoticon window's requests and results. */
enum class EmoticonType(private val v: Byte) {
    /** a group in a tab slot (272 0x1460a2a70: short slot, int group, emoticon list) */
    AddGroup(0),
    MoveEmoticonGroup(1),
    Unk2(2),
    Unk3(3),
    Unk4(4),

    /** Add to favourites tab */
    AddEmoticon(5),

    /** Remove from favourites tab */
    RemoveEmoticon(6),

    /** Move Emoticon around in favourites tab */
    MoveEmoticon(7),
    AddEmoticonShortcut(8),
    MoveEmoticonShortcut(9),
    RemoveEmoticonShortcut(10);

    fun getVal(): Byte = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): EmoticonType? = entries.firstOrNull { it.getVal() == `val`.toByte() }
    }
}
