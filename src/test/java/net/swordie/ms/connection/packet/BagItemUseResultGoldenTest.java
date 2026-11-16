package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** BAG_ITEM_USE_RESULT as the client reads it: bag index, bag item id, flag, first-open flag. */
public class BagItemUseResultGoldenTest {

    private static final int BAG_INDEX = 0;
    private static final int SOUL_BAG_ID = 2650012;

    @Test
    public void firstOpen() {
        assertBytes("2205" + "00000000" + "9C6F2800" + "00" + "01",
                UserLocal.bagItemUseResult(BAG_INDEX, SOUL_BAG_ID, true));
    }
}
