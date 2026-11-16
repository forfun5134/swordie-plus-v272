package net.swordie.ms.client.character;

import java.util.function.Consumer;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.connection.db.DatabaseManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Deferred character deletion as GMS v272 does it: the delete request only reserves the deletion (RESERVED_DELETE_
 * CHARACTER_RESULT), the character stays in the list as waiting for deletion until the time is up, and it can be
 * restored meanwhile. The reservation time is kept in characters.reserveddelete (epoch milliseconds).
 */
public final class ReservedDeletion {
    private static final Logger log = LogManager.getLogger(ReservedDeletion.class);
    private static final String DAYS_SETTING = "character.reservedDeleteDays";
    private static final int DEFAULT_DAYS = 1;
    private static final long FILETIME_EPOCH_OFFSET_MS = 11_644_473_600_000L;
    private static final long FILETIME_TICKS_PER_MS = 10_000L;

    private ReservedDeletion() {
    }

    /** @return how long a reserved deletion waits before the character goes */
    public static long waitMillis() {
        return TimeUnit.DAYS.toMillis(ServerSettings.getInt(DAYS_SETTING, DEFAULT_DAYS));
    }

    /** @return UTC epoch milliseconds as the client's FILETIME (100 ns since 1601) */
    public static long toFileTime(long epochMillis) {
        return (epochMillis + FILETIME_EPOCH_OFFSET_MS) * FILETIME_TICKS_PER_MS;
    }

    /** Reserves the deletion of the character now. @return the reservation time (epoch milliseconds) */
    public static long reserve(int charId) {
        long now = System.currentTimeMillis();
        DatabaseManager.executeUpdate("UPDATE characters SET reserveddelete = ? WHERE id = ?", now, charId);
        return now;
    }

    /** Restores a character waiting for deletion. @return whether it was waiting */
    public static boolean cancel(int charId) {
        return DatabaseManager.executeUpdate(
                "UPDATE characters SET reserveddelete = NULL WHERE id = ? AND reserveddelete IS NOT NULL", charId) > 0;
    }

    /** @return the characters of this account waiting for deletion, character id to reservation time in epoch milliseconds */
    public static Map<Integer, Long> pending(Account acc) {
        Map<Integer, Long> result = new LinkedHashMap<>();
        List<Map<String, Object>> rows = DatabaseManager.queryRows(
                "SELECT id, reserveddelete FROM characters WHERE accid = ? AND reserveddelete IS NOT NULL ORDER BY id",
                acc.getId());
        for (Map<String, Object> row : rows) {
            result.put(((Number) row.get("id")).intValue(), ((Number) row.get("reserveddelete")).longValue());
        }
        return result;
    }

    public static boolean isPending(int charId) {
        return !DatabaseManager.queryRows("SELECT id FROM characters WHERE id = ? AND reserveddelete IS NOT NULL",
                charId).isEmpty();
    }

    /** Deletes the characters of the account whose time is up (the final deletion {@code finish} does). */
    public static void deleteExpired(Account acc, Consumer<Char> finish) {
        long now = System.currentTimeMillis();
        long wait = waitMillis();
        for (Map.Entry<Integer, Long> entry : pending(acc).entrySet()) {
            if (now - entry.getValue() < wait) {
                continue;
            }
            Char chr = acc.getCharById(entry.getKey());
            if (chr != null) {
                log.info(String.format("[Delete] character %d of account %d: the reserved deletion is up", chr.getId(),
                        acc.getId()));
                finish.accept(chr);
            }
        }
    }
}
