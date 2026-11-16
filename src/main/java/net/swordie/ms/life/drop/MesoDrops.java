package net.swordie.ms.life.drop;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.loaders.DataTable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** The meso row every ordinary monster carries and when a kill still pays it out. */
public final class MesoDrops {
    /** A killer this many levels above the monster gets no mesos from it. */
    public static final int LEVEL_GAP_LIMIT = 30;
    /** Chance out of {@link GameConstants#MAX_DROP_CHANCE} for a monster with no row in mob-meso-chance.tsv: the mean of the measured ones. */
    public static final int DEFAULT_CHANCE = 8703;

    private static final Supplier<Map<Integer, Integer>> CHANCES = DataTable.cached("mob-meso-chance", t -> {
        Map<Integer, Integer> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("mobId"), r.i("chance"));
        }
        return m;
    });

    private MesoDrops() {
    }

    /** @return the meso row of a monster of this level */
    public static DropInfo rowFor(int mobId, int mobLevel) {
        return new DropInfo(CHANCES.get().getOrDefault(mobId, DEFAULT_CHANCE), GameConstants.MIN_MONEY_MULT * mobLevel,
                GameConstants.maxMesoDrop(mobLevel));
    }

    /** Takes the meso rows out of a kill's drops when the killer is too far above the monster. */
    public static void applyLevelGap(Set<DropInfo> drops, int killerLevel, int mobLevel) {
        if (killerLevel - mobLevel >= LEVEL_GAP_LIMIT) {
            drops.removeIf(DropInfo::isMoney);
        }
    }
}
