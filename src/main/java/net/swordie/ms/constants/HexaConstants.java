package net.swordie.ms.constants;

import net.swordie.ms.loaders.DataTable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * HEXA Matrix (6th job) costs and ids. The node costs are the live server's (they aren't in the client data) and live
 * in resources/data/hexa-node-costs.tsv; the client shows what HEXA_MATRIX_INFORMATION sends, so both sides use them.
 */
public class HexaConstants {

    public static final int SIXTH_JOB_LEVEL = 260;
    /** A 6th job skill's job root is its class's 4th job id plus this (Hero 112 -> 114) */
    public static final int SIXTH_JOB_ROOT_OFFSET = 2;
    /** Completed = 6th job (the client opens the HEXA Matrix with it) */
    public static final int SIXTH_JOB_QUEST = 1488;
    /** Quest record: 0 = Sol Erda held, 0exp = Sol Erda energy (gauge) */
    public static final int SOL_ERDA_QUEST = 1489;
    public static final int HEXA_STAT_SKILL = 500071000;
    /** Hidden passive the client needs before it adds Erda Link stone stats to the stat window */
    public static final int ERDA_LINK_STAT_SKILL = 500081000;

    public static final int[] SOL_ERDA_FRAGMENTS = {4009613, 4009548, 4009547, 4009550}; // untradable ones first, GMS order

    /** Sol Erda Conversion: {item, amount per Sol Erda} */
    public static final int[][] ERDA_CONVERSIONS = {
            {2638879, 30}, // Faint Sol Erda Energy
            {2638603, 1}, // HEXA Booster
    };

    /** Node categories as the client numbers them (HexaCoreData category - 1) */
    public static final int[] NODE_TYPES = {0, 1, 2, 3};

    /**
     * Node subtypes (HexaCore coreData subType) with their own cost rows; the client hides the node's Enhance panel
     * when its subType has no row. 1 = 5th job common skill boost (Blitz Shield and the like); 2 has no node in the
     * data yet (GMS 272 sends its rows).
     */
    public static final int[] NODE_SUB_TYPES = {1, 2};
    /** the cost rows of a subtype, whatever the node type */
    private static final int ANY_NODE_TYPE = -1;

    /** Sol Erda and Fragments for one step: level 0 activates, level n goes from n to n + 1. */
    private record NodeCost(int solErda, int fragments) {
    }

    /** type/sub -> level -> cost (resources/data/hexa-node-costs.tsv) */
    private static final Supplier<Map<String, Map<Integer, NodeCost>>> NODE_COSTS = DataTable.cached("hexa-node-costs",
            t -> {
                Map<String, Map<Integer, NodeCost>> costs = new HashMap<>();
                for (DataTable.Row row : t.rows()) {
                    costs.computeIfAbsent(costKey(row.i("type"), row.i("sub")), k -> new HashMap<>())
                            .put(row.i("level"), new NodeCost(row.i("sol_erda"), row.i("fragments")));
                }
                return costs;
            });

    // HEXA Stat: unlock, then one enhancement per try (by the main stat's level)
    public static final int[][] STAT_CORE_UNLOCK = { // {core, Sol Erda, fragments, meso (millions) per change}
            {50000000, 5, 10, 10},
            {50000001, 10, 200, 20},
            {50000002, 15, 350, 35},
    };
    public static final int[] STAT_UPGRADE_SOL_ERDA = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    public static final int[] STAT_UPGRADE_FRAGMENTS = {10, 10, 10, 20, 20, 20, 20, 30, 30, 50, 50};
    /** Chance that an enhancement goes to the main stat, by its level */
    public static final double[] STAT_MAIN_WEIGHT = {0.35, 0.35, 0.35, 0.20, 0.20, 0.20, 0.20, 0.15, 0.10, 0.05};
    public static final int STAT_MAX_LEVEL = 10;
    public static final long STAT_RESET_MESO = 10_000_000L;
    public static final int STAT_TYPES = 7; // crit damage, boss damage, ignore defense, damage, att, m.att, main stat
    // meso the client shows for a HEXA Stat change at levels 0-30 (the 10-30 table is per node, above)
    public static final long STAT_CHANGE_MESO_0_TO_30 = 100_000_000L;

    // Sol Erda energy items: energy per item
    private static final int[] FAINT_ENERGY = {2636420, 2637468, 2638208, 2636953, 2636954, 2638879};
    private static final int[] ENERGY = {2636421, 2637469, 2638391, 2636883, 2636955, 2638456};
    private static final int[] DENSE_ENERGY = {2636422, 2638231, 2638392, 2636884, 2636956};

    private static String costKey(int nodeType, int subType) {
        return (subType == 0 ? nodeType : ANY_NODE_TYPE) + "/" + subType;
    }

    private static NodeCost cost(int nodeType, int subType, int level) {
        return NODE_COSTS.get().getOrDefault(costKey(nodeType, subType), Map.of()).get(level);
    }

    /** Levels a node reaches: one past its last upgrade row (0 when it has no rows). */
    private static int maxLevel(int nodeType, int subType) {
        Map<Integer, NodeCost> rows = NODE_COSTS.get().get(costKey(nodeType, subType));
        if (rows == null) {
            return 0;
        }
        return rows.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
    }

    private static int solErda(int nodeType, int subType, int level) {
        NodeCost c = cost(nodeType, subType, level);
        return c == null ? Integer.MAX_VALUE : c.solErda();
    }

    private static int fragments(int nodeType, int subType, int level) {
        NodeCost c = cost(nodeType, subType, level);
        return c == null ? Integer.MAX_VALUE : c.fragments();
    }

    public static int getActivateSolErda(int nodeType) {
        return solErda(nodeType, 0, 0);
    }

    public static int getActivateFragments(int nodeType) {
        return fragments(nodeType, 0, 0);
    }

    /** @return the Sol Erda to go from level to level + 1 (level 1-29) */
    public static int getUpgradeSolErda(int nodeType, int level) {
        return level >= 1 ? solErda(nodeType, 0, level) : Integer.MAX_VALUE;
    }

    public static int getUpgradeFragments(int nodeType, int level) {
        return level >= 1 ? fragments(nodeType, 0, level) : Integer.MAX_VALUE;
    }

    public static int getMaxNodeLevel(int nodeType) {
        return maxLevel(nodeType, 0);
    }

    public static int getActivateSolErda(int nodeType, int subType) {
        return solErda(nodeType, subType, 0);
    }

    public static int getActivateFragments(int nodeType, int subType) {
        return fragments(nodeType, subType, 0);
    }

    public static int getUpgradeSolErda(int nodeType, int subType, int level) {
        return level >= 1 ? solErda(nodeType, subType, level) : Integer.MAX_VALUE;
    }

    public static int getUpgradeFragments(int nodeType, int subType, int level) {
        return level >= 1 ? fragments(nodeType, subType, level) : Integer.MAX_VALUE;
    }

    public static int getSubTypeMaxLevel(int subType) {
        return subType > 0 ? maxLevel(ANY_NODE_TYPE, subType) : 0;
    }

    /** The meso one change of a HEXA Stat node costs, from the table the client is sent; 0 for an unknown core */
    public static long getStatChangeMeso(int coreId) {
        int[] unlock = getStatCoreUnlock(coreId);
        return unlock == null ? 0 : unlock[3] * 1_000_000L;
    }

    public static int[] getStatCoreUnlock(int coreId) {
        for (int[] unlock : STAT_CORE_UNLOCK) {
            if (unlock[0] == coreId) {
                return unlock;
            }
        }
        return null;
    }

    /** @return the Sol Erda energy one of these items gives, 0 if it isn't one */
    public static int getSolErdaEnergy(int itemId) {
        int fromData = net.swordie.ms.loaders.HexaCoreData.getEnergyItemValue(itemId);
        if (fromData > 0) {
            return fromData;
        }
        if (contains(FAINT_ENERGY, itemId)) {
            return 10;
        } else if (contains(ENERGY, itemId)) {
            return 200;
        } else if (contains(DENSE_ENERGY, itemId)) {
            return 500;
        }
        return 0;
    }

    private static boolean contains(int[] ids, int id) {
        for (int i : ids) {
            if (i == id) {
                return true;
            }
        }
        return false;
    }
}
