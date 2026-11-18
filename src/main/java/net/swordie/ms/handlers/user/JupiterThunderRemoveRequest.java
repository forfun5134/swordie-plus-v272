package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;

/** JUPITER_THUNDER_REMOVE_REQUEST as the 272 client writes it (0x143207850): index, object id, owner id, skill id, mob object id (0 for none). */
public final class JupiterThunderRemoveRequest {

    public int index;
    public int objectId;
    public int ownerId;
    public int skillId;
    public int mobObjectId;

    private JupiterThunderRemoveRequest() {
    }

    public static JupiterThunderRemoveRequest decode(InPacket inPacket) {
        var request = new JupiterThunderRemoveRequest();
        request.index = inPacket.decodeInt();
        request.objectId = inPacket.decodeInt();
        request.ownerId = inPacket.decodeInt();
        request.skillId = inPacket.decodeInt();
        request.mobObjectId = inPacket.decodeInt();
        return request;
    }
}
