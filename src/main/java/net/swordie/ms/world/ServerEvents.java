package net.swordie.ms.world;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.BurnAllowance;
import net.swordie.ms.client.character.BurnType;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Events an admin schedules from the launcher: a date and a list of effects. The only effect so far is a gift of burns
 * (kind "burns"), which every account that exists on the date keeps until it's used (see {@link BurnAllowance}).
 * A later kind of effect is a new entry in the list, not a new column.
 * <p>
 * The table is created on first use, so it takes no migration number. Each event goes from SCHEDULED to GIVEN or CANCELLED
 * once, by an UPDATE that only matches SCHEDULED, so a restart can't repeat a gift and a cancel can't race one. A date that
 * passes while the server is off is given at the next start.
 */
public final class ServerEvents {

    private static final Logger log = LogManager.getLogger(ServerEvents.class);

    public static final String SCHEDULED = "SCHEDULED";
    public static final String GIVEN = "GIVEN";
    public static final String CANCELLED = "CANCELLED";
    public static final String KIND_BURNS = "burns";
    public static final int MAX_AMOUNT = 20;
    private static final int MAX_NAME = 60;

    private static final String TABLE = "server_events";
    /** coin_rewards kind: the account has been told about this event (key: its id). */
    private static final String KIND_SEEN = "burn_seen";
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("MM/dd/yyyy, h:mm a", Locale.US);
    private static final String COLUMNS = "id, name, starts_at_ms, effects, status, created_by, created_at_ms, given_at_ms";

    private static volatile boolean ready;

    /** One thing an event does. */
    public record Effect(String kind, BurnType burnType, int amount) {
    }

    public record Event(int id, String name, long startsAtMs, List<Effect> effects, String status, String createdBy,
                        long createdAtMs, long givenAtMs) {
    }

    private ServerEvents() {
    }

    // ------------------------------------------------------------------------------------------------ the rules

    public static String effectsJson(List<Effect> effects) {
        JSONArray array = new JSONArray();
        for (Effect effect : effects) {
            array.put(new JSONObject().put("kind", effect.kind()).put("burnType", effect.burnType().key())
                    .put("amount", effect.amount()));
        }
        return array.toString();
    }

    /** @return the effects this build knows; others are skipped, so a later kind can't break an older build */
    public static List<Effect> parseEffects(String json) {
        List<Effect> res = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                BurnType type = BurnType.byKey(o.optString("burnType"));
                if (KIND_BURNS.equals(o.optString("kind")) && type != null) {
                    res.add(new Effect(KIND_BURNS, type, o.optInt("amount")));
                }
            }
        } catch (JSONException e) {
            log.warn("[Events] Effects that can't be read: " + e.getMessage());
        }
        return res;
    }

    /**
     * @param when "now", or a date and time such as 2026-11-20T18:00 in this zone
     * @return its instant
     * @throws IllegalArgumentException for text that isn't a date, or a minute already past
     */
    public static long parseWhen(String when, long nowMs, ZoneId zone) {
        String text = when == null ? "" : when.trim();
        if ("now".equalsIgnoreCase(text)) {
            return nowMs;
        }
        long ms;
        try {
            ms = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Pick a date and time, or Now.");
        }
        if (ms < nowMs - nowMs % 60000) {
            throw new IllegalArgumentException("That date is in the past.");
        }
        return ms;
    }

    /** @return whether a login created then gets a gift of this date; no creation date means it's older than the column */
    public static boolean qualifies(Long createdMs, long startsAtMs) {
        return createdMs == null || createdMs <= startsAtMs;
    }

    public static int sumBurns(List<Event> events, Long createdMs, BurnType type) {
        int sum = 0;
        for (Event event : events) {
            if (GIVEN.equals(event.status()) && qualifies(createdMs, event.startsAtMs())) {
                for (Effect effect : event.effects()) {
                    if (KIND_BURNS.equals(effect.kind()) && effect.burnType() == type) {
                        sum += effect.amount();
                    }
                }
            }
        }
        return sum;
    }

    public static List<Event> dueEvents(List<Event> all, long nowMs) {
        List<Event> due = new ArrayList<>();
        for (Event event : all) {
            if (SCHEDULED.equals(event.status()) && event.startsAtMs() <= nowMs) {
                due.add(event);
            }
        }
        return due;
    }

    public static String display(long ms, ZoneId zone) {
        return DISPLAY.format(Instant.ofEpochMilli(ms).atZone(zone));
    }

    /** @return what an event gives, for messages: "1 Hyper Burn" */
    public static String giftText(List<Effect> effects) {
        List<String> parts = new ArrayList<>();
        for (Effect effect : effects) {
            if (KIND_BURNS.equals(effect.kind())) {
                parts.add(effect.amount() + " " + (effect.amount() == 1 ? effect.burnType().one() : effect.burnType().many()));
            }
        }
        return String.join(" and ", parts);
    }

    /** @return one event, as the launcher's list shows it */
    public static Map<String, Object> toJson(Event event, ZoneId zone) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", event.id());
        row.put("name", event.name());
        row.put("startsAtMs", event.startsAtMs());
        row.put("startsAt", display(event.startsAtMs(), zone));
        Effect burns = event.effects().isEmpty() ? null : event.effects().get(0);
        row.put("burnType", burns == null ? "" : burns.burnType().key());
        row.put("burnTypeLabel", burns == null ? "" : burns.burnType().one());
        row.put("amount", burns == null ? 0 : burns.amount());
        row.put("gift", giftText(event.effects()));
        row.put("status", event.status());
        row.put("createdBy", event.createdBy());
        row.put("createdAt", display(event.createdAtMs(), zone));
        return row;
    }

    // --------------------------------------------------------------------------------------------- the database

    private static void ensureTable(Connection con) throws SQLException {
        if (ready) {
            return;
        }
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(60) NOT NULL DEFAULT '', "
                    + "starts_at_ms BIGINT NOT NULL, "
                    + "effects TEXT NOT NULL, "
                    + "status VARCHAR(12) NOT NULL, "
                    + "created_by VARCHAR(32) NOT NULL DEFAULT '', "
                    + "created_at_ms BIGINT NOT NULL, "
                    + "given_at_ms BIGINT NOT NULL DEFAULT 0, "
                    + "KEY server_events_due (status, starts_at_ms))");
        }
        ready = true;
    }

    private static List<Event> readAll(Connection con) throws SQLException {
        ensureTable(con);
        List<Event> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " ORDER BY starts_at_ms DESC, id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                res.add(new Event(rs.getInt(1), rs.getString(2), rs.getLong(3), parseEffects(rs.getString(4)),
                        rs.getString(5), rs.getString(6), rs.getLong(7), rs.getLong(8)));
            }
        }
        return res;
    }

    /** @return when this account's login was created, or null if it has no date */
    private static Long loginCreatedMs(Connection con, int accId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT u.creationdate FROM accounts a JOIN users u"
                + " ON a.userid = u.id WHERE a.id = ?")) {
            ps.setInt(1, accId);
            try (ResultSet rs = ps.executeQuery()) {
                Timestamp created = rs.next() ? rs.getTimestamp(1) : null;
                return created == null ? null : created.getTime();
            }
        }
    }

    /**
     * @return every event, newest date first
     * @throws IllegalStateException if the table can't be read
     */
    public static List<Event> list() {
        try (Connection con = HikariCPDataSource.getConnection()) {
            List<Event> res = readAll(con);
            con.rollback();
            return res;
        } catch (SQLException e) {
            log.error("[Events] Could not read the events", e);
            throw new IllegalStateException("Could not read the events: " + e.getMessage());
        }
    }

    /**
     * @param when "now", or a date and time in the server's reset time zone
     * @throws IllegalArgumentException with a message for the admin
     * @throws IllegalStateException if it can't be saved
     */
    public static Event schedule(String name, String when, String burnType, int amount, String by) {
        BurnType type = BurnType.byKey(burnType);
        if (type == null) {
            throw new IllegalArgumentException("Pick a burn type.");
        }
        if (amount < 1 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException("The amount must be from 1 to " + MAX_AMOUNT + ".");
        }
        String title = name == null ? "" : name.trim();
        if (title.length() > MAX_NAME) {
            throw new IllegalArgumentException("The name can be at most " + MAX_NAME + " characters.");
        }
        long now = System.currentTimeMillis();
        long startsAt = parseWhen(when, now, ResetClock.zone());
        List<Effect> effects = List.of(new Effect(KIND_BURNS, type, amount));
        String creator = by == null ? "" : by.substring(0, Math.min(by.length(), 32));
        try (Connection con = HikariCPDataSource.getConnection()) {
            ensureTable(con);
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE
                    + " (name, starts_at_ms, effects, status, created_by, created_at_ms) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, title);
                ps.setLong(2, startsAt);
                ps.setString(3, effectsJson(effects));
                ps.setString(4, SCHEDULED);
                ps.setString(5, creator);
                ps.setLong(6, now);
                ps.executeUpdate();
                int id = 0;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        id = keys.getInt(1);
                    }
                }
                con.commit();
                log.info(String.format("[Events] %s scheduled event %d: %s on %s", creator, id, giftText(effects),
                        display(startsAt, ResetClock.zone())));
                return new Event(id, title, startsAt, effects, SCHEDULED, creator, now, 0);
            }
        } catch (SQLException e) {
            log.error("[Events] Could not save an event", e);
            throw new IllegalStateException("Could not save the event: " + e.getMessage());
        }
    }

    /** Moves a scheduled event on. @return whether this call did it (false: it was already given or cancelled) */
    private static boolean settle(int id, String status, long givenAtMs) throws SQLException {
        try (Connection con = HikariCPDataSource.getConnection()) {
            ensureTable(con);
            try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE
                    + " SET status = ?, given_at_ms = ? WHERE id = ? AND status = ?")) {
                ps.setString(1, status);
                ps.setLong(2, givenAtMs);
                ps.setInt(3, id);
                ps.setString(4, SCHEDULED);
                int rows = ps.executeUpdate();
                con.commit();
                return rows == 1;
            }
        }
    }

    /**
     * @return whether it was cancelled; false if it was already given or cancelled
     * @throws IllegalStateException if it can't be saved
     */
    public static boolean cancel(int id, String by) {
        try {
            boolean done = settle(id, CANCELLED, 0);
            if (done) {
                log.info("[Events] " + by + " cancelled event " + id);
            }
            return done;
        } catch (SQLException e) {
            log.error("[Events] Could not cancel event " + id, e);
            throw new IllegalStateException("Could not cancel the event: " + e.getMessage());
        }
    }

    /** @return the gifted burns of this type the account qualifies for, or -1 if it can't be read */
    public static int giftedBurns(int accId, BurnType type) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            List<Event> events = readAll(con);
            Long created = loginCreatedMs(con, accId);
            con.rollback();
            return sumBurns(events, created, type);
        } catch (SQLException e) {
            log.error("[Events] Could not read the gifts of account " + accId, e);
            return -1;
        }
    }

    // --------------------------------------------------------------------------------------------------- giving

    /**
     * At server start and every minute: gives what's due, keeps the runs made before the v272 settings on 271.5's
     * (once), schedules the default burning-event runs not scheduled yet and records the phase of every run.
     */
    public static synchronized void tick() {
        try {
            BurningEventService events = BurningEventService.get();
            Map<Long, RunPhase> before = new HashMap<>();
            events.runs().forEach(run -> before.put(run.id(), run.recordedPhase()));
            Instant now = Instant.now();
            events.keepOldRunsOn2715(now);
            events.seedDefaults(now);
            events.reconcile(now);
            List<BurningEventRun> changed = events.runs().stream()
                    .filter(run -> run.phase(now) != before.get(run.id())).toList();
            if (!changed.isEmpty()) {
                BurningModule.runPhasesChanged(changed); // a run's burn ends with its run
            }
        } catch (SQLException | RuntimeException e) {
            // the gifts below still run; the next minute tries again
            log.error("[Events] Could not reconcile the burning-event runs", e);
        }
        List<Event> due;
        try {
            due = dueEvents(list(), System.currentTimeMillis());
        } catch (IllegalStateException e) {
            return; // logged; the next minute tries again
        }
        boolean gave = false;
        for (Event event : due) {
            try {
                if (settle(event.id(), GIVEN, System.currentTimeMillis())) {
                    gave = true;
                    announce(event);
                }
            } catch (SQLException e) {
                log.error("[Events] Could not give event " + event.id(), e);
            }
        }
        if (gave) {
            for (Char chr : Server.getInstance().getAllOnlineCharacters()) {
                tellGifts(chr);
            }
        }
    }

    private static void announce(Event event) {
        String text = String.format("[Event] %sEvery account has received %s. Type @burning to use it on a character.",
                event.name().isEmpty() ? "" : event.name() + ": ", giftText(event.effects()));
        log.info(String.format("[Events] Gave event %d: %s", event.id(), giftText(event.effects())));
        for (World world : Server.getInstance().getWorlds()) {
            WorldNews.publish(world.getWorldId().getVal(), WorldNews.Type.SERVER_EVENT, text, List.of(), List.of(),
                    Map.of("event", String.valueOf(event.id())));
        }
    }

    /** Tells a character about gifts its account qualifies for and hasn't heard about: once per gift per account. */
    public static void tellGifts(Char chr) {
        if (chr == null || chr.getAccount() == null || ServerHooks.isAutomated(chr)) {
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int accId = chr.getAccount().getId();
        List<Event> events;
        Long created;
        try (Connection con = HikariCPDataSource.getConnection()) {
            events = readAll(con);
            created = loginCreatedMs(con, accId);
            con.rollback();
        } catch (SQLException e) {
            log.error("[Events] Could not read the gifts of account " + accId, e);
            return;
        }
        boolean told = false;
        for (Event event : events) {
            if (!GIVEN.equals(event.status()) || !qualifies(created, event.startsAtMs())
                    || giftText(event.effects()).isEmpty()) {
                continue;
            }
            String key = String.valueOf(event.id());
            // written before telling: a message missed is better than one repeated at every login
            if (SwordieCoinRewards.stored(accId, KIND_SEEN, key, SwordieCoinRewards.EVER) == -1
                    && SwordieCoinRewards.store(accId, KIND_SEEN, key, SwordieCoinRewards.EVER, 1)) {
                chr.chatMessage(ChatType.Notice2, "You received " + giftText(event.effects())
                        + (event.name().isEmpty() ? "" : " from " + event.name()) + ".");
                told = true;
            }
        }
        if (told) {
            int hyper = BurnAllowance.left(chr.getAccount(), BurnType.HYPER, settings);
            int beyond = BurnAllowance.left(chr.getAccount(), BurnType.BEYOND, settings);
            if (hyper != BurnAllowance.UNKNOWN && beyond != BurnAllowance.UNKNOWN) {
                chr.chatMessage(ChatType.Notice2, BurnAllowance.describeLeft(hyper, beyond) + " Type @burning to use one.");
            }
        }
    }
}
