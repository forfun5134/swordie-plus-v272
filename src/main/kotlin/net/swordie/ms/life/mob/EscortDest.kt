package net.swordie.ms.life.mob

import net.swordie.ms.util.Position

/** One waypoint of an escort mob's route. */
class EscortDest(destPosX: Int, destPosY: Int, private val attr: Int, private val mass: Int, private val stopDuration: Int) {

    private val destPos: Position = Position(destPosX, destPosY)

    fun getDestPos(): Position = destPos

    fun getAttr(): Int = attr

    fun getMass(): Int = mass

    fun getStopDuration(): Int = stopDuration
}
