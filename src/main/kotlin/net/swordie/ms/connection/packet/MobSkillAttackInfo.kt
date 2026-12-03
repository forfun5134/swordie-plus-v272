package net.swordie.ms.connection.packet

import net.swordie.ms.util.Position

/** The skill part of a mob's move: what it cast, on what, and the ball targets the client draws. */
class MobSkillAttackInfo {

    @JvmField
    var actionAndDirMask: Byte = 0

    @JvmField
    var action: Int = 0

    @JvmField
    var targetInfo: Long = 0

    @JvmField
    var skillID: Short = 0

    @JvmField
    var multiTargetForBalls: MutableList<Position> = ArrayList()

    @JvmField
    var randTimeForAreaAttacks: MutableList<Short> = ArrayList()

    @JvmField
    var idk1: Int = 0

    @JvmField
    var ints: IntArray? = null

    @JvmField
    var slv: Short = 0

    @JvmField
    var option: Int = 0

    @JvmField
    var idk2: Int = 0

    @JvmField
    var ints2: IntArray? = null

    @JvmField
    var teleportDone: Boolean = false
}
