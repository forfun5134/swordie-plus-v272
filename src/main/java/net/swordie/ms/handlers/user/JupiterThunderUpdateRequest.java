package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;

/** JUPITER_THUNDER_UPDATE_REQUEST as the 272 client writes it (0x1432064b0): index, object id, owner id, skill id, state, then four ints of orb data (time, w, y, z). */
public final class JupiterThunderUpdateRequest {

    public int index;
    public int objectId;
    public int ownerId;
    public int skillId;
    public int state;
    public int curTime;
    public int w;
    public int y;
    public int z;

    private JupiterThunderUpdateRequest() {
    }

    public static JupiterThunderUpdateRequest decode(InPacket inPacket) {
        var request = new JupiterThunderUpdateRequest();
        request.index = inPacket.decodeInt();
        request.objectId = inPacket.decodeInt();
        request.ownerId = inPacket.decodeInt();
        request.skillId = inPacket.decodeInt();
        request.state = inPacket.decodeInt();
        request.curTime = inPacket.decodeInt();
        request.w = inPacket.decodeInt();
        request.y = inPacket.decodeInt();
        request.z = inPacket.decodeInt();
        return request;
    }
}
