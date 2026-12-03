package net.swordie.ms.client.character.events

import net.swordie.ms.client.character.events.EventBossEncounters.Encounter
import java.time.Instant
import java.util.Collections
import java.util.LinkedHashSet

/**
 * One completed boss fight as Item Burning Plus evidence, for one enrolled character of one run.
 *
 * A Java record whose canonical constructor copied `participants` defensively; a Kotlin `data class` cannot rewrite a
 * parameter before it is assigned, so the class is written out by hand and the copy happens in the primary
 * constructor, the same place with the same effect.
 *
 * @property runId       the burning-event run the evidence is for; it never counts for another run
 * @property encounterId the fight (its instance), the same for every monster whose death ends it
 * @property completedAt when the boss died
 * @property participants every character admitted to the fight, those who left before the kill included
 * @property recipient    the enrolled character the evidence is for
 * @property practice     whether the recipient fought in Practice Mode
 */
class EventBossClear(
    val runId: Long,
    val encounterId: String,
    val completedAt: Instant,
    val worldId: Int,
    val encounter: Encounter,
    participants: Set<Int>,
    val recipient: Int,
    val practice: Boolean,
) {

    val participants: Set<Int> = Collections.unmodifiableSet(LinkedHashSet(participants))

    // Java record accessors: the Java side reads these as clear.encounterId(), clear.runId() and so on.
    fun runId(): Long = runId

    fun encounterId(): String = encounterId

    fun completedAt(): Instant = completedAt

    fun worldId(): Int = worldId

    fun encounter(): Encounter = encounter

    fun participants(): Set<Int> = participants

    fun recipient(): Int = recipient

    fun practice(): Boolean = practice

    /** @return whether the recipient fought alone: nobody else was ever admitted to the fight */
    fun solo(): Boolean = participants.size == 1 && participants.contains(recipient)

    operator fun component1(): Long = runId
    operator fun component2(): String = encounterId
    operator fun component3(): Instant = completedAt
    operator fun component4(): Int = worldId
    operator fun component5(): Encounter = encounter
    operator fun component6(): Set<Int> = participants
    operator fun component7(): Int = recipient
    operator fun component8(): Boolean = practice

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EventBossClear) return false
        return runId == other.runId &&
            encounterId == other.encounterId &&
            completedAt == other.completedAt &&
            worldId == other.worldId &&
            encounter == other.encounter &&
            participants == other.participants &&
            recipient == other.recipient &&
            practice == other.practice
    }

    override fun hashCode(): Int {
        var result = runId.hashCode()
        result = 31 * result + encounterId.hashCode()
        result = 31 * result + completedAt.hashCode()
        result = 31 * result + worldId
        result = 31 * result + encounter.hashCode()
        result = 31 * result + participants.hashCode()
        result = 31 * result + recipient
        result = 31 * result + practice.hashCode()
        return result
    }

    override fun toString(): String =
        "EventBossClear[runId=$runId, encounterId=$encounterId, completedAt=$completedAt, worldId=$worldId, " +
            "encounter=$encounter, participants=$participants, recipient=$recipient, practice=$practice]"
}
