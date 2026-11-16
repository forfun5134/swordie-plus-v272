package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.MobSkillAttackInfo;
import net.swordie.ms.life.movement.MovementInfo;

/** A controller's mob move, everything after the mob's object id. */
public record MobMoveRequest(short moveId, MobSkillAttackInfo attack, MovementInfo path) {
    private static final int AREA_INTS = 11;
    private static final int TAIL_INTS = 5;

    public static MobMoveRequest decode(InPacket inPacket) {
        MobSkillAttackInfo msai = new MobSkillAttackInfo();
        short moveId = inPacket.decodeShort();
        msai.actionAndDirMask = inPacket.decodeByte();
        msai.action = inPacket.decodeInt();

        msai.skillID = inPacket.decodeShort();
        msai.slv = inPacket.decodeShort();
        msai.option = inPacket.decodeInt();

        inPacket.decodeByte();
        inPacket.decodeByte();

        byte ballCount = inPacket.decodeByte();
        for (int i = 0; i < ballCount; i++) {
            msai.multiTargetForBalls.add(inPacket.decodePosition());
        }

        byte areaTimeCount = inPacket.decodeByte();
        for (int i = 0; i < areaTimeCount; i++) {
            msai.randTimeForAreaAttacks.add(inPacket.decodeShort());
        }

        msai.idk2 = inPacket.decodeInt();
        if (msai.idk2 > 0) {
            msai.ints2 = new int[AREA_INTS];
            for (int i = 0; i < msai.ints2.length; i++) {
                msai.ints2[i] = inPacket.decodeInt();
            }
        }

        inPacket.decodeByte();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeByte();
        MovementInfo path = new MovementInfo(inPacket);

        if (inPacket.getUnreadAmount() > 0) {
            inPacket.decodeByte();
            for (int i = 0; i < TAIL_INTS; i++) {
                inPacket.decodeInt();
            }
            inPacket.decodeByte();
            inPacket.decodeInt();
            inPacket.decodeByte();
            msai.teleportDone = inPacket.decodeByte() != 0;
            inPacket.decodeByte();
        }
        return new MobMoveRequest(moveId, msai, path);
    }
}
