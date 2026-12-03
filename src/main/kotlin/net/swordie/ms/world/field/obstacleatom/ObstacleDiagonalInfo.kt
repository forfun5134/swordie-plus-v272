package net.swordie.ms.world.field.obstacleatom

import net.swordie.ms.connection.OutPacket

/**
 * Created on 5/30/2018.
 */
class ObstacleDiagonalInfo {
    private var effect: Int = 0
    private var minAngle: Int = 0 // guess
    private var maxAngle: Int = 0 // guess
    private var createDuration: Int = 0
    private var height: Int = 0

    constructor()

    constructor(effect: Int, minAngle: Int, maxAngle: Int, createDuration: Int, height: Int) {
        this.effect = effect
        this.minAngle = minAngle
        this.maxAngle = maxAngle
        this.createDuration = createDuration
        this.height = height
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getEffect())
        outPacket.encodeInt(getMinAngle())
        outPacket.encodeInt(getMaxAngle())
        outPacket.encodeInt(getCreateDuration())
        outPacket.encodeInt(getHeight())
    }

    fun getEffect(): Int = effect

    fun setEffect(effect: Int) {
        this.effect = effect
    }

    fun getMinAngle(): Int = minAngle

    fun setMinAngle(minAngle: Int) {
        this.minAngle = minAngle
    }

    fun getMaxAngle(): Int = maxAngle

    fun setMaxAngle(maxAngle: Int) {
        this.maxAngle = maxAngle
    }

    fun getCreateDuration(): Int = createDuration

    fun setCreateDuration(createDuration: Int) {
        this.createDuration = createDuration
    }

    fun getHeight(): Int = height

    fun setHeight(height: Int) {
        this.height = height
    }
}
