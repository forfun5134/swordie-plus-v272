package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.connection.InPacket;

/** Parts of the shoot object requests (SHOOT_OBJECT_CREATE_REQUEST, SUMMONED_CREATE_SHOOT_OBJ) both share. */
public final class ShootObjectRequest {

    private ShootObjectRequest() {
    }

    /** The optional record before the object list: 272 0x1410fbd80 (user) and 0x1410fc090 (summon). */
    public static void decodeRecord(InPacket inPacket, ShootObjectSkillInfo info) {
        info.extraEncodeInt1 = inPacket.decodeInt();
        info.extraEncodeInt2 = inPacket.decodeInt();
        info.extraEncodeInt3 = inPacket.decodeInt();
        info.extraEncodeInt4 = inPacket.decodeInt();
        info.extraEncodeInt5 = inPacket.decodeInt();
        info.extraEncodeInt6 = inPacket.decodeInt();
        info.extraEncodeByte = inPacket.decodeByte();
        info.extraEncodeInt7 = inPacket.decodeInt();
        info.extraEncodeByte2 = inPacket.decodeByte();
        info.extraEncodeLong1 = inPacket.decodeLong();
        info.extraEncodeInt8 = inPacket.decodeInt();
        info.extraEncodeInt9 = inPacket.decodeInt();
        inPacket.decodeByte();
        inPacket.decodeInt();
    }
}
