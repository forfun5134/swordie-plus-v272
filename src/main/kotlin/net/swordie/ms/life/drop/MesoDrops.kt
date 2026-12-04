package net.swordie.ms.life.drop

import net.swordie.ms.constants.GameConstants
import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/** The meso row every ordinary monster carries and when a kill still pays it out. */
object MesoDrops {

    /** A killer this many levels above the monster gets no mesos from it. */
    @JvmField
    val LEVEL_GAP_LIMIT: Int = 30

    /** Chance out of [GameConstants.MAX_DROP_CHANCE] for a monster with no row in mob-meso-chance.tsv: the mean of the measured ones. */
    @JvmField
    val DEFAULT_CHANCE: Int = 8703

    private val CHANCES: Supplier<Map<Int, Int>> = DataTable.cached("mob-meso-chance") { t: DataTable ->
        val m = HashMap<Int, Int>()
        for (r in t.rows()) {
            m[r.i("mobId")] = r.i("chance")
        }
        m
    }

    /** @return the meso row of a monster of this level */
    @JvmStatic
    fun rowFor(mobId: Int, mobLevel: Int): DropInfo = DropInfo(
        CHANCES.get().getOrDefault(mobId, DEFAULT_CHANCE),
        GameConstants.MIN_MONEY_MULT * mobLevel,
        GameConstants.maxMesoDrop(mobLevel)
    )

    /** Takes the meso rows out of a kill's drops when the killer is too far above the monster. */
    @JvmStatic
    fun applyLevelGap(drops: MutableSet<DropInfo>, killerLevel: Int, mobLevel: Int) {
        if (killerLevel - mobLevel >= LEVEL_GAP_LIMIT) {
            drops.removeAll { it.isMoney() }
        }
    }
}
