package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.constants.QuestConstants
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 3/2/2018.
 */
class QuestStartJobRequirement : QuestStartRequirement {

    private var jobReq: MutableSet<Short> = HashSet()
    private var excluded: Boolean = false

    fun getJobReq(): MutableSet<Short> = jobReq

    fun setJobReq(jobReq: MutableSet<Short>) {
        this.jobReq = jobReq
    }

    fun addJobReq(job: Short) {
        getJobReq().add(job)
    }

    /** @return whether the listed jobs are the ones that can't take the quest (Quest.wz editByBlacklist) */
    fun isExcluded(): Boolean = excluded

    fun setExcluded(excluded: Boolean) {
        this.excluded = excluded
    }

    override fun hasRequirements(chr: Char): Boolean {
        if (excluded) {
            return !getJobReq().contains(chr.getJob())
        }
        // the 6th job quests (38601+) list each class's job id + 1: the character after its 5th job
        return getJobReq().contains(chr.getJob()) ||
            (getJobReq().contains((chr.getJob() + 1).toShort()) &&
                chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST))
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeShort(getJobReq().size)
        for (s in getJobReq()) {
            dos.writeShort(s.toInt())
        }
        dos.writeBoolean(excluded)
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qsjr = QuestStartJobRequirement()
        val size = dis.readShort().toInt()
        for (i in 0 until size) {
            qsjr.addJobReq(dis.readShort())
        }
        qsjr.setExcluded(dis.readBoolean())
        return qsjr
    }
}
