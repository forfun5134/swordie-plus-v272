package net.swordie.ms.client.character.skills.atom.secondatom.secondatomstate

import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket

/**
 * Created on 16/06/2021.
 *
 * @author Asura
 */
interface ISecondAtomState {
    fun encode(sa: SecondAtom, outPacket: OutPacket)
    fun decode(sa: SecondAtom, inPacket: InPacket)
}
