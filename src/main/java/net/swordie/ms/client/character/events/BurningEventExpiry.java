package net.swordie.ms.client.character.events;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/**
 * A started run's event equipment given more time by its host: the items the run already handed out with the run's
 * item expiry (its tracks' rewards whose expiry is the run's) move to the new expiry in the host's transaction, so the
 * change and the extension commit together. Only what hasn't expired yet moves, and only later: nothing comes back or
 * shortens. Online characters get the new date at once; an offline one reads it from its rows at its next login.
 * The characters are those of the run's claim, Tera Blink and Item Burning ledgers (V321-V326); Item Burning Plus's
 * progress and bindings move with its box, keys and pieces.
 */
public final class BurningEventExpiry {
    private static final Logger log = LogManager.getLogger(BurningEventExpiry.class);

    /** the item expiry column keeps whole seconds */
    private static final Duration STORED_PRECISION = Duration.ofSeconds(1);
    private static final List<String> INVENTORY_COLUMNS = List.of("equippedinventory", "equipinventory",
            "consumeinventory", "etcinventory", "installinventory", "cashinventory", "decinventory");
    /** the character's inventories, as the items query joins them */
    private static final String INVENTORIES = INVENTORY_COLUMNS.stream().map(c -> "ch." + c)
            .collect(Collectors.joining(", "));
    /** the reward rows' expiry that is the run's own item expiry */
    private static final String RUN_EXPIRY = "RUN";
    private static final String EXPIRY_COLUMN = "expiry";
    private static final String ITEM_COLUMN = "item";
    private static final String TERA_MISSIONS_TABLE = "burning_event_tera_missions";
    private static final String TERA_GRANTS_TABLE = "burning_event_tera_grants";
    /** every character the run handed something to: its Item Burning, claims, enrollments and Tera Blink ledgers, one run id each */
    private static final String RUN_CHARACTERS = "SELECT character_id FROM " + ItemBurningProgress.PROGRESS_TABLE
            + " WHERE run_id = ? UNION SELECT character_id FROM " + BurningEventStore.CLAIMS_TABLE
            + " WHERE run_id = ? UNION SELECT character_id FROM " + TERA_MISSIONS_TABLE
            + " WHERE run_id = ? UNION SELECT character_id FROM " + TERA_GRANTS_TABLE
            + " WHERE run_id = ? UNION SELECT character_id FROM " + BurningEventStore.ENROLLMENTS_TABLE
            + " WHERE run_id = ?";
    private static final int RUN_CHARACTER_TABLES = 5;

    /** @param items per character, the item rows that got the new expiry */
    public record Extended(Instant to, Map<Integer, Set<Long>> items) {
        public static final Extended NONE = new Extended(Instant.EPOCH, Map.of());
    }

    private BurningEventExpiry() {
    }

    /**
     * Moves what the run issued from its old item expiry to the new one, on the caller's transaction (the run locked).
     *
     * @return what moved, for {@link #publish} after the commit
     */
    public static Extended extend(Connection con, BurningEventRun run, BurningEventData profile, Instant from,
                                  Instant to, Instant now) throws SQLException {
        if (!to.isAfter(from) || !from.isAfter(now)) {
            return Extended.NONE;
        }
        EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.PROGRESS_TABLE + " SET expires_at_ms = ?, "
                        + "updated_at_ms = ? WHERE run_id = ? AND state IN (?, ?) AND expires_at_ms > ? "
                        + "AND expires_at_ms < ?", to.toEpochMilli(), now.toEpochMilli(), run.id(),
                ItemBurningProgress.State.BOX.name(), ItemBurningProgress.State.ACTIVE.name(), now.toEpochMilli(),
                to.toEpochMilli());
        EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.BINDINGS_TABLE + " SET expires_at_ms = ?, "
                        + "updated_at_ms = ? WHERE run_id = ? AND state = ? AND expires_at_ms > ? AND expires_at_ms < ?",
                to.toEpochMilli(), now.toEpochMilli(), run.id(), ItemBurningProgress.State.ACTIVE.name(),
                now.toEpochMilli(), to.toEpochMilli());
        Set<Integer> characters = characters(con, run.id());
        Set<Integer> templates = templates(con, run, profile);
        if (characters.isEmpty() || templates.isEmpty()) {
            return Extended.NONE;
        }
        Map<Integer, Set<Long>> items = issued(con, characters, templates, from);
        Set<Long> ids = items.values().stream().flatMap(Set::stream).collect(Collectors.toSet());
        if (!ids.isEmpty()) {
            EconomicTransaction.update(con, "UPDATE items SET dateexpire = ? WHERE id IN (" + marks(ids.size())
                    + ")", concat(stored(to), ids.toArray()));
        }
        log.info(String.format("[Burning events] Run %d: %d item(s) of %d character(s) now expire at %s", run.id(),
                ids.size(), items.size(), to));
        return new Extended(to, Map.copyOf(items));
    }

    /** After the host's commit: the online characters' items show the new expiry now. */
    public static void publish(Extended extended) {
        publish(extended, BurningEventExpiry::online);
    }

    /** @return the character if it is online in any world, else null */
    static Char online(int characterId) {
        List<World> worlds = Server.getInstance().getWorlds();
        if (worlds == null) {
            return null;
        }
        for (World world : worlds) {
            Char chr = world.getCharByID(characterId);
            if (chr != null) {
                return chr;
            }
        }
        return null;
    }

    static void publish(Extended extended, IntFunction<Char> online) {
        FileTime expiry = FileTime.fromEpochMillis(extended.to().toEpochMilli());
        extended.items().forEach((characterId, ids) -> {
            Char chr = online.apply(characterId);
            if (chr == null) {
                return;
            }
            chr.getItemBurning().forget();
            for (Inventory inv : chr.getInventories()) {
                for (Item item : inv.getItems()) {
                    if (ids.contains(item.getId())) {
                        item.setDateExpire(expiry);
                        if (chr.getClient() != null) {
                            item.updateToChar(chr);
                        }
                    }
                }
            }
        });
    }

    /** @return every character the run handed something to: its Item Burning, claims and Tera Blink ledgers */
    private static Set<Integer> characters(Connection con, long runId) throws SQLException {
        Set<Integer> res = new TreeSet<>();
        try (PreparedStatement ps = con.prepareStatement(RUN_CHARACTERS)) {
            for (int i = 1; i <= RUN_CHARACTER_TABLES; i++) {
                ps.setLong(i, runId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getInt(1));
                }
            }
        }
        return res;
    }

    /**
     * @return the items the run hands out with its item expiry: its available tracks' run rewards, and Item Burning's
     * box, Challenger Keys and every piece it bound
     */
    static Set<Integer> templates(Connection con, BurningEventRun run, BurningEventData profile)
            throws SQLException {
        Set<Integer> res = new TreeSet<>();
        for (Track track : run.config().tracks()) {
            if (!profile.available(track)) {
                continue;
            }
            for (BurningEventData.Row row : profile.rows(BurningEventData.Table.REWARDS, track)) {
                if (row.str(EXPIRY_COLUMN).equals(RUN_EXPIRY)) {
                    res.add(row.i(ITEM_COLUMN));
                }
            }
        }
        if (run.offers(Track.ITEM_BURNING_PLUS)) {
            // an 11-stage start's pieces and Challenger Keys: its characters are in the claims ledger
            res.addAll(ItemBurningPlus.gearTemplates());
            res.add(IgnitiaSet.KEY_ITEM);
        }
        if (run.offers(Track.ITEM_BURNING_PLUS) && profile.available(Track.ITEM_BURNING_PLUS)) {
            res.add(ItemBurningProfile.of(profile).box());
            profile.optionalRule(ItemBurningMissions.KEY_ITEM_RULE).ifPresent(key -> res.add(Integer.parseInt(key)));
            try (PreparedStatement ps = con.prepareStatement("SELECT DISTINCT item_template FROM "
                    + ItemBurningProgress.BINDINGS_TABLE + " WHERE run_id = ? AND kind = ?")) {
                ps.setLong(1, run.id());
                ps.setString(2, ItemBurningProgress.Kind.ISSUED.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        res.add(rs.getInt(1));
                    }
                }
            }
        }
        return res;
    }

    /** @return per character, its items of those templates that expire at the run's old item expiry, locked */
    private static Map<Integer, Set<Long>> issued(Connection con, Set<Integer> characters, Set<Integer> templates,
                                                  Instant from) throws SQLException {
        Map<Integer, Set<Long>> res = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT ch.id, i.id FROM characters ch JOIN items i ON "
                + "i.inventoryid IN (" + INVENTORIES + ") WHERE ch.id IN (" + marks(characters.size()) + ") AND "
                + "i.itemid IN (" + marks(templates.size()) + ") AND i.dateexpire BETWEEN ? AND ? FOR UPDATE")) {
            int at = 1;
            for (int id : characters) {
                ps.setInt(at++, id);
            }
            for (int id : templates) {
                ps.setInt(at++, id);
            }
            ps.setTimestamp(at++, stored(from.minus(STORED_PRECISION)));
            ps.setTimestamp(at, stored(from.plus(STORED_PRECISION)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.computeIfAbsent(rs.getInt(1), k -> new TreeSet<>()).add(rs.getLong(2));
                }
            }
        }
        return res;
    }

    /** @return the instant as an item's expiry column holds it */
    private static Timestamp stored(Instant at) {
        return FileTimeConverter.toDbColumn(FileTime.fromEpochMillis(at.toEpochMilli()));
    }

    private static String marks(int n) {
        return String.join(", ", Collections.nCopies(n, "?"));
    }

    private static Object[] concat(Object first, Object[] rest) {
        Object[] res = new Object[rest.length + 1];
        res[0] = first;
        System.arraycopy(rest, 0, res, 1, rest.length);
        return res;
    }
}
