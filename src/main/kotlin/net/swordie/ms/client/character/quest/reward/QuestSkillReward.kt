package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import net.swordie.ms.loaders.SkillData
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Skill reward from Quest.wz/Act.img/[id]/[0|1]/skill/[n]: teaches a skill (or raises its master level) when the
 * character's job is in the listed jobs. Existing levels are never lowered.
 */
class QuestSkillReward : QuestReward {

    private var status: Int = 0
    private var skillID: Int = 0
    private var skillLevel: Int = 0
    private var masterLevel: Int = 0
    private var onlyMasterLevel: Boolean = false
    private var jobs: MutableSet<Short> = HashSet()

    constructor()

    constructor(status: Int, skillID: Int, skillLevel: Int, masterLevel: Int, onlyMasterLevel: Boolean) {
        this.status = status
        this.skillID = skillID
        this.skillLevel = skillLevel
        this.masterLevel = masterLevel
        this.onlyMasterLevel = onlyMasterLevel
    }

    override fun getStatus(): Int = status

    fun getSkillID(): Int = skillID

    fun getSkillLevel(): Int = skillLevel

    fun getMasterLevel(): Int = masterLevel

    fun isOnlyMasterLevel(): Boolean = onlyMasterLevel

    fun getJobs(): MutableSet<Short> = jobs

    fun addJob(job: Short) {
        getJobs().add(job)
    }

    override fun giveReward(chr: Char) {
        if (!getJobs().isEmpty() && !getJobs().contains(chr.getJob())) {
            return
        }
        if (SkillData.getSkillDeepCopyById(getSkillID()) == null) {
            log.info("Quest skill reward {} is not in Skill.wz (GMS Act.img has it too); nothing to teach", getSkillID())
            return
        }
        val cur = chr.getSkill(getSkillID())
        val curLevel = if (cur == null) 0 else cur.currentLevel
        val curMaster = if (cur == null) 0 else cur.masterLevel
        val newLevel = if (isOnlyMasterLevel()) curLevel else Math.max(curLevel, getSkillLevel())
        val newMaster = Math.max(curMaster, getMasterLevel())
        if (newLevel == curLevel && newMaster == curMaster && cur != null) {
            return
        }
        chr.addSkill(getSkillID(), newLevel, newMaster)
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getStatus())
        dos.writeInt(getSkillID())
        dos.writeInt(getSkillLevel())
        dos.writeInt(getMasterLevel())
        dos.writeBoolean(isOnlyMasterLevel())
        dos.writeShort(getJobs().size)
        for (job in getJobs()) {
            dos.writeShort(job.toInt())
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qsr = QuestSkillReward(
            dis.readInt(), dis.readInt(), dis.readInt(), dis.readInt(),
            dis.readBoolean()
        )
        val size = dis.readShort().toInt()
        for (i in 0 until size) {
            qsr.addJob(dis.readShort())
        }
        return qsr
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
