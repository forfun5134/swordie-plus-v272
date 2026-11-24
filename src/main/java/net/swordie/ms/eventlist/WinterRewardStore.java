package net.swordie.ms.eventlist;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.RewardDisplayData;
import net.swordie.ms.loaders.RewardDisplayData.Slot;
import net.swordie.ms.loaders.RewardDisplayData.SlotKind;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.Problem;
import net.swordie.ms.world.events.RunRewards.Refusal;
import net.swordie.ms.world.events.RunRewards.RewardValue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Winter Countdown's rewards per world (V332): a row only where a world's slot differs from the client's. Slots 1-30
 * are the window's item slots and 31-33 its tooltip items (the two EXP coupons and the Special Gift). Every method
 * works on the caller's connection and transaction; none commits or rolls back.
 */
public final class WinterRewardStore {

    public static final String MIGRATION = "V332_Winter_Countdown_Rewards.sql";
    public static final String TABLE = "winter_countdown_rewards";
    public static final String REVISION_TABLE = "winter_countdown_reward_revisions";

    public static final int FIRST_SLOT = 1;
    public static final int LAST_SLOT = 33;
    private static final int NO_REVISION = 0;
    private static final int SINGLE = 1;
    private static final int NO_SYMBOL = 0;
    private static final int NO_ITEM = 0;

    /** the window's own values, by slot: read once from the client data */
    private static volatile Map<Integer, Slot> windowSlots;

    /** @param current the world's revision now */
    public static final class StaleRevisionException extends Exception {
        private final int current;

        StaleRevisionException(int current) {
            super("The world's Winter Countdown rewards were saved since they were read.");
            this.current = current;
        }

        public int current() {
            return current;
        }
    }

    private WinterRewardStore() {
    }

    /** @return the slot's place in the client's window, or empty for a number that isn't a slot */
    public static Optional<Slot> clientSlot(int slot) {
        return Optional.ofNullable(slots().get(slot));
    }

    /** @return the client's own reward for every slot, 1-33 */
    public static Map<Integer, RewardValue> defaults() {
        Map<Integer, RewardValue> res = new TreeMap<>();
        slots().forEach((slot, s) -> res.put(slot, defaultOf(s)));
        return res;
    }

    /** @return the client's reward for the slot; a slot the client draws without text gives one */
    public static RewardValue defaultOf(Slot slot) {
        String text = slot.clientText();
        int count = text.isEmpty() ? SINGLE : Math.max(SINGLE, Integer.parseInt(text));
        return new RewardValue(slot.clientItem(), count, NO_SYMBOL);
    }

    /** @return whether the slot draws a count in the client's window, so it can give more than one */
    public static boolean countShown(int slot) {
        return clientSlot(slot).map(Slot::countShown).orElse(false);
    }

    /** @return the most the slot can give of the item: one where the window draws no count */
    public static int maxCount(int slot, int item) {
        return countShown(slot) ? RunRewards.maxCount(item) : SINGLE;
    }

    /** @return the world's changed slots, by slot */
    public static Map<Integer, RewardValue> read(Connection con, int worldId) throws SQLException {
        Map<Integer, RewardValue> res = new TreeMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT slot, item_id, count, symbol_level FROM " + TABLE
                + " WHERE world_id = ?")) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.put(rs.getInt(1), new RewardValue(rs.getInt(2), rs.getInt(3), rs.getInt(4)));
                }
            }
        }
        return res;
    }

    /** @return every slot's reward in the world: the client's, each changed slot with the world's value */
    public static Map<Integer, RewardValue> effective(Connection con, int worldId) throws SQLException {
        Map<Integer, RewardValue> res = defaults();
        res.putAll(read(con, worldId));
        return res;
    }

    /** @return how many times the world's rewards have been saved */
    public static int revision(Connection con, int worldId) throws SQLException {
        return revision(con, worldId, false);
    }

    private static int revision(Connection con, int worldId, boolean lock) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT revision FROM " + REVISION_TABLE
                + " WHERE world_id = ?" + (lock ? " FOR UPDATE" : ""))) {
            ps.setInt(1, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : NO_REVISION;
            }
        }
    }

    /**
     * Saves the changes to the world's slots, all or none, under the world's revision lock. A value equal to the
     * client's slot leaves no row, so does a reset.
     *
     * @param changes a slot's new value, or empty to give the client's again
     * @return the world's new revision
     * @throws StaleRevisionException the revision isn't the world's now; nothing was written
     */
    public static int save(Connection con, int worldId, int expectedRevision,
                           Map<Integer, Optional<RewardValue>> changes, String actor, long nowMs)
            throws SQLException, StaleRevisionException {
        try (PreparedStatement ps = con.prepareStatement("INSERT IGNORE INTO " + REVISION_TABLE
                + " (world_id, revision) VALUES (?, ?)")) {
            ps.setInt(1, worldId);
            ps.setInt(2, NO_REVISION);
            ps.executeUpdate();
        }
        int current = revision(con, worldId, true);
        if (current != expectedRevision) {
            throw new StaleRevisionException(current);
        }
        Map<Integer, RewardValue> client = defaults();
        for (Map.Entry<Integer, Optional<RewardValue>> change : changes.entrySet()) {
            int slot = change.getKey();
            Optional<RewardValue> value = change.getValue();
            if (value.isEmpty() || value.get().equals(client.get(slot))) {
                delete(con, worldId, slot);
            } else {
                upsert(con, worldId, slot, value.get(), actor, nowMs);
            }
        }
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + REVISION_TABLE
                + " SET revision = ? WHERE world_id = ?")) {
            ps.setInt(1, current + SINGLE);
            ps.setInt(2, worldId);
            ps.executeUpdate();
        }
        return current + SINGLE;
    }

    private static void delete(Connection con, int worldId, int slot) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE world_id = ? AND slot = ?")) {
            ps.setInt(1, worldId);
            ps.setInt(2, slot);
            ps.executeUpdate();
        }
    }

    private static void upsert(Connection con, int worldId, int slot, RewardValue value, String actor, long nowMs)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE + " (world_id, slot, item_id, count, "
                + "symbol_level, updated_by, updated_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                + "item_id = VALUES(item_id), count = VALUES(count), symbol_level = VALUES(symbol_level), "
                + "updated_by = VALUES(updated_by), updated_at_ms = VALUES(updated_at_ms)")) {
            ps.setInt(1, worldId);
            ps.setInt(2, slot);
            ps.setInt(3, value.item());
            ps.setInt(4, value.count());
            ps.setInt(5, value.symbolLevel());
            ps.setString(6, actor);
            ps.setLong(7, nowMs);
            ps.executeUpdate();
        }
    }

    /**
     * @return why the value can't be the slot's reward, or null. The client's own value always passes, so a slot can
     * be put back; Sol Erda belongs to Beyond, and a slot whose count the window doesn't draw gives one.
     */
    public static Refusal check(int slot, RewardValue value) {
        Optional<Slot> place = clientSlot(slot);
        if (place.isEmpty()) {
            return new Refusal(Problem.SLOT_UNKNOWN, slot + " isn't a Winter Countdown reward slot.");
        }
        if (value.equals(defaultOf(place.get()))) {
            return null;
        }
        int item = value.item();
        if (item <= NO_ITEM || !RunRewards.isRewardItem(item)) {
            return new Refusal(Problem.ITEM_UNKNOWN, "No item has the id " + item + ".");
        }
        if (value.count() < SINGLE) {
            return new Refusal(Problem.COUNT_RANGE, "A reward needs at least 1 of the item.");
        }
        boolean symbol = ItemConstants.isSymbol(item);
        if (value.symbolLevel() < NO_SYMBOL || (!symbol && value.symbolLevel() != NO_SYMBOL)) {
            return new Refusal(Problem.SYMBOL_LEVEL_RANGE, "Only a symbol has a level.");
        }
        if (symbol && (value.symbolLevel() < SINGLE || value.symbolLevel() > ItemConstants.getMaxSymbolLevel(item))) {
            return new Refusal(Problem.SYMBOL_LEVEL_RANGE, "That symbol is given at a level from 1 to "
                    + ItemConstants.getMaxSymbolLevel(item) + ".");
        }
        int most = maxCount(slot, item);
        if (value.count() > most) {
            return new Refusal(Problem.COUNT_RANGE, "That slot gives the item in a count from 1 to " + most + ".");
        }
        return null;
    }

    private static Map<Integer, Slot> slots() {
        Map<Integer, Slot> map = windowSlots;
        if (map == null) {
            map = new HashMap<>();
            for (Slot s : RewardDisplayData.slots()) {
                if (s.kind() == SlotKind.WINTER || s.kind() == SlotKind.WINTER_TOOLTIP) {
                    map.put(s.level(), s);
                }
            }
            windowSlots = Map.copyOf(map);
        }
        return map;
    }
}
