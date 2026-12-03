package net.swordie.ms.client.blacklist

/** The request types the client's blacklist handler reads. */
enum class BlackListRequest(private val v: Int) {
    BlackListUpdateRequest(0),
    BlackListInsertRequest(2),
    BlackListDeleteRequest(4);

    fun getVal(): Int = v

    companion object {
        /** @return the request with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): BlackListRequest? = entries.firstOrNull { it.getVal() == `val` }
    }
}
