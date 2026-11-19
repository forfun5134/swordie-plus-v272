package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.mesomarket.MesoMarketRecord;
import net.swordie.ms.world.mesomarket.MesoMarketStatus;
import net.swordie.ms.world.mesomarket.MesoMarketType;
import net.swordie.ms.world.mesomarket.MesoMarketView;

import java.time.LocalDateTime;

/** The Meso Market window's packets (client 272 handler 0x14242e8f0). */
public final class MesoMarketPacket {

    /** the market block's three leading flags (0x1405de3a0), all set */
    private static final int MARKET_FLAGS = 3;
    /** the market block's ints (0x1405de3a0); [1] is the average */
    private static final int MARKET_INTS = 8, MARKET_AVERAGE = 1;
    private static final int NANOS_PER_MILLI = 1_000_000;

    private MesoMarketPacket() {
    }

    /** GLOBAL_MESO_MARKET_RESULT, one result of the {@link MesoMarketType}s. */
    public static final class Result {
        private final MesoMarketType type;
        private final MesoMarketStatus status;
        private final MesoMarketRecord record;
        private final MesoMarketView view;

        private Result(MesoMarketType type, MesoMarketStatus status, MesoMarketRecord record, MesoMarketView view) {
            this.type = type;
            this.status = status;
            this.record = record;
            this.view = view;
        }

        /** a buy, sell, cancel, receive or check: its status and the request's record */
        public static Result request(MesoMarketType type, MesoMarketStatus status, MesoMarketRecord record) {
            return new Result(type, status, record, null);
        }

        public static Result market(MesoMarketView view) {
            return new Result(MesoMarketType.MARKET, MesoMarketStatus.OK, null, view);
        }

        /** a buyout quote: the record carries the units there and their points */
        public static Result query(MesoMarketRecord record) {
            return new Result(MesoMarketType.QUERY, MesoMarketStatus.OK, record, null);
        }

        void encode(OutPacket out) {
            out.encodeInt(type.getVal());
            if (type == MesoMarketType.MARKET) {
                out.encodeInt(status.getVal());
                encodeView(out, view);
                return;
            }
            out.encodeInt(type.getVal());
            out.encodeInt(status.getVal());
            record.encode(out);
        }
    }

    public static OutPacket result(Result result) {
        OutPacket out = new OutPacket(OutHeader.GLOBAL_MESO_MARKET_RESULT);
        result.encode(out);
        return out;
    }

    private static void encodeView(OutPacket out, MesoMarketView view) {
        for (int i = 0; i < MARKET_FLAGS; i++) {
            out.encodeByte(true);
        }
        for (int i = 0; i < MARKET_INTS; i++) {
            out.encodeInt(i == MARKET_AVERAGE ? view.average() : 0);
        }
        encodeSide(out, view.buyOpen(), view.buyPrice());
        encodeSide(out, view.sellOpen(), view.sellPrice());
        encodeSystemTime(out, view.time());
    }

    private static void encodeSide(OutPacket out, boolean[] open, int[] price) {
        for (boolean o : open) {
            out.encodeByte(o);
        }
        for (int p : price) {
            out.encodeInt(p);
        }
    }

    /** a Windows SYSTEMTIME: year, month, weekday (0 Sunday), day, hour, minute, second, milliseconds */
    private static void encodeSystemTime(OutPacket out, LocalDateTime t) {
        out.encodeShort(t.getYear());
        out.encodeShort(t.getMonthValue());
        out.encodeShort(t.getDayOfWeek().getValue() % 7);
        out.encodeShort(t.getDayOfMonth());
        out.encodeShort(t.getHour());
        out.encodeShort(t.getMinute());
        out.encodeShort(t.getSecond());
        out.encodeShort(t.getNano() / NANOS_PER_MILLI);
    }
}
