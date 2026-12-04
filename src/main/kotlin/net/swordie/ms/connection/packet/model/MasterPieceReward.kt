package net.swordie.ms.connection.packet.model

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.MasterPieceFailReason

/**
 * What the open Masterpiece or Luna Crystal window gets back: the item it made, or why nothing was made.
 */
class MasterPieceReward private constructor(
    private val item: Item?,
    private val reason: MasterPieceFailReason?
) {

    fun isSuccess(): Boolean = item != null

    fun getItem(): Item? = item

    fun getReason(): MasterPieceFailReason? = reason

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(isSuccess())
        if (isSuccess()) {
            outPacket.encode(item!!)
        } else {
            outPacket.encodeInt(reason!!.getVal())
        }
    }

    companion object {
        @JvmStatic
        fun of(item: Item): MasterPieceReward = MasterPieceReward(item, null)

        @JvmStatic
        fun fail(reason: MasterPieceFailReason): MasterPieceReward = MasterPieceReward(null, reason)
    }
}
