package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.BurningEventEnrollment.Enrollment;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A character's burning-event designations, as committed: read from the database once per login (the first time
 * anything asks) and changed in memory only after an enrollment's commit. Never saved from here: the enrollment
 * tables are the record, so a stale copy can't overwrite them.
 */
public final class BurningEventProgress {
    private static final Logger log = LogManager.getLogger(BurningEventProgress.class);

    private record Key(long runId, Track track) {
    }

    private static volatile BurningEventClaims.Faults readFaults = BurningEventClaims.NO_FAULTS;

    private final int characterId;
    private volatile Map<Key, Enrollment> enrollments;

    /** Swaps the hook run before the designations are read (tests). @return the previous hook */
    public static BurningEventClaims.Faults useReadFaults(BurningEventClaims.Faults faults) {
        BurningEventClaims.Faults old = readFaults;
        readFaults = faults == null ? BurningEventClaims.NO_FAULTS : faults;
        return old;
    }

    public BurningEventProgress(int characterId) {
        this.characterId = characterId;
    }

    public int characterId() {
        return characterId;
    }

    /** @return the character's designation for that run's track */
    public Optional<Enrollment> enrollment(long runId, Track track) {
        return Optional.ofNullable(loaded().get(new Key(runId, track)));
    }

    /** @return every run's designations of this character, oldest run first */
    public List<Enrollment> enrollments() {
        return List.copyOf(loaded().values());
    }

    /** @return whether the committed designations have been read; until then nothing counts as enrolled */
    public boolean isLoaded() {
        return enrollments != null;
    }

    private Map<Key, Enrollment> loaded() {
        Map<Key, Enrollment> res = enrollments;
        if (res != null) {
            return res;
        }
        if (characterId == 0) {
            enrollments = Map.of();
            return enrollments;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            readFaults.at(BurningEventClaims.FAULT_READ);
            List<Enrollment> read = read(con, characterId);
            con.rollback();
            return replace(read);
        } catch (SQLException e) {
            log.error("[Burning events] Could not read the designations of character " + characterId
                    + "; they are read again at the next question", e);
            return Map.of();
        }
    }

    private synchronized Map<Key, Enrollment> replace(List<Enrollment> read) {
        Map<Key, Enrollment> res = new LinkedHashMap<>();
        for (Enrollment e : read) {
            res.put(new Key(e.runId(), e.track()), e);
        }
        enrollments = Collections.unmodifiableMap(res);
        return enrollments;
    }

    /** After the enrollment's commit: the character holds it now. */
    synchronized void publish(Enrollment enrollment) {
        Map<Key, Enrollment> res = new LinkedHashMap<>(loaded());
        res.put(new Key(enrollment.runId(), enrollment.track()), enrollment);
        enrollments = Collections.unmodifiableMap(res);
    }

    /** Forgets what was read, so the next question reads the committed state again. */
    void forget() {
        enrollments = null;
    }

    /** @return the designations that point at this character now, on the caller's connection */
    static List<Enrollment> read(Connection con, int characterId) throws SQLException {
        List<Enrollment> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT e.run_id, e.user_id, e.track, COALESCE(MAX(r.seq), 0), "
                + "e.character_id, e.world_id, e.enrolled_level, e.enrolled_at_ms, e.creation_evidence, "
                + "e.character_created_at_ms, e.state FROM " + BurningEventStore.ENROLLMENTS_TABLE + " e LEFT JOIN "
                + BurningEventEnrollment.RECIPIENTS_TABLE + " r ON r.run_id = e.run_id AND r.user_id = e.user_id "
                + "AND r.track = e.track AND r.character_id = e.character_id WHERE e.character_id = ? AND e.state = ? "
                + "GROUP BY e.run_id, e.user_id, e.track, e.character_id ORDER BY e.run_id, e.track")) {
            ps.setInt(1, characterId);
            ps.setString(2, Enrollment.State.ENROLLED.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(BurningEventEnrollment.enrollment(rs));
                }
            }
        }
        return res;
    }
}
