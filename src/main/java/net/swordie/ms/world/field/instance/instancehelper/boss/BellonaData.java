package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Position;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What the game data says about Bellona: the maps of each difficulty (boss-bellona.tsv) and, from Mob.wz
 * BossPattern/BossFieldSetInfo.img/bossBellona, the monsters of each difficulty and the fight's contexts with the
 * death count. HP, clock and spawn points are not in the data; a difficulty is open only once its row has them.
 */
public final class BellonaData {
    private static final Logger log = LogManager.getLogger(BellonaData.class);

    public static final String MODE_KEY = "bellonaMode";
    public static final String FIELD_SET_PATH = "BossPattern/BossFieldSetInfo.img/bossBellona";
    public static final String DEATH_COUNT = "DeathCount";
    public static final String PHASE = "Phase";
    public static final int MOB_PHASE1 = 0;
    public static final int MOB_PHASE2 = 1;
    public static final int MOB_REWARD = 3;
    private static final String COMMON = "Common";
    private static final String DIFFICULTY_FORMAT = "%02d";

    /** One difficulty's row of boss-bellona.tsv; hp, clock and positions are 0 / null while the row leaves them empty. */
    public record Mode(int difficulty, String name, int waitingRoom, int intro1, int fight1, int intro2, int fight2,
                       int reward, long hp1, long hp2, int clockSec, Position pos1, Position pos2,
                       Position chestPos) {
        public boolean open() {
            return hp1 > 0 && hp2 > 0 && clockSec > 0 && pos1 != null && pos2 != null && chestPos != null;
        }

        public boolean uses(int fieldId) {
            return fieldId == waitingRoom || fieldId == intro1 || fieldId == fight1 || fieldId == intro2
                    || fieldId == fight2 || fieldId == reward;
        }
    }

    /** A context of the field set: its name as the data spells it, default and bounds, and its role (FuncType) or null. */
    public record Context(String key, int def, int min, int max, String role) {
    }

    /** bossBellona of BossFieldSetInfo.img: monsters by table index and difficulty, field contexts, user contexts. */
    public record FieldSet(Map<Integer, Map<Integer, Integer>> mobs, List<Context> fieldContexts,
                           Map<String, Map<String, Context>> userContexts) {
        /** The monster at a MobTemplateIDTable index for a difficulty, or 0. */
        public int mob(int index, int difficulty) {
            return mobs.getOrDefault(index, Map.of()).getOrDefault(difficulty, 0);
        }

        /** The user contexts with the values of a difficulty (its own entry, else Common). */
        public List<Context> userContexts(int difficulty) {
            List<Context> out = new ArrayList<>();
            String own = String.format(DIFFICULTY_FORMAT, difficulty);
            for (Map<String, Context> byDifficulty : userContexts.values()) {
                Context c = byDifficulty.getOrDefault(own, byDifficulty.get(COMMON));
                if (c != null) {
                    out.add(c);
                }
            }
            return out;
        }

        public int deathCount(int difficulty) {
            for (Context c : userContexts(difficulty)) {
                if (c.key().equals(DEATH_COUNT)) {
                    return c.def();
                }
            }
            return 0;
        }
    }

    private static final Supplier<Map<Integer, Mode>> MODES = DataTable.cached("boss-bellona", t -> {
        Map<Integer, Mode> m = new LinkedHashMap<>();
        for (var r : t.rows()) {
            m.put(r.i("mode"), new Mode(r.i("mode"), r.str("name").trim(), r.i("waiting"), r.i("intro1"),
                    r.i("fight1"), r.i("intro2"), r.i("fight2"), r.i("reward"), number(r.str("hp1")),
                    number(r.str("hp2")), (int) number(r.str("clock")), Position.parse(r.str("pos1")),
                    Position.parse(r.str("pos2")), Position.parse(r.str("chest_pos"))));
        }
        return Collections.unmodifiableMap(m);
    });

    private static FieldSet fieldSet;

    private BellonaData() {
    }

    private static long number(String cell) {
        return cell.isBlank() ? 0 : Long.parseLong(cell.trim());
    }

    public static Map<Integer, Mode> modes() {
        return MODES.get();
    }

    /** The difficulty whose row names this map, or null. */
    public static Mode modeOf(int fieldId) {
        for (Mode m : modes().values()) {
            if (m.uses(fieldId)) {
                return m;
            }
        }
        return null;
    }

    /** The difficulty whose phase 1 fight map this is, or null. */
    public static Mode modeOfFight(int fieldId) {
        Mode m = modeOf(fieldId);
        return m != null && m.fight1() == fieldId ? m : null;
    }

    /** The field set from the server's Mob.wz; empty when the data has none. */
    public static synchronized FieldSet fieldSet() {
        if (fieldSet == null) {
            FieldSet read = null;
            try {
                read = parse(new WzFile(ServerConstants.WZ_DIR + "/Mob.wz").getChildByPath(FIELD_SET_PATH));
            } catch (Exception e) {
                log.error("Could not read Mob.wz/" + FIELD_SET_PATH, e);
            }
            if (read == null) {
                log.warn("Mob.wz has no " + FIELD_SET_PATH + ": Bellona has no monsters or death count");
                read = new FieldSet(Map.of(), List.of(), Map.of());
            }
            fieldSet = read;
        }
        return fieldSet;
    }

    /** Reads a field set node (MobTemplateIDTable, Context/FieldSetContext, Context/UserContext); null for null. */
    static FieldSet parse(WzObject<?, ?> node) {
        if (node == null) {
            return null;
        }
        Map<Integer, Map<Integer, Integer>> mobs = new LinkedHashMap<>();
        WzObject<?, ?> table = node.getChild("MobTemplateIDTable");
        if (table != null) {
            for (WzObject<?, ?> index : table) {
                Map<Integer, Integer> byDifficulty = new LinkedHashMap<>();
                for (WzObject<?, ?> mob : index) {
                    byDifficulty.put(Integer.parseInt(mob.getName()), intOf(mob));
                }
                mobs.put(Integer.parseInt(index.getName()), byDifficulty);
            }
        }
        List<Context> fields = new ArrayList<>();
        WzObject<?, ?> fieldContexts = node.getChildByPath("Context/FieldSetContext");
        if (fieldContexts != null) {
            for (WzObject<?, ?> c : fieldContexts) {
                Context common = context(c, c.getChildByPath("difficultyValue/" + COMMON));
                if (common != null) {
                    fields.add(common);
                }
            }
        }
        Map<String, Map<String, Context>> users = new LinkedHashMap<>();
        WzObject<?, ?> userContexts = node.getChildByPath("Context/UserContext");
        if (userContexts != null) {
            for (WzObject<?, ?> c : userContexts) {
                Map<String, Context> byDifficulty = new LinkedHashMap<>();
                WzObject<?, ?> values = c.getChild("difficultyValue");
                if (values != null) {
                    for (WzObject<?, ?> v : values) {
                        byDifficulty.put(v.getName(), context(c, v));
                    }
                }
                users.put(c.getName(), byDifficulty);
            }
        }
        return new FieldSet(mobs, fields, users);
    }

    private static Context context(WzObject<?, ?> context, WzObject<?, ?> value) {
        if (value == null) {
            return null;
        }
        String role = context.getChild("FuncType") instanceof WzProperty<?> p && p.getValue() != null
                ? p.getValue().toString() : null;
        return new Context(context.getName(), intOf(value.getChild("defaultValue")),
                intOf(value.getChild("minValue")), intOf(value.getChild("maxValue")), role);
    }

    private static int intOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop ? prop.getIntValue() : 0;
    }
}
