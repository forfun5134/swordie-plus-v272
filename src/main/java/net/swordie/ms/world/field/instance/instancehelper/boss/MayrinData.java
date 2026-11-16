package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Position;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Mayrin's maps, monsters and entry numbers per difficulty (boss-mayrin.tsv). HP, death count and the spawn points are
 * not in the game data: they are 0 / null while the row leaves them empty and the difficulty is closed.
 */
public final class MayrinData {
    public static final String MODE_KEY = "mayrinMode";

    public record Mode(int difficulty, String name, int level, int lobby, int waiting, int fight, int reward, int boss,
                       int boss2, int altar, int relic, int phase2Permille, int clockSec, long hp, int deaths,
                       Position pos, Position pos2, Position relicPos, int rewardItem, int rewardCount,
                       long rewardMeso) {
        public boolean open() {
            return hp > 0 && clockSec > 0 && pos != null && pos2 != null && relicPos != null;
        }

        public boolean uses(int fieldId) {
            return fieldId == waiting || fieldId == fight || fieldId == reward;
        }
    }

    private static final Supplier<Map<Integer, Mode>> MODES = DataTable.cached("boss-mayrin", t -> {
        Map<Integer, Mode> m = new LinkedHashMap<>();
        for (var r : t.rows()) {
            m.put(r.i("mode"), new Mode(r.i("mode"), r.str("name").trim(), r.i("level"), r.i("lobby"),
                    r.i("waiting"), r.i("fight"), r.i("reward"), r.i("boss"), r.i("boss2"), r.i("altar"),
                    r.i("relic"), r.i("phase2_permille"), r.i("clock"), number(r.str("hp")),
                    (int) number(r.str("deaths")), Position.parse(r.str("pos")), Position.parse(r.str("pos2")),
                    Position.parse(r.str("relic_pos")), r.i("reward_item"), r.i("reward_count"),
                    number(r.str("reward_meso"))));
        }
        return Collections.unmodifiableMap(m);
    });

    private MayrinData() {
    }

    private static long number(String cell) {
        return cell.isBlank() ? 0 : Long.parseLong(cell.trim());
    }

    public static Map<Integer, Mode> modes() {
        return MODES.get();
    }

    public static Mode modeOf(int fieldId) {
        for (Mode m : modes().values()) {
            if (m.uses(fieldId)) {
                return m;
            }
        }
        return null;
    }

    public static Mode modeOfFight(int fieldId) {
        Mode m = modeOf(fieldId);
        return m != null && m.fight() == fieldId ? m : null;
    }
}
