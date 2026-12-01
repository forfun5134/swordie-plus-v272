package net.swordie.ms.client.character.home;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Miranda's Shop (NPC 9400952, Querencia's town square). During [Home] Miranda's Shop (64598) it sells only the
 * Simple Wooden Clock (GMS 272.3 packet capture 2026-11-21). After that (MapleStory Wiki, Miranda's Shop): one
 * replica furnishing a day for mesos, the same for the whole world, and the eight furnishing samples for Home Coin.
 * The wiki doesn't say how the day's furnishing is picked; here it cycles through them by date and world. Rows:
 * sql/migration V354, V355.
 * <p>
 * Not GMS: with the world setting home_event_shop on, the event houses' blueprints, packs and furnishings for Home
 * Coin as well (resources/data/home-event-shop.tsv, rows V359), as GMS gave them only in limited events.
 */
public final class MirandaShop {

    public static final int SHOP = 9400952;
    private static final int TUTORIAL_QUEST = 64598;
    private static final int CLOCK = 2671002;
    /** the daily furnishings (replicas), in the wiki's order */
    private static final int[] DAILY = {CLOCK, 2672025, 2672057, 2671033, 2671034, 2671035, 2671036, 2671037};
    /** Little/Large Mushroom House, Small/Large Old World, Small/Large Period, Small/Large Townhouse samples */
    private static final int[] SAMPLES = {2633743, 2633744, 2633746, 2633747, 2633749, 2633750, 2633752, 2633753};

    private static final Supplier<Set<Integer>> EVENT_ITEMS = DataTable.cached("home-event-shop", t -> {
        Set<Integer> items = new HashSet<>();
        for (var r : t.rows()) {
            items.add(r.i("item"));
        }
        return items;
    });

    private MirandaShop() {
    }

    /** today's furnishing in this character's world */
    public static int dailyItem(Char chr) {
        int world = chr.getAccount() == null ? 0 : chr.getAccount().getWorldId();
        long day = ResetClock.today().toEpochDay();
        return DAILY[(int) Math.floorMod(day * 5 + world, DAILY.length)];
    }

    public static boolean offered(Char chr, int itemId) {
        if (!chr.getQuestManager().hasQuestCompleted(TUTORIAL_QUEST)) {
            return itemId == CLOCK;
        }
        if (EVENT_ITEMS.get().contains(itemId)) {
            return ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.HOME_EVENT_SHOP);
        }
        for (int sample : SAMPLES) {
            if (sample == itemId) {
                return true;
            }
        }
        return itemId == dailyItem(chr);
    }
}
