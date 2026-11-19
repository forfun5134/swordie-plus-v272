package net.swordie.ms.world.gach;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class GachaponInfo {
    private List<String> messages = new ArrayList<>();
    private List<GachItem> items = new ArrayList<>();

    public GachaponInfo(List<String> messages, List<GachItem> items) {
        this.messages = messages;
        this.items = items;
    }

    public List<GachItem> getRewards() {
        return items;
    }

    /** Up to {@code count} distinct items of the pool, the hot ones first, the rest drawn at random, in random order. */
    public List<Integer> getFeaturedItems(int count) {
        Set<Integer> hot = new LinkedHashSet<>();
        Set<Integer> rest = new LinkedHashSet<>();
        for (GachItem i : items) {
            (i.isHotTime() ? hot : rest).add(i.getItemID());
        }
        rest.removeAll(hot);
        List<Integer> featured = new ArrayList<>(hot);
        List<Integer> others = new ArrayList<>(rest);
        Collections.shuffle(featured, ThreadLocalRandom.current());
        Collections.shuffle(others, ThreadLocalRandom.current());
        featured.addAll(others);
        List<Integer> shown = new ArrayList<>(featured.subList(0, Math.min(count, featured.size())));
        Collections.shuffle(shown, ThreadLocalRandom.current());
        return shown;
    }

    public List<String> getMessages() {
        return messages;
    }

    public static class GachItem {
        private final int itemID;
        private final short count;
        private final int weight;
        private final boolean hotTime;

        public GachItem(final int itemID, final short count, final int weight, final boolean hotTime) {
            this.itemID = itemID;
            this.count = (short) Math.max(1, count);
            this.weight = Math.max(1, weight);
            this.hotTime = hotTime;
        }

        public GachItem(final int itemID, final boolean hotTime) {
            this(itemID, (short) 1, 1, hotTime);
        }

        public GachItem(final int itemID) {
            this(itemID, false);
        }

        public int getItemID() {
            return itemID;
        }

        public short getCount() {
            return count;
        }

        public int getWeight() {
            return weight;
        }

        public boolean isHotTime() {
            return hotTime;
        }
    }
}
