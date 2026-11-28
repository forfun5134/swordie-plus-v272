package net.swordie.ms.world.events;

/**
 * A run change the rules don't allow, or one made against an older revision. Nothing was written. It names, where
 * known, the draft field, track, world and run it is about, so a host's form can point at them.
 */
public final class BurningEventRefusal extends Exception {

    public enum Reason {
        INVALID_NAME,
        NO_WORLDS,
        NO_TRACKS,
        BAD_CHRONOLOGY,
        START_IN_PAST,
        UNKNOWN_PROFILE,
        TRACK_UNAVAILABLE,
        TERA_NEEDS_HYPER,
        /** the event is held in Challenger worlds only, and none of the run's worlds is one */
        NEEDS_CHALLENGER_WORLD,
        UNKNOWN_WORLD,
        /** the world is in the registry but not open to players now */
        WORLD_NOT_OPEN,
        OVERLAP,
        NOT_FOUND,
        STALE_REVISION,
        NOT_EDITABLE,
        NOT_CANCELLABLE,
        NOT_ACTIVE,
        /** a run setting's value doesn't pass its checks */
        INVALID_SETTING,
        /** the setting isn't one the run's event can change */
        UNKNOWN_SETTING,
        /** there is no preset by that name */
        UNKNOWN_PRESET
    }

    private final Reason reason;
    private RunDraft.Field field;
    private Track track;
    private Integer worldId;
    private Long runId;
    private Long expectedRevision;
    private Long revision;
    private String key;
    private RunRewards.Problem problem;

    BurningEventRefusal(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    /** @return the draft field it is about, or null */
    public RunDraft.Field field() {
        return field;
    }

    /** @return the track it is about, or null */
    public Track track() {
        return track;
    }

    /** @return a world it is about, or null */
    public Integer worldId() {
        return worldId;
    }

    /** @return the run it is about (for an overlap, the other run), or null */
    public Long runId() {
        return runId;
    }

    /** @return the revision the change was made against, or null */
    public Long expectedRevision() {
        return expectedRevision;
    }

    /** @return the run's revision now, or null when unknown */
    public Long revision() {
        return revision;
    }

    /** @return the run setting it is about (a catalogue key, a dialogue moment or the level table), or null */
    public String key() {
        return key;
    }

    /** @return which check a reward slot's value failed, or null */
    public RunRewards.Problem problem() {
        return problem;
    }

    BurningEventRefusal because(RunRewards.Problem problem) {
        this.problem = problem;
        return this;
    }

    BurningEventRefusal at(RunDraft.Field field) {
        this.field = field;
        return this;
    }

    BurningEventRefusal at(Track track) {
        this.track = track;
        return this;
    }

    BurningEventRefusal inWorld(int worldId) {
        this.worldId = worldId;
        return this;
    }

    BurningEventRefusal ofRun(long runId) {
        this.runId = runId;
        return this;
    }

    BurningEventRefusal about(String key) {
        this.key = key;
        return this;
    }

    BurningEventRefusal revisions(long expected, Long actual) {
        this.expectedRevision = expected;
        this.revision = actual;
        return this;
    }
}
