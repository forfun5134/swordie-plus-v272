package net.swordie.ms.client.character.skills.info

import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import java.util.ArrayList

/**
 * Created on 21-8-2019.
 *
 * @author Asura
 *
 * Every field is public in the Java and the call sites assign them directly, so they stay plain `var`s (Kotlin makes
 * those public properties with the same field names) instead of getter/setter pairs.
 */
class SkillUseInfo {
    // General
    @JvmField var skillID: Int = 0
    @JvmField var skillID2: Int = 0
    @JvmField var slv: Int = 0
    @JvmField var startingPosition: Position? = null
    @JvmField var position: Position? = null
    @JvmField var endingPosition: Position? = null
    @JvmField var targetPosition: Position? = null

    @JvmField var castPosition: Position? = null // v271 skill-use info type 26 (e.g. Lara: where she casts)

    @JvmField var isLeft: Boolean = false
    @JvmField var byUnreliableMemory: Boolean = false
    @JvmField var direction: Int = 0
    @JvmField var rushX: Int = 0
    @JvmField var rushY: Int = 0
    @JvmField var attackAction: Int = 0
    @JvmField var attackSpeed: Int = 0
    @JvmField var attackActionType: Int = 0
    @JvmField var mobIds: MutableList<Int> = ArrayList()
    @JvmField var positions: MutableList<Position> = ArrayList()
    @JvmField var summonSkillIds: MutableList<Int> = ArrayList()
    @JvmField var angle: Int = 0
    @JvmField var unk: Int = 0
    @JvmField var rect: Rect? = null
    @JvmField var targetMap: MutableMap<Int, Int>? = null // Used by Photon Ray
    @JvmField var multiAttackInfoSequenceCounter: Int = 0
    @JvmField var strikeWave: Int = 0
    @JvmField var nextStrikePosition: Position? = null
    @JvmField var nextStrikeScattered: Boolean = false
    @JvmField var phantomRiftBreaksRemaining: Int = 0 // Used by Rift Break
    @JvmField var lifeObjectId: Int = 0
    @JvmField var fieldId: Int = 0

    /** The mode a toggle had at logout when a login puts it back; 0 for a key cast. */
    @JvmField var keptMode: Int = 0

    // Dark Omen: the client's own bat animation handles (CUserLocal +0xb59c/+0xb5a0)
    @JvmField var effectIds: IntArray = IntArray(2)

    // Projectile
    @JvmField var projectileItemId: Int = 0

    // the bytes after the skill-use list; Spirit Chains: its chain's four points (8 floats) and the bound mob's id
    @JvmField var trailer: ByteArray? = null

    // Rock 'N Shock (Mechanic)
    @JvmField var rockNshockSize: Byte = 0
    @JvmField var rockNshockLifes: IntArray = IntArray(2) // used on last rockNshock, client encodes 2 previous rockNshocks planted in the Field.
}
