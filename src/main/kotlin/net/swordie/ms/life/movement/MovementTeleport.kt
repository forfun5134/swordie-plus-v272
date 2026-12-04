package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life

/**
 * Created on 1/2/2018.
 */
class MovementTeleport(inPacket: InPacket, command: Byte) : MovementBase() {

    init {
        this.command = command

        position = inPacket.decodePosition()

        fh = inPacket.decodeShort()

        idk = inPacket.decodeInt() // 218

        moveAction = inPacket.decodeByte()
        elapse = inPacket.decodeShort()
        forcedStop = inPacket.decodeByte()
        tailByte = inPacket.decodeByte() // v271: a fifth tail byte (client 0x140dce130, element +0x74)
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())

        outPacket.encodePosition(getPosition())
        outPacket.encodeShort(getFh())

        outPacket.encodeInt(idk)

        outPacket.encodeByte(getMoveAction())
        outPacket.encodeShort(getElapse())
        outPacket.encodeByte(getForcedStop())
        outPacket.encodeByte(tailByte)
    }

    override fun applyTo(chr: Char) {
        chr.setPosition(getPosition())
        chr.setFoothold(getFh())
        chr.setMoveAction(getMoveAction())
    }

    override fun applyTo(life: Life) {
        life.setPosition(getPosition())
        life.setFh(getFh().toInt())
        life.setMoveAction(getMoveAction())
    }
}
