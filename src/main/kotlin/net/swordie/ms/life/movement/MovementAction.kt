package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life

/**
 * Created on 1/2/2018.
 */
class MovementAction(inPacket: InPacket, command: Byte) : MovementBase() {

    private val params = ShortArray(7)

    init {
        this.command = command
        if (command == 80.toByte() || command == 82.toByte()) { // v271 (v265 81/83): six shorts and a short-sized block, no tail
            for (i in params.indices) {
                params[i] = inPacket.decodeShort()
            }
        } else {
            if (command == 92.toByte()) { // v271 92 (v265 94): an int before the tail
                idk = inPacket.decodeInt()
            }
            moveAction = inPacket.decodeByte()
            elapse = inPacket.decodeShort()
            forcedStop = inPacket.decodeByte()
            tailByte = inPacket.decodeByte() // v271: a fifth tail byte (client 0x140dce130, element +0x74)
        }
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())
        if (getCommand() == 80.toByte() || getCommand() == 82.toByte()) {
            for (p in params) {
                outPacket.encodeShort(p)
            }
            return
        }
        if (getCommand() == 92.toByte()) {
            outPacket.encodeInt(getIdk())
        }
        outPacket.encodeByte(getMoveAction())
        outPacket.encodeShort(getElapse())
        outPacket.encodeByte(getForcedStop())
        outPacket.encodeByte(tailByte)
    }

    override fun applyTo(chr: Char) {
        chr.setMoveAction(moveAction)
    }

    override fun applyTo(life: Life) {
        life.setMoveAction(moveAction)
    }
}
