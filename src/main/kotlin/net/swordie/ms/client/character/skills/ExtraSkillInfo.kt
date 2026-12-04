package net.swordie.ms.client.character.skills

import net.swordie.ms.client.character.Char
import net.swordie.ms.util.Position

/**
 * Created on 22/01/2021.
 *
 * @author Asura
 */
class ExtraSkillInfo {

    /**
     * Used for RegisterExtraSkill Packet.
     */
    @JvmField
    var extraSkillId: Int = 0
    @JvmField
    var position: Position? = null
    @JvmField
    var left: Boolean = false
    @JvmField
    var delay: Int = 0
    @JvmField
    var unk: Int = 0
    @JvmField
    var facingless: Boolean = false
    @JvmField
    var targetMobIds: List<Int> = emptyList()

    /** The skill's extraSkillInfo entry (Skill.wz) the client takes this one's delay from; -1 for none. */
    @JvmField
    var dataIndex: Int = -1

    /** The summon that performs this one (GMS: the vassal an Edict of Lethe commands); 0 for none. */
    @JvmField
    var summonObjectId: Int = 0
    @JvmField
    var wave: Int = 0

    /** GMS: the running number of the enhanced bat whose hit registers this one; 0 for the others. */
    @JvmField
    var sequence: Int = 0

    constructor()

    constructor(chr: Char, extraSkillId: Int) {
        this.extraSkillId = extraSkillId
        this.position = chr.position
    }

    constructor(extraSkillId: Int, position: Position?, left: Boolean, delay: Int, unk: Int) {
        this.extraSkillId = extraSkillId
        this.position = position
        this.left = left
        this.delay = delay
        this.unk = unk
    }

    fun bySummon(objectId: Int): ExtraSkillInfo {
        summonObjectId = objectId
        return this
    }

    fun withoutFacing(): ExtraSkillInfo {
        facingless = true
        return this
    }

    fun inWave(wave: Int): ExtraSkillInfo {
        this.wave = wave
        return this
    }

    fun withDataIndex(index: Int): ExtraSkillInfo {
        dataIndex = index
        return this
    }

    /** An extra skill the client aims at the given enemies. */
    fun withTargets(mobIds: List<Int>): ExtraSkillInfo {
        targetMobIds = mobIds
        return this
    }

    companion object {
        /** An extra skill the client places itself: no position, no facing. */
        @JvmStatic
        fun unplaced(extraSkillId: Int): ExtraSkillInfo {
            val info = ExtraSkillInfo(extraSkillId, Position(0, 0), false, 0, 1)
            info.facingless = true
            return info
        }
    }
}
