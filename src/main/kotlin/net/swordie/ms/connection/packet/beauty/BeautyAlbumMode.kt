package net.swordie.ms.connection.packet.beauty

/** The modes of the v271 BEAUTY_ALBUM_RESULT (client 0x145b05db0). */
enum class BeautyAlbumMode(private val v: Int) {
    Album(1),
    Save(2),
    Delete(3),
    Change(4),
    SlotCount(5);

    fun getVal(): Int = v

    companion object {
        /** @return the mode with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): BeautyAlbumMode? = entries.firstOrNull { it.getVal() == `val` }
    }
}
