package net.swordie.ms.client.character.home;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A character's Home in the database (sql/migration/V352_Home.sql): the house (Construction template, chosen parts,
 * unlocked templates, when a rebuild ends) and the furnishings, placed or in storage. A failed read or write is logged
 * and the Home carries on from memory.
 */
final class HomeStore {
    private static final Logger log = LogManager.getLogger(HomeStore.class);

    record SavedHouse(int template, Map<Integer, Integer> picks, Set<Integer> unlocked, Set<Integer> parts,
                      long rebuildUntil) {
    }

    record SavedPiece(long sn, int itemId, boolean placed, int template, int gridKey, int x, int y, boolean flip) {
    }

    private HomeStore() {
    }

    /**
     * The character whose saved Home the given character's account uses (Home.key): the account's saved house with the
     * most furnishings, then the lowest character id; the character itself when its account has none.
     */
    static int accountHomeOf(int charId) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT h.character_id FROM homes h JOIN characters c ON c.id = h.character_id "
                             + "WHERE c.accid = (SELECT accid FROM characters WHERE id = ?) "
                             + "ORDER BY (SELECT COUNT(*) FROM home_furniture f WHERE f.character_id = h.character_id) "
                             + "DESC, h.character_id LIMIT 1")) {
            ps.setInt(1, charId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : charId;
            }
        } catch (Exception e) {
            log.error("[Home] couldn't look up the account Home of character " + charId, e);
            return charId;
        }
    }

    /**
     * Whether another character of this character's account (accounts are per world here) has finished the [Home]
     * tutorial (its last quest, 64610, completed).
     */
    static boolean accountFinishedTutorial(int charId, int lastTutorialQuest) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM characters c JOIN quests q ON q.questmanager_id = c.questmanager "
                             + "WHERE c.accid = (SELECT accid FROM characters WHERE id = ?) AND c.id <> ? "
                             + "AND q.qrkey = ? AND q.status = 2 LIMIT 1")) {
            ps.setInt(1, charId);
            ps.setInt(2, charId);
            ps.setInt(3, lastTutorialQuest);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            log.error("[Home] couldn't check the account's Home tutorial for character " + charId, e);
            return false;
        }
    }

    /** The saved house, or null when there is none (or the database can't be read). */
    static SavedHouse loadHouse(int charId) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT template, picks, unlocked, parts, rebuild_until FROM homes WHERE character_id = ?")) {
            ps.setInt(1, charId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new SavedHouse(rs.getInt("template"), parsePicks(rs.getString("picks")),
                        parseSet(rs.getString("unlocked")), parseSet(rs.getString("parts")), rs.getLong("rebuild_until"));
            }
        } catch (Exception e) {
            log.error("[Home] couldn't read the house of character " + charId, e);
            return null;
        }
    }

    static void saveHouse(int charId, int template, Map<Integer, Integer> picks, Set<Integer> unlocked,
                          Set<Integer> parts, long rebuildUntil) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO homes (character_id, template, picks, unlocked, "
                     + "parts, rebuild_until) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE template = "
                     + "VALUES(template), picks = VALUES(picks), unlocked = VALUES(unlocked), parts = VALUES(parts), "
                     + "rebuild_until = VALUES(rebuild_until)")) {
            ps.setInt(1, charId);
            ps.setInt(2, template);
            ps.setString(3, picks.entrySet().stream().map(e -> e.getKey() + ":" + e.getValue())
                    .collect(Collectors.joining(";")));
            ps.setString(4, unlocked.stream().sorted().map(String::valueOf).collect(Collectors.joining(",")));
            ps.setString(5, parts.stream().sorted().map(String::valueOf).collect(Collectors.joining(",")));
            ps.setLong(6, rebuildUntil);
            ps.executeUpdate();
            con.commit(); // the pool doesn't auto-commit: the house was never saved before this
        } catch (Exception e) {
            log.error("[Home] couldn't save the house of character " + charId, e);
        }
    }

    /** The furnishings registered in the Collection tab, in the order they came in; null when none were saved yet. */
    static List<Integer> loadCollected(int charId) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT item_id FROM home_collections WHERE character_id = ? ORDER BY seq")) {
            ps.setInt(1, charId);
            List<Integer> items = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(rs.getInt(1));
                }
            }
            return items.isEmpty() ? null : items;
        } catch (Exception e) {
            log.error("[Home] couldn't read the collections of character " + charId, e);
            return null;
        }
    }

    static void saveCollected(int charId, int itemId, int seq) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT IGNORE INTO home_collections (character_id, item_id, seq) VALUES (?, ?, ?)")) {
            ps.setInt(1, charId);
            ps.setInt(2, itemId);
            ps.setInt(3, seq);
            ps.executeUpdate();
            con.commit(); // the pool doesn't auto-commit
        } catch (Exception e) {
            log.error("[Home] couldn't save a collection item of character " + charId, e);
        }
    }

    /** Forgets the character's house and furnishings (a replayed tutorial starts from a new house, as in GMS). */
    static String deleteHome(int charId) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement house = con.prepareStatement("DELETE FROM homes WHERE character_id = ?");
             PreparedStatement furniture = con.prepareStatement("DELETE FROM home_furniture WHERE character_id = ?");
             PreparedStatement collected = con.prepareStatement("DELETE FROM home_collections WHERE character_id = ?")) {
            house.setInt(1, charId);
            int houses = house.executeUpdate();
            furniture.setInt(1, charId);
            int pieces = furniture.executeUpdate();
            collected.setInt(1, charId);
            int items = collected.executeUpdate();
            con.commit(); // the pool doesn't auto-commit (HikariCPDataSource): without this the delete rolls back
            return String.format("deleted %d house row(s), %d furniture row(s) and %d collection row(s)", houses, pieces,
                    items);
        } catch (Exception e) {
            log.error("[Home] couldn't delete the house of character " + charId, e);
            return "couldn't delete the house: " + e;
        }
    }

    /** The saved furnishings in SN order, or null when there are none (or the database can't be read). */
    static List<SavedPiece> loadFurniture(int charId) {
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT sn, item_id, placed, template, grid_key, x, y, flip "
                     + "FROM home_furniture WHERE character_id = ? ORDER BY sn")) {
            ps.setInt(1, charId);
            List<SavedPiece> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new SavedPiece(rs.getLong("sn"), rs.getInt("item_id"), rs.getBoolean("placed"),
                            rs.getInt("template"), rs.getInt("grid_key"), rs.getInt("x"), rs.getInt("y"),
                            rs.getBoolean("flip")));
                }
            }
            return out.isEmpty() ? null : out;
        } catch (Exception e) {
            log.error("[Home] couldn't read the furnishings of character " + charId, e);
            return null;
        }
    }

    /** Replaces the character's saved furnishings with these. */
    static void saveFurniture(int charId, List<SavedPiece> pieces) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement del = con.prepareStatement("DELETE FROM home_furniture WHERE character_id = ?");
                 PreparedStatement ins = con.prepareStatement("INSERT INTO home_furniture (character_id, sn, item_id, "
                         + "placed, template, grid_key, x, y, flip) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                del.setInt(1, charId);
                del.executeUpdate();
                for (SavedPiece p : pieces) {
                    ins.setInt(1, charId);
                    ins.setLong(2, p.sn());
                    ins.setInt(3, p.itemId());
                    ins.setBoolean(4, p.placed());
                    ins.setInt(5, p.template());
                    ins.setInt(6, p.gridKey());
                    ins.setInt(7, p.x());
                    ins.setInt(8, p.y());
                    ins.setBoolean(9, p.flip());
                    ins.addBatch();
                }
                ins.executeBatch();
                con.commit();
            } catch (Exception e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            log.error("[Home] couldn't save the furnishings of character " + charId, e);
        }
    }

    private static Map<Integer, Integer> parsePicks(String s) {
        Map<Integer, Integer> out = new HashMap<>();
        if (s != null) {
            for (String part : s.split(";")) {
                int c = part.indexOf(':');
                if (c > 0) {
                    try {
                        out.put(Integer.parseInt(part.substring(0, c)), Integer.parseInt(part.substring(c + 1)));
                    } catch (NumberFormatException ignored) {
                        // a damaged entry is skipped
                    }
                }
            }
        }
        return out;
    }

    private static Set<Integer> parseSet(String s) {
        Set<Integer> out = new HashSet<>();
        if (s != null) {
            for (String part : s.split(",")) {
                try {
                    out.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException ignored) {
                    // blank
                }
            }
        }
        return out;
    }
}
