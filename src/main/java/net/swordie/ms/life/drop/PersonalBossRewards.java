package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Boss rewards every fighter gets as their own instead of one shared drop (resources/data/boss-personal-rewards.tsv):
 * the Eternal crafting materials, on Heroic worlds only or on every world.
 */
public final class PersonalBossRewards {
    static final String TABLE = "boss-personal-rewards";
    private static final String HEROIC_ONLY = "heroic";
    private static final int PERCENT = 100;

    private record Reward(int amount, boolean heroicOnly) {
    }

    private static final Supplier<Map<Long, Reward>> REWARDS = DataTable.cached(TABLE, t -> {
        Map<Long, Reward> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(key(r.i("mob"), r.i("item")), new Reward(r.i("amount"), HEROIC_ONLY.equals(r.str("worlds").trim())));
        }
        return Map.copyOf(m);
    });

    private PersonalBossRewards() {
    }

    private static long key(int mob, int item) {
        return ((long) mob << Integer.SIZE) | (item & 0xFFFFFFFFL);
    }

    /** @return how many of the item each fighter gets from this boss on such a world, or 0 when the drop is shared */
    public static int amountFor(int mobTemplateId, int itemId, boolean heroicWorld) {
        Reward reward = REWARDS.get().get(key(mobTemplateId, itemId));
        return reward == null || reward.heroicOnly() && !heroicWorld ? 0 : reward.amount();
    }

    /** @return whether a fighter who dealt this much of a boss's damage gets its rewards */
    public static boolean dealtEnough(long damage, long totalDamage, int minPercent) {
        return minPercent <= 0 || totalDamage <= 0 || damage >= totalDamage / (double) PERCENT * minPercent;
    }
}
