package net.swordie.ms.client.character.skills.debuff

/** A skill's debuff: whether it leaves bosses alone, and how often it lands (out of 100). */
class DebuffInfo {

    @JvmField
    var ignoreBoss: Boolean = false // true -> Don't apply Debuff on Mob

    @JvmField
    var proc: Int = 100 // Proc rate

    constructor()

    constructor(ignoreBoss: Boolean, proc: Int) {
        this.ignoreBoss = ignoreBoss
        this.proc = proc
    }

    constructor(ignoreBoss: Boolean) {
        this.ignoreBoss = ignoreBoss
    }

    constructor(proc: Int) {
        this.proc = proc
    }
}
