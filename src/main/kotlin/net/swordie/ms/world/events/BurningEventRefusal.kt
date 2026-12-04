package net.swordie.ms.world.events

/**
 * A run change the rules don't allow, or one made against an older revision. Nothing was written. It names, where
 * known, the draft field, track, world and run it is about, so a host's form can point at them.
 */
class BurningEventRefusal(private val reason: Reason, message: String) : Exception(message) {

    enum class Reason {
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

    private var field: RunDraft.Field? = null
    private var track: Track? = null
    private var worldId: Int? = null
    private var runId: Long? = null
    private var expectedRevision: Long? = null
    private var revision: Long? = null
    private var key: String? = null
    private var problem: RunRewards.Problem? = null

    fun reason(): Reason = reason

    /** @return the draft field it is about, or null */
    fun field(): RunDraft.Field? = field

    /** @return the track it is about, or null */
    fun track(): Track? = track

    /** @return a world it is about, or null */
    fun worldId(): Int? = worldId

    /** @return the run it is about (for an overlap, the other run), or null */
    fun runId(): Long? = runId

    /** @return the revision the change was made against, or null */
    fun expectedRevision(): Long? = expectedRevision

    /** @return the run's revision now, or null when unknown */
    fun revision(): Long? = revision

    /** @return the run setting it is about (a catalogue key, a dialogue moment or the level table), or null */
    fun key(): String? = key

    /** @return which check a reward slot's value failed, or null */
    fun problem(): RunRewards.Problem? = problem

    fun because(problem: RunRewards.Problem): BurningEventRefusal {
        this.problem = problem
        return this
    }

    fun at(field: RunDraft.Field): BurningEventRefusal {
        this.field = field
        return this
    }

    fun at(track: Track): BurningEventRefusal {
        this.track = track
        return this
    }

    fun inWorld(worldId: Int): BurningEventRefusal {
        this.worldId = worldId
        return this
    }

    fun ofRun(runId: Long): BurningEventRefusal {
        this.runId = runId
        return this
    }

    fun about(key: String): BurningEventRefusal {
        this.key = key
        return this
    }

    fun revisions(expected: Long, actual: Long?): BurningEventRefusal {
        this.expectedRevision = expected
        this.revision = actual
        return this
    }
}
