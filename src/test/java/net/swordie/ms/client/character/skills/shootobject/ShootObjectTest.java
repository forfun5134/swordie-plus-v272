package net.swordie.ms.client.character.skills.shootobject;

import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;
import net.swordie.ms.handlers.user.ShootObjectRequest;

/** Shoot objects and the optional record of the v272 shoot requests, read to their last byte. */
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
        // v272 client SUMMONED_CREATE_SHOOT_OBJ, Corsair All Aboard (5211020), bytes 84..132
        InPacket in = new InPacket(bytes("8C 83 4F 00 0A 00 00 00 01 00 00 00 00 00 00 00 00 00 FE FE A2 01 00 00 00 00"
                + " 4A 01 00 00 01 00 00 00 00 00 00 00 00 00 00 FF FF FF FF FF FF FF FF"));
        ShootObject so = new ShootObject(null, in);
        Assert.assertEquals(5211020, so.getSkillId());
        Assert.assertEquals(1, so.getId());
        Assert.assertEquals(330, so.getDelay());
        Assert.assertTrue(so.isFlip());
        Assert.assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void gmsV272UserRequestObjectsReadOneAfterAnother() {
        // GMS v272 SHOOT_OBJECT_CREATE_REQUEST 2026-11-15 1355 Channel 1.txt 14:15:44.012, the three objects (91..261)
        InPacket in = new InPacket(bytes("AC CA 2D 00 01 00 00 00 01 00 00 00 01 00 00 00 00 00 96 FF BC FF 00 00 00 00"
                + " 0E 01 00 00 00 00 00 00 00 00 01 A1 FF FF FF BA FF FF FF 00 00 00 00 00 00 00 00 FF FF FF FF"
                + " AC CA 2D 00 01 00 00 00 02 00 00 00 01 00 00 00 01 00 96 FF E4 FF 00 00 00 00 0E 01 00 00"
                + " 00 00 00 00 00 00 01 A1 FF FF FF E2 FF FF FF 00 00 00 00 00 00 00 00 FF FF FF FF"
                + " AC CA 2D 00 01 00 00 00 03 00 00 00 01 00 00 00 02 00 96 FF 0C 00 00 00 00 00 0E 01 00 00"
                + " 00 00 00 00 00 00 01 A1 FF FF FF 0A 00 00 00 00 00 00 00 00 00 00 00 FF FF FF FF"));
        for (int id = 1; id <= 3; id++) {
            ShootObject so = new ShootObject(null, in);
            Assert.assertEquals(3001004, so.getSkillId());
            Assert.assertEquals(id, so.getId());
            Assert.assertEquals(270, so.getDelay());
        }
        Assert.assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void summonRecordEndsBeforeTheObjectCount() {
        // v272 client SUMMONED_CREATE_SHOOT_OBJ, All Aboard: the record (29..79), then the count 1
        InPacket in = new InPacket(bytes("10 00 00 00 BD 00 00 00 00 00 00 00 CE FE FF FF C7 01 00 00 00 00 00 00"
                + " 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00"));
        ShootObjectSkillInfo info = new ShootObjectSkillInfo(null);
        ShootObjectRequest.decodeRecord(in, info);
        Assert.assertEquals(-306, info.extraEncodeInt4);
        Assert.assertEquals(455, info.extraEncodeInt5);
        Assert.assertEquals(1, info.extraEncodeByte);
        Assert.assertEquals(1, in.decodeInt());
        Assert.assertEquals(0, in.getUnreadAmount());
    }
}
