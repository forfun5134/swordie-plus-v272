package net.swordie.ms.loaders.containerclasses

import net.swordie.ms.util.container.Tuple
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class MobTransformInfo {
    private var transformCooltime: Int = 0
    private var transformHPTriggerOn: Int = 0
    private var transformHPTriggerOff: Int = 0
    private var linkHP: Boolean = false
    private var lastTransformTime: LocalDateTime? = null

    /** possible mobs to transform into */
    private var transformTargets: MutableList<Int> = ArrayList()

    private var transformSkills: MutableMap<Int, Tuple<Int, Int>> = HashMap()

    fun getTransformTargets(): MutableList<Int> = transformTargets

    fun setTransformTargets(transformTargets: MutableList<Int>) {
        this.transformTargets = transformTargets
    }

    fun getTransformCooltime(): Int = transformCooltime

    fun setTransformCooltime(transformCooltime: Int) {
        this.transformCooltime = transformCooltime
    }

    fun getTransformHPTriggerOn(): Int = transformHPTriggerOn

    fun setTransformHPTriggerOn(transformHPTriggerOn: Int) {
        this.transformHPTriggerOn = transformHPTriggerOn
    }

    fun getTransformHPTriggerOff(): Int = transformHPTriggerOff

    fun setTransformHPTriggerOff(transformHPTriggerOff: Int) {
        this.transformHPTriggerOff = transformHPTriggerOff
    }

    fun isLinkHP(): Boolean = linkHP

    fun setLinkHP(linkHP: Boolean) {
        this.linkHP = linkHP
    }

    fun getTransformSkills(): MutableMap<Int, Tuple<Int, Int>> = transformSkills

    fun setTransformSkills(transformSkills: MutableMap<Int, Tuple<Int, Int>>) {
        this.transformSkills = transformSkills
    }

    fun getLastTransformTime(): LocalDateTime? = lastTransformTime

    fun setLastTransformTime(lastTransformTime: LocalDateTime?) {
        this.lastTransformTime = lastTransformTime
    }

    /**
     * A mob that never transformed transforms at once; after that the HP band (strictly between off and on) gate it,
     * and the cooltime has to have fully elapsed since the last one.
     */
    fun canTransform(mobHPPerc: Double): Boolean {
        val last = lastTransformTime ?: return true
        return (ChronoUnit.SECONDS.between(last, LocalDateTime.now()) > transformCooltime
            && mobHPPerc > transformHPTriggerOff && mobHPPerc < transformHPTriggerOn)
    }
}
