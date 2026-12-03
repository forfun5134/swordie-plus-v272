package net.swordie.ms.world.field.obstacleatom

import net.swordie.ms.connection.OutPacket

/**
 * Created on 5/30/2018.
 */
class ObstacleInRowInfo {
    private var effect: Int = 0
    private var leftToRight: Boolean = false
    private var duration: Int = 0
    private var i: Int = 0
    private var startX: Int = 0
    private var endX: Int = 0

    constructor()

    constructor(
        effect: Int,
        leftToRight: Boolean,
        duration: Int,
        i: Int,
        startX: Int,
        endX: Int,
    ) {
        this.effect = effect
        this.leftToRight = leftToRight
        this.duration = duration
        this.i = i
        this.startX = startX
        this.endX = endX
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getEffect())
        outPacket.encodeByte(isLeftToRight())
        outPacket.encodeInt(getDuration())
        outPacket.encodeInt(getI())
        outPacket.encodeInt(getStartX())
        outPacket.encodeInt(getEndX())
    }

    fun getEffect(): Int = effect

    fun setEffect(effect: Int) {
        this.effect = effect
    }

    fun isLeftToRight(): Boolean = leftToRight

    fun setLeftToRight(leftToRight: Boolean) {
        this.leftToRight = leftToRight
    }

    fun getDuration(): Int = duration

    fun setDuration(duration: Int) {
        this.duration = duration
    }

    fun getI(): Int = i

    fun setI(i: Int) {
        this.i = i
    }

    fun getStartX(): Int = startX

    fun setStartX(startX: Int) {
        this.startX = startX
    }

    fun getEndX(): Int = endX

    fun setEndX(endX: Int) {
        this.endX = endX
    }
}
