package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life

/**
 * Created on 1/2/2018.
 */
class MovementStatChange(inPacket: InPacket, command: Byte) : MovementBase() {

    init {
        this.command = command
        this.stat = inPacket.decodeByte()
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())

        outPacket.encodeByte(getStat())
    }

    override fun applyTo(chr: Char) {
    }

    override fun applyTo(life: Life) {
    }
}
