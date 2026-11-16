package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** SORT_ITEM_RESULT and GATHER_ITEM_RESULT. */
public class InventoryResultGoldenTest {

    @Test
    public void sortAndGather() {
        assertBytes("CD00 01 01", WvsContext.sortItemResult((byte) 1));
        assertBytes("CD00 01 02", WvsContext.sortItemResult((byte) 2));
        assertBytes("CC00 01 02", WvsContext.gatherItemResult((byte) 2));
    }
}
