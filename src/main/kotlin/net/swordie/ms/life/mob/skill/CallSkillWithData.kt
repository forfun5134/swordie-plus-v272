package net.swordie.ms.life.mob.skill

class CallSkillWithData {
    private var skill: Int = 0
    private var level: Int = 0
    private var delay: Int = 0

    constructor()

    constructor(skill: Int, level: Int, delay: Int) {
        this.skill = skill
        this.level = level
        this.delay = delay
    }

    fun getSkill(): Int = skill

    fun setSkill(skill: Int) {
        this.skill = skill
    }

    fun getLevel(): Int = level

    fun setLevel(level: Int) {
        this.level = level
    }

    fun getDelay(): Int = delay

    fun setDelay(delay: Int) {
        this.delay = delay
    }
}
