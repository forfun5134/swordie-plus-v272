package net.swordie.ms.loaders.containerclasses

/** Etc.wz mapleUnion.img/unionStat: the Legion stats in the client's order, member rank points, presets, Expanded caps. */
@JvmRecord
data class UnionStatTable(
    val statSkills: List<Int>,
    val expanded: List<Boolean>,
    val memberRankPoints: List<Int>,
    val presetCount: Int,
    val expandLimits: List<ExpandLimit>,
) {
    /** expandStatLimit/&lt;maxLevel&gt;: Expanded stats go up to maxLevel once the Legion has this level and rank. */
    @JvmRecord
    data class ExpandLimit(val maxLevel: Int, val legionLevel: Int, val legionRank: Int)

    fun statCount(): Int = statSkills.size

    fun skillOf(stat: Int): Int = if (stat >= 0 && stat < statSkills.size) statSkills[stat] else 0

    fun isExpanded(stat: Int): Boolean = stat >= 0 && stat < expanded.size && expanded[stat]

    /** statPoint/&lt;member rank&gt;; 0 below rank B. */
    fun pointsOf(memberRank: Int): Int =
        if (memberRank >= 0 && memberRank < memberRankPoints.size) memberRankPoints[memberRank] else 0

    /** The client walks the limits in order and keeps the last one the Legion reached in both level and rank. */
    fun expandedCap(legionLevel: Int, legionRank: Int): Int {
        var cap = 0
        for (limit in expandLimits) {
            if (legionLevel < limit.legionLevel || legionRank < limit.legionRank) {
                break
            }
            cap = limit.maxLevel
        }
        return cap
    }

    companion object {
        @JvmField
        val EMPTY: UnionStatTable = UnionStatTable(listOf(), listOf(), listOf(), 0, listOf())
    }
}
