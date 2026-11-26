package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * DOJANG_FLOOR_CLEAR_TIME_REPORT (272 0x1439c67a0): the Mu Lung Dojo client sends 4 minutes, 4 seconds once, when the
 * clear-check mob 9300216 is in the map; they are the run's elapsed time ((s / 60) % 60, s % 60), the same time the
 * ranking keeps (die_dojang.py reads the run's StartTime). It is not known on GMS and the client expects no answer, so it is only
 * checked against the server's clock.
 */
public class DojoFloorClearTimeHandler {
    private static final Logger log = LogManager.getLogger(DojoFloorClearTimeHandler.class);
    /** the client's clock and the server's differ by the tick it counts from; more than this is worth a log line */
    static final int TOLERANCE_SEC = 5;
    private static final int SECONDS_PER_HOUR = 3600; // the client shows minutes % 60
    private static final int DOJO_FIRST_FIELD = 925070000;

    /** The run's elapsed seconds on the server's clock, or -1 outside a Dojo run. */
    public static int serverElapsedSec(Char chr) {
        if (chr.getInstance() == null || chr.getField() == null) {
            return -1;
        }
        Field start = chr.getInstance().getField(DOJO_FIRST_FIELD);
        return start != null && start.getProperty("StartTime") instanceof Number n
                ? (int) ((System.currentTimeMillis() - n.longValue()) / 1000) : -1;
    }

    /** What the client reports for this many seconds of a run: minutes and seconds, as 0x1439c67a0 computes them. */
    public static int[] clientClock(int elapsedSec) {
        return new int[]{(elapsedSec / 60) % 60, elapsedSec % 60};
    }

    @Handler(op = InHeader.DOJANG_FLOOR_CLEAR_TIME_REPORT)
    public static void handleReport(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 8) {
            return;
        }
        int reported = inPacket.decodeInt() * 60 + inPacket.decodeInt();
        int server = serverElapsedSec(chr);
        if (server >= 0 && Math.abs((server % SECONDS_PER_HOUR) - reported) > TOLERANCE_SEC) {
            log.info("Dojo clear time of {}: the client says {} s, the server counts {} s", chr.getName(), reported, server);
        }
    }
}
