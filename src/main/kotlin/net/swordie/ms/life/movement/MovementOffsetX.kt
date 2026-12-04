package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life
import net.swordie.ms.util.Position

/**
 * @author Sjonnie
 * Created on 8/27/2018.
 */
class MovementOffsetX(inPacket: InPacket, command: Byte) : MovementBase() {

    init {
        this.command = command

        val x = inPacket.decodeShort()
        val y = inPacket.decodeShort()
        position = Position(x.toInt(), y.toInt())

        val xv = inPacket.decodeShort()
        val yv = inPacket.decodeShort()
        vPosition = Position(xv.toInt(), yv.toInt())

        offset = Position(inPacket.decodeShort().toInt(), 0)

        moveAction = inPacket.decodeByte()
        elapse = inPacket.decodeShort()
        forcedStop = inPacket.decodeByte()
        tailByte = inPacket.decodeByte() // v271: a fifth tail byte (client 0x140dce130, element +0x74)
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())

        outPacket.encodePosition(getPosition())
        outPacket.encodePosition(getVPosition())

        outPacket.encodeShort(getOffset()!!.x)

        outPacket.encodeByte(getMoveAction())
        outPacket.encodeShort(getElapse())
        outPacket.encodeByte(getForcedStop())
        outPacket.encodeByte(tailByte)
    }

    override fun applyTo(chr: Char) {
        chr.setPosition(getPosition())
    }

    override fun applyTo(life: Life) {
        life.setPosition(getPosition())
        life.setvPosition(getVPosition())
    }
}
