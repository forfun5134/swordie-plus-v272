package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket

/**
 * Created on 12/19/2017.
 */
class MarriageRecord {

    private var marriageNo: Int = 0

    private var groomId: Int = 0

    private var brideId: Int = 0

    private var status: Short = 0

    private var groomItemId: Int = 0

    private var brideItemId: Int = 0

    private var groomName: String? = null

    private var bridgeName: String? = null

    fun setMarriageNo(marriageNo: Int) {
        this.marriageNo = marriageNo
    }

    fun setGroomId(groomId: Int) {
        this.groomId = groomId
    }

    fun setBrideId(brideId: Int) {
        this.brideId = brideId
    }

    fun setStatus(status: Short) {
        this.status = status
    }

    fun setGroomItemId(groomItemId: Int) {
        this.groomItemId = groomItemId
    }

    fun setBrideItemId(brideItemId: Int) {
        this.brideItemId = brideItemId
    }

    fun setGroomName(groomName: String?) {
        this.groomName = groomName
    }

    fun setBridgeName(bridgeName: String?) {
        this.bridgeName = bridgeName
    }

    fun getMarriageNo(): Int = marriageNo

    fun getGroomId(): Int = groomId

    fun getBrideId(): Int = brideId

    fun getStatus(): Short = status

    fun getGroomItemId(): Int = groomItemId

    fun getBrideItemId(): Int = brideItemId

    fun getGroomName(): String? = groomName

    fun getBridgeName(): String? = bridgeName

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getMarriageNo())
        outPacket.encodeInt(getGroomId())
        outPacket.encodeInt(getBrideId())
        outPacket.encodeShort(getStatus())
        outPacket.encodeInt(getGroomItemId())
        outPacket.encodeInt(getBrideItemId())
        outPacket.encodeString(getGroomName()!!, 13) // max length 13
        outPacket.encodeString(getBridgeName()!!, 13)
    }

    fun encodeForRemote(outPacket: OutPacket) {
        // TODO make it so this works for a single player (groom/bride should be turned around 50% of the time)
        outPacket.encodeInt(getGroomId())
        outPacket.encodeInt(getBrideId())
        outPacket.encodeInt(getGroomItemId())
    }
}
