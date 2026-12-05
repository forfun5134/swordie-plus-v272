package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.Professions
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Skill requirement from Quest.wz/Check.img/[id]/[0|1]/skill/[n].
 *
 *  * `acquire` = 1: the skill must be in the skill list (learned, or unlocked at level 0 with a master level, like a
 *    Cygnus Knight's Noble Mind before "The Mind of a Knight"); absent/0: it must NOT be
 *  * `level` + `levelCondition` ("Match" / "or higher"): required skill level
 */
class QuestSkillRequirement : QuestStartRequirement {

    private var skillID: Int = 0
    private var acquire: Boolean = false
    private var level: Int = 0
    private var exactLevel: Boolean = false

    constructor()

    constructor(skillID: Int, acquire: Boolean, level: Int, exactLevel: Boolean) {
        this.skillID = skillID
        this.acquire = acquire
        this.level = level
        this.exactLevel = exactLevel
    }

    fun getSkillID(): Int = skillID

    fun isAcquire(): Boolean = acquire

    fun getLevel(): Int = level

    fun isExactLevel(): Boolean = exactLevel

    override fun hasRequirements(chr: Char): Boolean {
        val skill = chr.getSkill(getSkillID())
        val curLevel = if (Professions.isProfessionSkill(skillID)) chr.getMakingSkillLevel(skillID)
        else skill?.currentLevel ?: 0
        val masterLevel = skill?.masterLevel ?: 0
        if (!isAcquire() && getLevel() <= 0) {
            // must not have learned this skill
            return curLevel <= 0 && masterLevel <= 0
        }
        if (getLevel() > 0) {
            return if (isExactLevel()) curLevel == getLevel() else curLevel >= getLevel()
        }
        return curLevel > 0 || masterLevel > 0
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getSkillID())
        dos.writeBoolean(isAcquire())
        dos.writeInt(getLevel())
        dos.writeBoolean(isExactLevel())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable =
        QuestSkillRequirement(dis.readInt(), dis.readBoolean(), dis.readInt(), dis.readBoolean())
}
