package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Monsters that take the character's level (Mob.wz changeableMob_Type, e.g. the theme dungeons' TDungeon30to60), with
 * the stats GMS sends for each level (resources/data/changeable-mob-stats.tsv). Levels the table lacks keep the
 * monster's own stats.
 */
public final class ChangeableMobStats {

    record Stats(long hp, long mp, long exp, int pad, int mad, int pdr, int mdr, int acc, int eva, long pushed,
                 int speed) {
    }

    private static final Supplier<Map<String, Stats>> STATS = DataTable.cached("changeable-mob-stats", t -> {
        Map<String, Stats> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(key(r.str("type"), r.i("level")), new Stats(r.l("hp"), r.l("mp"), r.l("exp"), r.i("pad"),
                    r.i("mad"), r.i("pdr"), r.i("mdr"), r.i("acc"), r.i("eva"), r.l("pushed"), r.i("speed")));
        }
        return m;
    });

    private ChangeableMobStats() {
    }

    private static String key(String type, int level) {
        return type + ":" + level;
    }

    static Stats statsFor(String type, int level) {
        return type == null || type.isEmpty() ? null : STATS.get().get(key(type, level));
    }

    private static String typeOf(Mob mob) {
        MobInfo info = mob.getMobInfo();
        return info == null || !info.isChangeable() ? null : info.getChangeableMobType();
    }

    /** @return whether the monster now has the stats of that level */
    public static boolean scale(Mob mob, int level) {
        Stats s = statsFor(typeOf(mob), level);
        if (s == null) {
            return false;
        }
        apply(mob, s, level);
        return true;
    }

    /**
     * As {@link #scale}, but a level the table lacks takes the stats of the nearest level it has for the type (the
     * monster still shows the given level). For types logged at few levels, such as the Blueberry Farm's.
     *
     * @return whether the type has any row
     */
    public static boolean scaleNearest(Mob mob, int level) {
        String type = typeOf(mob);
        Stats s = nearest(type, level);
        if (s == null) {
            return false;
        }
        apply(mob, s, level);
        return true;
    }

    static Stats nearest(String type, int level) {
        Stats exact = statsFor(type, level);
        if (exact != null || type == null) {
            return exact;
        }
        String prefix = type + ":";
        Stats best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Map.Entry<String, Stats> e : STATS.get().entrySet()) {
            if (!e.getKey().startsWith(prefix)) {
                continue;
            }
            int distance = Math.abs(Integer.parseInt(e.getKey().substring(prefix.length())) - level);
            if (distance < bestDistance) {
                best = e.getValue();
                bestDistance = distance;
            }
        }
        return best;
    }

    private static void apply(Mob mob, Stats s, int level) {
        ForcedMobStat fms = mob.getForcedMobStat();
        fms.setLevel(level);
        fms.setMaxHP(s.hp());
        fms.setMaxMP(s.mp());
        fms.setExp(s.exp());
        fms.setPad(s.pad());
        fms.setMad(s.mad());
        fms.setPdr(s.pdr());
        fms.setMdr(s.mdr());
        fms.setAcc(s.acc());
        fms.setEva(s.eva());
        fms.setPushed(s.pushed());
        fms.setSpeed(s.speed());
        mob.setHp(s.hp());
        mob.setMp(s.mp());
    }

    /** A spawn point's monster takes the level of the lowest character in the map. */
    public static void onSpawn(Field field, Mob mob) {
        // the last character can leave between a size check and the read, so the minimum is taken once
        field.getChars().stream().mapToInt(Char::getLevel).min().ifPresent(level -> scale(mob, level));
    }

    /** A character alone in the map gets its untouched monsters at its own level before it sees them. */
    public static void onEnter(Field field, Char chr) {
        if (field.getChars().size() != 1) {
            return;
        }
        for (Mob mob : field.getMobs()) {
            if (mob.getHp() == mob.getMaxHp() && typeOf(mob) != null) {
                scale(mob, chr.getLevel());
            }
        }
    }
}
