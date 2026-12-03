package net.swordie.ms.connection.packet.beauty

private const val BEAUTY_NAMESPACE = "class GMS::BeautyAlbum::InterClientGame::"
private const val HASH_A = 63689
private const val HASH_B = 378551

private fun rsHash(s: String): Int {
    var h = 0
    var a = HASH_A
    for (i in s.indices) {
        h = h * a + s[i].code.toByte()
        a *= HASH_B
    }
    return h
}

/**
 * The Beauty Album messages (In USER_BEAUTY_DATA_REQUEST, Out USER_BEAUTY_DATA_RESULT). Each starts with an int key:
 * the RS hash of the message's MSVC type name ("class GMS::BeautyAlbum::InterClientGame::RefreshResponse" etc.).
 */
enum class BeautyAlbumMessage {
    RefreshRequest,
    ChangeRequest,
    DeleteRequest,
    SaveRequest,
    RefreshResponse,
    ChangeResponse,
    SaveResponse,
    ExtendResponse;

    val key: Int = rsHash(BEAUTY_NAMESPACE + name)

    companion object {
        /** @return the message with this key, or null */
        @JvmStatic
        fun getByKey(key: Int): BeautyAlbumMessage? = entries.firstOrNull { it.key == key }
    }
}
