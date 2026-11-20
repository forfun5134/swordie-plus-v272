package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** BAG_ITEM_USE_RESULT as GMS v272 sends it: bag index, item, first open, 0. */
public class BagItemUseResultGoldenTest {

    private static final int SOUL_BAG_ID = 2650012;
    private static final int TITLE_BAG_ID = 3080018;

    /** 12:18:04.955 */
    @Test
    public void firstOpen() {
        assertBytes("2305" + "02000000" + "9C6F2800" + "01" + "00",
                UserLocal.bagItemUseResult(2, SOUL_BAG_ID, true));
    }

    /** 12:18:20.746 */
    @Test
    public void reopen() {
        assertBytes("2305" + "00000000" + "52FF2E00" + "00" + "00",
                UserLocal.bagItemUseResult(0, TITLE_BAG_ID, false));
    }
}
