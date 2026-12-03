package net.swordie.ms.client.friend

import net.swordie.ms.connection.OutPacket

/**
 * Created on 3/18/2018.
 */
class FriendshipRingRecord {
    private var friendshipItemSN: Long = 0L
    private var friendshipPairItemSN: Long = 0L
    private var itemID: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(1) // can be more of the following 3 properties
        outPacket.encodeLong(getFriendshipItemSN())
        outPacket.encodeLong(getFriendshipPairItemSN())
        outPacket.encodeInt(getItemID())
    }

    fun getFriendshipItemSN(): Long = friendshipItemSN

    fun setFriendshipItemSN(friendshipItemSN: Long) {
        this.friendshipItemSN = friendshipItemSN
    }

    fun getFriendshipPairItemSN(): Long = friendshipPairItemSN

    fun setFriendshipPairItemSN(friendshipPairItemSN: Long) {
        this.friendshipPairItemSN = friendshipPairItemSN
    }

    fun getItemID(): Int = itemID

    fun setItemID(itemID: Int) {
        this.itemID = itemID
    }
}
