package net.swordie.ms.constants

import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.HexaCoreData
import java.util.function.Supplier

/**
 * HEXA Matrix (6th job) costs and ids. The node costs are the live server's (they aren't in the client data) and live
 * in resources/data/hexa-node-costs.tsv; the client shows what HEXA_MATRIX_INFORMATION sends, so both sides use them.
 */
object HexaConstants {

    const val SIXTH_JOB_LEVEL: Int = 260

    /** A 6th job skill's job root is its class's 4th job id plus this (Hero 112 -> 114). */
    const val SIXTH_JOB_ROOT_OFFSET: Int = 2

    /** Completed = 6th job (the client opens the HEXA Matrix with it). */
    const val SIXTH_JOB_QUEST: Int = 1488

    /** Quest record: 0 = Sol Erda held, 0exp = Sol Erda energy (gauge). */
    const val SOL_ERDA_QUEST: Int = 1489

    const val HEXA_STAT_SKILL: Int = 500071000

    /** Hidden passive the client needs before it adds Erda Link stone stats to the stat window. */
    const val ERDA_LINK_STAT_SKILL: Int = 500081000

    /** Untradable ones first, GMS order. */
    @JvmField
    val SOL_ERDA_FRAGMENTS: IntArray = intArrayOf(4009613, 4009548, 4009547, 4009550)

    /** Sol Erda Conversion: {item, amount per Sol Erda}. */
    @JvmField
    val ERDA_CONVERSIONS: Array<IntArray> = arrayOf(
        intArrayOf(2638879, 30), // Faint Sol Erda Energy
        intArrayOf(2638603, 1), // HEXA Booster
    )

    /** Node categories as the client numbers them (HexaCoreData category - 1). */
    @JvmField
    val NODE_TYPES: IntArray = intArrayOf(0, 1, 2, 3)

    /**
     * Node subtypes (HexaCore coreData subType) with their own cost rows; the client hides the node's Enhance panel
     * when its subType has no row. 1 = 5th job common skill boost (Blitz Shield and the like); 2 has no node in the
     * data yet (GMS 272 sends its rows).
     */
    @JvmField
    val NODE_SUB_TYPES: IntArray = intArrayOf(1, 2)

    /** The cost rows of a subtype, whatever the node type. */
    private const val ANY_NODE_TYPE = -1

    /** Sol Erda and Fragments for one step: level 0 activates, level n goes from n to n + 1. */
    private data class NodeCost(val solErda: Int, val fragments: Int)

    /** type/sub -> level -> cost (resources/data/hexa-node-costs.tsv). */
    private val NODE_COSTS: Supplier<Map<String, Map<Int, NodeCost>>> =
        DataTable.cached("hexa-node-costs") { t: DataTable ->
            val costs = HashMap<String, MutableMap<Int, NodeCost>>()
            for (row in t.rows()) {
                costs.getOrPut(costKey(row.i("type"), row.i("sub"))) { HashMap() }[row.i("level")] =
                    NodeCost(row.i("sol_erda"), row.i("fragments"))
            }
            costs
        }

    // HEXA Stat: unlock, then one enhancement per try (by the main stat's level)

    /** {core, Sol Erda, fragments, meso (millions) per change}. */
    @JvmField
    val STAT_CORE_UNLOCK: Array<IntArray> = arrayOf(
        intArrayOf(50000000, 5, 10, 10),
        intArrayOf(50000001, 10, 200, 20),
        intArrayOf(50000002, 15, 350, 35),
    )

    @JvmField
    val STAT_UPGRADE_SOL_ERDA: IntArray = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)

    @JvmField
    val STAT_UPGRADE_FRAGMENTS: IntArray = intArrayOf(10, 10, 10, 20, 20, 20, 20, 30, 30, 50, 50)

    /** Chance that an enhancement goes to the main stat, by its level. */
    @JvmField
    val STAT_MAIN_WEIGHT: DoubleArray = doubleArrayOf(0.35, 0.35, 0.35, 0.20, 0.20, 0.20, 0.20, 0.15, 0.10, 0.05)

    const val STAT_MAX_LEVEL: Int = 10
    const val STAT_RESET_MESO: Long = 10_000_000L

    /** Crit damage, boss damage, ignore defense, damage, att, m.att, main stat. */
    const val STAT_TYPES: Int = 7

    /** Meso the client shows for a HEXA Stat change at levels 0-30 (the 10-30 table is per node, above). */
    const val STAT_CHANGE_MESO_0_TO_30: Long = 100_000_000L

    // Sol Erda energy items: energy per item
    private val FAINT_ENERGY = intArrayOf(2636420, 2637468, 2638208, 2636953, 2636954, 2638879)
    private val ENERGY = intArrayOf(2636421, 2637469, 2638391, 2636883, 2636955, 2638456)
    private val DENSE_ENERGY = intArrayOf(2636422, 2638231, 2638392, 2636884, 2636956)

    private fun costKey(nodeType: Int, subType: Int): String =
        (if (subType == 0) nodeType else ANY_NODE_TYPE).toString() + "/" + subType

    private fun cost(nodeType: Int, subType: Int, level: Int): NodeCost? =
        NODE_COSTS.get()[costKey(nodeType, subType)]?.get(level)

    /** Levels a node reaches: one past its last upgrade row (0 when it has no rows). */
    private fun maxLevel(nodeType: Int, subType: Int): Int {
        val rows = NODE_COSTS.get()[costKey(nodeType, subType)] ?: return 0
        return rows.keys.maxOrNull()?.plus(1) ?: 1
    }

    private fun solErda(nodeType: Int, subType: Int, level: Int): Int =
        cost(nodeType, subType, level)?.solErda ?: Int.MAX_VALUE

    private fun fragments(nodeType: Int, subType: Int, level: Int): Int =
        cost(nodeType, subType, level)?.fragments ?: Int.MAX_VALUE

    @JvmStatic
    fun getActivateSolErda(nodeType: Int): Int = solErda(nodeType, 0, 0)

    @JvmStatic
    fun getActivateFragments(nodeType: Int): Int = fragments(nodeType, 0, 0)

    /** @return the Sol Erda to go from level to level + 1 (level 1-29) */
    @JvmStatic
    fun getUpgradeSolErda(nodeType: Int, level: Int): Int =
        if (level >= 1) solErda(nodeType, 0, level) else Int.MAX_VALUE

    @JvmStatic
    fun getUpgradeFragments(nodeType: Int, level: Int): Int =
        if (level >= 1) fragments(nodeType, 0, level) else Int.MAX_VALUE

    @JvmStatic
    fun getMaxNodeLevel(nodeType: Int): Int = maxLevel(nodeType, 0)

    @JvmStatic
    fun getActivateSolErda(nodeType: Int, subType: Int): Int = solErda(nodeType, subType, 0)

    @JvmStatic
    fun getActivateFragments(nodeType: Int, subType: Int): Int = fragments(nodeType, subType, 0)

    @JvmStatic
    fun getUpgradeSolErda(nodeType: Int, subType: Int, level: Int): Int =
        if (level >= 1) solErda(nodeType, subType, level) else Int.MAX_VALUE

    @JvmStatic
    fun getUpgradeFragments(nodeType: Int, subType: Int, level: Int): Int =
        if (level >= 1) fragments(nodeType, subType, level) else Int.MAX_VALUE

    @JvmStatic
    fun getSubTypeMaxLevel(subType: Int): Int = if (subType > 0) maxLevel(ANY_NODE_TYPE, subType) else 0

    /** The meso one change of a HEXA Stat node costs, from the table the client is sent; 0 for an unknown core */
    @JvmStatic
    fun getStatChangeMeso(coreId: Int): Long {
        val unlock = getStatCoreUnlock(coreId) ?: return 0
        return unlock[3] * 1_000_000L
    }

    @JvmStatic
    fun getStatCoreUnlock(coreId: Int): IntArray? = STAT_CORE_UNLOCK.firstOrNull { it[0] == coreId }

    /** @return the Sol Erda energy one of these items gives, 0 if it isn't one */
    @JvmStatic
    fun getSolErdaEnergy(itemId: Int): Int {
        val fromData = HexaCoreData.getEnergyItemValue(itemId)
        if (fromData > 0) {
            return fromData
        }
        return when {
            contains(FAINT_ENERGY, itemId) -> 10
            contains(ENERGY, itemId) -> 200
            contains(DENSE_ENERGY, itemId) -> 500
            else -> 0
        }
    }

    private fun contains(ids: IntArray, id: Int): Boolean = ids.any { it == id }
}
