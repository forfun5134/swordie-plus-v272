package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object IdkBossFieldPacket {

    @JvmStatic
    fun idkBossPacket_1(types: List<Int>): OutPacket {
        val outPacket = OutPacket(OutHeader.IDK_BOSS_FIELD_212_1856)

        val size1 = 3
        val size2 = 5

        // list of commands
        for (type in types) {
            outPacket.encodeByte(type)
            when (type) {
                0 -> {
                }

                1 -> {
                    outPacket.encodeInt(100)
                    outPacket.encodeInt(200)
                    outPacket.encodeInt(300)
                    outPacket.encodeInt(400)
                    outPacket.encodeInt(500)

                    outPacket.encodeInt(size1)
                    for (i in 0 until size1) {
                        outPacket.encodeInt(600)
                        outPacket.encodeInt(size2)
                        for (j in 0 until size2) {
                            outPacket.encodeInt(700)
                            outPacket.encodeInt(800)
                            outPacket.encodeInt(900)
                        }
                    }
                }

                2 -> {
                    outPacket.encodeInt(100)
                    outPacket.encodeByte(true)
                    outPacket.encodeByte(true)
                    outPacket.encodeInt(200)
                    outPacket.encodeInt(300)
                    outPacket.encodeInt(400)
                    outPacket.encodeInt(500)
                    outPacket.encodeInt(600)
                    outPacket.encodeByte(true)
                }

                3 -> {
                    outPacket.encodeInt(100)
                    outPacket.encodeInt(200)
                    outPacket.encodeInt(300)
                }

                4 -> {
                    outPacket.encodeInt(100)
                    outPacket.encodeInt(200)
                    outPacket.encodeInt(size1)

                    for (i in 0 until size1) {
                        outPacket.encodeInt(i * 100)
                    }
                }
            }
        }
        outPacket.encodeByte(0)

        return outPacket
    }

    @JvmStatic
    fun idkBossPacket_2(): OutPacket {
        val outPacket = OutPacket(OutHeader.VERUS_HILLA_FIELD_212_1857)

        outPacket.encodeInt(1)
        outPacket.encodeInt(2)
        outPacket.encodeInt(3)

        return outPacket
    }

    @JvmStatic
    fun idkBossPacket_3(): OutPacket {
        val outPacket = OutPacket(OutHeader.VERUS_HILLA_FIELD_212_1858)

        outPacket.encodeInt(1)
        outPacket.encodeInt(2)

        return outPacket
    }
}
