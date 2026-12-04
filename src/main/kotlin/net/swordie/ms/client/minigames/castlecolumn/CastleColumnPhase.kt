package net.swordie.ms.client.minigames.castlecolumn

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

/**
 * Created on 01/07/2021.
 *
 * @author Asura
 */
class CastleColumnPhase(
    private var blockReq: Int,
    private var speed: Int,
    private var perfectThreshold: Int,
    private var unk1: Int,
    private var unk2: Int,
    private var unk3: Int,
    private var unk4: Int,
    private var unk5: Int,
) : Encodable {

    fun getBlockReq(): Int = blockReq

    fun setBlockReq(blockReq: Int) {
        this.blockReq = blockReq
    }

    fun getSpeed(): Int = speed

    fun setSpeed(speed: Int) {
        this.speed = speed
    }

    fun getPerfectThreshold(): Int = perfectThreshold

    fun setPerfectThreshold(perfectThreshold: Int) {
        this.perfectThreshold = perfectThreshold
    }

    fun getUnk1(): Int = unk1

    fun setUnk1(unk1: Int) {
        this.unk1 = unk1
    }

    fun getUnk2(): Int = unk2

    fun setUnk2(unk2: Int) {
        this.unk2 = unk2
    }

    fun getUnk3(): Int = unk3

    fun setUnk3(unk3: Int) {
        this.unk3 = unk3
    }

    fun getUnk4(): Int = unk4

    fun setUnk4(unk4: Int) {
        this.unk4 = unk4
    }

    fun getUnk5(): Int = unk5

    fun setUnk5(unk5: Int) {
        this.unk5 = unk5
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getBlockReq())
        outPacket.encodeInt(getSpeed())
        outPacket.encodeInt(getPerfectThreshold())
        outPacket.encodeInt(getUnk1())
        outPacket.encodeInt(getUnk2())
        outPacket.encodeInt(getUnk3())
        outPacket.encodeInt(getUnk4())
        outPacket.encodeInt(getUnk5())
    }

    companion object {
        // The Java original filled this with a double-brace anonymous subclass of ArrayList.
        @JvmField
        val neoCastleColumnPhases: List<CastleColumnPhase> = ArrayList(listOf(
            CastleColumnPhase(0, 0, 0, 0, 0, 0, 0, 0),
            CastleColumnPhase(1, 180, 5, 3, 5, 0, 200, 200),
            CastleColumnPhase(11, 200, 5, 3, 5, 10, 275, 200),
            CastleColumnPhase(21, 225, 5, 3, 5, 10, 300, 200),
            CastleColumnPhase(31, 250, 3, 4, 5, 15, 320, 200),
            CastleColumnPhase(41, 275, 3, 4, 5, 15, 340, 225),
            CastleColumnPhase(51, 300, 3, 5, 6, 20, 360, 250),
            CastleColumnPhase(61, 320, 3, 5, 6, 20, 380, 270),
            CastleColumnPhase(71, 340, 2, 5, 6, 20, 400, 300),
            CastleColumnPhase(81, 360, 2, 6, 8, 20, 400, 320),
            CastleColumnPhase(91, 380, 2, 6, 8, 20, 400, 340),
            CastleColumnPhase(101, 400, 2, 8, 10, 20, 400, 340),
        ))
    }
}
