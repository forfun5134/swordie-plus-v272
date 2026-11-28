package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningRewards;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.events.BurningEventClaims;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * How many logins of a run have taken each burning level reward, by {@link net.swordie.ms.client.character.BurningRewards.Reward#key()}:
 * Hyper Burning MAX's gifts are the run's own claims, Beyond's are claimed in the Beyond window and kept per account.
 */
public final class RewardClaims {

    private static final String HYPER_GIFTS = "SELECT SUBSTRING(claim_key, ?), COUNT(DISTINCT user_id) FROM "
            + BurningEventStore.CLAIMS_TABLE + " WHERE run_id = ? AND track = ? AND claim_key LIKE ? "
            + "GROUP BY claim_key";
    private static final String BEYOND_LEVELS = "SELECT c.rkey, COUNT(DISTINCT e.user_id) FROM "
            + BurningEventStore.ENROLLMENTS_TABLE + " e JOIN accounts a ON a.userid = e.user_id JOIN "
            + SwordieCoinRewards.TABLE + " c ON c.accid = a.id WHERE e.run_id = ? AND e.track = ? AND c.kind = ? "
            + "AND c.period = ? AND c.rkey LIKE ? GROUP BY c.rkey";

    private static final String KEY_SEPARATOR = ":";

    private RewardClaims() {
    }

    /** @return the number of the run's logins that took each reward; a reward nobody took is left out */
    public static Map<String, Integer> counts(Connection con, long runId) throws SQLException {
        Map<String, Integer> res = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(HYPER_GIFTS)) {
            ps.setInt(1, BurningEventClaims.GIFT_PREFIX.length() + 1);
            ps.setLong(2, runId);
            ps.setString(3, Track.HYPER_MAX.name());
            ps.setString(4, BurningEventClaims.GIFT_PREFIX + "%");
            read(ps, res);
        }
        try (PreparedStatement ps = con.prepareStatement(BEYOND_LEVELS)) {
            ps.setLong(1, runId);
            ps.setString(2, Track.BEYOND.name());
            ps.setString(3, BurningRewards.LEDGER_KIND);
            ps.setString(4, SwordieCoinRewards.EVER);
            ps.setString(5, Kind.BEYOND.name().toLowerCase(Locale.ROOT) + KEY_SEPARATOR + "%");
            read(ps, res);
        }
        return res;
    }

    private static void read(PreparedStatement ps, Map<String, Integer> into) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                into.merge(rs.getString(1), rs.getInt(2), Integer::sum);
            }
        }
    }
}
