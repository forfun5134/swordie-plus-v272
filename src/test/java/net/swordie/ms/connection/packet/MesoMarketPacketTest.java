package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MesoMarketPacket.Result;
import net.swordie.ms.world.mesomarket.MesoMarketRecord;
import net.swordie.ms.world.mesomarket.MesoMarketStatus;
import net.swordie.ms.world.mesomarket.MesoMarketType;
import net.swordie.ms.world.mesomarket.MesoMarketView;
import org.junit.Assert;
import org.junit.Test;

import java.time.LocalDateTime;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * GLOBAL_MESO_MARKET_RESULT (877) in the order the 272 client's handler 0x14242e8f0 reads it; no GMS sample of this
 * window exists, so the layout is the client's.
 */
public class MesoMarketPacketTest {
    private static final int OPCODE_BYTES = 2, INT = 4;

    @Test
    public void requestResultCarriesTypeTwiceThenStatusThenRecord() {
        OutPacket out = MesoMarketPacket.result(Result.request(MesoMarketType.SELL, MesoMarketStatus.LISTED,
                new MesoMarketRecord()));
        Assert.assertEquals(OPCODE_BYTES + 3 * INT + MesoMarketRecord.SIZE, out.getData().length);
        Assert.assertTrue(PacketBytes.hex(out).replace(" ", "").startsWith("6E03" + "02000000" + "02000000" + "03000000"));
    }

    @Test
    public void marketView() {
        MesoMarketView view = new MesoMarketView(1234, new boolean[]{true, true, false}, new int[]{1000, 1100, 0},
                new boolean[]{true, false, false}, new int[]{900, 0, 0}, LocalDateTime.of(2026, 11, 15, 16, 30, 5));
        assertBytes("6E03 05000000 01000000 010101 00000000 D2040000 00000000 00000000 00000000 00000000 00000000 00000000"
                        + " 010100 E8030000 4C040000 00000000"
                        + " 010000 84030000 00000000 00000000"
                        + " EA07 0B00 0000 0F00 1000 1E00 0500 0000",
                MesoMarketPacket.result(Result.market(view)));
    }

    @Test
    public void checkResultEchoesTheRecordInTheClientsReadOrder() {
        assertBytes("6E03 08000000 08000000 0A000000" + RECORD_HEX,
                MesoMarketPacket.result(Result.request(MesoMarketType.CHECK, MesoMarketStatus.CHECKED, record())));
    }

    @Test
    public void queryResultIsTypeSixStatusOkAndTheQuotedRecord() {
        assertBytes("6E03 06000000 06000000 01000000" + RECORD_HEX, MesoMarketPacket.result(Result.query(record())));
    }

    /** a record with each field its own value: 4 1 4 4 8 4 4, 10 x 4, 8, 8 x 4, 8 (0x1405debc0) */
    static final String RECORD_HEX = " 01000000 02 03000000 04000000 0500000000000000 06000000 07000000"
            + " 0A000000 0B000000 0C000000 0D000000 0E000000 0F000000 10000000 11000000 12000000 13000000"
            + " 1400000000000000 15000000 16000000 17000000 18000000 19000000 1A000000 1B000000 1C000000"
            + " 1D00000000000000";

    static MesoMarketRecord record() {
        return MesoMarketRecord.of(1, (byte) 2, 3, 4, 5L, 6, 7, new int[]{10, 11, 12, 13, 14, 15, 16, 17, 18, 19}, 20L,
                new int[]{21, 22, 23, 24, 25, 26, 27, 28}, 29L);
    }
}
