package net.swordie.ms.client.friend;

import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * The linked_rings table (V318): one row per ring pair. The names come from the characters' own rows, so a renamed
 * character shows its new name to its partner.
 * Contributed by sn00py (from the Discord).
 */
final class FriendshipPairStore {

    private FriendshipPairStore() {
    }

    static List<FriendshipPair> loadAll() throws SQLException {
        List<FriendshipPair> pairs = new ArrayList<>();
        try (Connection db = HikariCPDataSource.getConnection();
             PreparedStatement s = db.prepareStatement(
                     "SELECT r.id, r.ring_kind, r.world_id, r.item_id, r.char_a, a.name, r.ring_a, r.char_b, b.name, "
                             + "r.ring_b, r.unlinked_by FROM linked_rings r "
                             + "JOIN characterstats a ON a.characterid = r.char_a "
                             + "JOIN characterstats b ON b.characterid = r.char_b ORDER BY r.id");
             ResultSet r = s.executeQuery()) {
            while (r.next()) {
                FriendshipPair.Kind kind = FriendshipPair.Kind.getByValue(r.getInt(2));
                if (kind == null) {
                    continue;
                }
                pairs.add(new FriendshipPair(r.getLong(1), kind, r.getInt(3), r.getInt(4),
                        r.getInt(5), r.getString(6), r.getLong(7),
                        r.getInt(8), r.getString(9), r.getLong(10), r.getInt(11)));
            }
        }
        return pairs;
    }

    /** @return the new row's id */
    static long insert(FriendshipPair.Kind kind, int worldId, int itemId, int charA, long ringA, int charB, long ringB)
            throws SQLException {
        try (Connection db = HikariCPDataSource.getConnection();
             PreparedStatement s = db.prepareStatement(
                     "INSERT INTO linked_rings (ring_kind, world_id, item_id, char_a, ring_a, char_b, ring_b) "
                             + "VALUES (?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            s.setInt(1, kind.getValue());
            s.setInt(2, worldId);
            s.setInt(3, itemId);
            s.setInt(4, charA);
            s.setLong(5, ringA);
            s.setInt(6, charB);
            s.setLong(7, ringB);
            s.executeUpdate();
            try (ResultSet keys = s.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("linked_rings gave no id");
                }
                return keys.getLong(1);
            }
        }
    }

    static void markUnlinked(long id, int byCharId) throws SQLException {
        try (Connection db = HikariCPDataSource.getConnection();
             PreparedStatement s = db.prepareStatement("UPDATE linked_rings SET unlinked_by = ? WHERE id = ?")) {
            s.setInt(1, byCharId);
            s.setLong(2, id);
            s.executeUpdate();
        }
    }

    static void delete(long id) throws SQLException {
        try (Connection db = HikariCPDataSource.getConnection();
             PreparedStatement s = db.prepareStatement("DELETE FROM linked_rings WHERE id = ?")) {
            s.setLong(1, id);
            s.executeUpdate();
        }
    }
}
