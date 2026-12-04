package net.swordie.ms.loaders.containerclasses

import net.swordie.ms.client.character.chair.CustomChairType
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Created on 13/07/2020.
 *
 * @author Asura
 */
class CustomChairInfo {

    private var chairType: CustomChairType? = null

    // Celeb Chair
    // Traits Chair
    private var trait: String = ""
    private var linkChair: MutableMap<Int, Int> = HashMap() // Unlock Lv -> Linked Chair

    // RollingHouseChair
    private var partsCount: Int = 0

    // HashTag Chair
    private var totalQrNum: Int = 0

    // Score Chair  ScaleAvatar Chair  Waste Chair  SaveTime Chair  TrickOrTreat Chair  RollingHouseChair
    private var questID: Int = -1
    private var questEx: String = ""

    // Waste Chair
    private var saveQrID: Int = -1

    fun getChairType(): CustomChairType? = chairType

    fun setChairType(chairType: CustomChairType?) {
        this.chairType = chairType
    }

    fun getTrait(): String = trait

    fun setTrait(trait: String) {
        this.trait = trait
    }

    fun getLinkChair(): MutableMap<Int, Int> = linkChair

    fun setLinkChair(linkChair: MutableMap<Int, Int>) {
        this.linkChair = linkChair
    }

    fun addLinkChair(lv: Int, linkChair: Int) {
        getLinkChair()[lv] = linkChair
    }

    fun getPartsCount(): Int = partsCount

    fun setPartsCount(partsCount: Int) {
        this.partsCount = partsCount
    }

    fun getTotalQrNum(): Int = totalQrNum

    fun setTotalQrNum(totalQrNum: Int) {
        this.totalQrNum = totalQrNum
    }

    fun getQuestID(): Int = questID

    fun setQuestID(questID: Int) {
        this.questID = questID
    }

    fun getQuestEx(): String = questEx

    fun setQuestEx(questEx: String) {
        this.questEx = questEx
    }

    fun getSaveQrID(): Int = saveQrID

    fun setSaveQrID(saveQrID: Int) {
        this.saveQrID = saveQrID
    }

    @Throws(IOException::class)
    fun write(raf: RandomAccessFile) {
        raf.writeInt(getChairType()!!.getVal())
        when (getChairType()) {
            // The Java let TraitsChair fall through into CelebChair; the two branches are merged here so the
            // shared link-chair block is written once, as before.
            CustomChairType.TraitsChair -> {
                raf.writeUTF(getTrait())
                writeLinkChairs(raf)
            }

            CustomChairType.CelebChair -> writeLinkChairs(raf)

            CustomChairType.SaveTimeChair, CustomChairType.TrickOrTreatChair -> {
                raf.writeInt(getQuestID())
            }

            CustomChairType.RollingHouseChair -> {
                raf.writeInt(getQuestID())
                raf.writeInt(getPartsCount())
            }

            CustomChairType.HashTagChair -> {
                raf.writeInt(getQuestID())
                raf.writeInt(getTotalQrNum())
            }

            CustomChairType.ScoreChair, CustomChairType.ScaleAvatarChair -> {
                raf.writeInt(getQuestID())
                raf.writeUTF(getQuestEx())
            }

            CustomChairType.WasteChair -> {
                raf.writeUTF(getQuestEx())
                raf.writeInt(getQuestID())
                raf.writeInt(getSaveQrID())
            }

            else -> {}
        }
    }

    @Throws(IOException::class)
    private fun writeLinkChairs(raf: RandomAccessFile) {
        raf.writeShort(getLinkChair().size)
        for ((key, value) in getLinkChair().entries) {
            raf.writeInt(key)
            raf.writeInt(value)
        }
    }

    companion object {

        @JvmStatic
        @Throws(IOException::class)
        fun load(raf: RandomAccessFile): CustomChairInfo {
            val cci = CustomChairInfo()
            cci.setChairType(CustomChairType.getByVal(raf.readInt()))

            when (cci.getChairType()) {
                // As in write(): the Java fell through from TraitsChair into CelebChair's link-chair loop.
                CustomChairType.TraitsChair -> {
                    cci.setTrait(raf.readUTF())
                    cci.readLinkChairs(raf)
                }

                CustomChairType.CelebChair -> cci.readLinkChairs(raf)

                CustomChairType.SaveTimeChair, CustomChairType.TrickOrTreatChair -> {
                    cci.setQuestID(raf.readInt())
                }

                CustomChairType.RollingHouseChair -> {
                    cci.setQuestID(raf.readInt())
                    cci.setPartsCount(raf.readInt())
                }

                CustomChairType.HashTagChair -> {
                    cci.setQuestID(raf.readInt())
                    cci.setTotalQrNum(raf.readInt())
                }

                CustomChairType.ScoreChair, CustomChairType.ScaleAvatarChair -> {
                    cci.setQuestID(raf.readInt())
                    cci.setQuestEx(raf.readUTF())
                }

                CustomChairType.WasteChair -> {
                    cci.setQuestEx(raf.readUTF())
                    cci.setQuestID(raf.readInt())
                    cci.setSaveQrID(raf.readInt())
                }

                else -> {}
            }

            return cci
        }
    }

    @Throws(IOException::class)
    private fun readLinkChairs(raf: RandomAccessFile) {
        val size = raf.readShort()
        for (i in 0 until size) {
            addLinkChair(raf.readInt(), raf.readInt())
        }
    }
}
