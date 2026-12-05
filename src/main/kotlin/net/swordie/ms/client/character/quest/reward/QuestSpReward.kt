package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * SP reward from Quest.wz/Act.img/[id]/[0|1]/sp/[n]: grants SP for the current job when it is in the listed jobs.
 */
class QuestSpReward : QuestReward {

    private var status: Int = 0
    private var sp: Int = 0
    private var jobs: MutableSet<Short> = HashSet()

    constructor()

    constructor(status: Int, sp: Int) {
        this.status = status
        this.sp = sp
    }

    override fun getStatus(): Int = status

    fun getSp(): Int = sp

    fun getJobs(): MutableSet<Short> = jobs

    fun addJob(job: Short) {
        getJobs().add(job)
    }

    override fun giveReward(chr: Char) {
        if (getSp() <= 0 || (!getJobs().isEmpty() && !getJobs().contains(chr.getJob()))) {
            return
        }
        chr.addSpToJobByCurrentJob(getSp())
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getStatus())
        dos.writeInt(getSp())
        dos.writeShort(getJobs().size)
        for (job in getJobs()) {
            dos.writeShort(job.toInt())
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qsr = QuestSpReward(dis.readInt(), dis.readInt())
        val size = dis.readShort().toInt()
        for (i in 0 until size) {
            qsr.addJob(dis.readShort())
        }
        return qsr
    }
}
