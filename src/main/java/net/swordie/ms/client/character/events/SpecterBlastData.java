package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.SpecterBlast.Champion;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Specter Blast champions as the client's own data has them: Etc/RPDungeonStat.img, keyed by 80003484 + the RP
 * job index (Gaon 80003488, Keira 80003486), in resources/data/specter-blast-stats.tsv and specter-blast-avatars.tsv.
 * Verified: Gaon's HP 350 / 3,975 / 4,150 at Lv. 1 / 18 / 19 and every Keira HP / MP point GMS shows match these
 * rows exactly. The EXP table and the skill bars are in specter-blast-exp.tsv and specter-blast-bars.tsv.
 */
final class SpecterBlastData {

    /** Column order of {@link #stats} rows (the WZ Stat names). */
    static final String[] STAT_NAMES = {"maxHp", "maxMp", "atk", "def", "hpRecovery", "mpRecovery", "atkSpd", "cri",
            "criDamR", "moveSpd", "jump", "stance"};
    static final int MAX_HP = 0, MAX_MP = 1, ATK = 2, DEF = 3, HP_RECOVERY = 4, MP_RECOVERY = 5, ATK_SPD = 6, CRI = 7,
            CRI_DAM_R = 8, MOVE_SPD = 9, JUMP = 10, STANCE = 11;

    /** Column order of {@link #avatars} rows after the first column (the level the row starts at). */
    static final String[] AVATAR_NAMES = {"cap", "clothes", "pants", "gloves", "shoes", "weapon", "cape", "shield",
            "faceAcc", "eyeAcc", "earAcc"};

    private static final String LEVEL = "level", CHAMPION = "champion";

    private static final Supplier<Map<Champion, int[][]>> STATS = DataTable.cached("specter-blast-stats",
            t -> byChampion(t, false, STAT_NAMES));
    private static final Supplier<Map<Champion, int[][]>> AVATARS = DataTable.cached("specter-blast-avatars",
            t -> byChampion(t, true, AVATAR_NAMES));
    private static final Supplier<Map<Champion, int[][]>> BARS = DataTable.cached("specter-blast-bars",
            t -> byChampion(t, false, "skill", "cooltime", LEVEL));
    private static final Supplier<int[]> EXP = DataTable.cached("specter-blast-exp",
            t -> t.rows().stream().mapToInt(r -> r.i("exp")).toArray());

    private SpecterBlastData() {
    }

    private static Map<Champion, int[][]> byChampion(DataTable t, boolean withLevel, String... columns) {
        Map<Champion, List<int[]>> rows = new EnumMap<>(Champion.class);
        for (DataTable.Row r : t.rows()) {
            int at = withLevel ? 1 : 0;
            int[] row = new int[columns.length + at];
            if (withLevel) {
                row[0] = r.i(LEVEL);
            }
            for (String col : columns) {
                row[at++] = r.i(col);
            }
            rows.computeIfAbsent(Champion.valueOf(r.str(CHAMPION)), k -> new ArrayList<>()).add(row);
        }
        Map<Champion, int[][]> res = new EnumMap<>(Champion.class);
        for (Champion c : Champion.values()) {
            res.put(c, rows.getOrDefault(c, List.of()).toArray(new int[0][]));
        }
        return res;
    }

    /** RPDungeonStat.img/&lt;job&gt;/1..20/Stat, one row per level (columns {@link #STAT_NAMES}). */
    static int[][] stats(Champion c) {
        return STATS.get().get(c);
    }

    /** RPDungeonStat.img/&lt;job&gt;/n/Avatar, one row per change: the level, then {@link #AVATAR_NAMES}. */
    static int[][] avatars(Champion c) {
        return AVATARS.get().get(c);
    }

    /** The champion's skill bar in GMS order: skill, cooltime (ms), the level it shows from. */
    static int[][] bar(Champion c) {
        return BARS.get().get(c);
    }

    /** Champion EXP to the next level, levels 1-19 (level 20 is the last). */
    static int[] expTable() {
        return EXP.get();
    }
}
