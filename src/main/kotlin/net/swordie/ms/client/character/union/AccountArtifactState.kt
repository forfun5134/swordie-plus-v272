package net.swordie.ms.client.character.union

import java.util.Collections
import java.util.TreeMap

/**
 * One committed world-account revision, including the crystals used to calculate its free AP.
 *
 * A Java record whose canonical constructor took defensive copies of both maps (sorted, read-only). A Kotlin
 * `data class` cannot rewrite its parameters before they are assigned, so the class is written out by hand and the
 * copies happen here, in the primary constructor - the same place, with the same effect.
 */
class AccountArtifactState(
    val revision: Long,
    val level: Int,
    val exp: Int,
    val points: Int,
    val freeAp: Int,
    missionProgress: Map<Int, Int>,
    crystals: Map<Int, Crystal>,
    val weekKey: String?,
    val attendanceDay: String?,
    val attendance: Int,
    val mobCount: Int,
) {

    val missionProgress: Map<Int, Int> = Collections.unmodifiableMap(TreeMap(missionProgress))
    val crystals: Map<Int, Crystal> = Collections.unmodifiableMap(TreeMap(crystals))

    @JvmRecord
    data class Crystal(val id: Int, val level: Int, val skillIds: List<Int>?, val expiresAt: Long) {

        fun withLevel(value: Int): Crystal = Crystal(id, value, skillIds, expiresAt)

        fun withSkills(value: List<Int>?): Crystal = Crystal(id, level, value, expiresAt)

        fun withExpiry(value: Long): Crystal = Crystal(id, level, skillIds, value)
    }

    // Java record accessors: the Java side reads these as state.revision(), state.freeAp() and so on.
    fun revision(): Long = revision

    fun level(): Int = level

    fun exp(): Int = exp

    fun points(): Int = points

    fun freeAp(): Int = freeAp

    fun missionProgress(): Map<Int, Int> = missionProgress

    fun crystals(): Map<Int, Crystal> = crystals

    fun weekKey(): String? = weekKey

    fun attendanceDay(): String? = attendanceDay

    fun attendance(): Int = attendance

    fun mobCount(): Int = mobCount

    operator fun component1(): Long = revision
    operator fun component2(): Int = level
    operator fun component3(): Int = exp
    operator fun component4(): Int = points
    operator fun component5(): Int = freeAp
    operator fun component6(): Map<Int, Int> = missionProgress
    operator fun component7(): Map<Int, Crystal> = crystals
    operator fun component8(): String? = weekKey
    operator fun component9(): String? = attendanceDay
    operator fun component10(): Int = attendance
    operator fun component11(): Int = mobCount

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AccountArtifactState) return false
        return revision == other.revision && level == other.level && exp == other.exp &&
            points == other.points && freeAp == other.freeAp && missionProgress == other.missionProgress &&
            crystals == other.crystals && weekKey == other.weekKey && attendanceDay == other.attendanceDay &&
            attendance == other.attendance && mobCount == other.mobCount
    }

    override fun hashCode(): Int {
        var result = revision.hashCode()
        result = 31 * result + level
        result = 31 * result + exp
        result = 31 * result + points
        result = 31 * result + freeAp
        result = 31 * result + missionProgress.hashCode()
        result = 31 * result + crystals.hashCode()
        result = 31 * result + (weekKey?.hashCode() ?: 0)
        result = 31 * result + (attendanceDay?.hashCode() ?: 0)
        result = 31 * result + attendance
        result = 31 * result + mobCount
        return result
    }

    override fun toString(): String =
        "AccountArtifactState[revision=$revision, level=$level, exp=$exp, points=$points, freeAp=$freeAp, " +
            "missionProgress=$missionProgress, crystals=$crystals, weekKey=$weekKey, " +
            "attendanceDay=$attendanceDay, attendance=$attendance, mobCount=$mobCount]"
}
