package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** REGISTER_EXTRA_SKILL in the field order the v272 client reads (static only: no v272 GMS packet of it). */
public class RegisterExtraSkillClientOrderTest {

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

    private static final int POSITION_INT_BYTES = 8;

    @Test
    public void registerExtraSkillReadsThreeListsInV272ClientOrderStaticOnly() {
        ExtraSkillInfo info = new ExtraSkillInfo(400031018, new Position(61, -432), true, 210, 1).withTargets(List.of(77, 78));
        ByteBuffer buf = payload(FieldPacket.registerExtraSkill(400031017, info));
        Assert.assertEquals(400031017, buf.getInt());
        Assert.assertEquals(1, buf.getShort());
        buf.getInt();
        Assert.assertEquals(400031018, buf.getInt());
        buf.position(buf.position() + POSITION_INT_BYTES);
        buf.getShort();
        buf.getInt();
        buf.getInt();
        buf.getInt();
        Assert.assertEquals(List.of(), intList(buf));
        Assert.assertEquals(List.of(77, 78), intList(buf));
        Assert.assertEquals(List.of(), intList(buf));
        buf.getInt();
        buf.getInt();
        buf.getInt();
        buf.getInt();
        buf.get();
        buf.getInt();
        buf.getInt();
        Assert.assertFalse(buf.hasRemaining());
    }
}
