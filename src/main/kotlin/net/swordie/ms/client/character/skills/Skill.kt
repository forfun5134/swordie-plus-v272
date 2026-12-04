package net.swordie.ms.client.character.skills

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.connection.packet.WvsContext
import java.util.Objects

/**
 * Created on 12/20/2017.
 */
class Skill : TrackedObject() {

    private var id: Int = 0
    var skillId: Int = 0
    var rootId: Int = 0
    var maxLevel: Int = 0
    var currentLevel: Int = 0
        set(currentLevel) {
            field = Math.max(-1, currentLevel)
        }
    var masterLevel: Int = 0

    fun incCurrentLevel(toAdd: Int) {
        currentLevel = Math.max(0, currentLevel + toAdd)
    }

    override fun getId(): Long = id.toLong()

    override fun setId(id: Long) {
        setId(id.toInt())
    }

    fun setId(id: Int) {
        this.id = id
    }

    override fun toString(): String =
        "id = " + skillId + ", cur = " + currentLevel + ", master = " + masterLevel

    override fun getTransactionalHash(): Int =
        Objects.hash(skillId, rootId, maxLevel, currentLevel, masterLevel)

    fun updateToChar(chr: Char) {
        chr.write(WvsContext.changeSkillRecordResult(this))
    }
}
