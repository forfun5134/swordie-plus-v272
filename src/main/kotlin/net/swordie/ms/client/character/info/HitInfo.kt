package net.swordie.ms.client.character.info

import net.swordie.ms.life.Life
import net.swordie.ms.life.mob.Mob
import net.swordie.ms.life.mob.skill.MobSkill
import net.swordie.ms.loaders.SkillData
import net.swordie.ms.util.Position
import net.swordie.ms.world.field.Field

/**
 * Created on 1/11/2018.
 *
 * Every field is @JvmField: the Java callers read them as fields (hitInfo.hpDamage and 80-odd others), never through
 * accessors, so a plain Kotlin `var` would not have matched.
 */
class HitInfo {
    @JvmField
    var hpDamage: Int = 0

    /** The damage the client reported (it decides on its own whether the hit killed), before the server's changes. */
    @JvmField
    var clientHpDamage: Int = -1
    @JvmField
    var templateID: Int = 0
    @JvmField
    var mobID: Int = 0
    @JvmField
    var mpDamage: Int = 0
    @JvmField
    var type: Int = -1
    @JvmField
    var blockSkillId: Int = 0
    @JvmField
    var otherUserID: Int = 0
    @JvmField
    var isCrit: Boolean = false
    @JvmField
    var action: Int = 0
    @JvmField
    var isGuard: Boolean = false
    @JvmField
    var hitAction: Int = 0

    // mask: 0x1 if true, 0x2 if custom skillID. Default is 33110000 (jaguar boost)
    @JvmField
    var specialEffectSkill: Int = 0
    @JvmField
    var reflectDamage: Int = 0
    @JvmField
    var userSkillID: Int = 0
    @JvmField
    var attackIdx: Byte = 0

    // attack id carried by a MobAttackObject hit
    @JvmField
    var mobAttackId: Int = -1
    @JvmField
    var obstacle: Short = 0
    @JvmField
    var elemAttr: Byte = 0

    @JvmField
    var damagedTime: Int = 0
    @JvmField
    var mobIdForMissCheck: Int = 0
    @JvmField
    var isLeft: Boolean = false
    @JvmField
    var reducedDamage: Int = 0
    @JvmField
    var reflect: Byte = 0
    @JvmField
    var guard: Byte = 0
    @JvmField
    var powerGuard: Boolean = false
    @JvmField
    var reflectMobID: Int = 0
    @JvmField
    var hitPos: Position? = null
    @JvmField
    var userHitPos: Position? = null
    @JvmField
    var stance: Byte = 0
    @JvmField
    var stanceSkillID: Int = 0
    @JvmField
    var cancelSkillID: Int = 0
    @JvmField
    var reductionSkillID: Int = 0
    @JvmField
    var mobAttackSkill: MobSkill? = null
    @JvmField
    var fixDamR: Int = 0

    /** The client marks a hit of fixed damage (a share of max HP, Mob.wz fixedBodyAttackDamageR): never reduced. */
    @JvmField
    var fixedDamage: Boolean = false

    override fun toString(): String {
        return "HitInfo{" +
                "hpDamage=" + hpDamage +
                ", templateID=" + templateID +
                ", mobID=" + mobID +
                ", attackIdx=" + attackIdx +
                ", mpDamage=" + mpDamage +
                ", type=" + type +
                ", blockSkillId=" + blockSkillId +
                ", otherUserID=" + otherUserID +
                ", isCrit=" + isCrit +
                ", action=" + action +
                ", isGuard=" + isGuard +
                ", hitAction=" + hitAction +
                ", specialEffectSkill=" + specialEffectSkill +
                ", reflectDamage=" + reflectDamage +
                ", userSkillID=" + userSkillID +
                '}'
    }

    fun setMobAttackSkill(field: Field) {
        if (mobID != 0 && (hpDamage > 0 || mpDamage > 0)) {
            val life: Life? = field.getLifeByObjectID(mobID)
            if (life is Mob) {
                val mob = life
                val mobInfo = mob.mobInfo
                var ms: MobSkill? = null
                if (attackIdx == (-1).toByte() && mobInfo.bodyDiseaseLevel > 0) {
                    val msi = SkillData.getMobSkillInfoByIdAndLevel(mobInfo.bodyDisease, mobInfo.bodyDiseaseLevel)
                    if (msi != null) {
                        ms = MobSkill()
                        ms.setDisease(mobInfo.bodyDisease)
                        ms.setLevel(mobInfo.bodyDiseaseLevel)
                    }
                } else {
                    ms = mob.getAttackById(if (mobAttackId >= 0) mobAttackId else attackIdx.toInt())
                }
                if (ms != null) {
                    fixDamR = ms.getFixDamR()
                }
                mobAttackSkill = ms
            }
        }
    }
}
