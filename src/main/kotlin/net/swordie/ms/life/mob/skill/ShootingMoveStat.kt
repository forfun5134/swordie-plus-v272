package net.swordie.ms.life.mob.skill

import net.swordie.ms.connection.OutPacket

class ShootingMoveStat {
    private var movePattern: Int = 0
    private var moveRange: Int = 0
    private var bulletUpgrade: Int = 0
    private var moveSpeed: Int = 0
    private var moveAngle: Int = 0

    constructor(
        movePattern: Int,
        moveRange: Int,
        bulletUpgrade: Int,
        moveSpeed: Int,
        moveAngle: Int,
    ) {
        this.movePattern = movePattern
        this.moveRange = moveRange
        this.bulletUpgrade = bulletUpgrade
        this.moveSpeed = moveSpeed
        this.moveAngle = moveAngle
    }

    constructor()

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getMovePattern())
        outPacket.encodeInt(getMoveRange())
        outPacket.encodeInt(getBulletUpgrade())
        outPacket.encodeInt(getMoveSpeed())
        outPacket.encodeInt(getMoveAngle())
    }

    fun getMovePattern(): Int = movePattern

    fun setMovePattern(movePattern: Int) {
        this.movePattern = movePattern
    }

    fun getMoveRange(): Int = moveRange

    fun setMoveRange(moveRange: Int) {
        this.moveRange = moveRange
    }

    fun getBulletUpgrade(): Int = bulletUpgrade

    fun setBulletUpgrade(bulletUpgrade: Int) {
        this.bulletUpgrade = bulletUpgrade
    }

    fun getMoveSpeed(): Int = moveSpeed

    fun setMoveSpeed(moveSpeed: Int) {
        this.moveSpeed = moveSpeed
    }

    fun getMoveAngle(): Int = moveAngle

    fun setMoveAngle(moveAngle: Int) {
        this.moveAngle = moveAngle
    }
}
