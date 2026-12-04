package net.swordie.ms.life.pet

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.PetItem
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.UserLocal
import net.swordie.ms.enums.EnterType
import net.swordie.ms.life.Life
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.world.field.VanishPetFields

/**
 * Created on 12/20/2017.
 */
class Pet(templateId: Int, private val ownerID: Int) : Life(templateId) {

    private var idx: Int = 0
    private var name: String? = null
    private var petLockerSN: Long = 0
    private var hue: Int = -1
    private var giantRate: Short = 100
    private var transformed: Boolean = false
    private var reinforced: Boolean = false
    private var item: PetItem? = null
    private var nextHungerAt: Long = 0

    fun getActiveSkillCoolTime(): Int = 0

    fun getIdx(): Int = idx

    fun setIdx(idx: Int) {
        this.idx = idx
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(templateId)
        outPacket.encodeInt(0) // v271: new int after the template id (meaning unknown; the client's default is 0)
        outPacket.encodeString(name)
        outPacket.encodeLong(item!!.getId())
        outPacket.encodePosition(position)
        outPacket.encodeByte(getMoveAction())
        outPacket.encodeShort(fh.toShort())
        outPacket.encodeInt(hue)
        outPacket.encodeInt(templateId)
        outPacket.encodeShort(wonderGrade)
        outPacket.encodeInt(giantRate.toInt())
    }

    val wonderGrade: Short
        get() {
            val info = ItemData.getPetInfoByID(templateId)
            return if (info == null) 0 else info.wonderGrade
        }

    fun getName(): String? = name

    fun setName(name: String?) {
        this.name = name
    }

    fun getPetLockerSN(): Long = petLockerSN

    fun setPetLockerSN(petLockerSN: Long) {
        this.petLockerSN = petLockerSN
    }

    fun getHue(): Int = hue

    fun setHue(hue: Int) {
        this.hue = hue
    }

    fun getGiantRate(): Short = giantRate

    fun setGiantRate(giantRate: Short) {
        this.giantRate = giantRate
    }

    fun isTransformed(): Boolean = transformed

    fun setTransformed(transformed: Boolean) {
        this.transformed = transformed
    }

    fun isReinforced(): Boolean = reinforced

    fun setReinforced(reinforced: Boolean) {
        this.reinforced = reinforced
    }

    fun setItem(item: PetItem?) {
        this.item = item
    }

    fun getItem(): PetItem? = item

    /** When this pet next loses fullness (server time in ms), 0 when its timer has not started. */
    fun getNextHungerAt(): Long = nextHungerAt

    fun setNextHungerAt(nextHungerAt: Long) {
        this.nextHungerAt = nextHungerAt
    }

    override fun broadcastSpawnPacket(onlyChar: Char?, enterType: EnterType?) {
        if (VanishPetFields.vanishesPets(if (onlyChar != null) onlyChar.field else field)) {
            return
        }
        val f = field
        if (onlyChar == null && f != null) {
            f.broadcastPacket(UserLocal.petActivateChange(this, true, 0.toByte()))
        } else if (onlyChar != null) {
            onlyChar.write(UserLocal.petActivateChange(this, true, 0.toByte()))
        }
        // onlyChar and field are null, nothing to broadcast to
    }

    override fun broadcastLeavePacket() {
        val f = field
        if (f != null) {
            f.broadcastPacket(UserLocal.petActivateChange(this, false, 0.toByte()))
        }
    }

    fun getOwnerID(): Int = ownerID
}
