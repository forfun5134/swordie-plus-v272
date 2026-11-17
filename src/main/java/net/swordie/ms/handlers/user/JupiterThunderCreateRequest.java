package net.swordie.ms.handlers.user;

import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.util.Rect;

/** JUPITER_THUNDER_CREATE_REQUEST as the 272 client writes it (0x145997f00; 271.5 0x14544e4e0 has the same order). */
public final class JupiterThunderCreateRequest {

    /** The client always writes Jupiter Thunder's id and builds the entry list with one element (0x145997f00). */
    public static final int ENTRIES = 1;

    public int requestId;
    public int skillId;
    public int unk1;
    public int unk2;
    public int count;
    public Rect firstEntry;

    private JupiterThunderCreateRequest() {
    }

    public static JupiterThunderCreateRequest decode(InPacket inPacket) {
        var request = new JupiterThunderCreateRequest();
        request.requestId = inPacket.decodeInt();
        request.skillId = inPacket.decodeInt();
        request.unk1 = inPacket.decodeInt();
        request.unk2 = inPacket.decodeInt();
        request.count = inPacket.decodeInt();
        if (request.count == ENTRIES) {
            request.firstEntry = inPacket.decodeIntRect();
        }
        return request;
    }

    public boolean isAccepted() {
        return skillId == IceLightning.JUPITER_THUNDER && count == ENTRIES && firstEntry != null;
    }
}
