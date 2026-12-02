package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.loaders.DataTable;

import net.swordie.ms.world.field.Field;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Home trophy furnishings a boss clear may drop (resources/data/home-boss-furnishings.tsv, from the MapleStory Wiki's
 * Home/Furnishings Trophy list), at the world's home_furnishing_drop_chance. GMS publishes no rate, so the default is a
 * guess. The field's drop roll then applies the drop rate as for every other drop.
 */
public final class HomeFurnishingDrops {

    /** Not GMS (no rate is published): 1% a clear. */
    public static final int DEFAULT_CHANCE = 100;

    private static final Supplier<Map<String, Integer>> BY_CLEAR = DataTable.cached("home-boss-furnishings", t -> {
        Map<String, Integer> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            String boss = r.str("boss").trim();
            String difficulties = r.str("difficulties").trim();
            int item = r.i("item");
            if (difficulties.isEmpty()) {
                m.put(boss, item);
            } else {
                Arrays.stream(difficulties.split(",")).map(String::trim)
                        .forEach(d -> m.put(boss + "|" + d, item));
            }
        }
        return m;
    });

    /**
     * The clears each boss map has already rolled: some clears end on two monsters (Damien and the clear room's sword,
     * Guardian Angel Slime and its chest, Chaos Horntail's two bodies), and a clear rolls once: not again on the same map
     * within a few minutes (a map can be reused for the next run).
     */
    private static final Map<Field, Map<String, Long>> ROLLED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long SAME_CLEAR_MS = 5 * 60_000L;

    private HomeFurnishingDrops() {
    }

    /** @return the furnishing this clear drops, 0 if none */
    public static int furnishingFor(BossFirstClearModule.Boss boss) {
        return boss == null ? 0 : BY_CLEAR.get().getOrDefault(boss.key(), 0);
    }

    public static void add(Set<DropInfo> drops, int mobId, Field field, FeatureValues settings) {
        int chance = settings.getInt(Feature.HOME_FURNISHING_DROP_CHANCE);
        if (chance <= 0 || field == null) {
            return;
        }
        BossFirstClearModule.Boss boss = BossFirstClearModule.clearOf(mobId, field.getId());
        int item = furnishingFor(boss);
        String key = boss == null ? null : boss.key();
        if (item == 0) {
            // a monster named by id (bosses with no clear record: Dorothy, Dyle, Seruf)
            key = "mob|" + mobId;
            item = BY_CLEAR.get().getOrDefault(key, 0);
        }
        if (item == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        Map<String, Long> rolled = ROLLED.computeIfAbsent(field, f -> new ConcurrentHashMap<>());
        Long last = rolled.put(key, now);
        if (last == null || now - last >= SAME_CLEAR_MS) {
            drops.add(new DropInfo(item, chance));
        }
    }
}
