package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class FieldSkillInfo {

    private var objName: String? = null
    private var objName2: String? = null
    private var angleMax: Int = 0
    private var angleMin: Int = 0
    private var attackDelay: Int = 0
    private var duration: Int = 0
    private var interval: Int = 0
    private var set: Int = 0
    private var rotation: Int = 0
    private var rect: Rect? = null
    private var position: Position? = null
    private var flip: Boolean = false
    private var z: Int = 0
    private var startX: Int = 0
    private var hitX: Int = 0
    private var yFromFieldTop: Int = 0

    fun getObjName(): String? = objName

    fun setObjName(objName: String?) {
        this.objName = objName
    }

    fun getObjName2(): String? = objName2

    fun setObjName2(objName2: String?) {
        this.objName2 = objName2
    }

    fun getAngleMax(): Int = angleMax

    fun setAngleMax(angleMax: Int) {
        this.angleMax = angleMax
    }

    fun getAngleMin(): Int = angleMin

    fun setAngleMin(angleMin: Int) {
        this.angleMin = angleMin
    }

    fun getAttackDelay(): Int = attackDelay

    fun setAttackDelay(attackDelay: Int) {
        this.attackDelay = attackDelay
    }

    fun getDuration(): Int = duration

    fun setDuration(duration: Int) {
        this.duration = duration
    }

    fun getInterval(): Int = interval

    fun setInterval(interval: Int) {
        this.interval = interval
    }

    fun getSet(): Int = set

    fun setSet(set: Int) {
        this.set = set
    }

    fun getRotation(): Int = rotation

    fun setRotation(rotation: Int) {
        this.rotation = rotation
    }

    fun getStartX(): Int = startX

    fun setStartX(startX: Int) {
        this.startX = startX
    }

    fun getHitX(): Int = hitX

    fun setHitX(hitX: Int) {
        this.hitX = hitX
    }

    /** The lowercase "y" is the original's: the field is yFromFieldTop, the accessor getyFromFieldTop. */
    fun getyFromFieldTop(): Int = yFromFieldTop

    fun setyFromFieldTop(yFromFieldTop: Int) {
        this.yFromFieldTop = yFromFieldTop
    }

    fun getRect(): Rect? = rect

    fun setRect(rect: Rect?) {
        this.rect = rect
    }

    fun getPosition(): Position? = position

    fun setPosition(position: Position?) {
        this.position = position
    }

    fun isFlip(): Boolean = flip

    fun setFlip(flip: Boolean) {
        this.flip = flip
    }

    fun getZ(): Int = z

    fun setZ(z: Int) {
        this.z = z
    }
}
