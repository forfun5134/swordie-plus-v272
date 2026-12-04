package net.swordie.ms.client.character.skills.info

import net.swordie.ms.life.mob.Mob
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect

@Suppress("PropertyName")
class MobAttackInfo {
    @JvmField var mobId: Int = 0
    @JvmField var hitAction: Int = 0
    @JvmField var left: Byte = 0
    @JvmField var idk3: Byte = 0
    @JvmField var foreAction: Byte = 0
    @JvmField var frameIdx: Byte = 0
    @JvmField var calcDamageStatIndex: Byte = 0
    @JvmField var hitX: Short = 0
    @JvmField var hitY: Short = 0
    @JvmField var oldPosX: Short = 0
    @JvmField var oldPosY: Short = 0
    @JvmField var hpPerc: Short = 0
    @JvmField var damages: LongArray? = null

    // could combine damage/crits into a list of tuples, but this looks better imo
    @JvmField var crits: BooleanArray = BooleanArray(15)
    @JvmField var mobUpDownYRange: Int = 0
    @JvmField var type: Byte = 0
    @JvmField var currentAnimationName: String? = null
    @JvmField var animationDeltaL: Int = 0
    @JvmField var hitPartRunTimes: Array<String>? = null
    @JvmField var templateID: Int = 0
    @JvmField var idk6: Short = 0
    @JvmField var isResWarriorLiftPress: Boolean = false
    @JvmField var pos1: Position? = null
    @JvmField var pos2: Position? = null
    @JvmField var rect: Rect? = null
    @JvmField var idkInt: Int = 0
    @JvmField var byteIdk1: Byte = 0
    @JvmField var boolIdk1: Byte = 0
    @JvmField var boolIdk2: Byte = 0
    @JvmField var byteIdk4: Byte = 0
    @JvmField var byteIdk5: Byte = 0
    @JvmField var psychicLockInfo1: Int = 0
    @JvmField var psychicLockInfo2: Int = 0
    @JvmField var rocketRushInfo: Byte = 0
    @JvmField var forceActionAndLeft: Int = 0
    @JvmField var calcDamageStatIndexAndDoomed: Byte = 0
    @JvmField var hitPartRunTimesSize: Int = 0
    @JvmField var magicInfo: Short = 0
    @JvmField var hitDelay: Short = 0
    @JvmField var unkStr: String? = null
    @JvmField var idk7: Int = 0
    @JvmField var packetMakerUnk1: Byte = 0
    @JvmField var packetMakerRect: Rect? = null
    @JvmField var idk8: Int = 0

    // only used for damage calc (prevents having to search for a mob twice)
    @JvmField var mob: Mob? = null
    @JvmField var unk214: Byte = 0
    @JvmField var mobDies: Boolean = false

    // total damage on mob
    @JvmField var totalDamage: Long = 0

    // dealt without a damage line (High Mountain's Mitra skills take a normal monster's HP)
    @JvmField var fixedDamage: Long = 0
    @JvmField var isBoss: Boolean = false

    fun deepCopy(): MobAttackInfo {
        val mai = MobAttackInfo()
        mai.mobId = mobId
        mai.hitAction = hitAction
        mai.left = left
        mai.idk3 = idk3
        mai.forceActionAndLeft = forceActionAndLeft
        mai.frameIdx = frameIdx
        mai.calcDamageStatIndex = calcDamageStatIndex
        mai.hitX = hitX
        mai.hitY = hitY
        mai.oldPosX = oldPosX
        mai.oldPosY = oldPosY
        mai.hpPerc = hpPerc
        // Upstream dereferences damages.length unconditionally, so a null damages throws here rather than
        // producing an empty array. Kept as it was.
        val src = damages!!
        mai.damages = LongArray(src.size)
        if (src.isNotEmpty()) {
            System.arraycopy(src, 0, mai.damages, 0, src.size)
        }
        mai.mobUpDownYRange = mobUpDownYRange
        mai.animationDeltaL = animationDeltaL
        // Upstream copies into mai.hitPartRunTimes without ever allocating it, so for a length above 0 this throws and
        // for a null or empty source it leaves the field null. Kept as it was rather than quietly fixed.
        val hprt = hitPartRunTimes
        if (hprt != null && hprt.isNotEmpty()) {
            System.arraycopy(hprt, 0, mai.hitPartRunTimes!!, 0, hprt.size)
        }
        mai.templateID = templateID
        mai.idk6 = idk6
        mai.isResWarriorLiftPress = isResWarriorLiftPress
        mai.pos1 = if (pos1 != null) pos1!!.deepCopy() else null
        mai.pos2 = if (pos2 != null) pos2!!.deepCopy() else null
        mai.rect = if (rect != null) rect!!.deepCopy() else null
        mai.idkInt = idkInt
        mai.byteIdk1 = byteIdk1
        mai.boolIdk1 = boolIdk1
        mai.boolIdk2 = boolIdk2
        mai.byteIdk4 = byteIdk4
        mai.byteIdk5 = byteIdk5
        mai.psychicLockInfo1 = psychicLockInfo1
        mai.psychicLockInfo2 = psychicLockInfo2
        mai.rocketRushInfo = rocketRushInfo
        mai.mobDies = mobDies
        mai.totalDamage = totalDamage
        mai.fixedDamage = fixedDamage
        return mai
    }
}
