package net.swordie.ms.connection.packet;

import org.junit.Assert;
import org.junit.Test;

public class ServerValuesTest {

    private static int readInt(byte[] data, int at) {
        return data[at] & 0xff | (data[at + 1] & 0xff) << 8 | (data[at + 2] & 0xff) << 16 | (data[at + 3] & 0xff) << 24;
    }

    @Test
    public void valuesStartWithGmsListAndKeepOurSwitches() {
        byte[] data = ServerValues.serverValues().getData();
        int count = readInt(data, 2);
        Assert.assertTrue("GMS's 14 values plus ours", count > 14);
        Assert.assertEquals(33, readInt(data, 6));
        Assert.assertEquals(74, readInt(data, 10));
        Assert.assertEquals(7, readInt(data, 14));
    }

    @Test
    public void environmentHasGmsEntriesWithoutTheUnansweredOne() {
        byte[] data = ServerValues.serverEnvironment().getData();
        Assert.assertEquals(23, readInt(data, 2));
        Assert.assertEquals(1, readInt(data, 6));
        Assert.assertEquals(1020, readInt(data, 10));
    }
}
