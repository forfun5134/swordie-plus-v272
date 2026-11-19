package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.mesomarket.MesoMarket;
import net.swordie.ms.world.mesomarket.MesoMarketRecord;
import net.swordie.ms.world.mesomarket.MesoMarketType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The Meso Market window's requests (see {@link MesoMarket}). */
public class MesoMarketHandler {
    private static final Logger log = LogManager.getLogger(MesoMarketHandler.class);

    /** 4 type, the order record, then a string and a byte the server doesn't need */
    @Handler(op = InHeader.GLOBAL_MESO_MARKET_REQUEST)
    public static void handleGlobalMesoMarketRequest(Char chr, InPacket inPacket) {
        int typeVal = inPacket.decodeInt();
        MesoMarketType type = MesoMarketType.getByVal(typeVal);
        if (type == null || inPacket.getUnreadAmount() < MesoMarketRecord.SIZE) {
            log.info("[Meso Market] request {} of character {} not served: {}", typeVal, chr.getId(), inPacket);
            chr.dispose();
            return;
        }
        MesoMarket.handle(chr, type, decodeRecord(inPacket));
    }

    static MesoMarketRecord decodeRecord(InPacket in) {
        int i8 = in.decodeInt();
        byte b12 = in.decodeByte();
        int i16 = in.decodeInt();
        int i20 = in.decodeInt();
        long l24 = in.decodeLong();
        int i32 = in.decodeInt();
        int i36 = in.decodeInt();
        int[] a = new int[MesoMarketRecord.A_FIELDS];
        for (int i = 0; i < a.length; i++) {
            a[i] = in.decodeInt();
        }
        long l80 = in.decodeLong();
        int[] b = new int[MesoMarketRecord.B_FIELDS];
        for (int i = 0; i < b.length; i++) {
            b[i] = in.decodeInt();
        }
        return MesoMarketRecord.of(i8, b12, i16, i20, l24, i32, i36, a, l80, b, in.decodeLong());
    }
}
