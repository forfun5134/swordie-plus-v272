package net.swordie.ms.connection.packet

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.OutPacket

/** Something that owns actors (summons, and whatever else the client draws as one). */
interface ActorOwner {

    fun actorCreate(receiver: Char?): OutPacket

    fun carriedActorIds(): IntArray

    fun remoteActorIds(): IntArray
}
