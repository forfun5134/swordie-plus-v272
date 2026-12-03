package net.swordie.ms.client.guild.bbs

/** The guild board's request and result types. */
enum class GuildBBSType(private val v: Int) {
    Req_LoadPages(0),
    Req_CreateRecord(1),
    Req_DeleteRecord(2),
    Res_LoadPages(3),
    Req_LoadRecord(4),
    Req_CreateReply(5),
    Req_DeleteReply(6),
    Res_LoadRecord(7),
    Req_Upvote(8),
    Res_MaybeLoadUpvotes(9),

    // v271 board
    Req_LoadCategories(11), // sent when the window opens
    Res_Categories(12),
    Req_SetCategories(13),
    Req_Pin(15),
    Res_Pin(16);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByValue(`val`: Byte): GuildBBSType? = entries.firstOrNull { it.getVal() == `val`.toInt() }
    }
}
