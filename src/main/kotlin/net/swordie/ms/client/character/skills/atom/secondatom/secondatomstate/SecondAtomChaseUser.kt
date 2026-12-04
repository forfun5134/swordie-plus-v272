package net.swordie.ms.client.character.skills.atom.secondatom.secondatomstate

import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket

/**
 * Created on 16/06/2021.
 *
 * @author Asura
 */
class SecondAtomChaseUser : ISecondAtomState {

    override fun encode(sa: SecondAtom, outPacket: OutPacket) {
        outPacket.encodeInt(0) // Find use
        outPacket.encodeInt(0) // Find use
    }

    override fun decode(sa: SecondAtom, inPacket: InPacket) {
        inPacket.decodeInt() // Find use
        inPacket.decodeInt() // Find use
    }
}
