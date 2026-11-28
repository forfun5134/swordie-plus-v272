package net.swordie.ms.client.character.events;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * A character's Item Burning Plus state as committed: its box or equipment per run and the bindings of each body part
 * to an item row. Read from the database once per login (channel entry asks before the character data goes out) and
 * changed in memory only after a commit. Never saved from here: the progress and binding tables are the record.
 */
public final class ItemBurningProgress {
    private static final Logger log = LogManager.getLogger(ItemBurningProgress.class);

    public static final String PROGRESS_TABLE = "burning_event_item_progress";
    public static final String BINDINGS_TABLE = "burning_event_item_bindings";
    public static final String PROOFS_TABLE = "burning_event_item_boss_proofs";
    public static final String CREST_WEEKS_TABLE = "burning_event_item_crest_weeks";
    public static final String STAGE_CLAIMS_TABLE = "burning_event_item_stage_claims";
    public static final String KEYS_TABLE = "burning_event_item_keys";

    public enum State {
        /** the box was handed out and isn't opened yet */
        BOX,
        /** the box was opened: the equipment is out */
        ACTIVE,
        /** the equipment's time is over: the items are gone and Zero's weapons have their own values back */
        EXPIRED,
        /** Zero's weapons lost the set effect early (Fusion Anvil, Soul Enchanter): they never carry it again */
        RELEASED
    }

    public enum Kind {
        /** an item the box made */
        ISSUED,
        /** a slot whose worn Zero weapon counts toward the Challenger set (the weapon itself never changes) */
        OVERLAY
    }

    /**
     * @param boxItemSn the row id of the box handed out
     * @param setId     the Challenger set issued, 0 before the box is opened
     * @param expiresAt when the equipment (and the unopened box) expire, fixed when the box was handed out
     */
    public record Participation(long runId, int characterId, int userId, int worldId, State state, int stage,
                                long boxItemSn, int setId, Instant expiresAt) {
    }

    /**
     * @param slot     the body part
     * @param itemSn   the item row id
     * @param snapshot for a Zero overlay, the previous weapon set record restored when the overlay ends
     */
    public record Binding(long runId, int characterId, int slot, Kind kind, long itemSn, int itemTemplate, int stage,
                          State state, String snapshot, Instant expiresAt) {
        public boolean active() {
            return state == State.ACTIVE;
        }
    }

    /**
     * @param crests  per run, the Challenge Crests the character holds (credited minus what stages spent)
     * @param ignitia per run, the body parts an Ignitia key lit
     */
    private record Loaded(List<Participation> participations, List<Binding> bindings, Map<Long, Integer> crests,
                          Map<Long, Set<Integer>> ignitia) {
        static final Loaded EMPTY = new Loaded(List.of(), List.of(), Map.of(), Map.of());
    }

    private final int characterId;
    private volatile Loaded loaded;

    public ItemBurningProgress(int characterId) {
        this.characterId = characterId;
    }

    public int characterId() {
        return characterId;
    }

    public List<Participation> participations() {
        return loaded().participations();
    }

    public Optional<Participation> participation(long runId) {
        return participations().stream().filter(p -> p.runId() == runId).findFirst();
    }

    /** @return every binding, active or not */
    public List<Binding> bindings() {
        return loaded().bindings();
    }

    public List<Binding> bindings(long runId) {
        return bindings().stream().filter(b -> b.runId() == runId).toList();
    }

    /** @return whether an issued piece's active binding names this item row (Zero's own weapons are never bound) */
    public boolean binds(long itemSn) {
        if (itemSn <= 0) {
            return false;
        }
        Loaded l = loaded;
        if (l == null) {
            l = loaded();
        }
        for (Binding b : l.bindings()) {
            if (b.active() && b.kind() == Kind.ISSUED && b.itemSn() == itemSn) {
                return true;
            }
        }
        return false;
    }

    public boolean isLoaded() {
        return loaded != null;
    }

    private Loaded loaded() {
        Loaded res = loaded;
        if (res != null) {
            return res;
        }
        if (characterId == 0) {
            loaded = Loaded.EMPTY;
            return loaded;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            Loaded read = read(con, characterId);
            con.rollback();
            loaded = read;
            return read;
        } catch (SQLException | RuntimeException e) {
            // read again on the next question; meanwhile only the pieces' own data (trade, drop) holds them
            log.error("[Burning events] Could not read the Item Burning state of character " + characterId, e);
            return Loaded.EMPTY;
        }
    }

    /** @return the Challenge Crests the character holds in the run */
    public int crests(long runId) {
        return loaded().crests().getOrDefault(runId, 0);
    }

    /** @return the body parts an Ignitia key lit in the run */
    public Set<Integer> ignitia(long runId) {
        return loaded().ignitia().getOrDefault(runId, Set.of());
    }

    /** @return the participation whose equipment is out now, if any (one per character) */
    public Optional<Participation> current() {
        return participations().stream().filter(p -> p.state() == State.ACTIVE).reduce((a, b) -> b);
    }

    /** After a commit: the character holds this state of the run now. */
    synchronized void publish(Participation participation, List<Binding> runBindings) {
        Loaded current = loaded();
        List<Participation> ps = new ArrayList<>(current.participations().stream()
                .filter(p -> p.runId() != participation.runId()).toList());
        ps.add(participation);
        List<Binding> bs = new ArrayList<>(current.bindings().stream()
                .filter(b -> b.runId() != participation.runId()).toList());
        bs.addAll(runBindings);
        loaded = new Loaded(List.copyOf(ps), List.copyOf(bs), current.crests(), current.ignitia());
    }

    /** After a commit: the character holds this many Challenge Crests in the run. */
    synchronized void publishCrests(long runId, int crests) {
        Loaded current = loaded();
        Map<Long, Integer> cs = new HashMap<>(current.crests());
        cs.put(runId, crests);
        loaded = new Loaded(current.participations(), current.bindings(), Map.copyOf(cs), current.ignitia());
    }

    /** After a commit: these body parts carry Ignitia in the run. */
    synchronized void publishIgnitia(long runId, Set<Integer> slots) {
        Loaded current = loaded();
        Map<Long, Set<Integer>> is = new HashMap<>(current.ignitia());
        is.put(runId, Set.copyOf(slots));
        loaded = new Loaded(current.participations(), current.bindings(), current.crests(), Map.copyOf(is));
    }

    /** Forgets what was read, so the next question reads the committed state again. */
    void forget() {
        loaded = null;
    }

    static Loaded read(Connection con, int characterId) throws SQLException {
        List<Participation> ps = new ArrayList<>();
        try (PreparedStatement s = con.prepareStatement("SELECT run_id, character_id, user_id, world_id, state, stage, "
                + "box_item_sn, set_id, expires_at_ms FROM " + PROGRESS_TABLE + " WHERE character_id = ? "
                + "ORDER BY run_id")) {
            s.setInt(1, characterId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    ps.add(participation(rs));
                }
            }
        }
        List<Binding> bs = new ArrayList<>();
        try (PreparedStatement s = con.prepareStatement("SELECT run_id, character_id, slot, kind, item_sn, "
                + "item_template, stage, state, snapshot, expires_at_ms FROM " + BINDINGS_TABLE
                + " WHERE character_id = ? ORDER BY run_id, slot")) {
            s.setInt(1, characterId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    bs.add(binding(rs));
                }
            }
        }
        return new Loaded(List.copyOf(ps), List.copyOf(bs), crests(con, characterId), ignitia(con, characterId));
    }

    /** @return per run, the crests credited over every week minus those the claimed stages spent */
    private static Map<Long, Integer> crests(Connection con, int characterId) throws SQLException {
        Map<Long, Integer> res = new HashMap<>();
        try (PreparedStatement s = con.prepareStatement("SELECT run_id, SUM(credited) FROM " + CREST_WEEKS_TABLE
                + " WHERE character_id = ? GROUP BY run_id")) {
            s.setInt(1, characterId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    res.merge(rs.getLong(1), rs.getInt(2), Integer::sum);
                }
            }
        }
        try (PreparedStatement s = con.prepareStatement("SELECT run_id, SUM(crests_spent) FROM " + STAGE_CLAIMS_TABLE
                + " WHERE character_id = ? GROUP BY run_id")) {
            s.setInt(1, characterId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    res.merge(rs.getLong(1), -rs.getInt(2), Integer::sum);
                }
            }
        }
        return Map.copyOf(res);
    }

    private static Map<Long, Set<Integer>> ignitia(Connection con, int characterId) throws SQLException {
        Map<Long, Set<Integer>> res = new HashMap<>();
        try (PreparedStatement s = con.prepareStatement("SELECT run_id, slot FROM " + KEYS_TABLE
                + " WHERE character_id = ?")) {
            s.setInt(1, characterId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    res.computeIfAbsent(rs.getLong(1), r -> new TreeSet<>()).add(rs.getInt(2));
                }
            }
        }
        Map<Long, Set<Integer>> frozen = new HashMap<>();
        res.forEach((run, slots) -> frozen.put(run, Set.copyOf(slots)));
        return Map.copyOf(frozen);
    }

    static Participation participation(ResultSet rs) throws SQLException {
        return new Participation(rs.getLong(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), State.valueOf(rs.getString(5)),
                rs.getInt(6), rs.getLong(7), rs.getInt(8), Instant.ofEpochMilli(rs.getLong(9)));
    }

    static Binding binding(ResultSet rs) throws SQLException {
        return new Binding(rs.getLong(1), rs.getInt(2), rs.getInt(3), Kind.valueOf(rs.getString(4)), rs.getLong(5),
                rs.getInt(6), rs.getInt(7), State.valueOf(rs.getString(8)), rs.getString(9),
                Instant.ofEpochMilli(rs.getLong(10)));
    }
}
