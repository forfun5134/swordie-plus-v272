package net.swordie.ms.world.field.obstacleatom

import net.swordie.ms.connection.OutPacket

/**
 * Created on 5/30/2018.
 */
class ObstacleRadianInfo {

    private var effect: Int = 0
    private var minRad: Int = 0 // guess
    private var maxRad: Int = 0 // guess
    private var startX: Int = 0
    private var height: Int = 0

    constructor()

    constructor(effect: Int, minRad: Int, maxRad: Int, startX: Int, height: Int) {
        this.effect = effect
        this.minRad = minRad
        this.maxRad = maxRad
        this.startX = startX
        this.height = height
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getEffect()) // origin mob TemplateId
        outPacket.encodeInt(getMinRad())
        outPacket.encodeInt(getMaxRad())
        outPacket.encodeInt(getStartX())
        outPacket.encodeInt(getHeight())
    }

    fun getEffect(): Int = effect

    fun setEffect(effect: Int) {
        this.effect = effect
    }

    fun getMinRad(): Int = minRad

    fun setMinRad(minRad: Int) {
        this.minRad = minRad
    }

    fun getMaxRad(): Int = maxRad

    fun setMaxRad(maxRad: Int) {
        this.maxRad = maxRad
    }

    fun getStartX(): Int = startX

    fun setStartX(startX: Int) {
        this.startX = startX
    }

    fun getHeight(): Int = height

    fun setHeight(height: Int) {
        this.height = height
    }
}
