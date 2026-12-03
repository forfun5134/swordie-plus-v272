package net.swordie.ms.loaders.containerclasses

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * Created on 23/05/2021.
 *
 * @author Asura
 */
class VesselInfo {

    private var vesselId: Int = 0

    private var cost: Int = 0

    private var energy: Int = 0

    private var expTable: MutableMap<Int, Int> = HashMap()

    private var cargoTable: MutableMap<Int, Int> = HashMap()

    private var pad: Int = 0

    private var skillMap: MutableMap<Int, Boolean> = HashMap()

    fun setVesselId(vesselId: Int) {
        this.vesselId = vesselId
    }

    fun setCost(cost: Int) {
        this.cost = cost
    }

    fun setEnergy(energy: Int) {
        this.energy = energy
    }

    fun setExpTable(expTable: MutableMap<Int, Int>) {
        this.expTable = expTable
    }

    fun setCargoTable(cargoTable: MutableMap<Int, Int>) {
        this.cargoTable = cargoTable
    }

    fun setPad(pad: Int) {
        this.pad = pad
    }

    fun setSkillMap(skillMap: MutableMap<Int, Boolean>) {
        this.skillMap = skillMap
    }

    fun getVesselId(): Int = vesselId

    fun getCost(): Int = cost

    fun getEnergy(): Int = energy

    fun getExpTable(): MutableMap<Int, Int> = expTable

    fun getCargoTable(): MutableMap<Int, Int> = cargoTable

    fun getSkillMap(): MutableMap<Int, Boolean> = skillMap

    fun getPad(): Int = pad

    @Throws(IOException::class)
    fun write(dos: DataOutputStream) {
        dos.writeInt(getVesselId())
        dos.writeInt(getCost())
        dos.writeInt(getEnergy())

        // expTable
        dos.writeInt(getExpTable().size)
        for (entry in getExpTable().entries) {
            dos.writeInt(entry.key)
            dos.writeInt(entry.value)
        }

        // cargoTable
        dos.writeInt(getCargoTable().size)
        for (entry in getCargoTable().entries) {
            dos.writeInt(entry.key)
            dos.writeInt(entry.value)
        }

        dos.writeInt(getPad())

        // skillMap
        dos.writeInt(getSkillMap().size)
        for (entry in getSkillMap().entries) {
            dos.writeInt(entry.key)
            dos.writeBoolean(entry.value)
        }
    }

    companion object {
        @JvmStatic
        @Throws(IOException::class)
        fun read(dis: DataInputStream): VesselInfo {
            val vi = VesselInfo()
            vi.setVesselId(dis.readInt())
            vi.setCost(dis.readInt())
            vi.setEnergy(dis.readInt())

            // expTable
            var size = dis.readInt()
            for (i in 0 until size) {
                vi.getExpTable()[dis.readInt()] = dis.readInt()
            }

            // cargoTable
            size = dis.readInt()
            for (i in 0 until size) {
                vi.getCargoTable()[dis.readInt()] = dis.readInt()
            }

            vi.setPad(dis.readInt())

            // skillMap
            size = dis.readInt()
            for (i in 0 until size) {
                vi.getSkillMap()[dis.readInt()] = dis.readBoolean()
            }

            return vi
        }
    }
}
