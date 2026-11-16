package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Speed and Jump in the equip packet's stat mask, as GMS sends shoes: Speed is bit 10, Jump bit 11 (271 Akechi Normal
 * 17:55:17.732, 1073032: STR..DEF, then 32 Speed and 25 Jump under bits 10 and 11).
 */
public class EquipSpeedJumpGoldenTest {

    private static final int STAT_MASK_OFFSET = 19;

    private static ByteBuffer encode(int speed, int jump) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(1072967);
        equip.setiSpeed((short) speed);
        equip.setiJump((short) jump);
        OutPacket out = new OutPacket();
        equip.encode(out);
        return ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
    }

    @Test
    public void speedAloneIsBit10() {
        ByteBuffer b = encode(5, 0);
        Assert.assertEquals(1 << 10, b.getInt(STAT_MASK_OFFSET));
        Assert.assertEquals(5, b.getShort(STAT_MASK_OFFSET + 4));
    }

    @Test
    public void speedThenJumpAreBits10And11() {
        ByteBuffer b = encode(32, 25);
        Assert.assertEquals((1 << 10) | (1 << 11), b.getInt(STAT_MASK_OFFSET));
        Assert.assertEquals(32, b.getShort(STAT_MASK_OFFSET + 4));
        Assert.assertEquals(25, b.getShort(STAT_MASK_OFFSET + 6));
    }
}
