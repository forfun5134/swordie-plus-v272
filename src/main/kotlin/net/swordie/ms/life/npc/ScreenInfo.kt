package net.swordie.ms.life.npc

import net.swordie.ms.connection.OutPacket

/**
 * Created on 2/19/2018.
 */
class ScreenInfo {
    private var type: Byte = 0
    private var value: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(getType())
        outPacket.encodeInt(getValue())
    }

    fun getType(): Byte = type

    fun setType(type: Byte) {
        this.type = type
    }

    fun getValue(): Int = value

    fun setValue(value: Int) {
        this.value = value
    }
}
