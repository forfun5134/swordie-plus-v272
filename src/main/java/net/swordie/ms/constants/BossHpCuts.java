package net.swordie.ms.constants;

import net.swordie.ms.loaders.DataTable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The boss HP cuts of the v272 patch notes (resources/data/boss-hp-cuts.tsv): a boss and difficulty with a percent
 * takes that percent off our old HP number. A boss without a row keeps its number.
 */
public final class BossHpCuts {
    private record Data(Map<String, BigDecimal> percents, Map<Integer, String> mobs) {
    }

    private static final Supplier<Data> DATA = DataTable.cached("boss-hp-cuts", t -> {
        Map<String, BigDecimal> percents = new HashMap<>();
        Map<Integer, String> mobs = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            String key = key(r.str("boss").trim(), r.str("difficulty").trim());
            percents.put(key, new BigDecimal(r.str("percent").trim()));
            for (int mob : r.ints("mobs")) {
                mobs.put(mob, key);
            }
        }
        return new Data(percents, mobs);
    });

    private BossHpCuts() {
    }

    private static String key(String boss, String difficulty) {
        return boss + "|" + difficulty;
    }

    private static long take(BigDecimal percent, long old) {
        return new BigDecimal(old).multiply(BigDecimal.valueOf(100).subtract(percent))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).longValueExact();
    }

    /** @return the old HP less the cut of this boss and difficulty, or the old HP when the table has no row */
    public static long cut(String boss, String difficulty, long old) {
        BigDecimal percent = DATA.get().percents().get(key(boss, difficulty));
        return percent == null ? old : take(percent, old);
    }

    /** @return the HP of a Mob.wz mob the table lists by template id, cut; any other mob's HP unchanged */
    public static long cutMob(int templateId, long hp) {
        String key = DATA.get().mobs().get(templateId);
        return key == null ? hp : take(DATA.get().percents().get(key), hp);
    }

    /** @return one boss's HP per difficulty (the array order follows the names), each cut */
    public static long[] cut(String boss, String[] difficulties, long[] old) {
        long[] res = new long[old.length];
        for (int i = 0; i < old.length; i++) {
            res[i] = cut(boss, difficulties[i], old[i]);
        }
        return res;
    }

    /** @return one row of HP values per difficulty (the row order follows the names), each cut */
    public static long[][] cut(String boss, String[] difficulties, long[][] old) {
        long[][] res = new long[old.length][];
        for (int i = 0; i < old.length; i++) {
            res[i] = new long[old[i].length];
            for (int j = 0; j < old[i].length; j++) {
                res[i][j] = cut(boss, difficulties[i], old[i][j]);
            }
        }
        return res;
    }
}
