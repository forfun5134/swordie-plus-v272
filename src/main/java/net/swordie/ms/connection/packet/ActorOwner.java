package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;

public interface ActorOwner {

    OutPacket actorCreate(Char receiver);

    int[] carriedActorIds();

    int[] remoteActorIds();
}
