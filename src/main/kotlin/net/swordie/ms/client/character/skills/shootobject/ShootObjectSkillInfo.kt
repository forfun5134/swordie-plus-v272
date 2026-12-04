package net.swordie.ms.client.character.skills.shootobject

import net.swordie.ms.client.character.Char
import net.swordie.ms.life.Summon
import net.swordie.ms.util.Position

/**
 * Created on 14-9-2019.
 *
 * @author Asura
 */
class ShootObjectSkillInfo(private var chr: Char?) {
    private var summonOwner: Summon? = null
    private var skillId: Int = 0
    private var requestKey: Int = -1
    private var slv: Int = 0
    private var position: Position? = null
    private var action: Int = 0
    private var actionSpeed: Int = 0
    private var shootObjects: MutableList<ShootObject> = ArrayList()
    private var projectileItemId: Int = 0
    private var projectileItemPosition: Int = 0
    private var encodeExtra: Boolean = false

    @JvmField var extraEncodeInt1: Int = 0
    @JvmField var extraEncodeInt2: Int = 0
    @JvmField var extraEncodeInt3: Int = 0
    @JvmField var extraEncodeInt4: Int = 0
    @JvmField var extraEncodeInt5: Int = 0
    @JvmField var extraEncodeInt6: Int = 0
    @JvmField var extraEncodeByte: Byte = 0
    @JvmField var extraEncodeInt7: Int = 0
    @JvmField var extraEncodeByte2: Byte = 0
    @JvmField var extraEncodeLong1: Long = 0
    @JvmField var extraEncodeInt8: Int = 0
    @JvmField var extraEncodeInt9: Int = 0
    private var unknownByte: Byte = 0

    fun getSummonOwner(): Summon? = summonOwner

    fun setSummonOwner(summonOwner: Summon?) {
        this.summonOwner = summonOwner
    }

    fun getChr(): Char? = chr

    fun setChr(chr: Char?) {
        this.chr = chr
    }

    fun getSkillId(): Int = skillId

    fun setSkillId(skillId: Int) {
        this.skillId = skillId
    }

    fun getSlv(): Int = slv

    fun setSlv(slv: Int) {
        this.slv = slv
    }

    fun getPosition(): Position? = position

    fun setPosition(position: Position?) {
        this.position = position
    }

    fun getAction(): Int = action

    fun setAction(action: Int) {
        this.action = action
    }

    fun getActionSpeed(): Int = actionSpeed

    fun setActionSpeed(actionSpeed: Int) {
        this.actionSpeed = actionSpeed
    }

    fun getShootObjects(): MutableList<ShootObject> = shootObjects

    fun setShootObjects(shootObjects: MutableList<ShootObject>) {
        this.shootObjects = shootObjects
    }

    fun getProjectileItemId(): Int = projectileItemId

    fun setProjectileItemId(projectileItemId: Int) {
        this.projectileItemId = projectileItemId
    }

    fun getProjectileItemPosition(): Int = projectileItemPosition

    fun setProjectileItemPosition(projectileItemPosition: Int) {
        this.projectileItemPosition = projectileItemPosition
    }

    fun getUnknownByte(): Byte = unknownByte

    fun setUnknownByte(unknownByte: Byte) {
        this.unknownByte = unknownByte
    }

    /** the Java accessor name is kept: callers use isEncodeExtra() */
    fun isEncodeExtra(): Boolean = encodeExtra

    fun setEncodeExtra(encodeExtra: Boolean) {
        this.encodeExtra = encodeExtra
    }

    fun getRequestKey(): Int = requestKey

    fun setRequestKey(requestKey: Int) {
        this.requestKey = requestKey
    }
}
