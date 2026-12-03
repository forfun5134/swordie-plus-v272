package net.swordie.ms.client.character

/** The last map a character left, for !back: only a channel map counts, an instance's map id can't be warped back to. */
object LastMap {

    @JvmStatic
    fun after(last: Int, fromId: Int, fromChannel: Boolean, toId: Int): Int {
        if (fromId <= 0 || fromId == toId || !fromChannel) {
            return last
        }
        return fromId
    }
}
