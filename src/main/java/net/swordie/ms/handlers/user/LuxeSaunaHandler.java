package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.LuxeSauna;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The Luxe Sauna windows' requests (272.3 client); the rules are in {@link LuxeSauna}. */
public final class LuxeSaunaHandler {

    private static final Logger log = LogManager.getLogger(LuxeSaunaHandler.class);

    private LuxeSaunaHandler() {
    }

    /** What In 1218 carries: the client's view of the stay's start. */
    record RoomStart(int level, long exp, int remainingTicks, long eventEnd) {
    }

    /** In 1215 / 1216 / 1217: one int, or -1 when the packet is short. */
    static int readInt(InPacket inPacket) {
        return inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : -1;
    }

    static RoomStart readRoomStart(InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 24) {
            return null;
        }
        return new RoomStart(inPacket.decodeInt(), inPacket.decodeLong(), inPacket.decodeInt(), inPacket.decodeLong());
    }

    @Handler(op = InHeader.LUXE_SAUNA_CHARGE_MP)
    public static void handleChargeMaplePoints(Char chr, InPacket inPacket) {
        int count = readInt(inPacket);
        if (count > 0) {
            LuxeSauna.chargeMaplePoints(chr, count);
        }
    }

    @Handler(op = InHeader.LUXE_SAUNA_CHARGE_COUPON)
    public static void handleChargeCoupons(Char chr, InPacket inPacket) {
        int count = readInt(inPacket);
        if (count > 0) {
            LuxeSauna.askCoupons(chr, count);
        }
    }

    @Handler(op = InHeader.LUXE_SAUNA_EXIT_LEVEL)
    public static void handleExitLevel(Char chr, InPacket inPacket) {
        int level = readInt(inPacket);
        if (level >= 0) {
            LuxeSauna.setExitLevel(chr, level);
        }
    }

    /** The stay itself starts from the room's field script, from the server's own values; this is only logged. */
    @Handler(op = InHeader.LUXE_SAUNA_ROOM_START)
    public static void handleRoomStart(Char chr, InPacket inPacket) {
        RoomStart start = readRoomStart(inPacket);
        log.debug("Luxe Sauna room start of {}: {}", chr.getName(), start);
    }

    @Handler(op = InHeader.LUXE_SAUNA_RESULT_SEEN)
    public static void handleResultSeen(Char chr, InPacket inPacket) {
        LuxeSauna.resultSeen(chr);
    }
}
