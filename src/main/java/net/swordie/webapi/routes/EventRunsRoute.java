package net.swordie.webapi.routes;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventService.RunStatus;
import net.swordie.ms.world.events.BurningEventService.Scheduled;
import net.swordie.ms.world.events.EventPresets;
import net.swordie.ms.world.events.EventRunContract;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunDraft.Field;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.webapi.ApiConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import static net.swordie.webapi.routes.EventRunProblems.CONTRACT;
import static net.swordie.webapi.routes.EventRunProblems.answer;
import static net.swordie.webapi.routes.EventRunProblems.contract;
import static net.swordie.webapi.routes.EventRunProblems.expectedRevision;
import static net.swordie.webapi.routes.EventRunProblems.outcomeUnknown;
import static net.swordie.webapi.routes.EventRunProblems.refuseWrites;
import static net.swordie.webapi.routes.EventRunProblems.refused;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The launcher's burning event runs (Tools > Events), as the launcher's docs/event-runs-api.md describes them. Needs
 * the login token of an Admin account. The legacy burn gifts ({@code /admin/events}) are separate: a run is never a
 * gift. A test server that shares the live database (test.readMostly) lists the runs and refuses every write.
 * <p>
 * GET  /api/admin/event-runs              {version, zone, serverNow, profile, tracks, worlds, runs}: the runs after a
 *                                         reconciliation, and what the form needs
 * POST /api/admin/event-runs              the draft: {name, profileId, worlds, tracks, start, end, claimDeadline,
 *                                         equipmentExpiry}, and optionally settingsFrom, the number of a run whose
 *                                         settings the new run starts from, and (contract 2) preset, the name of a
 *                                         preset its settings are filled from first
 * PUT  /api/admin/event-runs/7            {expectedRevision, ...the draft}: any change while scheduled, later
 *                                         deadlines once started
 * POST /api/admin/event-runs/7/cancel     {expectedRevision}: a run that hasn't started never opens
 * POST /api/admin/event-runs/7/end        {expectedRevision}: an active run stops progression now; claims stay open
 * <p>
 * A run's settings are {@link EventRunSettingsRoute}'s. A write answers the list with message and run. A refused one writes nothing and answers {err_msg, code} with the
 * field, track, worldId, runId and revisions it is about.
 */
@Path("/admin/event-runs")
public class EventRunsRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger();

    /** The contract version the capabilities answer advertises as eventRuns. */
    public static final int VERSION = 1;
    /** The participation scope of every track ({@code EventContext.quotaKey()}): the login, across the run's worlds. */
    private static final String QUOTA_SCOPE = "LOGIN";
    private static final String SETTINGS_FROM = "settingsFrom";
    private static final String PRESET = EventPresets.PRESET;
    private static final String INITIAL_SETTINGS = "initialSettings";
    private static final String QUOTA_REST = " One Item Burning Plus character per login across the run's worlds. "
            + "Tera Blink follows the run's Hyper Burning MAX character.";

    /**
     * @return who can burn in a run under its burn limit, as {@code BurningEventEnrollment.refusal} counts: per login
     * each event on its own, or per account in a world the characters burning at once, Tera Burning among them
     */
    public static String quota(EventSettings.LimitScope scope, int characters) {
        if (scope.perEvent()) {
            String each = characters == 1 ? "one Hyper Burning MAX character, one Burning Beyond character and one "
                    + "Tera Burning character" : String.format("up to %d Hyper Burning MAX characters, %d Burning Beyond "
                    + "characters and %d Tera Burning characters", characters, characters, characters);
            return "Per run, each login can designate " + each + " across all of the run's worlds; a place stays "
                    + "taken after its burn is done, but a deleted Hyper Burning MAX character's place is free again."
                    + QUOTA_REST;
        }
        return String.format("Per run, each account can have up to %d %s burning at once in each world: Hyper Burning "
                + "MAX, Burning Beyond and Tera Burning together, the account's burns outside the run included; a "
                + "finished or ended burn frees its place. Tera Burning also keeps its own limit of characters per "
                + "account.", characters, characters == 1 ? "character" : "characters") + QUOTA_REST;
    }

    /** @return the service the routes change runs through */
    protected BurningEventService events() {
        return BurningEventService.get();
    }

    protected Instant now() {
        return Instant.now();
    }

    /** @return whether a launcher speaking this contract knows the track */
    protected boolean shows(Track track, int contract) {
        return EventRunContract.shows(track, contract);
    }

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> list(@HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                    @QueryParam(CONTRACT) Integer asked) {
        requireAdmin(token);
        int contract = contract(asked);
        BurningEventService events = events();
        Instant now = now();
        try {
            events.reconcile(now);
        } catch (SQLException | RuntimeException e) {
            log.warn("[Burning events] The list couldn't reconcile the runs; their phases follow from the time", e);
        }
        try {
            return listing(events, now, contract);
        } catch (SQLException e) {
            log.error("[Burning events] The runs couldn't be read", e);
            throw answer(Response.Status.INTERNAL_SERVER_ERROR, "The burning event runs couldn't be read: "
                    + e.getMessage(), Map.of());
        }
    }

    public Map<String, Object> list(String token) {
        return list(token, null);
    }

    @POST
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> create(String json, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        int contract = contract(body.opt(CONTRACT));
        RunDraft draft = draft(body, contract);
        Long settingsFrom = settingsFrom(body);
        String preset = preset(body, contract);
        Map<String, String> initialSettings = initialSettings(body, contract);
        AtomicReference<Scheduled> scheduled = new AtomicReference<>();
        return write(admin, (events, now) -> {
            scheduled.set(events.scheduleFrom(draft, now, admin.getName(), settingsFrom, preset, initialSettings));
            return scheduled.get().run();
        }, run -> "Scheduled " + run.config().name() + " (run " + run.id() + ")."
                + EventRunSettingsRoute.notCopied(scheduled.get().leftOut()), contract);
    }

    @PUT
    @Path("/{id}")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> edit(@PathParam("id") long id, String json,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        long expected = expectedRevision(body);
        int contract = contract(body.opt(CONTRACT));
        RunDraft sent = draft(body, contract);
        return write(admin, (events, now) -> events.edit(id, expected, withUnseenTracks(events, id, sent, contract), now,
                admin.getName()), run -> "Saved " + run.config().name() + " (run " + run.id() + ").", contract);
    }

    @POST
    @Path("/{id}/cancel")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> cancel(@PathParam("id") long id, String json,
                                      @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        long expected = expectedRevision(body);
        int contract = contract(body.opt(CONTRACT));
        return write(admin, (events, now) -> events.cancel(id, expected, now, admin.getName()),
                run -> "Cancelled " + run.config().name() + " (run " + run.id() + "): it never opens.", contract);
    }

    @POST
    @Path("/{id}/end")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> end(@PathParam("id") long id, String json,
                                   @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        long expected = expectedRevision(body);
        int contract = contract(body.opt(CONTRACT));
        return write(admin, (events, now) -> events.end(id, expected, now, admin.getName()),
                run -> "Ended " + run.config().name() + " (run " + run.id() + "): claims stay open until "
                        + instant(run.config().claimDeadline()) + ".", contract);
    }

    @FunctionalInterface
    private interface Change {
        BurningEventRun apply(BurningEventService events, Instant now) throws BurningEventRefusal, SQLException;
    }

    @FunctionalInterface
    private interface Message {
        String of(BurningEventRun run);
    }

    /**
     * @return the draft with the tracks the run holds and the launcher can't show: an edit from a launcher that doesn't
     * know a track must not drop it
     */
    private RunDraft withUnseenTracks(BurningEventService events, long id, RunDraft sent, int contract) {
        Optional<BurningEventRun> held = events.run(id);
        if (held.isEmpty()) {
            return sent;
        }
        Set<Track> tracks = EnumSet.noneOf(Track.class);
        tracks.addAll(sent.tracks());
        held.get().config().tracks().stream().filter(t -> !shows(t, contract)).forEach(tracks::add);
        return new RunDraft(sent.name(), sent.worlds(), tracks, sent.start(), sent.end(), sent.claimDeadline(),
                sent.equipmentExpiry(), sent.profileId());
    }

    private Map<String, Object> write(User admin, Change change, Message message, int contract) {
        BurningEventService events = events();
        Instant now = now();
        BurningEventRun run;
        Map<Long, RunPhase> before = new HashMap<>();
        events.runs().forEach(r -> before.put(r.id(), r.phase(now)));
        try {
            run = change.apply(events, now);
            if (run.phase(now) != before.getOrDefault(run.id(), RunPhase.SCHEDULED)) {
                // the minute tick won't see this change: the write recorded the new phase itself
                BurningModule.runPhasesChanged(List.of(run));
            }
        } catch (BurningEventRefusal e) {
            throw refused(e);
        } catch (SQLException e) {
            log.error("[Burning events] " + admin.getName() + "'s change to the runs failed", e);
            throw outcomeUnknown("The database didn't confirm the change to the runs. Reload the runs to see what "
                    + "is saved before changing them again.");
        }
        try {
            Map<String, Object> res = listing(events, now, contract);
            res.put("message", message.of(run));
            res.put("run", ((List<?>) res.get("runs")).stream().map(EventRunsRoute::castRow)
                    .filter(r -> r.get("id").equals(run.id())).findFirst().orElse(null));
            return res;
        } catch (SQLException e) {
            log.error("[Burning events] Run " + run.id() + " was saved, but the runs couldn't be read", e);
            throw outcomeUnknown("Run " + run.id() + " was saved, but the runs couldn't be read: reload them.");
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castRow(Object row) {
        return (Map<String, Object>) row;
    }

    /** A request that isn't a draft at all: refused before the rules see it, naming the field when there is one. */
    private static WebApplicationException malformed(Field field, String message) {
        return answer(Response.Status.BAD_REQUEST, message, field == null ? Map.of() : Map.of("field", field.key()));
    }

    /** @return the run whose settings the draft starts from, or null when it names none */
    private static Long settingsFrom(JSONObject body) {
        Object value = body.opt(SETTINGS_FROM);
        if (value == null || value == JSONObject.NULL) {
            return null;
        }
        if (!(value instanceof Number n) || n.doubleValue() != n.longValue()) {
            throw answer(Response.Status.BAD_REQUEST, SETTINGS_FROM + " must be the number of a run.",
                    Map.of("field", SETTINGS_FROM));
        }
        return n.longValue();
    }

    /**
     * @return the preset the draft's settings are filled from, or null when it names none
     * @throws WebApplicationException 400: a preset at a contract that has none, or one that isn't a name
     */
    static String preset(JSONObject body, int contract) {
        Object value = body.opt(PRESET);
        if (value == null || value == JSONObject.NULL) {
            return null;
        }
        if (contract < EventRunContract.PRESETS) {
            throw answer(Response.Status.BAD_REQUEST, "Presets need contract " + EventRunContract.PRESETS + ".",
                    Map.of("field", PRESET));
        }
        if (!(value instanceof String name)) {
            throw answer(Response.Status.BAD_REQUEST, PRESET + " must be the name of a preset.",
                    Map.of("field", PRESET));
        }
        return name;
    }

    static Map<String, String> initialSettings(JSONObject body, int contract) {
        Object value = body.opt(INITIAL_SETTINGS);
        if (value == null || value == JSONObject.NULL) {
            return Map.of();
        }
        if (!EventRunContract.hasPasses(contract)) {
            throw answer(Response.Status.BAD_REQUEST,
                    "Initial settings need contract " + EventRunContract.PASSES + ".",
                    Map.of("field", INITIAL_SETTINGS));
        }
        if (!(value instanceof JSONObject obj)) {
            throw answer(Response.Status.BAD_REQUEST, INITIAL_SETTINGS + " must be a JSON object.",
                    Map.of("code", BurningEventRefusal.Reason.INVALID_SETTING.name(), "field", INITIAL_SETTINGS));
        }
        Map<String, String> res = new LinkedHashMap<>();
        for (String key : obj.keySet()) {
            if (key.isEmpty()) {
                throw answer(Response.Status.BAD_REQUEST, "Each initial setting needs a non-empty key.",
                        Map.of("code", BurningEventRefusal.Reason.INVALID_SETTING.name(), "field", INITIAL_SETTINGS));
            }
            Object entry = obj.get(key);
            if (entry instanceof String text) {
                if (text.length() > EventRunSettingsRoute.MAX_RULE_VALUE) {
                    throw answer(Response.Status.BAD_REQUEST, EventSettings.label(Scope.RULE, key)
                                    + " can be at most " + EventRunSettingsRoute.MAX_RULE_VALUE + " characters.",
                            Map.of("code", BurningEventRefusal.Reason.INVALID_SETTING.name(),
                                    "field", INITIAL_SETTINGS, "key", key));
                }
                res.put(key, text);
            } else if (entry instanceof Number number) {
                res.put(key, JSONObject.numberToString(number));
            } else {
                throw answer(Response.Status.BAD_REQUEST,
                        "The value of " + key + " in " + INITIAL_SETTINGS + " must be text or a number.",
                        Map.of("code", BurningEventRefusal.Reason.INVALID_SETTING.name(),
                                "field", INITIAL_SETTINGS, "key", key));
            }
        }
        return res;
    }

    private RunDraft draft(JSONObject body, int contract) {
        return new RunDraft(text(body, Field.NAME).trim(), worlds(body), tracks(body, contract),
                instant(body, Field.START),
                instant(body, Field.END), instant(body, Field.CLAIM_DEADLINE), instant(body, Field.EQUIPMENT_EXPIRY),
                text(body, Field.PROFILE_ID));
    }

    /** @return the text sent, "" when none was (the rules refuse it) */
    private static String text(JSONObject body, Field field) {
        Object value = body.opt(field.key());
        if (value == null || value == JSONObject.NULL) {
            return "";
        }
        if (!(value instanceof String s)) {
            throw malformed(field, field.key() + " must be text.");
        }
        return s;
    }

    private static JSONArray array(JSONObject body, Field field) {
        Object value = body.opt(field.key());
        if (value == null || value == JSONObject.NULL) {
            return new JSONArray();
        }
        if (!(value instanceof JSONArray array)) {
            throw malformed(field, field.key() + " must be a list.");
        }
        return array;
    }

    private static Set<Integer> worlds(JSONObject body) {
        Set<Integer> res = new LinkedHashSet<>();
        for (Object world : array(body, Field.WORLDS)) {
            if (!(world instanceof Number n) || n.doubleValue() != n.intValue()) {
                throw malformed(Field.WORLDS, "A world is sent as its number, not " + world + ".");
            }
            res.add(n.intValue());
        }
        return res;
    }

    private Set<Track> tracks(JSONObject body, int contract) {
        Set<Track> res = EnumSet.noneOf(Track.class);
        for (Object track : array(body, Field.TRACKS)) {
            Optional<Track> known = EnumSet.allOf(Track.class).stream()
                    .filter(t -> t.name().equals(track) && shows(t, contract)).findFirst();
            if (known.isEmpty()) {
                throw malformed(Field.TRACKS, "This server has no event " + track + ".");
            }
            res.add(known.get());
        }
        return res;
    }

    /** @return the instant sent: ISO-8601 UTC with a Z and whole seconds, as every instant on the wire is */
    private static Instant instant(JSONObject body, Field field) {
        String text = text(body, field);
        try {
            Instant instant = Instant.parse(text);
            if (text.endsWith("Z") && instant.getNano() == 0) {
                return instant;
            }
        } catch (DateTimeParseException e) {
            // refused below
        }
        throw malformed(field, field.key() + " must be a UTC time with whole seconds, such as 2026-12-04T17:00:00Z, "
                + "not \"" + text + "\".");
    }

    private static String instant(Instant instant) {
        return instant == null ? null : instant.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private Map<String, Object> listing(BurningEventService events, Instant now, int contract) throws SQLException {
        List<RunStatus> status = events.status(now);
        Map<Integer, WorldRecord> records;
        try (Connection con = connection()) {
            records = WorldRegistryStore.readAll(con);
            con.rollback();
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("version", VERSION);
        res.put("zone", ResetClock.zone().getId());
        res.put("serverNow", instant(now));
        res.put("profile", profile(events.profile()));
        if (contract >= EventRunContract.PRESETS) {
            res.put("presets", EventPresets.ids());
        }
        List<Map<String, Object>> tracks = new ArrayList<>();
        for (Track track : Track.values()) {
            if (shows(track, contract)) {
                tracks.add(track(events.profile(), track));
            }
        }
        res.put("tracks", tracks);
        List<Map<String, Object>> worlds = new ArrayList<>();
        for (WorldRecord record : records.values()) {
            if (!record.deleted()) {
                worlds.add(world(events, record));
            }
        }
        res.put("worlds", worlds);
        res.put("runs", status.stream().map(s -> row(events, s, contract)).toList());
        return res;
    }

    private static Map<String, Object> profile(BurningEventData profile) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", profile.id());
        m.put("label", profile.label());
        m.put("weeklyReset", weeklyReset(profile));
        m.put("quotaScope", QUOTA_SCOPE);
        m.put("quota", quota(EventSettings.limitScope(profile), EventSettings.maxCharacters(profile)));
        return m;
    }

    /** @return the profile's week start as a host reads it ("Thursday 00:00 UTC"); null when the profile has none */
    private static String weeklyReset(BurningEventData profile) {
        Optional<String> rule;
        try {
            rule = profile.optionalRule(BurningEventData.WEEK_START_RULE);
        } catch (IllegalStateException e) {
            return null;
        }
        if (rule.isEmpty()) {
            return null;
        }
        String[] parts = rule.get().trim().split(" ", 2);
        try {
            String day = DayOfWeek.valueOf(parts[0].toUpperCase(Locale.ROOT)).getDisplayName(TextStyle.FULL,
                    Locale.ENGLISH);
            return parts.length > 1 ? day + " " + parts[1] : day;
        } catch (IllegalArgumentException e) {
            return rule.get();
        }
    }

    private static Map<String, Object> track(BurningEventData profile, Track track) {
        boolean available = profile.available(track);
        boolean own = profile.ownStepRewards(track);
        List<String> claimable = own ? List.of() : profile.claimableMilestones(track);
        List<String> withheld = available && !own ? profile.milestones(track).stream()
                .filter(m -> !claimable.contains(m)).toList() : List.of();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", track.name());
        m.put("available", available);
        m.put("blockers", profile.blockers(track));
        m.put("requires", track.requires().stream().map(Track::name).toList());
        m.put("levelingBurn", track.levelingBurn());
        m.put("claimable", claimable);
        m.put("withheld", withheld);
        m.put("withheldManifest", withheld.isEmpty() ? "" : profile.withheldManifest(track));
        m.put("summary", profile.summary(track));
        return m;
    }

    private static Map<String, Object> world(BurningEventService events, WorldRecord record) {
        int worldId = record.worldId();
        String label = WorldNames.label(worldId);
        String reason = events.worlds().closedReason(record);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", worldId);
        m.put("name", label != null ? label : record.name());
        m.put("type", WorldConfig.typeName(record.type()));
        m.put("state", WorldRules.shown(record, Server.getInstance().getWorldById(worldId) != null).name());
        m.put("selectable", reason == null);
        m.put("burning", ServerFeatures.forWorld(worldId).on(ServerFeatures.Feature.BURNING));
        m.put("reason", reason);
        return m;
    }

    private Map<String, Object> row(BurningEventService events, RunStatus status, int contract) {
        BurningEventRun run = status.run();
        RunDraft config = run.config();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", run.id());
        m.put("revision", run.revision());
        m.put("name", config.name());
        m.put("profileId", config.profileId());
        m.put("worlds", List.copyOf(config.worlds()));
        List<Track> shown = config.tracks().stream().filter(t -> shows(t, contract)).toList();
        m.put("tracks", shown.stream().map(Track::name).toList());
        m.put("start", instant(config.start()));
        m.put("end", instant(config.end()));
        m.put("claimDeadline", instant(config.claimDeadline()));
        m.put("equipmentExpiry", instant(config.equipmentExpiry()));
        m.put("phase", status.phase().name());
        m.put("endedEarlyAt", instant(run.endedEarlyAt()));
        m.put("cancelledAt", instant(run.cancelledAt()));
        m.put("createdBy", run.createdBy());
        m.put("createdAt", instant(run.createdAt()));
        Map<String, Integer> participants = new LinkedHashMap<>();
        for (Track track : shown) {
            participants.put(track.name(), status.participants().getOrDefault(track, 0));
        }
        m.put("participants", participants);
        m.put("changedSettings", events.changedSettings(run.id(), contract));
        return m;
    }
}
