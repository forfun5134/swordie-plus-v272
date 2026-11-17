package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.skills.atom.forceatom.GuideForceAtomInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.GuideForceAtomType;
import net.swordie.ms.util.Rect;

/** GUIDE_FORCE_ATOM_FOR_REMOTE in the order the 272 client writes it (0x143bf0c50, 0x143bebbf0, 0x143bf62d0, 0x145a50c10). */
public final class GuideForceAtomRequest {

    private GuideForceAtomRequest() {
    }

    public static GuideForceAtomInfo decode(int chrId, InPacket inPacket) {
        GuideForceAtomInfo gfai = new GuideForceAtomInfo();
        gfai.chrId = chrId;
        gfai.type = inPacket.decodeInt();
        gfai.faKey = inPacket.decodeInt();
        gfai.interactionObjId = inPacket.decodeInt();
        gfai.count = 1;
        gfai.rect = new Rect();
        switch (GuideForceAtomType.getByVal(gfai.type)) {
            case Rect -> gfai.rect = inPacket.decodeShortRect();
            case CountRect -> {
                gfai.count = inPacket.decodeInt();
                gfai.flip = inPacket.decodeByte() != 0;
                gfai.rect = inPacket.decodeShortRect();
            }
            case Path -> {
                gfai.path1 = inPacket.decodeInt();
                gfai.path2 = inPacket.decodeInt();
            }
            default -> gfai.mobId = inPacket.decodeInt();
        }
        return gfai;
    }
}
