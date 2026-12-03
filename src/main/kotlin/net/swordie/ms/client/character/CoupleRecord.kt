package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket

/**
 * Created on 12/19/2017.
 */
class CoupleRecord {

    private var snToItemMap: MutableMap<Long, Int> = HashMap()

    private var pairCharacterId: Int = 0

    private var pairCharacterName: String? = null

    private var sn: Long = 0L

    private var pairSn: Long = 0L

    private var itemID: Int = 0

    fun setPairCharacterId(pairCharacterId: Int) {
        this.pairCharacterId = pairCharacterId
    }

    fun setPairCharacterName(pairCharacterName: String?) {
        this.pairCharacterName = pairCharacterName
    }

    fun setSn(sn: Long) {
        this.sn = sn
    }

    fun setPairSn(pairSn: Long) {
        this.pairSn = pairSn
    }

    fun setItemID(itemID: Int) {
        this.itemID = itemID
    }

    fun getPairCharacterId(): Int = pairCharacterId

    fun getPairCharacterName(): String? = pairCharacterName

    fun getSn(): Long = sn

    fun getPairSn(): Long = pairSn

    fun getItemID(): Int = itemID

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getPairCharacterId())
        outPacket.encodeString(getPairCharacterName()!!, 13)
        outPacket.encodeLong(getSn())
        outPacket.encodeLong(getPairSn())
    }

    fun encodeForRemote(outPacket: OutPacket) {
        outPacket.encodeInt(1) // there can be more of the following 3 things (combined)
        outPacket.encodeLong(getSn())
        outPacket.encodeLong(getPairSn())
        outPacket.encodeInt(getItemID())
    }
}
