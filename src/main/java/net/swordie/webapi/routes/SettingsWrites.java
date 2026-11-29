package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * The checks, writes and readbacks every settings route shares, so each rule exists once. A batch of settings or rates
 * is checked whole before anything is written. The writes run in the caller's transaction, each changed shared setting
 * logged in server_feature_log in that same transaction; they never commit, roll back or put a value in effect. Only
 * worldReadBack and catchUp do, through the world's service, which reads the world again and applies it.
 */
public final class SettingsWrites {
    private static final Logger log = LogManager.getLogger();

    /** The key the launcher reads an error's text from, as {@code ErrorResult} writes it. */
    static final String ERROR_TEXT = "err_msg";
    static final String RETRY = "retry";

    /** Why a settings request was refused, or how a save ended when it didn't end well, with its HTTP status. */
    enum Problem {
        /** someone saved the world, its settings or its record, after the editor loaded it; nothing was written */
        STALE_REVISION(Response.Status.CONFLICT),
        /** an old launcher's call without a scope, on a server without exactly one world; nothing was written */
        WORLD_AWARE_LAUNCHER_REQUIRED(Response.Status.CONFLICT),
        /** the world registry has no such world; nothing was written */
        WORLD_NOT_FOUND(Response.Status.NOT_FOUND),
        /** a world, closed ones included, already has that number; nothing was written */
        NAME_TAKEN(Response.Status.CONFLICT),
        /** the client doesn't show that world number at world select; nothing was written */
        NAME_NOT_OFFERED(Response.Status.BAD_REQUEST),
        /** the world was launched or had a character, so its name stays; nothing was written */
        NAME_LOCKED(Response.Status.CONFLICT),
        /** a character was made on the world, so its type stays; nothing was written */
        TYPE_LOCKED(Response.Status.CONFLICT),
        /** a character was made on the world, so it stays; nothing was written */
        HAS_HAD_CHARACTER(Response.Status.CONFLICT),
        /** the world runs, so it can't be deleted; nothing was written */
        WORLD_RUNNING(Response.Status.CONFLICT),
        /** the channel count is outside what a world may have; nothing was written */
        CHANNELS_OUT_OF_RANGE(Response.Status.BAD_REQUEST),
        /** a channel port would pass the highest port or is one of the server's other ports; nothing was written */
        PORT_PROBLEM(Response.Status.BAD_REQUEST),
        /** the world registry couldn't be read, or isn't ready while the server starts; nothing was written */
        REGISTRY_UNAVAILABLE(Response.Status.SERVICE_UNAVAILABLE),
        /** a test server that shares the live database (test.readMostly) never saves */
        READ_ONLY_TEST_SERVER(Response.Status.FORBIDDEN),
        /** the save failed and nothing was written: saving again is safe */
        NOT_SAVED(Response.Status.SERVICE_UNAVAILABLE),
        /** the database didn't confirm the commit and reading back couldn't tell: see {@link Retry} */
        OUTCOME_UNKNOWN(Response.Status.INTERNAL_SERVER_ERROR),
        /** a world's saved settings couldn't be read again; the ones in effect were kept */
        RELOAD_FAILED(Response.Status.SERVICE_UNAVAILABLE),
        /** a saved preset or a built-in one has that name; the answer has the saved one's id; nothing was written */
        PRESET_NAME_TAKEN(Response.Status.CONFLICT),
        /** no saved preset has that id (any more); nothing was written */
        PRESET_NOT_FOUND(Response.Status.NOT_FOUND),
        /** the most saved presets there can be are saved; nothing was written */
        PRESET_LIMIT(Response.Status.CONFLICT);

        private final Response.Status status;

        Problem(Response.Status status) {
            this.status = status;
        }

        /** @return the refusal to throw, with the body {err_msg, code} and the details */
        WebApplicationException refuse(String message, Map<String, Object> details) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put(ERROR_TEXT, message);
            body.put("code", name());
            body.putAll(details);
            return new WebApplicationException(message, Response.status(status).entity(body)
                    .type(MediaType.APPLICATION_JSON_TYPE).build());
        }
    }

    /** The step that shows what is saved after an answer that couldn't, sent as {@link #RETRY}. */
    enum Retry {
        /** POST /admin/features/reload for the answer's worldId */
        RELOAD_WORLD,
        /** load the shared settings again */
        LOAD_SHARED,
        /** load the worlds again (GET /admin/settings/worlds) */
        LOAD_WORLDS
    }

    /** How a save ended. */
    enum Outcome {
        SAVED, UNCHANGED, NOT_SAVED, UNKNOWN;

        /** @return how one transaction ended whose parts ended this way and the other way */
        Outcome and(Outcome other) {
            if (this == UNCHANGED) {
                return other;
            }
            if (other == UNCHANGED || other == this) {
                return this;
            }
            return UNKNOWN;
        }
    }

    /** A shared setting's row before and after a save; null text is no row, so the setting follows its default. */
    record SharedChange(Feature feature, String before, String after) {
    }

    private SettingsWrites() {
    }

    /**
     * Checks settings the launcher sent: each key a setting of this scope, each value valid for it.
     *
     * @param raw key -> value as sent; null means back to the default (for a world, its initial default)
     * @return each setting's value, null for back to the default
     * @throws BadRequestException naming the first key or value that isn't valid
     */
    public static Map<Feature, Object> validateFeatures(Map<String, Object> raw, Scope scope) {
        Map<Feature, Object> values = new EnumMap<>(Feature.class);
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            Feature f = Feature.getByKey(e.getKey());
            if (f == null) {
                throw new BadRequestException("Unknown setting: " + e.getKey());
            }
            if (f.getScope() != scope) {
                throw new BadRequestException(f.getScope() == Scope.WORLD
                        ? f.getLabel() + " (" + f.getKey() + ") is a world setting: each world has its own, so save "
                        + "it with that world's settings."
                        : f.getLabel() + " (" + f.getKey() + ") is shared by every world: save it with the shared "
                        + "settings.");
            }
            Object sent = e.getValue();
            if (sent == null || sent == JSONObject.NULL) {
                values.put(f, null);
                continue;
            }
            Object value = f.parse(String.valueOf(sent));
            if (value == null) {
                throw badSetting(f, f.getLabel() + " " + describeAllowed(f) + " (got " + sent + ").");
            }
            values.put(f, value);
        }
        return values;
    }

    /**
     * Checks rates the launcher sent.
     *
     * @param raw rate key -> value as sent
     * @throws BadRequestException naming the first rate or value that isn't valid
     */
    public static Map<Rate, Double> validateRates(Map<String, Object> raw) {
        Map<Rate, Double> values = new EnumMap<>(Rate.class);
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            Rate rate = Rate.getByKey(e.getKey());
            if (rate == null) {
                throw new BadRequestException("Unknown rate: " + e.getKey());
            }
            double value;
            try {
                value = Double.parseDouble(String.valueOf(e.getValue()).trim());
            } catch (NumberFormatException ex) {
                throw new BadRequestException(rate.getLabel() + " must be a number.");
            }
            if (Double.isNaN(value) || value < rate.getMin() || value > rate.getMax()) {
                throw new BadRequestException(String.format("%s must be between %s and %s.", rate.getLabel(),
                        fmtRate(rate.getMin()), fmtRate(rate.getMax())));
            }
            if (!rate.isDecimal() && value != Math.rint(value)) {
                throw new BadRequestException(rate.getLabel() + " must be a whole number.");
            }
            values.put(rate, value);
        }
        return values;
    }

    /**
     * Saves shared settings in the caller's transaction and logs each change in server_feature_log (new_value NULL:
     * back to the default, as the desktop app logs it). A value equal to the default, or null, removes the setting's
     * row so it follows the default; any other value is stored. The rows stay locked until the caller's transaction
     * ends.
     *
     * @throws IllegalArgumentException a world setting: those are saved with their world
     */
    public static void saveSharedFeatures(Connection con, Map<Feature, Object> values, String actor)
            throws SQLException {
        writeSharedChanges(con, sharedChanges(con, values), actor);
    }

    /**
     * Saves rates for the next start in the caller's transaction ({@link ServerRates#save}); the buffed channel ones
     * are read again within a minute. server_rates has no column for who saved them, so the caller logs the actor.
     */
    public static void saveRates(Connection con, Map<Rate, Double> rates, String actor) throws SQLException {
        if (!rates.isEmpty()) {
            ServerRates.save(con, rates);
        }
    }

    /**
     * Locks the rows of these shared settings until the caller's transaction ends.
     *
     * @return the settings whose row a save changes, in catalogue order
     * @throws IllegalArgumentException a world setting
     */
    static List<SharedChange> sharedChanges(Connection con, Map<Feature, Object> values) throws SQLException {
        Map<Feature, String> wanted = new EnumMap<>(Feature.class);
        for (Map.Entry<Feature, Object> e : values.entrySet()) {
            Feature f = e.getKey();
            if (f.getScope() != Scope.SERVER) {
                throw new IllegalArgumentException(f.getKey() + " is a world setting, not a shared one");
            }
            Object value = e.getValue();
            wanted.put(f, value == null || value.equals(f.getDefaultValue()) ? null : f.format(value));
        }
        List<SharedChange> changes = new ArrayList<>();
        if (wanted.isEmpty()) {
            return changes;
        }
        Map<String, String> before = lockRows(con, wanted.keySet());
        wanted.forEach((f, text) -> {
            String old = before.get(f.getKey());
            if (!Objects.equals(old, text)) {
                changes.add(new SharedChange(f, old, text));
            }
        });
        return changes;
    }

    /** Writes changes {@link #sharedChanges} found, with their history rows, in the caller's transaction. */
    static void writeSharedChanges(Connection con, List<SharedChange> changes, String actor) throws SQLException {
        for (SharedChange change : changes) {
            Feature f = change.feature();
            if (change.after() == null) {
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM " + ServerFeatures.TABLE + " WHERE name = ?")) {
                    ps.setString(1, f.getKey());
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + ServerFeatures.TABLE
                        + " (name, value, updated_by) VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE value = VALUES(value), updated_by = VALUES(updated_by)")) {
                    ps.setString(1, f.getKey());
                    ps.setString(2, change.after());
                    ps.setString(3, actor);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + ServerFeatures.LOG_TABLE
                    + " (name, old_value, new_value, changed_by) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, f.getKey());
                ps.setString(2, change.before());
                ps.setString(3, change.after());
                ps.setString(4, actor);
                ps.executeUpdate();
            }
        }
    }

    /** @return these rates as stored (as {@link ServerRates#readSaved} reads them), locked until the transaction ends */
    static Map<Rate, Double> lockRates(Connection con, Collection<Rate> rates) throws SQLException {
        Map<Rate, Double> stored = new EnumMap<>(Rate.class);
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < rates.size(); i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT name, value FROM " + ServerRates.TABLE
                + " WHERE name IN (" + in + ") FOR UPDATE")) {
            int i = 1;
            for (Rate rate : rates) {
                ps.setString(i++, rate.getKey());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Rate rate = Rate.getByKey(rs.getString(1));
                    double value = rate == null ? Double.NaN : rate.clean(rs.getDouble(2));
                    if (!Double.isNaN(value)) {
                        stored.put(rate, value);
                    }
                }
            }
        }
        return stored;
    }

    /** @return the current rows of these settings (lower-case name -> value), locked until the transaction ends */
    private static Map<String, String> lockRows(Connection con, Collection<Feature> features) throws SQLException {
        Map<String, String> res = new LinkedHashMap<>();
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < features.size(); i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT name, value FROM " + ServerFeatures.TABLE
                + " WHERE name IN (" + in + ") FOR UPDATE")) {
            int i = 1;
            for (Feature f : features) {
                ps.setString(i++, f.getKey());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString(1);
                    if (name != null) {
                        res.put(name.toLowerCase(Locale.ROOT), rs.getString(2));
                    }
                }
            }
        }
        return res;
    }

    /** @return the values sent, each null (back to the default) replaced by the world's initial default */
    static Map<Feature, Object> withInitialDefaults(Map<Feature, Object> values, Profile profile) {
        Map<Feature, Object> res = new EnumMap<>(Feature.class);
        values.forEach((f, value) -> res.put(f, value != null ? value : profile.defaults().get(f)));
        return res;
    }

    /**
     * A setting the world's type has no use for (a Heroic-only one on an Interactive world) keeps its saved value:
     * sending that value again is fine, changing it isn't.
     */
    static void requireApplicable(WorldConfig.Descriptor world, FeatureValues saved, Map<Feature, Object> sent) {
        for (Map.Entry<Feature, Object> e : sent.entrySet()) {
            Feature f = e.getKey();
            if (!f.isApplicableTo(world.type()) && !e.getValue().equals(saved.get(f))) {
                throw badSetting(f, String.format("%s doesn't apply to %s, whose world.type is %s, so it "
                                + "can't be changed there; it keeps its saved value (%s). Nothing was saved.",
                        f.getLabel(), worldName(world), WorldConfig.typeName(world.type()), show(f, saved.get(f))));
            }
        }
    }

    /** After a world save that threw: reads the world again; its revision and values say whether the save happened. */
    static Outcome worldReadBack(WorldFeatureService service, int worldId, long expected, Map<Feature, Object> sent) {
        Profile now;
        try {
            now = service.reload(worldId).profile();
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("Admin page: world %d's settings couldn't be read back after its save failed",
                    worldId), e);
            return Outcome.UNKNOWN;
        }
        boolean asSent = true;
        for (Map.Entry<Feature, Object> e : sent.entrySet()) {
            asSent &= e.getValue().equals(now.saved().get(e.getKey()));
        }
        if (asSent && now.revision() == expected) {
            return Outcome.UNCHANGED;
        }
        if (asSent && now.revision() == expected + 1) {
            return Outcome.SAVED;
        }
        return now.revision() == expected ? Outcome.NOT_SAVED : Outcome.UNKNOWN;
    }

    /** A world the database holds a newer revision of is read again here, so loading it shows what is saved. */
    static void catchUp(WorldFeatureService service, int worldId, long savedRevision) {
        long here = service.state(worldId).profile().revision();
        if (savedRevision <= here) {
            return;
        }
        try {
            service.reload(worldId);
        } catch (SQLException | RuntimeException e) {
            log.warn(String.format("Admin page: world %d is at revision %d in the database but %d here, and reading "
                    + "it again failed: %s", worldId, savedRevision, here, e));
        }
    }

    /** @return the shared setting as these rows hold it: a missing or invalid row means its default */
    static Object sharedSaved(Feature f, String text) {
        Object saved = text == null ? null : f.parse(text);
        return saved != null ? saved : f.getDefaultValue();
    }

    /** @return every shared setting as these rows hold it */
    static Map<Feature, Object> sharedSaved(Map<String, String> rows) {
        Map<Feature, Object> saved = new EnumMap<>(Feature.class);
        for (Feature f : Feature.values()) {
            if (f.getScope() == Scope.SERVER) {
                saved.put(f, sharedSaved(f, rows.get(f.getKey())));
            }
        }
        return saved;
    }

    /** @return the restart settings whose saved value isn't the one in effect: what the next start changes */
    static List<Feature> nextStart(Map<Feature, Object> saved, Function<Feature, Object> inEffect) {
        List<Feature> later = new ArrayList<>();
        saved.forEach((f, value) -> {
            if (f.isRestartRequired() && !value.equals(inEffect.apply(f))) {
                later.add(f);
            }
        });
        return later;
    }

    /** @return "Bera (world 1)", or "world 1" for a world without a name */
    static String worldName(WorldConfig.Descriptor world) {
        return world.name() == null ? "world " + world.worldId() : world.name() + " (world " + world.worldId() + ")";
    }

    /** A test server that shares the live database (test.readMostly) never saves settings. */
    static void refuseWrites(boolean sharesLiveDatabase) {
        if (sharesLiveDatabase) {
            throw Problem.READ_ONLY_TEST_SERVER.refuse("This test server (test.readMostly) shares the live server's "
                    + "database and never saves settings: save them on the live server, then reload them here. "
                    + "Nothing was saved.", Map.of());
        }
    }

    /** @return what a value read back after an unconfirmed commit says about a save from before to after */
    static Outcome readBack(Object before, Object after, Object now) {
        if (Objects.equals(before, after)) {
            return Outcome.UNCHANGED;
        }
        if (Objects.equals(now, after)) {
            return Outcome.SAVED;
        }
        return Objects.equals(now, before) ? Outcome.NOT_SAVED : Outcome.UNKNOWN;
    }

    /** @return the request body as a JSON object; a malformed one is a 400, not a server error */
    static JSONObject jsonBody(String json) {
        try {
            return new JSONObject(json == null ? "" : json);
        } catch (JSONException e) {
            throw new BadRequestException("The request wasn't sent as JSON: " + e.getMessage());
        }
    }

    /** Refuses a body with a part other than these, so a draft can't reach the wrong save. */
    static void onlyParts(JSONObject body, String save, List<String> parts) {
        for (String key : body.keySet()) {
            if (!parts.contains(key)) {
                throw new BadRequestException(save + " takes " + String.join(" and ", parts) + ", not " + key + ".");
            }
        }
    }

    /** @return an object part of the body as key -> value, empty when it was left out */
    static Map<String, Object> part(JSONObject body, String name) {
        Object part = body.opt(name);
        if (part == null || JSONObject.NULL.equals(part)) {
            return Map.of();
        }
        if (!(part instanceof JSONObject object)) {
            throw new BadRequestException(name + " must be an object of setting: value.");
        }
        return object.toMap();
    }

    /** @return the revision what is changed was loaded at, as the body names it: a whole number from 0 */
    static long revision(JSONObject body, String name) {
        Object value = body.opt(name);
        if (value == null) {
            throw missingRevision(name);
        }
        if ((value instanceof Integer || value instanceof Long) && ((Number) value).longValue() >= 0) {
            return ((Number) value).longValue();
        }
        throw notARevision(name, value);
    }

    /** @return the revision what is changed was loaded at, as a query parameter names it: a whole number from 0 */
    static long revision(String text, String name) {
        if (text == null) {
            throw missingRevision(name);
        }
        long value;
        try {
            value = Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            throw notARevision(name, text);
        }
        if (value < 0) {
            throw notARevision(name, text);
        }
        return value;
    }

    private static BadRequestException missingRevision(String name) {
        return new BadRequestException(name + " is missing: send the revision it was loaded at.");
    }

    private static BadRequestException notARevision(String name, Object value) {
        return new BadRequestException(name + " must be the revision it was loaded at (a whole number), not " + value
                + ".");
    }

    /** @return key -> value with each key as text, for a body read as a plain map */
    static Map<String, Object> keyed(Map<?, ?> raw) {
        Map<String, Object> res = new LinkedHashMap<>();
        raw.forEach((key, value) -> res.put(String.valueOf(key), value));
        return res;
    }

    /** @return a 400 refusal about one setting: {err_msg, key} */
    static BadRequestException badSetting(Feature f, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(ERROR_TEXT, message);
        body.put("key", f.getKey());
        return new BadRequestException(message, Response.status(Response.Status.BAD_REQUEST).entity(body)
                .type(MediaType.APPLICATION_JSON_TYPE).build());
    }

    static String describeAllowed(Feature f) {
        return switch (f.getType()) {
            case BOOL -> "must be on or off";
            case INT -> f.isDate() ? "must be a date written yyyyMMdd, for example 20261007"
                    : "must be a whole number from " + f.getMin() + " to " + f.getMax();
            case CHOICE -> "must be one of " + String.join(", ", f.getChoices());
            case ZONE -> "must be a time zone such as America/Los_Angeles or UTC";
        };
    }

    static String show(Feature f, Object value) {
        if (value instanceof Boolean b) {
            return b ? "on" : "off";
        }
        String text = String.valueOf(value);
        return f.getChoiceLabels().getOrDefault(text, text);
    }

    static String fmtRate(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
