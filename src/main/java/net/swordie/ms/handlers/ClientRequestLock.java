package net.swordie.ms.handlers;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.DataTable;

import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * In packets after which the 272 client holds a request lock until the request's answer or an unlock arrives
 * (resources/data/client-request-lock.tsv). Lock 1 (0x145f1f870, ctx+0x2520) is cleared by EXCL_REQUEST, lock 2
 * (0x145f1fa00, ctx+0x2568) by EXCL_REQUEST_2. If the server drops one of these, the client stays locked: no NPC talk,
 * item use, portals or windows until a relog. {@link #release} answers a dropped one, and a handler that fails on one.
 */
public final class ClientRequestLock {

    private static final int AREA_LOCK = 2;

    private static final Supplier<Map<Integer, Integer>> LOCKS = DataTable.cached("client-request-lock",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("op"), r -> r.i("lock"))));

    private ClientRequestLock() {}

    public static boolean isLocking(int op) {
        return LOCKS.get().containsKey(op);
    }

    /** The number of In packets known to hold a lock. */
    public static int size() {
        return LOCKS.get().size();
    }

    /** Unlocks the client after a request it waits on that no handler ran for; true if an answer was sent. */
    public static boolean release(Client c, short op) {
        return release(c, op, false);
    }

    /**
     * Unlocks the client after a handler failed on a request it waits on; true if an answer was sent. The area portal
     * handler arms its unlock on entry and may have sent it already, so that one goes out only if still pending.
     */
    public static boolean releaseFailed(Client c, short op) {
        return release(c, op, true);
    }

    private static boolean release(Client c, short op, boolean handlerRan) {
        Char chr = c == null ? null : c.getChr();
        Integer lock = chr == null ? null : LOCKS.get().get(Short.toUnsignedInt(op));
        if (lock == null) {
            return false;
        }
        if (lock == AREA_LOCK) {
            if (!handlerRan) {
                chr.awaitPortalAreaUnlock();
            }
            return chr.unlockPortalArea();
        }
        c.write(WvsContext.exclRequest());
        return true;
    }
}
