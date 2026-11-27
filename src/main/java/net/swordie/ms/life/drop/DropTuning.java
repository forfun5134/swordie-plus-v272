package net.swordie.ms.life.drop;

import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;

import net.swordie.ms.client.character.SymbolAreas;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Drop settings applied at drop time on top of the mob_drops table, so the table (and its migrations) stays as it is:
 * chance and amount scales for the item groups our migrations changed, and fixed amounts for some boss rewards.
 */
public final class DropTuning {
    /** item and boss groups (drop-tuning-groups.tsv) */
    private static final Supplier<Map<String, int[]>> GROUPS = DataTable.cached("drop-tuning-groups", t -> {
        Map<String, int[]> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.str("group").trim(), r.ints("ids"));
        }
        return m;
    });
    private static final String NODESTONES = "nodestones", SOUL_SHARDS = "soulShards", ETERNAL_BOXES = "eternalBoxes",
            CRA_BOSSES = "craBosses", CRA_RUNES = "craRunes", PIECE_BOX_BOSSES = "pieceBoxBosses",
            PIECE_BOXES = "pieceBoxes", CORES_DROPLETS = "coresDroplets", FIXED_BOSS_REWARDS = "fixedBossRewards";
    private static final int GOLLUX_PENNY = 4310289;
    private static final int GOLLUX_COIN = 4310288;
    private static final int MAX_CHANCE = 1_000_000;
    /** Chance scales are in 1/10,000 of the table: this is the whole table, PERCENT is one percent */
    static final int SCALE_FULL = 10_000;
    static final int PERCENT = SCALE_FULL / 100;

    private DropTuning() {
    }

    private static boolean in(String group, int id) {
        for (int i : GROUPS.get().getOrDefault(group, new int[0])) {
            if (i == id) {
                return true;
            }
        }
        return false;
    }

    /** @return the symbol a Grandis symbol coupon gives, or 0 */
    public static int symbolOfCoupon(int itemId) {
        return SymbolAreas.symbolOfCoupon(itemId);
    }

    private static boolean isPieceBox(int itemId) {
        return in(PIECE_BOXES, itemId);
    }

    /** @return the chance scale in 1/10,000 of the table for this item, or SCALE_FULL */
    static int chanceScale(int itemId, FeatureValues settings) {
        if (ItemConstants.isArcaneSymbol(itemId)) {
            return settings.getInt(Feature.ARCANE_SYMBOL_CHANCE);
        }
        if (ItemConstants.isAuthenticForceSymbol(itemId) || ItemConstants.isGrandSymbol(itemId)
                || symbolOfCoupon(itemId) != 0) {
            return settings.getInt(Feature.SACRED_SYMBOL_DROPS) * PERCENT;
        }
        if (in(NODESTONES, itemId)) {
            return settings.getInt(Feature.NODESTONE_DROPS) * PERCENT;
        }
        if (in(SOUL_SHARDS, itemId)) {
            return settings.getInt(Feature.SOUL_SHARD_DROPS) * PERCENT;
        }
        if (in(ETERNAL_BOXES, itemId)) {
            return settings.getInt(Feature.ETERNAL_BOX_DROPS) * PERCENT;
        }
        if (itemId == ItemConstants.SPELL_TRACE_ID) {
            return settings.getInt(Feature.SPELL_TRACE_DROP_CHANCE) * PERCENT;
        }
        return SCALE_FULL;
    }

    /** @return a table chance scaled by scale/SCALE_FULL, capped at MAX_CHANCE */
    static int scaledChance(int chance, int scale) {
        return (int) Math.min(MAX_CHANCE, Math.round(chance * (double) scale / SCALE_FULL));
    }

    /** @return the table chance that rolls at killRate as the given chance does at fixedRate (rates in %) */
    static int chanceForRate(int chance, int killRate, int fixedRate) {
        if (killRate <= 0 || fixedRate <= 0) {
            return chance;
        }
        int fixed = (int) Math.round(chance * (double) fixedRate / killRate);
        return chance > 0 ? Math.max(1, fixed) : fixed;
    }

    /**
     * The boss rewards a killer's drop rate doesn't make likelier (GMS: the AbsoLab and Arcane Umbra boxes) roll as
     * if the kill had fixedRate. Works on copies: the DropInfos are shared with the mob's table.
     *
     * @param killRate  the drop rate this kill rolls every row with, in %
     * @param fixedRate the drop rate the kill would have without the killer's drop rate, in %
     */
    public static void keepFixedOdds(Set<DropInfo> drops, int killRate, int fixedRate) {
        if (killRate == fixedRate) {
            return;
        }
        List<DropInfo> changed = new ArrayList<>();
        for (Iterator<DropInfo> it = drops.iterator(); it.hasNext(); ) {
            DropInfo di = it.next();
            if (di.isMoney() || !in(FIXED_BOSS_REWARDS, di.getItemID())) {
                continue;
            }
            it.remove();
            DropInfo copy = di.deepCopy();
            copy.setChance(chanceForRate(di.getChance(), killRate, fixedRate));
            changed.add(copy);
        }
        drops.addAll(changed);
    }

    /** @return the amount scale in % for this item in a world, or 100 */
    private static int amountPercent(int itemId, FeatureValues settings) {
        if (itemId == GOLLUX_PENNY) {
            return settings.getInt(Feature.GOLLUX_PENNIES);
        }
        if (itemId == GOLLUX_COIN) {
            return settings.getInt(Feature.GOLLUX_COINS);
        }
        if (in(CORES_DROPLETS, itemId)) {
            return settings.getInt(Feature.BOSS_CORES_DROPLETS);
        }
        return 100;
    }

    /**
     * Applies a world's drop settings to one kill's drops. Works on copies: the DropInfos are shared with the mob's
     * table, which serves every world.
     *
     * @param settings the settings of the world the kill is in
     */
    public static void apply(Set<DropInfo> drops, int mobId, FeatureValues settings) {
        List<DropInfo> changed = new ArrayList<>();
        for (Iterator<DropInfo> it = drops.iterator(); it.hasNext(); ) {
            DropInfo di = it.next();
            if (di.isMoney()) {
                continue;
            }
            int itemId = di.getItemID();
            int chance = di.getChance();
            int min = di.getMinQuant();
            int max = di.getMaxQuant();
            int scale = chanceScale(itemId, settings);
            if (scale != SCALE_FULL) {
                chance = scaledChance(chance, scale);
                if (scale > 0 && di.getChance() > 0) {
                    chance = Math.max(1, chance);
                }
            }
            int amountPct = amountPercent(itemId, settings);
            if (amountPct != 100) {
                min = (int) Math.round(min * amountPct / 100D);
                max = (int) Math.round(max * amountPct / 100D);
                if (amountPct > 0) {
                    min = Math.max(1, min);
                    max = Math.max(min, max);
                }
            }
            if (in(CRA_BOSSES, mobId) && in(CRA_RUNES, itemId)) {
                min = max = settings.getInt(Feature.CRA_RUNES);
            }
            if (in(PIECE_BOX_BOSSES, mobId) && isPieceBox(itemId)) {
                min = max = settings.getInt(Feature.PIECE_BOXES);
                chance = settings.getInt(Feature.PIECE_BOX_CHANCE) * 100;
            }
            if (chance == di.getChance() && min == di.getMinQuant() && max == di.getMaxQuant()) {
                continue;
            }
            it.remove();
            if (chance <= 0 || max <= 0) {
                continue; // set to none
            }
            DropInfo copy = di.deepCopy();
            copy.setChance(chance);
            copy.setMinQuant(min);
            copy.setMaxQuant(max);
            copy.generateNextDrop();
            changed.add(copy);
        }
        drops.addAll(changed);
    }
}
