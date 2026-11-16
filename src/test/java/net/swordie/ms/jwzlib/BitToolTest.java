package net.swordie.ms.jwzlib;

import net.swordie.ms.jwzlib.util.BitTool;
import org.junit.Assert;
import org.junit.Test;

public class BitToolTest {

    @Test
    public void toInt16ReadsLittleEndianUnsignedBytes() {
        Assert.assertEquals((short) 0x80FF, BitTool.toInt16(new byte[]{(byte) 0xFF, (byte) 0x80}));
        Assert.assertEquals(1, BitTool.toInt16(new byte[]{1, 0}));
    }

    @Test
    public void toInt32ReadsAllFourBytes() {
        Assert.assertEquals(0x04030201, BitTool.toInt32(new byte[]{1, 2, 3, 4}));
        Assert.assertEquals(0xFF000000, BitTool.toInt32(new byte[]{0, 0, 0, (byte) 0xFF}));
        Assert.assertEquals(0x000000FF, BitTool.toInt32(new byte[]{(byte) 0xFF, 0, 0, 0}));
    }

    @Test
    public void toInt64ReadsAllEightBytes() {
        Assert.assertEquals(0x0807060504030201L, BitTool.toInt64(new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        Assert.assertEquals(0xFF00000000000000L, BitTool.toInt64(new byte[]{0, 0, 0, 0, 0, 0, 0, (byte) 0xFF}));
        Assert.assertEquals(0xFFFFFFFFL, BitTool.toInt64(new byte[]{-1, -1, -1, -1, 0, 0, 0, 0}));
    }
}
