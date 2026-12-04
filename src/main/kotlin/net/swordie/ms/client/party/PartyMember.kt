package net.swordie.ms.client.party

import net.swordie.ms.client.character.Char

/**
 * Created on 3/19/2018.
 */
class PartyMember {

    private var chr: Char? = null
    private var partyBossCharacterID: Int = 0
    private var townPortal: TownPortal? = null
    private var charID: Int = 0
    private var name: String? = null
    private var job: Short = 0
    private var subJob: Short = 0
    private var level: Int = 0
    private var channel: Int = 0
    private var fieldID: Int = 0

    // 4 + 13 + 4 + 4 + 4 + 4 + 4 + 4 + 4

    constructor(chr: Char?) {
        this.chr = chr
        updateInfoByChar(chr)
    }

    fun getCharID(): Int = charID

    fun setCharID(charID: Int) {
        this.charID = charID
    }

    fun getCharName(): String? = name

    fun getJob(): Short = job

    fun getSubSob(): Short = subJob

    fun getLevel(): Int = level

    fun isOnline(): Boolean = chr != null && chr!!.isOnline() && chr!!.user != null

    fun setChr(chr: Char?) {
        this.chr = chr
        updateInfoByChar(chr)
    }

    fun getChr(): Char? = chr

    fun getPartyBossCharacterID(): Int = partyBossCharacterID

    fun setPartyBossCharacterID(partyBossCharacterID: Int) {
        this.partyBossCharacterID = partyBossCharacterID
    }

    fun getChannel(): Int = channel

    fun getFieldID(): Int = fieldID

    fun getTownPortal(): TownPortal? = townPortal

    fun setTownPortal(townPortal: TownPortal?) {
        this.townPortal = townPortal
    }

    override fun hashCode(): Int = getCharID()

    override fun equals(obj: Any?): Boolean =
        obj is PartyMember && obj.getCharID() == getCharID()

    fun setName(name: String?) {
        this.name = name
    }

    fun setJob(job: Short) {
        this.job = job
    }

    fun setSubJob(subJob: Short) {
        this.subJob = subJob
    }

    fun setLevel(level: Int) {
        this.level = level
    }

    fun setChannel(channel: Int) {
        this.channel = channel
    }

    fun setFieldID(fieldID: Int) {
        this.fieldID = fieldID
    }

    fun updateInfoByChar(chr: Char?) {
        if (chr != null) {
            this.chr = chr
            setCharID(chr.id)
            setName(chr.name)
            setJob(chr.job)
            setSubJob(chr.subJob.toShort())
            setLevel(chr.level.toInt())
            setChannel(chr.channel)
            setFieldID(chr.fieldID)
        } else {
            setFieldID(0)
            setChannel(-2)
        }
    }
}
