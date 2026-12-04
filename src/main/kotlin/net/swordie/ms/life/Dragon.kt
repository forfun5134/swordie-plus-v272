package net.swordie.ms.life

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.DragonPool
import net.swordie.ms.enums.EnterType

class Dragon(templateId: Int) : Life(templateId) {

    var owner: Char? = null

    fun resetToPlayer() {
        position = owner!!.position.deepCopy()
        setMoveAction(4.toByte()) // default
    }

    override fun broadcastSpawnPacket(onlyChar: Char?, enterType: EnterType?) {
        if (onlyChar == null) {
            field.broadcastPacket(DragonPool.createDragon(this))
        } else {
            onlyChar.write(DragonPool.createDragon(this))
        }
    }

    override fun broadcastLeavePacket() {
        field.broadcastPacket(DragonPool.removeDragon(this))
    }
}
