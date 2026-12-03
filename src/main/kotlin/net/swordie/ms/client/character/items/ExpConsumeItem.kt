package net.swordie.ms.client.character.items

import net.swordie.ms.connection.OutPacket

/**
 * Created on 12/14/2017.
 */
class ExpConsumeItem(itemId: Int, minLev: Int, maxLev: Int, remainingExp: Long) {

    private var itemId: Int = itemId
    private var minLev: Int = minLev
    private var maxLev: Int = maxLev
    private var remainingExp: Long = remainingExp

    fun getItemId(): Int = itemId

    fun setItemId(itemId: Int) {
        this.itemId = itemId
    }

    fun getMinLev(): Int = minLev

    fun setMinLev(minLev: Int) {
        this.minLev = minLev
    }

    fun getMaxLev(): Int = maxLev

    fun setMaxLev(maxLev: Int) {
        this.maxLev = maxLev
    }

    fun getRemainingExp(): Long = remainingExp

    fun setRemainingExp(remainingExp: Long) {
        this.remainingExp = remainingExp
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getItemId())
        outPacket.encodeInt(getMinLev())
        outPacket.encodeInt(getMaxLev())
        outPacket.encodeLong(getRemainingExp())
    }
}
