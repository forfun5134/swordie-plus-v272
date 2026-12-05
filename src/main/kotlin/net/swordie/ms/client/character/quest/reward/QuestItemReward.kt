package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.loaders.DatSerializable
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.util.FileTime
import java.io.IOException
import java.io.RandomAccessFile
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Created on 3/2/2018.
 *
 * Item reward from Quest.wz/Act.img/[id]/[0|1]/item/[n].
 *
 *  * `prop`: 0 = always given, > 0 = weighted random pick (only one of these is given),
 *    -1 = the player selects one of these in the reward window
 *  * `gender`: 0 = male, 1 = female, 2/absent = both
 *  * `job` / `jobEx`: job category bit masks the reward is limited to
 *  * `period`: expiration in minutes, `dateExpire`: fixed expiration (yyyyMMddHH)
 *  * `resignRemove`: removed again when the quest is forfeited
 */
class QuestItemReward : QuestReward {

    private var id: Int = 0
    private var quantity: Short = 0
    private var potentialGrade: String? = null
    private var status: Int = 0
    private var prop: Int = 0
    private var gender: Int = GENDER_BOTH
    private var job: Int = 0
    private var jobEx: Int = 0
    private var period: Int = 0
    private var dateExpire: String? = ""
    private var resignRemove: Boolean = false

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getQuantity(): Short = quantity

    fun setQuantity(quantity: Short) {
        this.quantity = quantity
    }

    override fun giveReward(chr: Char) {
        val item = ItemData.getItemDeepCopy(getId()) ?: return
        if (getQuantity() < 0) {
            chr.consumeItem(item.getItemId(), -getQuantity().toInt(), false)
        } else {
            if (!ItemConstants.isEquip(getId())) {
                item.setQuantity(Math.max(1, getQuantity().toInt()))
            }
            val expire = getExpireTime()
            if (expire != null) {
                item.setDateExpire(expire)
            }
            item.getInvType()?.let { chr.addItemToInventory(it, item, false, true) }
        }
    }

    /**
     * @return the expiration time of the item this reward gives, or null if it doesn't expire.
     */
    fun getExpireTime(): FileTime? {
        if (getPeriod() > 0) {
            return FileTime.fromDate(LocalDateTime.now().plusMinutes(getPeriod().toLong()))
        }
        if (getDateExpire().length == 10) {
            try {
                val date = LocalDateTime.parse(
                    getDateExpire() + "00",
                    DateTimeFormatter.ofPattern("yyyyMMddHHmm")
                )
                if (date.isBefore(LocalDateTime.now())) {
                    return null // an old event's fixed date (event quests that run again): no expiry
                }
                return FileTime.fromDate(date)
            } catch (ignored: DateTimeParseException) {
            }
        }
        return null
    }

    /**
     * Whether or not this reward applies to the given Char, based on its gender and job restrictions.
     */
    fun isEligible(chr: Char): Boolean {
        val g = getGender()
        val look = chr.getAvatarData()?.getAvatarLook()
        if ((g == 0 || g == 1) && look != null && look.getGender() != g) {
            return false
        }
        return isJobEligible(chr.getJob(), getJob(), getJobEx())
    }

    fun setPotentialGrade(potentialGrade: String?) {
        this.potentialGrade = potentialGrade
    }

    fun getPotentialGrade(): String = potentialGrade ?: ""

    fun setStatus(status: Int) {
        this.status = status
    }

    override fun getStatus(): Int = status

    fun setProp(prop: Int) {
        this.prop = prop
    }

    fun getProp(): Int = prop

    fun setGender(gender: Int) {
        this.gender = gender
    }

    fun getGender(): Int = gender

    fun getJob(): Int = job

    fun setJob(job: Int) {
        this.job = job
    }

    fun getJobEx(): Int = jobEx

    fun setJobEx(jobEx: Int) {
        this.jobEx = jobEx
    }

    fun getPeriod(): Int = period

    fun setPeriod(period: Int) {
        this.period = period
    }

    fun getDateExpire(): String = dateExpire ?: ""

    fun setDateExpire(dateExpire: String?) {
        this.dateExpire = dateExpire
    }

    fun isResignRemove(): Boolean = resignRemove

    fun setResignRemove(resignRemove: Boolean) {
        this.resignRemove = resignRemove
    }

    /**
     * @return true if this item is one of the rewards the player chooses from.
     */
    fun isSelectable(): Boolean = getProp() == -1

    /**
     * @return true if this item takes part in a weighted random draw.
     */
    fun isRandom(): Boolean = getProp() > 0

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getId())
        dos.writeShort(getQuantity().toInt())
        dos.writeUTF(getPotentialGrade())
        dos.writeInt(getStatus())
        dos.writeInt(getProp())
        dos.writeInt(getGender())
        dos.writeInt(getJob())
        dos.writeInt(getJobEx())
        dos.writeInt(getPeriod())
        dos.writeUTF(getDateExpire())
        dos.writeBoolean(isResignRemove())
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qir = QuestItemReward()
        qir.setId(dis.readInt())
        qir.setQuantity(dis.readShort())
        qir.setPotentialGrade(dis.readUTF())
        qir.setStatus(dis.readInt())
        qir.setProp(dis.readInt())
        qir.setGender(dis.readInt())
        qir.setJob(dis.readInt())
        qir.setJobEx(dis.readInt())
        qir.setPeriod(dis.readInt())
        qir.setDateExpire(dis.readUTF())
        qir.setResignRemove(dis.readBoolean())
        return qir
    }

    companion object {
        const val GENDER_BOTH: Int = 2

        // Bits of the "job" mask whose meaning is known (verified against the weapon rewards in Quest.wz)
        private const val JOB_BEGINNER = 0x1
        private const val JOB_WARRIOR = 0x2
        private const val JOB_MAGICIAN = 0x4
        private const val JOB_BOWMAN = 0x8
        private const val JOB_THIEF = 0x10
        private const val JOB_PIRATE = 0x20
        private const val JOB_NOBLESSE = 0x400
        private const val JOB_DAWN_WARRIOR = 0x800
        private const val JOB_BLAZE_WIZARD = 0x1000
        private const val JOB_WIND_ARCHER = 0x2000
        private const val JOB_NIGHT_WALKER = 0x4000
        private const val JOB_THUNDER_BREAKER = 0x8000
        private const val JOB_ARAN = 0x200000
        private const val JOB_EVAN = 0x400000
        private const val JOB_MERCEDES = 0x800000
        private const val JOB_PHANTOM = 0x1000000
        private const val KNOWN_JOB_BITS = JOB_BEGINNER or JOB_WARRIOR or JOB_MAGICIAN or JOB_BOWMAN or
            JOB_THIEF or JOB_PIRATE or JOB_NOBLESSE or JOB_DAWN_WARRIOR or JOB_BLAZE_WIZARD or
            JOB_WIND_ARCHER or JOB_NIGHT_WALKER or JOB_THUNDER_BREAKER or 0x20000 or 0x100000 or
            JOB_ARAN or JOB_EVAN or JOB_MERCEDES or JOB_PHANTOM

        /**
         * Checks the "job" bit mask of an Act.img item. Bits for job branches whose bit is known are checked strictly.
         * For branches whose bit isn't known (newer jobs), the item is only given if the mask contains bits outside the
         * known set (or a jobEx mask), so that items clearly meant for a single known branch aren't handed out to them.
         */
        @JvmStatic
        fun isJobEligible(charJob: Short, jobMask: Int, jobExMask: Int): Boolean {
            if (jobMask == 0 && jobExMask == 0) {
                return true
            }
            val bit = getJobBit(charJob)
            if (bit != 0) {
                return (jobMask and bit) != 0
            }
            return (jobMask and KNOWN_JOB_BITS.inv()) != 0 || jobExMask != 0
        }

        private fun getJobBit(job: Short): Int {
            if (job.toInt() == 0) {
                return JOB_BEGINNER
            }
            if (job.toInt() == 1000) {
                return JOB_NOBLESSE
            }
            val branch = job / 100
            return when (branch) {
                1 -> JOB_WARRIOR
                2 -> JOB_MAGICIAN
                3 -> JOB_BOWMAN // includes Pathfinder (301, 330-332)
                4 -> JOB_THIEF // includes Dual Blade (430-434)
                5 -> JOB_PIRATE // includes Cannoneer (501, 530-532) and Jett (508, 570-572)
                11 -> JOB_DAWN_WARRIOR
                12 -> JOB_BLAZE_WIZARD
                13 -> JOB_WIND_ARCHER
                14 -> JOB_NIGHT_WALKER
                15 -> JOB_THUNDER_BREAKER
                21 -> JOB_ARAN
                22 -> JOB_EVAN
                23 -> JOB_MERCEDES
                24 -> JOB_PHANTOM
                else -> 0
            }
        }
    }
}
