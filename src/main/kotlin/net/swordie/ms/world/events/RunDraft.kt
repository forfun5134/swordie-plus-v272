package net.swordie.ms.world.events

import java.time.Instant
import java.util.Collections
import java.util.EnumSet
import java.util.TreeSet

/**
 * A run's configuration, as a host enters it: `BurningEventService.validate` decides whether it may be saved.
 *
 * A Java record whose canonical constructor copied both sets defensively (the worlds sorted, read-only); a Kotlin
 * `data class` cannot rewrite a parameter before it is assigned, so the class is written out by hand and the copies
 * happen in the primary constructor.
 *
 * @property start           enrollment and progression open
 * @property end             enrollment and progression close
 * @property claimDeadline   claims close; at or after the end
 * @property equipmentExpiry event equipment expires; at or after the end
 * @property profileId       the rule profile; a run keeps it for good
 */
class RunDraft(
    val name: String,
    worlds: Set<Int>,
    tracks: Set<Track>,
    val start: Instant,
    val end: Instant,
    val claimDeadline: Instant,
    val equipmentExpiry: Instant,
    val profileId: String,
) {

    val worlds: Set<Int> = Collections.unmodifiableSet(TreeSet(worlds))
    val tracks: Set<Track> =
        Collections.unmodifiableSet(if (tracks.isEmpty()) EnumSet.noneOf(Track::class.java) else EnumSet.copyOf(tracks))

    // Java record accessors: the Java side reads these as draft.worlds(), draft.claimDeadline() and so on.
    fun name(): String = name

    fun worlds(): Set<Int> = worlds

    fun tracks(): Set<Track> = tracks

    fun start(): Instant = start

    fun end(): Instant = end

    fun claimDeadline(): Instant = claimDeadline

    fun equipmentExpiry(): Instant = equipmentExpiry

    fun profileId(): String = profileId

    /** A draft's fields, by the names a host's form uses for them. */
    enum class Field(private val key: String) {
        NAME("name"),
        PROFILE_ID("profileId"),
        WORLDS("worlds"),
        TRACKS("tracks"),
        START("start"),
        END("end"),
        CLAIM_DEADLINE("claimDeadline"),
        EQUIPMENT_EXPIRY("equipmentExpiry");

        fun key(): String = key
    }

    /** @return whether the other draft differs from this one only by later or equal claim and equipment deadlines */
    fun onlyExtends(other: RunDraft): Boolean =
        name == other.name && worlds == other.worlds && tracks == other.tracks &&
            start == other.start && end == other.end && profileId == other.profileId &&
            !other.claimDeadline.isBefore(claimDeadline) && !other.equipmentExpiry.isBefore(equipmentExpiry)

    operator fun component1(): String = name
    operator fun component2(): Set<Int> = worlds
    operator fun component3(): Set<Track> = tracks
    operator fun component4(): Instant = start
    operator fun component5(): Instant = end
    operator fun component6(): Instant = claimDeadline
    operator fun component7(): Instant = equipmentExpiry
    operator fun component8(): String = profileId

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RunDraft) return false
        return name == other.name && worlds == other.worlds && tracks == other.tracks && start == other.start &&
            end == other.end && claimDeadline == other.claimDeadline && equipmentExpiry == other.equipmentExpiry &&
            profileId == other.profileId
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + worlds.hashCode()
        result = 31 * result + tracks.hashCode()
        result = 31 * result + start.hashCode()
        result = 31 * result + end.hashCode()
        result = 31 * result + claimDeadline.hashCode()
        result = 31 * result + equipmentExpiry.hashCode()
        result = 31 * result + profileId.hashCode()
        return result
    }

    override fun toString(): String =
        "RunDraft[name=$name, worlds=$worlds, tracks=$tracks, start=$start, end=$end, " +
            "claimDeadline=$claimDeadline, equipmentExpiry=$equipmentExpiry, profileId=$profileId]"

    companion object {
        /** @return a draft whose claims and equipment end with the run, the default */
        @JvmStatic
        fun of(
            name: String,
            worlds: Set<Int>,
            tracks: Set<Track>,
            start: Instant,
            end: Instant,
            profileId: String,
        ): RunDraft = RunDraft(name, worlds, tracks, start, end, end, end, profileId)
    }
}
