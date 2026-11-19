package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.world.mesomarket.MesoMarketRecord;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * GLOBAL_MESO_MARKET_REQUEST (482): the order record as the 272 client writes it (0x14241fd40 -> 0x1405deae0 ->
 * 0x1405de6b0: 4 1 4 4 8 4 4, 10 x 4, 8, 8 x 4, 8), field by field.
 */
public class MesoMarketRequestTest {
    private static final int SIDE = 6, PRICE = 10, AMOUNT = 11, ASKED = 22;

    private static byte[] clientRecord() {
        OutPacket out = new OutPacket();
        out.encodeInt(1);
        out.encodeByte(2);
        out.encodeInt(3);
        out.encodeInt(4);
        out.encodeLong(5);
        out.encodeInt(SIDE);
        out.encodeInt(7);
        for (int i = 0; i < MesoMarketRecord.A_FIELDS; i++) {
            out.encodeInt(PRICE + i);
        }
        out.encodeLong(20);
        for (int i = 0; i < MesoMarketRecord.B_FIELDS; i++) {
            out.encodeInt(21 + i);
        }
        out.encodeLong(29);
        return out.getData();
    }

    @Test
    public void theRecordIsReadInTheClientsOrder() {
        byte[] bytes = clientRecord();
        assertEquals(MesoMarketRecord.SIZE, bytes.length);
        MesoMarketRecord rec = MesoMarketHandler.decodeRecord(new InPacket(bytes));

        assertEquals(SIDE, rec.side());
        assertEquals(PRICE, rec.a(MesoMarketRecord.PRICE));
        assertEquals(AMOUNT, rec.a(MesoMarketRecord.AMOUNT));
        assertEquals(ASKED, rec.b(MesoMarketRecord.ASKED));
        OutPacket again = new OutPacket();
        rec.encode(again);
        assertArrayEquals(bytes, again.getData());
    }
}
