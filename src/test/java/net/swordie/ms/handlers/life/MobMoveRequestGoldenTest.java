package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.MobSkillAttackInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.movement.MovementInfo;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class MobMoveRequestGoldenTest {
    private static final int MOB_TEMPLATE = 8600000;
    private static final int OBJECT_ID_CHARS = 8;
    private static final int NO_ACTION = -1;
    private static final String NO_KEY_PADS = "00";

    private static final String GMS_WALK = "6F263700 0100 00 FFFFFFFF 0000 0000 00000000 00 00 00 00 00000000"
            + "00 01000000 CCDDFF00 CCDDFF00 1B806542 00000000 02"
            + "00000000 00000000 77023101 00000000 0100 00 7702 3101 0000 0000 0900 0000 0000 0000 04 3804 00 00 00"
            + "00 0FAA8EBE BDDF6C61 09000000 B71398B5 00000000 03 00000000 01 00 00";
    private static final String GMS_ATTACK = "B83E3700 1B00 01 0E000000 0000 0000 00000000 00 00 00 00 00000000"
            + "00 01000000 CCDDFF00 CCDDFF00 1B806542 00000000 02"
            + "6A680000 00000000 22033101 99000000 0400"
            + "02 7EFF 0000 02 0000 00 00"
            + "00 0D03 3101 F6FF 0000 0A00 0000 0000 0000 02 2C01 00 00"
            + "00 5703 3101 7D00 0000 0A00 0000 0000 0000 02 8002 00 00"
            + "00 6103 3101 7D00 0000 0100 0000 0000 0000 02 5000 00 00 00"
            + "0E 0FAA8EBE BDDF6C61 0A000000 B71398B5 ADEC0200 05 00000000 01 00 00";
    private static final String GMS_AREA_ATTACK = "A3654000 0500 00 1A000000 0000 0000 5A000000 00 00 00"
            + "04 7000 EE05 0903 1F03 00000000"
            + "00 01000000 CCDDFF00 CCDDFF00 1B806542 00000000 01"
            + "B0130000 00000000 5700B300 2A000000 0200"
            + "02 0000 0000 02 0000 00 00"
            + "00 5700 B300 0000 0000 1C00 0000 0000 0000 02 300C 00 00 00"
            + "0E 0FAA8EBE 22E095E5 1D000000 00000000 5B520300 05 00000000 01 00 00";
    private static final String GMS_REMOTE_WALK = "CC06 6EB43600 00 FFFFFFFF 0000 0000 00000000 00 00 00000000 00000000"
            + "A2880200 00000000 B90361FE 00000000 0100 00 B903 61FE 0000 0000 8C00 0000 0000 0000 05 3804 00 00 00";

    private static MobMoveRequest decodeToTheEnd(String gmsHex) {
        String body = gmsHex.replaceAll("\s+", "").substring(OBJECT_ID_CHARS);
        InPacket inPacket = new InPacket(HexFormat.of().parseHex(body));
        MobMoveRequest request = MobMoveRequest.decode(inPacket);
        assertEquals(0, inPacket.getUnreadAmount());
        return request;
    }

    @Test
    public void walkWithoutActionReadsToTheEnd() {
        MobMoveRequest request = decodeToTheEnd(GMS_WALK);
        assertEquals(1, request.moveId());
        assertEquals(NO_ACTION, request.attack().action);
        assertEquals(1, request.path().getMovements().size());
        assertFalse(request.attack().teleportDone);
    }

    @Test
    public void attackActionIsAnInt() {
        MobMoveRequest request = decodeToTheEnd(GMS_ATTACK);
        assertEquals(27, request.moveId());
        assertEquals(1, request.attack().actionAndDirMask);
        assertEquals(14, request.attack().action);
        assertEquals(4, request.path().getMovements().size());
    }

    @Test
    public void areaAttackTimesFollowTheWidenedAction() {
        MobMoveRequest request = decodeToTheEnd(GMS_AREA_ATTACK);
        assertEquals(26, request.attack().action);
        assertEquals(90, request.attack().option);
        assertEquals(List.of((short) 0x70, (short) 0x5EE, (short) 0x309, (short) 0x31F),
                request.attack().randTimeForAreaAttacks);
        assertEquals(2, request.path().getMovements().size());
    }

    @Test
    public void moveShownToOthersMatchesGms() {
        String gms = GMS_REMOTE_WALK.replaceAll("\s+", "");
        int pathStart = 2 * (2 + 4 + 1 + 4 + 8 + 2 + 4 + 4);
        int teleportDoneChars = 2;
        String path = gms.substring(pathStart, gms.length() - teleportDoneChars);
        MovementInfo movementInfo = new MovementInfo(new InPacket(HexFormat.of().parseHex(path + NO_KEY_PADS)));
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(0x0036B46E);
        MobSkillAttackInfo msai = new MobSkillAttackInfo();
        msai.action = NO_ACTION;
        assertBytes(GMS_REMOTE_WALK, MobPool.move(mob, msai, movementInfo));
    }
}
