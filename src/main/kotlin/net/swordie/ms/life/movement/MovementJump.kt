package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life
import net.swordie.ms.util.Position

/**
 * Created on 1/2/2018.
 */
class MovementJump(inPacket: InPacket, command: Byte) : MovementBase() {

    init {
        this.command = command

        val vx = inPacket.decodeShort()
        val vy = inPacket.decodeShort()
        setVPosition(Position(vx.toInt(), vy.toInt()))

        if (command == 21.toByte() || command == 22.toByte()) {
            footStart = inPacket.decodeShort()
        }

        if (command == 63.toByte()) { // two extra shorts: v271 63 (client 0x140dce130), v265 62, v232 60
            offset = Position(inPacket.decodeShort().toInt(), inPacket.decodeShort().toInt())
        }

        moveAction = inPacket.decodeByte()
        elapse = inPacket.decodeShort()
        forcedStop = inPacket.decodeByte()
        tailByte = inPacket.decodeByte() // v271: a fifth tail byte (client 0x140dce130, element +0x74)
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())

        outPacket.encodePosition(getVPosition())
        if (getCommand() == 21.toByte() || getCommand() == 22.toByte()) {
            outPacket.encodeShort(getFootStart())
        }
        if (getCommand() == 63.toByte()) {
            outPacket.encodePosition(getOffset())
        }

        outPacket.encodeByte(getMoveAction())
        outPacket.encodeShort(getElapse())
        outPacket.encodeByte(getForcedStop())
        outPacket.encodeByte(tailByte)
    }

    override fun applyTo(chr: Char) {
        chr.setPosition(getPosition())
        chr.setMoveAction(getMoveAction())
    }

    override fun applyTo(life: Life) {
        life.setPosition(getPosition())
        life.setMoveAction(getMoveAction())
    }
}
