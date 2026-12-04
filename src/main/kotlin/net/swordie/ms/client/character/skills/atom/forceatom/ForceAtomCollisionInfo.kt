package net.swordie.ms.client.character.skills.atom.forceatom

import net.swordie.ms.util.Position

/** One force atom hitting a mob, and the blade fall it can start. */
class ForceAtomCollisionInfo {

    @JvmField
    var skillId: Int = 0

    @JvmField
    var skillId2: Int = 0

    @JvmField
    var forceAtomKey: Int = 0

    @JvmField
    var unk: Byte = 0

    @JvmField
    var mobObjId: Int = 0

    @JvmField
    var createTime: Int = 0

    @JvmField
    var ownerId: Int = 0

    @JvmField
    var ownerId2: Int = 0

    @JvmField
    var unk2: Int = 0

    @JvmField
    var unk3: Int = 0

    @JvmField
    var position: Position? = null

    @JvmField
    var position2: Position? = null

    @JvmField
    var success: Boolean = false

    @JvmField
    var grimHarvestDurationExtension: Int = 0

    @JvmField
    var bladeFallSkillId: Int = 0

    @JvmField
    var bladeFallPosition: Position? = null

    @JvmField
    var bladeFallOption: Int = 0
}
