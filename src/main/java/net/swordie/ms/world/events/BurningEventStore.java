package net.swordie.ms.world.events;

import net.swordie.ms.client.character.events.BurningEventEnrollment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The burning-event run rows (V321). Every method works on the caller's connection and transaction, so a run change
 * and the writes that belong with it commit together; none commits or rolls back.
 */
public final class BurningEventStore {

    public static final String MIGRATION = "V321_Burning_Event_Runs.sql";
    public static final String RUNS_TABLE = "burning_event_runs";
    public static final String WORLDS_TABLE = "burning_event_run_worlds";
    public static final String TRACKS_TABLE = "burning_event_run_tracks";
    public static final String ENROLLMENTS_TABLE = "burning_event_enrollments";
    public static final String CLAIMS_TABLE = "burning_event_claims";
    private static final String RUN_WORLDS = "SELECT run_id, world_id FROM " + WORLDS_TABLE;
    private static final String RUN_WORLDS_SHARED = RUN_WORLDS + " FOR SHARE";
    private static final String RUN_TRACKS = "SELECT run_id, track FROM " + TRACKS_TABLE;
    /** one locking read per table a participant leaves a row in */
    private static final List<String> PARTICIPANT_READS = List.of(
            "SELECT 1 FROM " + ENROLLMENTS_TABLE + " WHERE run_id = ? LIMIT 1 FOR SHARE",
            "SELECT 1 FROM " + BurningEventEnrollment.RECIPIENTS_TABLE + " WHERE run_id = ? LIMIT 1 FOR SHARE",
            "SELECT 1 FROM " + CLAIMS_TABLE + " WHERE run_id = ? LIMIT 1 FOR SHARE");
    private static final String RUN_TRACKS_SHARED = RUN_TRACKS + " FOR SHARE";
    /** quota_scope: one allowance per run, track and login */
    static final String LOGIN_SCOPE = "LOGIN";

    private static final String COLUMNS = "id, name, profile_id, starts_at_ms, ends_at_ms, claims_end_at_ms, "
            + "equipment_expires_at_ms, ended_early_at_ms, cancelled_at_ms, recorded_phase, revision, created_by, "
            + "created_at_ms";

    private BurningEventStore() {
    }

    /**
     * @return every run, oldest first; with lock, locked until the caller's transaction ends so changes queue. The
     * runs are locked first, then their worlds and tracks shared: the order a player's action takes (its run row, then
     * the foreign key's shared lock on the run's track), so the two never wait on each other in a circle.
     */
    public static List<BurningEventRun> readAll(Connection con, boolean lock) throws SQLException {
        Map<Long, Set<Integer>> worlds = new TreeMap<>();
        Map<Long, Set<Track>> tracks = new TreeMap<>();
        if (lock) {
            try (PreparedStatement ps = con.prepareStatement("SELECT id FROM " + RUNS_TABLE + " ORDER BY id FOR UPDATE")) {
                ps.executeQuery().close();
            }
        }
        try (PreparedStatement ps = con.prepareStatement(lock ? RUN_WORLDS_SHARED : RUN_WORLDS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                worlds.computeIfAbsent(rs.getLong(1), k -> new TreeSet<>()).add(rs.getInt(2));
            }
        }
        try (PreparedStatement ps = con.prepareStatement(lock ? RUN_TRACKS_SHARED : RUN_TRACKS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tracks.computeIfAbsent(rs.getLong(1), k -> EnumSet.noneOf(Track.class)).add(track(rs.getString(2)));
            }
        }
        List<BurningEventRun> runs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + RUNS_TABLE
                + " ORDER BY id" + (lock ? " FOR UPDATE" : ""));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong(1);
                runs.add(run(rs, worlds.getOrDefault(id, Set.of()), tracks.getOrDefault(id, Set.of())));
            }
        }
        return Collections.unmodifiableList(runs);
    }

    /** @return the run, or null */
    public static BurningEventRun read(Connection con, long id) throws SQLException {
        for (BurningEventRun run : readAll(con, false)) {
            if (run.id() == id) {
                return run;
            }
        }
        return null;
    }

    /** @return the run locked until the caller's transaction ends, or null */
    public static BurningEventRun lock(Connection con, long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM " + RUNS_TABLE + " WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
            }
        }
        return read(con, id);
    }

    /** @return the new run's id */
    static long insert(Connection con, RunDraft draft, RunPhase phase, String actor, Instant now) throws SQLException {
        long id;
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + RUNS_TABLE + " (name, profile_id, "
                + "starts_at_ms, ends_at_ms, claims_end_at_ms, equipment_expires_at_ms, quota_scope, recorded_phase, "
                + "phase_recorded_at_ms, created_by, created_at_ms, updated_by, updated_at_ms) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            int i = config(ps, draft);
            ps.setString(i++, LOGIN_SCOPE);
            ps.setString(i++, phase.name());
            ps.setLong(i++, now.toEpochMilli());
            ps.setString(i++, actor);
            ps.setLong(i++, now.toEpochMilli());
            ps.setString(i++, actor);
            ps.setLong(i, now.toEpochMilli());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
        }
        writeMembers(con, id, draft.worlds(), draft.tracks());
        return id;
    }

    /**
     * Only the worlds and tracks that changed are written: enrollments and claims refer to a run's track rows.
     *
     * @return whether the run was at that revision and is now changed (false: nothing written)
     */
    static boolean update(Connection con, long id, long expectedRevision, RunDraft before, RunDraft draft,
                          String actor, Instant now) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + RUNS_TABLE + " SET name = ?, profile_id = ?, "
                + "starts_at_ms = ?, ends_at_ms = ?, claims_end_at_ms = ?, equipment_expires_at_ms = ?, "
                + "revision = revision + 1, updated_by = ?, updated_at_ms = ? WHERE id = ? AND revision = ?")) {
            int i = config(ps, draft);
            ps.setString(i++, actor);
            ps.setLong(i++, now.toEpochMilli());
            ps.setLong(i++, id);
            ps.setLong(i, expectedRevision);
            if (ps.executeUpdate() != 1) {
                return false;
            }
        }
        Set<Integer> removedWorlds = new TreeSet<>(before.worlds());
        removedWorlds.removeAll(draft.worlds());
        Set<Track> removedTracks = EnumSet.noneOf(Track.class);
        removedTracks.addAll(before.tracks());
        removedTracks.removeAll(draft.tracks());
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + WORLDS_TABLE
                + " WHERE run_id = ? AND world_id = ?")) {
            for (int worldId : removedWorlds) {
                ps.setLong(1, id);
                ps.setInt(2, worldId);
                ps.executeUpdate();
            }
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TRACKS_TABLE
                + " WHERE run_id = ? AND track = ?")) {
            for (Track track : removedTracks) {
                ps.setLong(1, id);
                ps.setString(2, track.name());
                ps.executeUpdate();
            }
        }
        Set<Integer> addedWorlds = new TreeSet<>(draft.worlds());
        addedWorlds.removeAll(before.worlds());
        Set<Track> addedTracks = EnumSet.noneOf(Track.class);
        addedTracks.addAll(draft.tracks());
        addedTracks.removeAll(before.tracks());
        writeMembers(con, id, addedWorlds, addedTracks);
        return true;
    }

    /** Records a change of the run's settings: who and when, and the next revision. @return whether it was at that one */
    static boolean touch(Connection con, long id, long expectedRevision, String actor, Instant now)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + RUNS_TABLE + " SET revision = revision + 1, "
                + "updated_by = ?, updated_at_ms = ? WHERE id = ? AND revision = ?")) {
            ps.setString(1, actor);
            ps.setLong(2, now.toEpochMilli());
            ps.setLong(3, id);
            ps.setLong(4, expectedRevision);
            return ps.executeUpdate() == 1;
        }
    }

    /** Cancels (cancelled) or ends early (ended) a run at that revision. @return whether it was changed */
    static boolean settle(Connection con, long id, long expectedRevision, boolean cancelled, RunPhase phase,
                          String actor, Instant at) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + RUNS_TABLE + " SET "
                + (cancelled ? "cancelled_at_ms" : "ended_early_at_ms") + " = ?, recorded_phase = ?, "
                + "phase_recorded_at_ms = ?, revision = revision + 1, updated_by = ?, updated_at_ms = ? "
                + "WHERE id = ? AND revision = ?")) {
            ps.setLong(1, at.toEpochMilli());
            ps.setString(2, phase.name());
            ps.setLong(3, at.toEpochMilli());
            ps.setString(4, actor);
            ps.setLong(5, at.toEpochMilli());
            ps.setLong(6, id);
            ps.setLong(7, expectedRevision);
            return ps.executeUpdate() == 1;
        }
    }

    /** Records a phase a reconciliation saw. @return whether this call moved it (false: someone else already did) */
    static boolean recordPhase(Connection con, long id, RunPhase from, RunPhase to, Instant at) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + RUNS_TABLE + " SET recorded_phase = ?, "
                + "phase_recorded_at_ms = ? WHERE id = ? AND recorded_phase = ?")) {
            ps.setString(1, to.name());
            ps.setLong(2, at.toEpochMilli());
            ps.setLong(3, id);
            ps.setString(4, from.name());
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * @return whether anyone took part in the run: an enrollment, a recipient or a claim (an 11-stage start is a
     * claim row). The reads lock, so nobody joins the run before the caller's transaction ends.
     */
    static boolean hasParticipants(Connection con, long runId) throws SQLException {
        for (String sql : PARTICIPANT_READS) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setLong(1, runId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * @return each run's places per track (a login's, or with an account-world limit each character's), deleted
     * characters' included; a replacement takes its deleted Hyper character's place
     */
    public static Map<Long, Map<Track, Integer>> participantCounts(Connection con) throws SQLException {
        Map<Long, Map<Track, Integer>> res = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id, track, COUNT(*) FROM " + ENROLLMENTS_TABLE
                + " GROUP BY run_id, track ORDER BY run_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                res.computeIfAbsent(rs.getLong(1), k -> new EnumMap<>(Track.class))
                        .put(track(rs.getString(2)), rs.getInt(3));
            }
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id, COUNT(*) FROM " + CLAIMS_TABLE
                + " WHERE track = ? AND claim_key LIKE ? GROUP BY run_id ORDER BY run_id")) {
            ps.setString(1, Track.ITEM_BURNING_PLUS.name());
            ps.setString(2, ELEVEN_STAGE_START + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.computeIfAbsent(rs.getLong(1), k -> new EnumMap<>(Track.class))
                            .merge(Track.ITEM_BURNING_PLUS, rs.getInt(2), Integer::sum);
                }
            }
        }
        return res;
    }

    /**
     * The claim key of an account's start of v272's 11-stage Item Burning Plus under a run: one row per run and
     * account, naming the character, written with the account's ledger row and the gear.
     */
    public static final String ELEVEN_STAGE_START = "eleven-start:";
    private static final String CLAIM_APPLIED = "APPLIED";

    /** Writes an account's 11-stage start of the run on the caller's transaction. */
    public static void insertElevenStageStart(Connection con, long runId, int userId, int accountId, int characterId,
                                              int worldId, Instant now, String receipt) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + CLAIMS_TABLE + " (run_id, user_id, track, "
                + "claim_key, character_id, world_id, state, created_at_ms, applied_at_ms, receipt) VALUES (?, ?, ?, ?, "
                + "?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, runId);
            ps.setInt(2, userId);
            ps.setString(3, Track.ITEM_BURNING_PLUS.name());
            ps.setString(4, ELEVEN_STAGE_START + accountId);
            ps.setInt(5, characterId);
            ps.setInt(6, worldId);
            ps.setString(7, CLAIM_APPLIED);
            ps.setLong(8, now.toEpochMilli());
            ps.setLong(9, now.toEpochMilli());
            ps.setString(10, receipt);
            ps.executeUpdate();
        }
    }

    /** @return the runs in which the character started the 11 stages */
    public static List<Long> elevenStageStarts(Connection con, int characterId) throws SQLException {
        List<Long> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id FROM " + CLAIMS_TABLE + " WHERE character_id = "
                + "? AND track = ? AND claim_key LIKE ? ORDER BY run_id")) {
            ps.setInt(1, characterId);
            ps.setString(2, Track.ITEM_BURNING_PLUS.name());
            ps.setString(3, ELEVEN_STAGE_START + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getLong(1));
                }
            }
        }
        return res;
    }

    private static int config(PreparedStatement ps, RunDraft draft) throws SQLException {
        ps.setString(1, draft.name());
        ps.setString(2, draft.profileId());
        ps.setLong(3, draft.start().toEpochMilli());
        ps.setLong(4, draft.end().toEpochMilli());
        ps.setLong(5, draft.claimDeadline().toEpochMilli());
        ps.setLong(6, draft.equipmentExpiry().toEpochMilli());
        return 7;
    }

    private static void writeMembers(Connection con, long id, Set<Integer> worlds, Set<Track> tracks)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + WORLDS_TABLE + " (run_id, world_id) "
                + "VALUES (?, ?)")) {
            for (int worldId : worlds) {
                ps.setLong(1, id);
                ps.setInt(2, worldId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TRACKS_TABLE + " (run_id, track) "
                + "VALUES (?, ?)")) {
            for (Track track : tracks) {
                ps.setLong(1, id);
                ps.setString(2, track.name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static BurningEventRun run(ResultSet rs, Set<Integer> worlds, Set<Track> tracks) throws SQLException {
        RunDraft config = new RunDraft(rs.getString(2), worlds, tracks, instant(rs, 4), instant(rs, 5),
                instant(rs, 6), instant(rs, 7), rs.getString(3));
        return new BurningEventRun(rs.getLong(1), config, instant(rs, 8), instant(rs, 9),
                RunPhase.valueOf(rs.getString(10)), rs.getLong(11), rs.getString(12), instant(rs, 13));
    }

    private static Instant instant(ResultSet rs, int column) throws SQLException {
        long ms = rs.getLong(column);
        return rs.wasNull() ? null : Instant.ofEpochMilli(ms);
    }

    private static Track track(String name) throws SQLException {
        try {
            return Track.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new SQLException("Unknown burning-event track " + name, e);
        }
    }
}
