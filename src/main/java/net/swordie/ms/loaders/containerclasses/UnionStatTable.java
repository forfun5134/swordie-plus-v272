package net.swordie.ms.loaders.containerclasses;

import java.util.List;

/** Etc.wz mapleUnion.img/unionStat: the Legion stats in the client's order, member rank points, presets, Expanded caps. */
public record UnionStatTable(List<Integer> statSkills, List<Boolean> expanded, List<Integer> memberRankPoints,
                             int presetCount, List<ExpandLimit> expandLimits) {

    public static final UnionStatTable EMPTY = new UnionStatTable(List.of(), List.of(), List.of(), 0, List.of());

    /** expandStatLimit/&lt;maxLevel&gt;: Expanded stats go up to maxLevel once the Legion has this level and rank. */
    public record ExpandLimit(int maxLevel, int legionLevel, int legionRank) {
    }

    public int statCount() {
        return statSkills.size();
    }

    public int skillOf(int stat) {
        return stat >= 0 && stat < statSkills.size() ? statSkills.get(stat) : 0;
    }

    public boolean isExpanded(int stat) {
        return stat >= 0 && stat < expanded.size() && expanded.get(stat);
    }

    /** statPoint/&lt;member rank&gt;; 0 below rank B. */
    public int pointsOf(int memberRank) {
        return memberRank >= 0 && memberRank < memberRankPoints.size() ? memberRankPoints.get(memberRank) : 0;
    }

    /** The client walks the limits in order and keeps the last one the Legion reached in both level and rank. */
    public int expandedCap(int legionLevel, int legionRank) {
        int cap = 0;
        for (ExpandLimit limit : expandLimits) {
            if (legionLevel < limit.legionLevel() || legionRank < limit.legionRank()) {
                break;
            }
            cap = limit.maxLevel();
        }
        return cap;
    }
}
