package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life
import net.swordie.ms.util.Position

/**
 * Created on 1/2/2018.
 * These classes + children/parents are basically the same as Mushy, credits to @MaxCloud.
 */
class MovementNormal(inPacket: InPacket, command: Byte) : MovementBase() {

    init {
        this.command = command
        if (command == 108.toByte()) {
            idk = inPacket.decodeInt() // v271 type 108: an int first, then the fields with the foot short
        }

        val x = inPacket.decodeShort()
        val y = inPacket.decodeShort()
        position = Position(x.toInt(), y.toInt())

        val xv = inPacket.decodeShort()
        val yv = inPacket.decodeShort()
        vPosition = Position(xv.toInt(), yv.toInt())

        fh = inPacket.decodeShort()

        if (command == 15.toByte() || command == 17.toByte() || command == 108.toByte()) {
            footStart = inPacket.decodeShort()
        }

        val xoffset = inPacket.decodeShort()
        val yoffset = inPacket.decodeShort()
        offset = Position(xoffset.toInt(), yoffset.toInt())
        attackAction = inPacket.decodeShort() // new 202


        moveAction = inPacket.decodeByte()
        elapse = inPacket.decodeShort()
        forcedStop = inPacket.decodeByte()
        tailByte = inPacket.decodeByte() // v271: a fifth tail byte (client 0x140dce130, element +0x74)
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getCommand())
        if (getCommand() == 108.toByte()) {
            outPacket.encodeInt(idk)
        }

        outPacket.encodePosition(getPosition())
        outPacket.encodePosition(getVPosition())
        outPacket.encodeShort(getFh())
        if (getCommand() == 15.toByte() || getCommand() == 17.toByte() || getCommand() == 108.toByte()) {
            outPacket.encodeShort(getFootStart())
        }
        outPacket.encodePosition(getOffset())
        outPacket.encodeShort(getAttackAction())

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
        life.setvPosition(getVPosition())
        life.setFh(getFh().toInt())
        life.setMoveAction(getMoveAction())
    }
}
