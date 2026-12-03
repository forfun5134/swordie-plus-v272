package net.swordie.ms.life.mob

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.Position

/**
 * Body of MOB_REQUEST_RESULT after the mob id (272 dispatcher 0x142340be0: 4 type, then the type's reader).
 */
class MobRequestResult private constructor(private val type: Type, position: Position?) {

    enum class Type(val `val`: Int) {
        /** 272 0x142347500: target user, move mode, destination, move direction. */
        MOVE_ORDER(0),

        /** 272 0x142347a50: answers a MOB_REQUEST attack: action, facing, the mob's position, next request number. */
        ATTACK(1),

        /** 272 0x142348550: answers a MOB_REQUEST skill use (sender 0x142346020). */
        SKILL_USE(2),

        /** 272 0x142349190: a used skill's move to a point of its positionList, at its skillAfter. */
        SKILL_MOVE(6),

        /** 272 0x142349f20: answers the client's report that the skill move arrived; the mob lands there. */
        SKILL_MOVE_END(22),
    }

    /**
     * Move mode of a move order: the reader turns the mob left for 1 (and 11, 12), right for 2 (and 13, 14); GMS
     * sends 0 when a walking boss stops (Lotus).
     */
    enum class MoveMode(val `val`: Int) {
        STOP(0),
        LEFT(1),
        RIGHT(2),
        ;

        companion object {
            @JvmStatic
            fun facing(left: Boolean): MoveMode = if (left) LEFT else RIGHT
        }
    }

    private var templateId: Int = 0
    private var targetCharId: Int = 0
    private var moveMode: MoveMode? = null
    private var skillIdx: Int = 0
    private var playAction: Boolean = false
    private var withEffect: Boolean = false
    private var position: Position = position ?: Position(0, 0)
    private var requestNo: Int = 0
    private var action: Int = 0
    private var left: Boolean = false
    private var skillId: Int = 0
    private var slv: Int = 0

    /** Move order to where the mob stands, keeping its facing (GMS sends it before each skill use answer). */
    fun getType(): Type = type

    fun encode(out: OutPacket) {
        out.encodeInt(type.`val`)
        when (type) {
            Type.MOVE_ORDER -> {
                out.encodeInt(templateId)
                out.encodeInt(targetCharId)
                out.encodeInt(0)
                out.encodeInt(moveMode!!.`val`)
                out.encodeInt(position.x)
                out.encodeInt(position.y)
                // facing for move modes 100-199 only (0x142347896)
                out.encodeByte(false)
                out.encodeInt(java.lang.Float.floatToIntBits(DEFAULT_DIRECTION_X))
                out.encodeInt(java.lang.Float.floatToIntBits(DEFAULT_DIRECTION_Y))
            }
            Type.SKILL_USE -> {
                out.encodeInt(skillIdx)
                out.encodeByte(playAction)
                out.encodeByte(withEffect)
                out.encodeInt(position.x)
                out.encodeInt(position.y)
                out.encodeInt(requestNo)
            }
            Type.ATTACK -> {
                out.encodeInt(action)
                out.encodeInt(if (left) 1 else 0)
                out.encodeLong(0)
                out.encodeInt(position.x)
                out.encodeInt(position.y)
                out.encodeInt(requestNo)
            }
            Type.SKILL_MOVE -> {
                out.encodeInt(requestNo)
                out.encodeInt(skillId)
                out.encodeInt(slv)
                out.encodeInt(position.x)
                out.encodeInt(position.y)
            }
            Type.SKILL_MOVE_END -> {
                out.encodeInt(action)
                out.encodeInt(position.x)
                out.encodeInt(position.y)
            }
        }
    }

    companion object {
        // the move direction the client starts with (two floats, 0x142347500 stores them at layer +0xff0)
        private const val DEFAULT_DIRECTION_X = 1f
        private const val DEFAULT_DIRECTION_Y = 0f

        /** Move order to where the mob stands, keeping its facing (GMS sends it before each skill use answer). */
        @JvmStatic
        fun moveOrder(templateId: Int, targetCharId: Int, moveMode: MoveMode?, position: Position?): MobRequestResult {
            val r = MobRequestResult(Type.MOVE_ORDER, position)
            r.templateId = templateId
            r.targetCharId = targetCharId
            r.moveMode = moveMode
            return r
        }

        /**
         * Skill use answer: skillIdx is the skill's index in the mob's skill list (the reader looks it up in the
         * template and starts that action's cooldown); position is set as the mob's; requestNo is the next number the
         * client puts in its skill requests (GMS: the request's number + 1). playAction plays the skill's action on
         * the client (0x143fd8ad0), withEffect also applies its level data there.
         */
        @JvmStatic
        fun skillUse(
            skillIdx: Int,
            playAction: Boolean,
            withEffect: Boolean,
            position: Position?,
            requestNo: Int,
        ): MobRequestResult {
            val r = MobRequestResult(Type.SKILL_USE, position)
            r.skillIdx = skillIdx
            r.playAction = playAction
            r.withEffect = withEffect
            r.requestNo = requestNo
            return r
        }

        /**
         * Attack answer: action is the client's mob action (13 + attack index); position is the mob's; requestNo is
         * the next number the client puts in its requests (GMS: the request's number + 1).
         */
        @JvmStatic
        fun attack(action: Int, left: Boolean, position: Position?, requestNo: Int): MobRequestResult {
            val r = MobRequestResult(Type.ATTACK, position)
            r.action = action
            r.left = left
            r.requestNo = requestNo
            return r
        }

        /** Skill move to target; requestNo is the next request number (the skill use answer's + 1). */
        @JvmStatic
        fun skillMove(requestNo: Int, skillId: Int, slv: Int, target: Position?): MobRequestResult {
            val r = MobRequestResult(Type.SKILL_MOVE, target)
            r.requestNo = requestNo
            r.skillId = skillId
            r.slv = slv
            return r
        }

        /** End of a skill move: the client sets the mob at position and plays action. */
        @JvmStatic
        fun skillMoveEnd(action: Int, position: Position?): MobRequestResult {
            val r = MobRequestResult(Type.SKILL_MOVE_END, position)
            r.action = action
            return r
        }
    }
}
