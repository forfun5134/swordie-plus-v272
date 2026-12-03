package net.swordie.ms.loaders.containerclasses

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * Created on 23/05/2021.
 *
 * @author Asura
 */
class VoyageInfo {

    private var voyageId: Int = 0

    private var title: String? = null

    private var unlockCoinCost: Int = 0

    private var sailingReq: MutableMap<Int, Int> = HashMap()

    private var energyCost: Int = 0

    private var timeSec: Int = 0

    private var mobList: MutableList<Int> = ArrayList()

    private var timeAdv: MutableMap<Int, Int> = HashMap()

    private var itemAdv: MutableMap<Int, Int> = HashMap()

    fun setVoyageId(voyageId: Int) {
        this.voyageId = voyageId
    }

    fun setUnlockCoinCost(unlockCoinCost: Int) {
        this.unlockCoinCost = unlockCoinCost
    }

    fun setSailingReq(sailingReq: MutableMap<Int, Int>) {
        this.sailingReq = sailingReq
    }

    fun setEnergyCost(energyCost: Int) {
        this.energyCost = energyCost
    }

    fun setTimeSec(timeSec: Int) {
        this.timeSec = timeSec
    }

    fun setTitle(title: String?) {
        this.title = title
    }

    fun setMobList(mobList: MutableList<Int>) {
        this.mobList = mobList
    }

    fun setTimeAdv(timeAdv: MutableMap<Int, Int>) {
        this.timeAdv = timeAdv
    }

    fun setItemAdv(itemAdv: MutableMap<Int, Int>) {
        this.itemAdv = itemAdv
    }

    fun getVoyageId(): Int = voyageId

    fun getUnlockCoinCost(): Int = unlockCoinCost

    fun getSailingReq(): MutableMap<Int, Int> = sailingReq

    fun getEnergyCost(): Int = energyCost

    fun getTimeSec(): Int = timeSec

    fun getTitle(): String? = title

    fun getMobList(): MutableList<Int> = mobList

    fun getTimeAdv(): MutableMap<Int, Int> = timeAdv

    fun getItemAdv(): MutableMap<Int, Int> = itemAdv

    @Throws(IOException::class)
    fun write(dos: DataOutputStream) {
        dos.writeInt(getVoyageId())
        dos.writeUTF(getTitle())
        dos.writeInt(getUnlockCoinCost())

        // Sailing Requirements
        dos.writeInt(getSailingReq().size)
        for (entry in getSailingReq().entries) {
            dos.writeInt(entry.key)
            dos.writeInt(entry.value)
        }

        dos.writeInt(getEnergyCost())
        dos.writeInt(getTimeSec())

        // MobList
        dos.writeInt(getMobList().size)
        for (item in getMobList()) {
            dos.writeInt(item)
        }

        // TimeAdv
        dos.writeInt(getTimeAdv().size)
        for (entry in getTimeAdv().entries) {
            dos.writeInt(entry.key)
            dos.writeInt(entry.value)
        }

        // ItemAdv
        dos.writeInt(getItemAdv().size)
        for (entry in getItemAdv().entries) {
            dos.writeInt(entry.key)
            dos.writeInt(entry.value)
        }
    }

    companion object {
        @JvmStatic
        @Throws(IOException::class)
        fun read(dis: DataInputStream): VoyageInfo {
            val vi = VoyageInfo()
            vi.setVoyageId(dis.readInt())
            vi.setTitle(dis.readUTF())
            vi.setUnlockCoinCost(dis.readInt())

            // Sailing Req
            var size = dis.readInt()
            for (i in 0 until size) {
                vi.getSailingReq()[dis.readInt()] = dis.readInt()
            }

            vi.setEnergyCost(dis.readInt())
            vi.setTimeSec(dis.readInt())

            // MobList
            size = dis.readInt()
            for (i in 0 until size) {
                vi.getMobList().add(dis.readInt())
            }

            // TimeAdv
            size = dis.readInt()
            for (i in 0 until size) {
                vi.getTimeAdv()[dis.readInt()] = dis.readInt()
            }

            // ItemAdv
            size = dis.readInt()
            for (i in 0 until size) {
                vi.getItemAdv()[dis.readInt()] = dis.readInt()
            }

            return vi
        }
    }
}
