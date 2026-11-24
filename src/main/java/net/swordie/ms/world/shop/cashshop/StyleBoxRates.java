package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Locker boxes with a published rate table (resources/data/style-box-rates.tsv), such as the Black Friday Surprise Style
 * Box: one item per opening, picked by weight. From Kenny (FunStuff cf29552b).
 */
public final class StyleBoxRates {
    private static final int TOTAL_WEIGHT = 10_000;

    private record Reward(int itemId, int weight) {
    }

    private static final Supplier<Map<Integer, List<Reward>>> BOXES = DataTable.cached("style-box-rates", t -> {
        Map<Integer, List<Reward>> m = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            if (r.i("weight") <= 0) {
                throw new IllegalStateException("style-box-rates line " + r.line() + ": the weight must be positive");
            }
            m.computeIfAbsent(r.i("box"), k -> new ArrayList<>()).add(new Reward(r.i("item"), r.i("weight")));
        }
        m.forEach((box, rewards) -> {
            if (rewards.stream().mapToInt(Reward::weight).sum() != TOTAL_WEIGHT) {
                throw new IllegalStateException("style-box-rates: the weights of box " + box + " don't add up to " + TOTAL_WEIGHT);
            }
        });
        return m;
    });

    private StyleBoxRates() {
    }

    public static boolean has(int boxId) {
        return BOXES.get().containsKey(boxId);
    }

    public static Map<Integer, Collection<Integer>> previews() {
        Map<Integer, Collection<Integer>> m = new LinkedHashMap<>();
        BOXES.get().forEach((box, rewards) -> m.put(box, rewards.stream().map(Reward::itemId).toList()));
        return m;
    }

    /** An item from the box's table, or 0 when the box has none. */
    public static int roll(int boxId) {
        return itemForRoll(boxId, ThreadLocalRandom.current().nextInt(TOTAL_WEIGHT));
    }

    static int itemForRoll(int boxId, int roll) {
        for (Reward reward : BOXES.get().getOrDefault(boxId, List.of())) {
            if (roll < reward.weight()) {
                return reward.itemId();
            }
            roll -= reward.weight();
        }
        return 0;
    }
}
