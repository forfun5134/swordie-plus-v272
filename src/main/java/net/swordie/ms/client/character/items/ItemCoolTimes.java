package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.DataTable;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A character's consumable cooldowns in a world with a PotionCooltime (GMS's Quanah: resources/data/potion-cooltime.tsv).
 * A use starts its item's cooldown (SET_ITEM_COOL_TIME start); a second use of that item is refused until the
 * character's update tick ends it (SET_ITEM_COOL_TIME end).
 */
public final class ItemCoolTimes {

    public enum Mode {
        START(0),
        END(1);

        private final int val;

        Mode(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    private static final String QUANAH = "GL_SP";
    private static final long MS_PER_SECOND = 1000;

    private static final Supplier<Integer> QUANAH_SECONDS = DataTable.cached("potion-cooltime", t -> t.rows().stream()
            .filter(r -> "world".equals(r.str("kind").trim()) && QUANAH.equals(r.str("key").trim()))
            .map(r -> r.i("value")).findFirst().orElse(0));

    private static final Supplier<Set<Integer>> EXEMPT = DataTable.cached("potion-cooltime", t -> t.rows().stream()
            .filter(r -> "exempt".equals(r.str("kind").trim()))
            .map(r -> r.i("key")).collect(Collectors.toUnmodifiableSet()));

    private final Map<Integer, Long> endTimes = new LinkedHashMap<>();

    /** @return the cooldown in seconds a consumable use starts for this character, 0 for none */
    public static int secondsFor(Char chr) {
        if (chr == null || chr.getAccount() == null || !ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId())) {
            return 0;
        }
        return QUANAH_SECONDS.get();
    }

    public static boolean isExempt(int itemId) {
        return EXEMPT.get().contains(itemId);
    }

    public synchronized boolean isCooling(int itemId) {
        return endTimes.containsKey(itemId);
    }

    /** @return whether a cooldown started (and should be sent) for this use */
    public synchronized boolean start(int itemId, int seconds, long now) {
        if (seconds <= 0 || isExempt(itemId)) {
            return false;
        }
        endTimes.remove(itemId);
        endTimes.put(itemId, now + seconds * MS_PER_SECOND);
        return true;
    }

    /** @return the items whose cooldown is over at {@code now}, in the order they were used; they are forgotten */
    public synchronized Set<Integer> expire(long now) {
        Set<Integer> ended = new LinkedHashSet<>();
        for (Iterator<Map.Entry<Integer, Long>> it = endTimes.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Long> e = it.next();
            if (e.getValue() <= now) {
                ended.add(e.getKey());
                it.remove();
            }
        }
        return ended;
    }

    /** @return whether the use is refused (the item is cooling down): answered with an empty stat change and the unlock */
    public boolean refuse(Char chr, int itemId) {
        if (!isCooling(itemId)) {
            return false;
        }
        chr.write(WvsContext.statChanged(chr, Collections.emptyMap(), true));
        chr.write(UserLocal.itemUseUnlock());
        return true;
    }

    public void onUse(Char chr, int itemId) {
        if (start(itemId, secondsFor(chr), System.currentTimeMillis())) {
            chr.write(WvsContext.setItemCoolTime(Mode.START, itemId));
        }
    }

    public void tick(Char chr, long now) {
        if (isEmpty()) {
            return;
        }
        for (int itemId : expire(now)) {
            chr.write(WvsContext.setItemCoolTime(Mode.END, itemId));
        }
    }

    private synchronized boolean isEmpty() {
        return endTimes.isEmpty();
    }
}
