package net.swordie.webapi.protocol.result

class SkillChangeResult {

    @JvmField
    var changes: String? = null

    constructor()

    constructor(changes: String?) {
        this.changes = changes
    }
}
