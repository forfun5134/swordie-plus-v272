package net.swordie.ms.client.character.items

import net.swordie.ms.connection.OutPacket

/**
 * Created on 12/20/2017.
 */
class DressUpInfo {

    private var face: Int = 0
    private var hair: Int = 0
    private var clothe: Int = 0
    private var skin: Byte = 0
    private var mixBaseHairColor: Int = -1
    private var mixAddHairColor: Int = 0
    private var mixHairBaseProb: Int = 0

    fun getFace(): Int = face

    fun setFace(face: Int) {
        this.face = face
    }

    fun getHair(): Int = hair

    fun setHair(hair: Int) {
        this.hair = hair
    }

    fun getClothe(): Int = clothe

    fun setClothe(clothe: Int) {
        this.clothe = clothe
    }

    fun getSkin(): Byte = skin

    fun setSkin(skin: Byte) {
        this.skin = skin
    }

    fun getMixBaseHairColor(): Int = mixBaseHairColor

    fun setMixBaseHairColor(mixBaseHairColor: Int) {
        this.mixBaseHairColor = mixBaseHairColor
    }

    fun getMixAddHairColor(): Int = mixAddHairColor

    fun setMixAddHairColor(mixAddHairColor: Int) {
        this.mixAddHairColor = mixAddHairColor
    }

    fun getMixHairBaseProb(): Int = mixHairBaseProb

    fun setMixHairBaseProb(mixHairBaseProb: Int) {
        this.mixHairBaseProb = mixHairBaseProb
    }

    private var dressedUp: Boolean = false

    fun isDressedUp(): Boolean = dressedUp

    fun setDressedUp(dressedUp: Boolean) {
        this.dressedUp = dressedUp
    }

    /** GW_DressUpInfo (0x140652a00): 4 face, 4 hair, 4 clothe, 1 skin, 4 (+0x15), 1 dressed up (+0xd), 4 (+0x11) */
    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getFace())
        outPacket.encodeInt(getHair())
        outPacket.encodeInt(getClothe())
        outPacket.encodeByte(getSkin())
        outPacket.encodeInt(0)
        outPacket.encodeByte(isDressedUp()) // the client's dress-up switch writes the same field
        outPacket.encodeInt(0)
    }
}
