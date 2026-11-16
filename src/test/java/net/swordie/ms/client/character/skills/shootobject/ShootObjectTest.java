package net.swordie.ms.client.character.skills.shootobject;

import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

/** One object of a logged SUMMONED_CREATE_SHOOT_OBJ request (Corsair summon, 5211020): read to its last byte. */
public class ShootObjectTest {

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }

    @Test
    public void summonObjectReadsToTheEnd() {
        InPacket in = new InPacket(bytes("8C 83 4F 00 0A 00 00 00 01 00 00 00 00 00 00 00 00 00 1F FF A2 01 00 00 00 00"
                + " 4A 01 00 00 01 00 00 00 00 00 00 00 00 00 00 FF FF FF FF"));
        ShootObject so = new ShootObject(null, in);
        Assert.assertEquals(5211020, so.getSkillId());
        Assert.assertEquals(1, so.getId());
        Assert.assertEquals(330, so.getDelay());
        Assert.assertTrue(so.isFlip());
        Assert.assertEquals(0, in.getUnreadAmount());
    }
}
