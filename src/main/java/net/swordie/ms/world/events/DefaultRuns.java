package net.swordie.ms.world.events;

import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.loaders.DataTable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * The runs a server schedules for itself (resources/data/burning-events/default-runs.tsv), each once: the
 * burning_event_default_runs row (V330) records that it was, in the transaction that schedules it.
 */
public final class DefaultRuns {

    public static final String MIGRATION = "V330_Burning_Event_Default_Runs.sql";
    public static final String TABLE = "burning_event_default_runs";
    static final String FILE = "burning-events/default-runs";
    private static final String SEPARATOR = ",";

    /** the key the 271.5 server recorded its default run under */
    public static final String OLD_DEFAULT = "hyper-beyond-2026-11";
    /** the default run that takes the old one's place */
    public static final String V272 = "v272-2026-11";
    /** a worlds cell naming every registry world (that has the requirement on) */
    static final String EVERY_WORLD = "*";
    /** a cell that names nothing */
    static final String NONE = "-";

    /**
     * One default run: its key in the table, and the draft it schedules.
     *
     * @param worlds   the worlds it is held in; empty for every registry world that has {@code requires} on
     * @param preset   the preset ({@link EventPresets}) its settings are filled from
     * @param requires the world setting a world must have on to take the run; while no open registry world has, the
     *                 run waits unrecorded. Null for none
     * @param replaces the key of the default run this one takes the place of, null for none
     */
    public record DefaultRun(String key, String name, Set<Integer> worlds, Set<Track> tracks, Instant start,
                             Instant end, String preset, Feature requires, String replaces) {
        public DefaultRun {
            worlds = Set.copyOf(worlds);
            tracks = Set.copyOf(tracks);
        }

        /** @return whether the world is one this run is held in, if it is open */
        boolean takes(int worldId) {
            return (worlds.isEmpty() || worlds.contains(worldId))
                    && (requires == null || ServerFeatures.forWorld(worldId).on(requires));
        }
    }

    private static final Supplier<List<DefaultRun>> RUNS = DataTable.cached(FILE, DefaultRuns::build);

    private DefaultRuns() {
    }

    public static List<DefaultRun> all() {
        return RUNS.get();
    }

    private static List<DefaultRun> build(DataTable table) {
        List<DefaultRun> res = new ArrayList<>();
        for (DataTable.Row row : table.rows()) {
            Set<Track> tracks = EnumSet.noneOf(Track.class);
            for (String track : row.str("tracks").split(SEPARATOR)) {
                tracks.add(Track.valueOf(track.trim()));
            }
            Set<Integer> worlds = new TreeSet<>();
            String worldCell = row.str("worlds").trim();
            if (!worldCell.equals(EVERY_WORLD)) {
                for (String world : worldCell.split(SEPARATOR)) {
                    worlds.add(Integer.parseInt(world.trim()));
                }
            }
            String requires = cell(row, "requires");
            Feature feature = requires == null ? null : Feature.getByKey(requires);
            if (requires != null && feature == null) {
                throw new IllegalArgumentException(FILE + ".tsv line " + row.line() + ": no world setting " + requires);
            }
            res.add(new DefaultRun(row.str("key").trim(), row.str("name").trim(), worlds, tracks,
                    Instant.parse(row.str("start").trim()), Instant.parse(row.str("end").trim()),
                    row.str("preset").trim(), feature, cell(row, "replaces")));
        }
        return List.copyOf(res);
    }

    /** @return the cell, null when it names nothing */
    private static String cell(DataTable.Row row, String column) {
        String value = row.str(column).trim();
        return value.isEmpty() || value.equals(NONE) ? null : value;
    }

    /** @return the run the default was recorded with; empty when it wasn't recorded or was left out */
    static Optional<Long> runOf(Connection con, String key) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id FROM " + TABLE + " WHERE default_key = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                long id = rs.getLong(1);
                return rs.wasNull() ? Optional.empty() : Optional.of(id);
            }
        }
    }

    /** @return whether the default run was recorded already (scheduled or left out) */
    static boolean recorded(Connection con, String key) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + TABLE + " WHERE default_key = ? FOR UPDATE")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** @param runId the run it scheduled, null when it was left out */
    static void record(Connection con, String key, Long runId, Instant now) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE
                + " (default_key, run_id, recorded_at_ms) VALUES (?, ?, ?)")) {
            ps.setString(1, key);
            if (runId == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, runId);
            }
            ps.setLong(3, now.toEpochMilli());
            ps.executeUpdate();
        }
    }
}
