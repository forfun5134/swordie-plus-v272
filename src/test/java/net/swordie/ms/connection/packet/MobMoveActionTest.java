package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class MobMoveActionTest {
    private static final int MOB_TEMPLATE = 8600000;
    private static final int MOB_OID = 0x008D7D11;

    /** v272 client 0x143fd3cf0: byte (0x143fd3d10), then the action as an int (0x143fd3d34; a byte in 271.5). */
    @Test
    public void actionIsTheIntTheV272ClientReads() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(MOB_OID);
        MobSkillAttackInfo msai = new MobSkillAttackInfo();
        msai.actionAndDirMask = 1;
        msai.action = 0x83;
        MovementInfo path = new MovementInfo(new Position(1, 2), new Position(3, 4));
        assertBytes("CD06 117D8D00 01 83000000 0000 0000 00000000 00 00 00000000 00000000"
                + "00000000 00000000 0100 0200 0300 0400 0000 00", MobPool.move(mob, msai, path));
    }

    /** GMS v272, a monster walking one step: the action -1 as an int, then the path and the closing byte. */
    @Test
    public void walkMatchesGms() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(0x00870F35);
        MobSkillAttackInfo msai = new MobSkillAttackInfo();
        msai.action = -1;
        String path = "C22E0000000000009A000500000000000100009A000500000000004900000000000000053804000000";
        MovementInfo walk = new MovementInfo(new InPacket(bytes(path)));
        assertBytes("CD06 350F870000FFFFFFFF000000000000000000000000000000000000" + path, MobPool.move(mob, msai, walk));
    }

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }
}
