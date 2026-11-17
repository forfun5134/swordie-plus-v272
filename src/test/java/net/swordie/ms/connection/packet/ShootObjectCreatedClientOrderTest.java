package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.shootobject.ShootObject;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.HexFormat;

/** SHOOT_OBJECT_CREATED in the field order the v272 client reads, and against a GMS v272 reply. */
public class ShootObjectCreatedClientOrderTest {

    private static final int HEADER_BYTES = 2;

    private static ByteBuffer payload(OutPacket packet) {
        ByteBuffer buf = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
        buf.position(HEADER_BYTES);
        return buf;
    }

    private static List<Integer> intList(ByteBuffer buf) {
        int count = buf.getInt();
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(buf.getInt());
        }
        return out;
    }

    private static ShootObjectSkillInfo shootObjects(int skillId, int... ids) {
        ShootObjectSkillInfo info = new ShootObjectSkillInfo(null);
        info.setSkillId(skillId);
        info.setSlv(1);
        List<ShootObject> objects = new ArrayList<>();
        for (int id : ids) {
            objects.add(new ShootObject(null, skillId, 1, id, (short) 0, new Position(0, 0), 0, false, false, null));
        }
        info.setShootObjects(objects);
        return info;
    }

    @Test
    public void shootObjectCreatedHasASecondListForTheMassDestructionCannonsInV272ClientOrderStaticOnly() {
        for (int skillId : new int[]{SkillConstants.CHAOS_CANNON_OF_MASS_DESTRUCTION, SkillConstants.INSPECTORS_CANNON_OF_MASS_DESTRUCTION}) {
            ByteBuffer buf = payload(UserLocal.shootObjectCreated(shootObjects(skillId, 5, 6)));
            Assert.assertEquals(1, buf.get());
            buf.getInt();
            Assert.assertEquals(skillId, buf.getInt());
            buf.getInt();
            Assert.assertEquals(List.of(5, 6), intList(buf));
            Assert.assertEquals(List.of(), intList(buf));
            Assert.assertFalse(buf.hasRemaining());
        }
    }

    @Test
    public void shootObjectCreatedStaysOneListForOtherSkills() {
        ByteBuffer buf = payload(UserLocal.shootObjectCreated(shootObjects(SkillConstants.NATURES_ROAR, 5)));
        buf.get();
        buf.getInt();
        buf.getInt();
        buf.getInt();
        Assert.assertEquals(List.of(5), intList(buf));
        Assert.assertFalse(buf.hasRemaining());
    }

    @Test
    public void threeObjectsMatchGmsV272() {
        // 2026-11-15 1355 Channel 1.txt 14:15:44.119, the reply to the three-object request at 14:15:44.012
        String gms = "01FFFFFFFFACCA2D0001000000030000000100000002000000" + "03000000";
        String ours = HexFormat.of().withUpperCase()
                .formatHex(UserLocal.shootObjectCreated(shootObjects(3001004, 1, 2, 3)).getData()).substring(4);
        Assert.assertEquals(gms, ours);
    }
}
