package net.swordie.ms.life.drop;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.DataTable;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;

/** The Spell Trace ordinary monsters drop, one per kill, at a chance that depends on the monster's level. */
public final class SpellTraceDrops {
    /** The Spell Trace scroll and Star Force enhancements spend (4000999 is an old one that only sells for mesos). */
    public static final int ITEM_ID = ItemConstants.SPELL_TRACE_ID;

    private static final Supplier<TreeMap<Integer, Integer>> CHANCES = DataTable.cached("spell-trace-drop", t -> {
        TreeMap<Integer, Integer> m = new TreeMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("minLevel"), r.i("chance"));
        }
        return m;
    });

    private SpellTraceDrops() {
    }

    /** @return the chance out of 10000 for a monster of this level, 0 when it drops none */
    public static int chanceFor(int mobLevel) {
        Map.Entry<Integer, Integer> e = CHANCES.get().floorEntry(mobLevel);
        return e == null ? 0 : e.getValue();
    }

    /** Adds this kill's Spell Trace row for ordinary monsters; bosses and boss-fight adds use their own rows. */
    public static void add(Set<DropInfo> drops, int templateId, int mobLevel, boolean boss, boolean bossFightAdd) {
        int chance = chanceFor(mobLevel);
        if (chance > 0 && CubeDrops.rolls(templateId, boss, bossFightAdd)) {
            drops.add(new DropInfo(ITEM_ID, chance, 1, 1));
        }
    }
}
