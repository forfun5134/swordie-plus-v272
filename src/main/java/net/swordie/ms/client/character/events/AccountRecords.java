package net.swordie.ms.client.character.events;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Account-wide quest-ex records (table account_event_record, migration V351): what GMS shares between the characters
 * of an account for an event. A change reads the records it needs with their rows locked, decides, and writes them in
 * one transaction, so two characters of an account (or two packets) never both get a reward.
 */
public final class AccountRecords {

    private static final Logger log = LogManager.getLogger(AccountRecords.class);

    private AccountRecords() {
    }

    /** "k=v;k=v" as a map that keeps the keys' order. */
    public static Map<String, String> parse(String value) {
        Map<String, String> map = new LinkedHashMap<>();
        if (value == null) {
            return map;
        }
        for (String part : value.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                map.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return map;
    }

    public static String format(Map<String, String> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    public static int intOf(Map<String, String> map, String key) {
        try {
            return Integer.parseInt(map.getOrDefault(key, "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** What a change decided: whether the edited maps are written, and what the caller does afterwards. */
    public record Outcome<T>(boolean write, T value) {
        public static <T> Outcome<T> keep(T value) {
            return new Outcome<>(false, value);
        }

        public static <T> Outcome<T> write(T value) {
            return new Outcome<>(true, value);
        }
    }

    /** @return the account's records (empty maps for those it has none of), or null when they couldn't be read */
    public static Map<Integer, Map<String, String>> load(int accountId, int... recordIds) {
        Outcome<Map<Integer, Map<String, String>>> read = change(accountId, recordIds, Outcome::keep);
        return read == null ? null : read.value();
    }

    /**
     * Reads the records with their rows locked, lets the change edit the maps and writes them when it says so.
     *
     * @return what the change decided, or null when the database failed (nothing was written then)
     */
    public static <T> Outcome<T> change(int accountId, int[] recordIds,
                                        Function<Map<Integer, Map<String, String>>, Outcome<T>> change) {
        if (accountId <= 0) {
            return null;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                Map<Integer, Map<String, String>> records = new LinkedHashMap<>();
                for (int id : recordIds) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT value FROM account_event_record WHERE accountid = ? AND recordid = ? FOR UPDATE")) {
                        ps.setInt(1, accountId);
                        ps.setInt(2, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                records.put(id, parse(rs.getString(1)));
                            } else {
                                records.put(id, new LinkedHashMap<>());
                            }
                        }
                    }
                }
                Outcome<T> result = change.apply(records);
                if (result != null && result.write()) {
                    for (int id : recordIds) {
                        try (PreparedStatement ps = con.prepareStatement("INSERT INTO account_event_record "
                                + "(accountid, recordid, value) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE value = VALUES(value)")) {
                            ps.setInt(1, accountId);
                            ps.setInt(2, id);
                            ps.setString(3, format(records.get(id)));
                            ps.executeUpdate();
                        }
                    }
                }
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(auto);
            }
        } catch (Exception e) {
            log.error("Account records " + Arrays.toString(recordIds) + " of account " + accountId
                    + " could not be changed", e);
            return null;
        }
    }
}
