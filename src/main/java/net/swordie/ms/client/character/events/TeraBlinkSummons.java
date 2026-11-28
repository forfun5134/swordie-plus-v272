package net.swordie.ms.client.character.events;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.events.EventSettings;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Spiegelmann's summoned monsters in the World Inside the Hat as a run sets them. Their game data is one low level for
 * everyone (Mob.wz changeableMob_Type teraBlink): they take the level of the character they are summoned for, with the
 * EXP and HP of resources/data/tera-blink-summons.tsv at that level. How many come, and when the elite follows, is
 * resources/data/tera-blink-wave.tsv. Both ship v272's values; the 271.5 preset holds 271.5's.
 */
public final class TeraBlinkSummons {
    static final String STATS_TABLE = "tera-blink-summons";
    static final String WAVE_TABLE = "tera-blink-wave";
    private static final String MOBS = "mobs";
    private static final String SIZE = "size";
    private static final String RESPAWN_MS = "respawn_ms";
    private static final String ELITE_AFTER = "elite_after";
    private static final String ELITE_HP = "elite_hp";
    private static final String BOSS_HP = "boss_hp";
    private static final String DOOR_HP = "door_hp";
    private static final int ENCOUNTER_ATTACK = 1;

    private static final Supplier<NavigableMap<Integer, Stats>> STATS = DataTable.cached(STATS_TABLE, table -> {
        NavigableMap<Integer, Stats> res = new TreeMap<>();
        for (DataTable.Row row : table.rows()) {
            res.put(row.i("level"), new Stats(row.l("exp"), row.l("hp")));
        }
        return res;
    });
    private static final Supplier<Map<String, DataTable.Row>> WAVE = DataTable.cached(WAVE_TABLE, table -> {
        Map<String, DataTable.Row> res = new HashMap<>();
        for (DataTable.Row row : table.rows()) {
            res.put(row.str("key"), row);
        }
        return res;
    });

    /** What one summoned monster gives and takes. */
    public record Stats(long exp, long hp) {
    }

    private final BurningEventData profile;

    private TeraBlinkSummons(BurningEventData profile) {
        this.profile = profile;
    }

    /** @return the summons as a profile (the shipped one or a run's view) sets them */
    public static TeraBlinkSummons of(BurningEventData profile) {
        return new TeraBlinkSummons(profile);
    }

    /** @return the shipped level table: a summoned monster's EXP and HP by character level */
    public static NavigableMap<Integer, Stats> shippedTable() {
        return Collections.unmodifiableNavigableMap(STATS.get());
    }

    /** @return a summoned monster's EXP and HP at a level, or null when the table can't say */
    public Stats at(int level) {
        return at(profile.overrides().summons().orElseGet(STATS), level);
    }

    /**
     * @param rows the levels the table states
     * @return the stats at a level: a steady percentage per level between the two rows around it, or of the nearest
     * two rows outside the table; null with fewer than two rows
     */
    static Stats at(NavigableMap<Integer, Stats> rows, int level) {
        if (rows.size() < 2) {
            return null;
        }
        Integer low = rows.floorKey(level);
        Integer high = rows.higherKey(level);
        if (low == null) {
            low = high;
            high = rows.higherKey(low);
        } else if (high == null) {
            high = low;
            low = rows.lowerKey(high);
        }
        double along = (level - low) / (double) (high - low);
        Stats from = rows.get(low);
        Stats to = rows.get(high);
        // outside the rows the curve grows without end: a level keeps within what a table row may hold
        return new Stats(clamp(between(from.exp(), to.exp(), along), EventSettings.MIN_SUMMON_EXP,
                EventSettings.MAX_SUMMON_EXP), clamp(between(from.hp(), to.hp(), along), EventSettings.MIN_SUMMON_HP,
                EventSettings.MAX_SUMMON_HP));
    }

    private static long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long between(long from, long to, double along) {
        return Math.max(1, Math.round(from * Math.pow(to / (double) from, along)));
    }

    /** Puts a summoned monster at a character's level. @return whether the table had its stats */
    public boolean scale(Mob mob, int level) {
        Stats stats = at(level);
        if (stats == null) {
            return false;
        }
        mob.setMaxHp(stats.hp());
        mob.setHp(stats.hp());
        return encounter(mob, level);
    }

    /**
     * Puts an Elite Monster or Elite Boss at a character's level, with the table's EXP. Its attack stays the lowest
     * there is: at the character's level the game data's attack kills a new character in seconds.
     */
    public boolean encounter(Mob mob, int level) {
        Stats stats = at(level);
        if (stats == null) {
            return false;
        }
        mob.setLevel(level);
        mob.getForcedMobStat().setExp(stats.exp());
        mob.getForcedMobStat().setPad(ENCOUNTER_ATTACK);
        mob.getForcedMobStat().setMad(ENCOUNTER_ATTACK);
        return true;
    }

    /** @return the templates Spiegelmann summons, in turn */
    public int[] mobs() {
        DataTable.Row row = WAVE.get().get(MOBS);
        return row == null ? new int[0] : row.ints("value");
    }

    /** @return how many summoned monsters stand in the hat at once */
    public int size() {
        return value(SIZE);
    }

    /** @return how long after a kill the wave fills up again */
    public int respawnMs() {
        return value(RESPAWN_MS);
    }

    /** @return the Elite Monster's HP */
    public int eliteHp() {
        return value(ELITE_HP);
    }

    /** @return the Elite Boss's HP */
    public int bossHp() {
        return value(BOSS_HP);
    }

    /** @return the hat's door's HP */
    public int doorHp() {
        return value(DOOR_HP);
    }

    /** Gives the hat's door its HP. @return whether the profile sets one */
    public boolean door(Mob mob) {
        int hp = doorHp();
        if (hp <= 0) {
            return false;
        }
        mob.setMaxHp(hp);
        mob.setHp(hp);
        return true;
    }

    /** @return how many summoned monsters fall before the elite comes */
    public int eliteAfter() {
        return value(ELITE_AFTER);
    }

    private int value(String key) {
        return profile.overrides().rule(EventSettings.WAVE_PREFIX + key).map(Integer::parseInt).orElseGet(() -> {
            DataTable.Row row = WAVE.get().get(key);
            return row == null ? 0 : row.i("value");
        });
    }
}
