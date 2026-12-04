package net.swordie.ms.client.character.skills.info

import net.swordie.ms.handlers.header.InHeader
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.life.Familiar
import net.swordie.ms.life.Summon
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect

@Suppress("PropertyName")
class AttackInfo {
    @JvmField var inHeader: InHeader? = null
    @JvmField var fieldKey: Byte = 0
    @JvmField var hits: Byte = 0
    @JvmField var mobCount: Int = 0
    @JvmField var skillId: Int = 0
    @JvmField var summonSpecialSkillId: Int = 0
    @JvmField var slv: Int = 0
    @JvmField var keyDown: Int = 0
    @JvmField var idk: Byte = 0
    @JvmField var left: Boolean = false
    @JvmField var attackAction: Short = 0
    @JvmField var attackActionType: Byte = 0
    @JvmField var idk0: Byte = 0
    @JvmField var attackSpeed: Byte = 0
    @JvmField var reduceCount: Byte = 0
    @JvmField var psdTargetPlus: Int = 0
    @JvmField var someId: Int = 0
    @JvmField var mobAttackInfo: MutableList<MobAttackInfo> = ArrayList()

    /** the screen attack's mobs without damage (In 278's first list); only an instance's onAttackTargets takes them in */
    @JvmField var screenTargets: MutableList<MobAttackInfo> = ArrayList()
    @JvmField var y: Int = 0
    @JvmField var x: Int = 0
    @JvmField var forcedY: Short = 0
    @JvmField var forcedX: Short = 0
    @JvmField var rcDstRight: Short = 0
    @JvmField var rectRight: Short = 0
    @JvmField var option: Int = 0
    @JvmField var mists: IntArray = IntArray(0)
    @JvmField var forcedYSh: Short = 0
    @JvmField var forcedXSh: Short = 0
    @JvmField var force: Byte = 0
    @JvmField var delay: Short = 0
    @JvmField var shortArr: ShortArray? = null
    @JvmField var addAttackProc: Byte = 0
    @JvmField var addAttackProcRemote: Byte = 0
    @JvmField var grenadeId: Int = 0
    @JvmField var zeroTag: Byte = 0
    @JvmField var bySummonedID: Int = 0
    @JvmField var ptTarget: Position = Position()
    @JvmField var finalAttackLastSkillID: Int = 0
    @JvmField var finalAttackByte: Byte = 0
    @JvmField var ignorePCounter: Boolean = false
    @JvmField var spiritCoreEnhance: Int = 0
    @JvmField var ptAttackRefPoint: Position = Position()
    @JvmField var chrPos: Position = Position()
    @JvmField var pos: Position = Position()
    @JvmField var fh: Byte = 0
    @JvmField var teleportLeft: Boolean = false
    @JvmField var teleportPt: Position = Position()
    @JvmField var Vx: Short = 0
    @JvmField var positions: MutableList<Position> = ArrayList()
    @JvmField var grenadePos: Position? = null
    @JvmField var rect: Rect? = null
    @JvmField var elemAttr: Int = 0
    @JvmField var areaPAD: Int = 0
    @JvmField var attackCount: Int = 0
    @JvmField var wt: Int = 0
    @JvmField var ar01Mad: Int = 0
    @JvmField var pos3: Position? = null
    @JvmField var summon: Summon? = null
    @JvmField var updateTime: Int = 0
    @JvmField var bulletID: Int = 0

    // last 9 bytes of the attack request
    @JvmField var clientTail: ByteArray? = null

    // the client attack writer's name, sent in the request
    @JvmField var writer: String? = null
    @JvmField var mobMove: Short = 0
    @JvmField var isJablin: Boolean = false
    @JvmField var bulletCount: Int = 0
    @JvmField var bodyRelMove: Position? = null
    @JvmField var keyDownRectMoveXY: Position? = null
    @JvmField var tick: Int = 0
    @JvmField var passiveSLV: Int = 0
    @JvmField var passiveSkillID: Int = 0
    @JvmField var someMask: Byte = 0
    @JvmField var buckShot: Byte = 0
    @JvmField var option3: Int = 0
    @JvmField var buckShotSkillID: Int = 0
    @JvmField var buckShotSlv: Int = 0
    @JvmField var showFixedDamage: Byte = 0
    @JvmField var dragon: Boolean = false
    @JvmField var dragonAttackStart: Byte = 0
    @JvmField var dragonAttackActionType: Byte = 0
    @JvmField var dragonAttackProgess: Byte = 0
    @JvmField var mastery: Byte = 0
    @JvmField var attackHeader: OutHeader? = null
    @JvmField var requestTime: Int = 0
    @JvmField var summonID: Int = 0
    @JvmField var boxAttack: Boolean = false
    @JvmField var shadowSpear1: Int = 0
    @JvmField var shadowSpear2: Int = 0
    @JvmField var idk1: Int = 0
    @JvmField var idk2: Int = 0
    @JvmField var idk3: Short = 0
    @JvmField var idk4: Short = 0
    @JvmField var idk5: Byte = 0
    @JvmField var byUnreliableMemory: Boolean = false
    @JvmField var isMimickedBy: Int = 0
    @JvmField var affectedAreaObjId: Int = 0
    @JvmField var idk205: Int = 0
    @JvmField var familiarId: Int = 0
    @JvmField var familiar: Familiar? = null
    @JvmField var shootObjId: Int = 0
    @JvmField var sui: SkillUseInfo? = null
    @JvmField var poolmakerEnabled: Boolean = false
    @JvmField var poolmakerCount: Int = 0

    // all damages over all mobs combined
    @JvmField var totalDamageDealt: Long = 0

    fun isReflectType(): Boolean {
        return attackHeader != OutHeader.SUMMONED_ATTACK && attackHeader != OutHeader.FAMILIAR_INFO
    }

    fun isNoCoolTimeHeaders(): Boolean {
        return attackHeader == OutHeader.SUMMONED_ATTACK ||
                inHeader == InHeader.USER_AREA_DOT_ATTACK ||
                inHeader == InHeader.USER_BODY_ATTACK
    }

    fun getMobIds(): List<Int> {
        if (mobAttackInfo.size == 0) {
            return ArrayList()
        }

        return mobAttackInfo.stream().map { mai -> mai.mobId }.collect(java.util.stream.Collectors.toList())
    }
}
