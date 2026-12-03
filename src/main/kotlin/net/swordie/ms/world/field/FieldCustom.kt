package net.swordie.ms.world.field

import net.swordie.ms.connection.OutPacket

class FieldCustom {
    private var partyBonusExpRate: Int = 0
    private var bgm: String? = null
    private var bgFieldID: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getPartyBonusExpRate())
        outPacket.encodeString(getBgm())
        outPacket.encodeInt(getBgFieldID())
    }

    fun getPartyBonusExpRate(): Int = partyBonusExpRate

    fun setPartyBonusExpRate(partyBonusExpRate: Int) {
        this.partyBonusExpRate = partyBonusExpRate
    }

    fun getBgm(): String? = bgm

    fun setBgm(bgm: String?) {
        this.bgm = bgm
    }

    fun getBgFieldID(): Int = bgFieldID

    fun setBgFieldID(bgFieldID: Int) {
        this.bgFieldID = bgFieldID
    }
}
