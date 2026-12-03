package net.swordie.ms.connection

/** Something that writes itself into an [OutPacket]. */
interface Encodable {
    fun encode(outPacket: OutPacket)
}
