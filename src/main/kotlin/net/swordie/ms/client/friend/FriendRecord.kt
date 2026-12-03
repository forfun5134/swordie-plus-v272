package net.swordie.ms.client.friend

import net.swordie.ms.connection.OutPacket

/**
 * Created on 12/19/2017.
 */
class FriendRecord {
    private var pairCharacterId: Int = 0
    private var pairCharacterName: String? = null
    private var sn: Long = 0L
    private var pairSn: Long = 0L
    private var friendItemId: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getPairCharacterId())
        outPacket.encodeString(getPairCharacterName()!!, 13)
        outPacket.encodeLong(getSn())
        outPacket.encodeLong(getPairSn())
        outPacket.encodeInt(getFriendItemId())
    }

    fun getPairCharacterId(): Int = pairCharacterId

    fun setPairCharacterId(pairCharacterId: Int) {
        this.pairCharacterId = pairCharacterId
    }

    fun getPairCharacterName(): String? = pairCharacterName

    fun setPairCharacterName(pairCharacterName: String?) {
        this.pairCharacterName = pairCharacterName
    }

    fun getSn(): Long = sn

    fun setSn(sn: Long) {
        this.sn = sn
    }

    fun getPairSn(): Long = pairSn

    fun setPairSn(pairSn: Long) {
        this.pairSn = pairSn
    }

    fun getFriendItemId(): Int = friendItemId

    fun setFriendItemId(friendItemId: Int) {
        this.friendItemId = friendItemId
    }
}
