package net.swordie.ms.loaders.containerclasses

import net.swordie.ms.util.Rect

/**
 * Created on 4/21/2018.
 */
class ReactorInfo {

    private var id: Int = 0

    private var link: Int = 0

    private var level: Int = 0

    private var resetTime: Int = 0

    private var overlapHitTime: Int = 0

    private var actMark: Int = 0

    private var hitCount: Int = 0

    private var overlapHit: Int = 0

    private var quest: Int = 0

    private var info: String = ""

    private var name: String = ""

    private var viewName: String = ""

    private var action: String = ""

    private var notFatigue: Boolean = false

    private var dcMark: Boolean = false

    private var removeInFieldSet: Boolean = false

    private var activateByTouch: Boolean = false

    private var notHittable: Boolean = false

    private var rect: Rect? = null

    fun setId(id: Int) {
        this.id = id
    }

    fun setInfo(info: String) {
        this.info = info
    }

    fun setName(name: String) {
        this.name = name
    }

    fun setViewName(viewName: String) {
        this.viewName = viewName
    }

    fun setDcMark(dcMark: Boolean) {
        this.dcMark = dcMark
    }

    fun setLink(link: Int) {
        this.link = link
    }

    fun setActivateByTouch(activateByTouch: Boolean) {
        this.activateByTouch = activateByTouch
    }

    fun setRemoveInFieldSet(removeInFieldSet: Boolean) {
        this.removeInFieldSet = removeInFieldSet
    }

    fun setLevel(level: Int) {
        this.level = level
    }

    fun setNotFatigue(notFatigue: Boolean) {
        this.notFatigue = notFatigue
    }

    fun setResetTime(resetTime: Int) {
        this.resetTime = resetTime
    }

    fun setNotHittable(notHittable: Boolean) {
        this.notHittable = notHittable
    }

    fun setRect(rect: Rect?) {
        this.rect = rect
    }

    fun setActMark(actMark: Int) {
        this.actMark = actMark
    }

    fun setHitCount(hitCount: Int) {
        this.hitCount = hitCount
    }

    fun setOverlapHit(overlapHit: Int) {
        this.overlapHit = overlapHit
    }

    fun setOverlapHitTime(overlapHitTime: Int) {
        this.overlapHitTime = overlapHitTime
    }

    fun setQuest(quest: Int) {
        this.quest = quest
    }

    fun setAction(action: String) {
        this.action = action
    }

    fun getId(): Int = id

    fun getInfo(): String = info

    fun getName(): String = name

    fun getViewName(): String = viewName

    fun isDcMark(): Boolean = dcMark

    fun getLink(): Int = link

    fun isActivateByTouch(): Boolean = activateByTouch

    fun isRemoveInFieldSet(): Boolean = removeInFieldSet

    fun getLevel(): Int = level

    fun isNotFatigue(): Boolean = notFatigue

    fun getResetTime(): Int = resetTime

    fun isNotHittable(): Boolean = notHittable

    fun getRect(): Rect? = rect

    fun getActMark(): Int = actMark

    fun getHitCount(): Int = hitCount

    fun getOverlapHit(): Int = overlapHit

    fun getOverlapHitTime(): Int = overlapHitTime

    fun getQuest(): Int = quest

    fun getAction(): String = action

    override fun toString(): String = "ReactorInfo{id=$id}"
}
