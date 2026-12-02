package net.swordie.webapi.routes;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows;
import net.swordie.ms.client.character.events.TeraBlinkDialogue;
import net.swordie.ms.client.character.events.TeraBlinkDialogue.Moment;
import net.swordie.ms.client.character.events.TeraBlinkMissions;
import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.BurningEventData.Row;
import net.swordie.ms.loaders.BurningEventData.Table;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventService.Filled;
import net.swordie.ms.world.events.BurningEventService.RunSettings;
import net.swordie.ms.world.events.BurningEventService.Written;
import net.swordie.ms.world.events.EventPresets;
import net.swordie.ms.world.events.EventRunContract;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSetting.Kind;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.SettingChange;
import net.swordie.ms.world.events.Track;
import net.swordie.webapi.ApiConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static net.swordie.webapi.routes.EventRunProblems.CODE;
import static net.swordie.webapi.routes.EventRunProblems.CONTRACT;
import static net.swordie.webapi.routes.EventRunProblems.answer;
import static net.swordie.webapi.routes.EventRunProblems.contract;
import static net.swordie.webapi.routes.EventRunProblems.expectedRevision;
import static net.swordie.webapi.routes.EventRunProblems.outcomeUnknown;
import static net.swordie.webapi.routes.EventRunProblems.refuseWrites;
import static net.swordie.webapi.routes.EventRunProblems.refused;

/**
 * The settings of one burning event run, as the launcher's run editor reads and saves them. Needs the login token of
 * an Admin account. A test server that shares the live database (test.readMostly) lists them and refuses every save.
 * <p>
 * GET /api/admin/event-runs/7/settings  {version, runId, revision, phase, editable, events, ignored}: for each event
 *                                       the run holds, its settings with their default and value; Tera Blink's also
 *                                       the dialogue and the summon table, Hyper and Beyond the rewards (read-only);
 *                                       ignored are stored rows that no longer apply
 * PUT /api/admin/event-runs/7/settings  {expectedRevision, event, changes: [{scope, key, value | reset | remove}]}:
 *                                       one event's changes, all saved or none; answers the GET with a message. The
 *                                       value of a DIALOGUE or SUMMONS change is a JSON list; remove deletes an
 *                                       ignored row
 * POST /api/admin/event-runs/7/settings/preset?contract=2  {expectedRevision, preset}: every event the run holds
 *                                       takes the preset's values and loses its own changes, all saved or none;
 *                                       answers the GET with a message. Contract 2 only
 * <p>
 * Contract 3 ({@code ?contract=3}, capability eventRunRewards) is contract 2 with the step rewards of Hyper and
 * Beyond listed one slot at a time and changed with {@code scope: REWARD}; below it a REWARD change is refused
 * (UNKNOWN_SETTING) and the rewards are the profile's read-only list.
 * <p>
 * Both routes take {@code ?contract=2}, the settings contract with run presets: the answer is then
 * {@code version: 2} and also lists the SWITCH ("on" or "off") and CHOICE (one of its {@code choices}) settings and
 * the tracks added since contract 1. Without it, they are left out of the answer and a save naming one is refused
 * (UNKNOWN_SETTING), so a launcher that can't show them never changes them; what a run already holds stays.
 * <p>
 * A refused save writes nothing and answers {err_msg, code, ...} as {@link EventRunsRoute}'s do, with the key of the
 * setting it is about.
 */
@Path("/admin/event-runs/{id}/settings")
public class EventRunSettingsRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger();

    /** The contract version the capabilities answer advertises as eventSettings. */
    public static final int VERSION = 1;
    /** headroom for generalized Contract 4 pass and item reward slots in one save */
    private static final int REWARD_SLOTS_HEADROOM = 250;
    /** the most changes one save can hold: every setting, every dialogue moment, and pass reward slots */
    static final int MAX_CHANGES = EventSettings.all().size() + TeraBlinkDialogue.moments().size()
            + REWARD_SLOTS_HEADROOM;
    /** the longest value a setting can be sent with; the longest text setting fits well within it */
    static final int MAX_RULE_VALUE = 1_000;
    /** the largest save body: every change at the most lines a moment holds, twice over for the JSON around them */
    static final int MAX_BODY_CHARS = 2 * MAX_CHANGES * EventSettings.MAX_LINES * EventSettings.MAX_LINE_LENGTH;
    private static final String SCOPE = "scope";
    private static final String KEY = "key";
    private static final String VALUE = "value";
    private static final String RESET = "reset";
    private static final String REMOVE = "remove";
    private static final String LEVEL = "level";
    private static final String HP = "hp";
    private static final String EXP = "exp";
    private static final String MILESTONE = "milestone";
    private static final String ITEM = "item";
    private static final String COUNT = "count";
    private static final String SYMBOL_LEVEL = "symbolLevel";
    private static final String NAME = "name";
    private static final String MISSION_NAME = "Mission ";
    private static final String UNKNOWN_SETTING = "A setting that no longer exists";
    private static final String NOT_COPIED = " Not copied, as they no longer apply: ";

    /** @return the service the routes read and change runs through */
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
    public Map<String, Object> settings(@PathParam("id") long id, @HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                        @QueryParam(CONTRACT) Integer asked) {
        requireAdmin(token);
        int contract = contract(asked);
        BurningEventService events = events();
        try {
            return view(events, events.settings(id, now()), contract);
        } catch (BurningEventRefusal e) {
            throw refused(e);
        }
    }

    public Map<String, Object> settings(long id, String token) {
        return settings(id, token, null);
    }

    public Map<String, Object> save(long id, String json, String token) {
        return save(id, json, token, null);
    }

    @PUT
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> save(@PathParam("id") long id, String json,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                    @QueryParam(CONTRACT) Integer asked) {
        User admin = requireAdmin(token);
        int contract = contract(asked);
        refuseWrites(sharesLiveDatabase());
        if (json != null && json.length() > MAX_BODY_CHARS) {
            throw answer(Response.Status.BAD_REQUEST, "The save is too large to be one run's settings.",
                    Map.of("field", "changes"));
        }
        JSONObject body = SettingsWrites.jsonBody(json);
        long expected = expectedRevision(body);
        Track event = event(body, contract);
        List<SettingChange> changes = changes(body);
        refuseHidden(id, event, changes, contract);
        BurningEventService events = events();
        try {
            RunSettings saved = events.saveSettings(id, expected, event, changes, now(), admin.getName());
            Map<String, Object> res = view(events, saved, contract);
            res.put("message", "Saved the settings of " + saved.run().config().name() + " (run " + id + ").");
            return res;
        } catch (BurningEventRefusal e) {
            throw refused(e);
        } catch (SQLException e) {
            log.error("[Burning events] " + admin.getName() + "'s change to run " + id + "'s settings failed", e);
            throw outcomeUnknown("The database didn't confirm the change to the run's settings. Reload the run to "
                    + "see what is saved before changing it again.");
        }
    }

    @POST
    @Path("/preset")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> fill(@PathParam("id") long id, String json,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                    @QueryParam(CONTRACT) Integer asked) {
        User admin = requireAdmin(token);
        int contract = contract(asked);
        if (contract < EventRunContract.PRESETS) {
            throw answer(Response.Status.BAD_REQUEST, "Presets need contract " + EventRunContract.PRESETS + ".",
                    Map.of("field", CONTRACT));
        }
        refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        long expected = expectedRevision(body);
        String preset = EventRunsRoute.preset(body, contract);
        if (preset == null) {
            throw answer(Response.Status.BAD_REQUEST, "Send the name of a preset.",
                    Map.of("field", EventPresets.PRESET));
        }
        BurningEventService events = events();
        try {
            Filled filled = events.applyPreset(id, expected, preset, now(), admin.getName(), contract);
            RunSettings saved = filled.settings();
            Map<String, Object> res = view(events, saved, contract);
            List<Map<String, Object>> changed = new ArrayList<>();
            for (Written w : filled.changed()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put(SCOPE, w.scope().name());
                m.put(KEY, w.key());
                m.put("label", EventSettings.label(w.scope(), w.key()));
                m.put("from", w.from());
                m.put("to", w.to());
                m.put(RESET, w.reset());
                changed.add(m);
            }
            res.put("changed", changed);
            res.put("message", "Filled the settings of " + saved.run().config().name() + " (run " + id
                    + ") from the preset " + preset + (changed.isEmpty() ? ": nothing changed."
                    : ". Changed: " + filled.changed().stream().map(w -> EventSettings.label(w.scope(), w.key())
                    + (w.reset() ? " back to the default" : " to " + w.to())).collect(Collectors.joining("; "))
                    + "."));
            return res;
        } catch (BurningEventRefusal e) {
            throw refused(e);
        } catch (SQLException e) {
            log.error("[Burning events] " + admin.getName() + "'s fill of run " + id + "'s settings failed", e);
            throw outcomeUnknown("The database didn't confirm the change to the run's settings. Reload the run to "
                    + "see what is saved before changing it again.");
        }
    }

    private Track event(JSONObject body, int contract) {
        Object event = body.opt("event");
        return EnumSet.allOf(Track.class).stream().filter(t -> t.name().equals(event) && shows(t, contract)).findFirst()
                .orElseThrow(() -> answer(Response.Status.BAD_REQUEST, "This server has no event " + event + ".",
                        Map.of("field", "event")));
    }

    /** @throws WebApplicationException UNKNOWN_SETTING: a change to a setting this contract's launcher can't show */
    private static void refuseHidden(long id, Track event, List<SettingChange> changes, int contract) {
        for (SettingChange c : changes) {
            boolean hiddenRule = c.scope() == Scope.RULE
                    && EventSettings.of(c.key()).filter(s -> !s.shownAt(contract)).isPresent();
            boolean hiddenReward = c.scope() == Scope.REWARD && isHiddenReward(c.key(), contract);
            if (hiddenRule || hiddenReward) {
                int required = hiddenReward && RunRewards.slotOf(c.key()).isEmpty()
                        ? EventRunContract.PASSES
                        : hiddenReward ? EventRunContract.REWARDS : EventRunContract.PRESETS;
                Map<String, Object> details = new LinkedHashMap<>();
                details.put(CODE, Reason.UNKNOWN_SETTING.name());
                details.put("runId", id);
                details.put("track", event.name());
                details.put(KEY, c.key());
                throw answer(Response.Status.BAD_REQUEST, EventSettings.label(c.scope(), c.key())
                        + " can be changed only with contract " + required + ".", details);
            }
        }
    }

    private static boolean isHiddenReward(String key, int contract) {
        if (!EventRunContract.editsRewards(contract)) {
            return true;
        }
        return !EventRunContract.hasPasses(contract)
                && RunRewards.specOf(key).isPresent()
                && RunRewards.slotOf(key).isEmpty();
    }

    private static List<SettingChange> changes(JSONObject body) {
        if (!(body.opt("changes") instanceof JSONArray array)) {
            throw answer(Response.Status.BAD_REQUEST, "Send the changes as a list.", Map.of("field", "changes"));
        }
        if (array.length() > MAX_CHANGES) {
            throw answer(Response.Status.BAD_REQUEST, "One save can change at most " + MAX_CHANGES + " settings.",
                    Map.of("field", "changes"));
        }
        List<SettingChange> res = new ArrayList<>();
        for (Object entry : array) {
            res.add(change(entry));
        }
        return res;
    }

    private static SettingChange change(Object entry) {
        if (!(entry instanceof JSONObject change)) {
            throw badChange(null, "Each change is an object with a scope, a key and a value, reset or remove.");
        }
        Object key = change.opt(KEY);
        if (!(key instanceof String name) || name.isEmpty()) {
            throw badChange(null, "Each change needs the key of its setting.");
        }
        Scope scope = Arrays.stream(Scope.values()).filter(s -> s.name().equals(change.opt(SCOPE))).findFirst()
                .orElseThrow(() -> badChange(name, "A change's scope is " + Arrays.toString(Scope.values()) + "."));
        boolean hasValue = change.has(VALUE) && !change.isNull(VALUE);
        boolean reset = Boolean.TRUE.equals(change.opt(RESET));
        boolean remove = Boolean.TRUE.equals(change.opt(REMOVE));
        if ((hasValue ? 1 : 0) + (reset ? 1 : 0) + (remove ? 1 : 0) != 1) {
            throw badChange(name, "Send exactly one of " + VALUE + ", " + RESET + " or " + REMOVE + " for a setting.");
        }
        if (reset || remove) {
            return new SettingChange(scope, name, null, true);
        }
        return new SettingChange(scope, name, value(scope, name, change.get(VALUE)), false);
    }

    private static String value(Scope scope, String key, Object value) {
        if (scope == Scope.RULE) {
            if (value instanceof String text) {
                if (text.length() > MAX_RULE_VALUE) {
                    throw badChange(key, EventSettings.label(scope, key) + " can be at most " + MAX_RULE_VALUE
                            + " characters.");
                }
                return text;
            }
            if (value instanceof Number number) {
                return JSONObject.numberToString(number);
            }
            throw badChange(key, "The value of a setting is text or a number.");
        }
        if (scope == Scope.REWARD) {
            if (value instanceof JSONObject slot && slot.opt(ITEM) instanceof Integer
                    && slot.opt(COUNT) instanceof Integer
                    && (!slot.has(SYMBOL_LEVEL) || slot.opt(SYMBOL_LEVEL) instanceof Integer)) {
                return slot.toString();
            }
            throw badChange(key, "The value of " + EventSettings.label(scope, key) + " is an item, a count and a "
                    + "symbol level, all whole numbers.");
        }
        if (value instanceof JSONArray list) {
            return list.toString();
        }
        throw badChange(key, "The value of " + EventSettings.label(scope, key) + " is a list.");
    }

    private static WebApplicationException badChange(String key, String message) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(CODE, Reason.INVALID_SETTING.name());
        if (key != null) {
            details.put(KEY, key);
        }
        return answer(Response.Status.BAD_REQUEST, message, details);
    }

    /** @return what a create says about the rows it didn't copy, by their names; "" when there are none */
    static String notCopied(List<Stored> leftOut) {
        if (leftOut.isEmpty()) {
            return "";
        }
        return NOT_COPIED + leftOut.stream().map(EventRunSettingsRoute::name).collect(Collectors.joining("; ")) + ".";
    }

    /** @return what an admin calls a stored row: its setting's label, or a neutral name when the catalogue has none */
    private static String name(Stored row) {
        return row.scope() == Scope.RULE && EventSettings.of(row.key()).isEmpty() ? UNKNOWN_SETTING
                : EventSettings.label(row.scope(), row.key());
    }

    private Map<String, Object> view(BurningEventService events, RunSettings settings, int contract) {
        RunPhase phase = settings.phase();
        boolean editable = !sharesLiveDatabase() && EventSettings.editable(phase);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("version", contract);
        res.put("runId", settings.run().id());
        res.put("revision", settings.run().revision());
        res.put("phase", phase.name());
        res.put("editable", editable);
        List<Map<String, Object>> held = new ArrayList<>();
        Map<String, Integer> claims = EventRunContract.editsRewards(contract) ? claims(events, settings) : Map.of();
        for (Track track : settings.run().config().tracks().stream().sorted().filter(t -> shows(t, contract))
                .toList()) {
            held.add(event(events.profile(), settings, track, phase, editable, contract, claims));
        }
        res.put("events", held);
        List<Map<String, Object>> ignored = new ArrayList<>();
        for (Stored row : settings.ignored()) {
            if (hidden(row, contract)) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(SCOPE, row.scope().name());
            m.put(KEY, row.key());
            m.put("label", name(row));
            ignored.add(m);
        }
        res.put("ignored", ignored);
        return res;
    }

    /** @return whether a launcher at this contract can't show the row's setting or event, so can't clear it either */
    private boolean hidden(Stored row, int contract) {
        return row.scope() == Scope.REWARD && isHiddenReward(row.key(), contract)
                || EventSettings.track(row.scope(), row.key()).filter(t -> !shows(t, contract)).isPresent()
                || row.scope() == Scope.RULE
                && EventSettings.of(row.key()).filter(s -> !s.shownAt(contract)).isPresent();
    }

    private static Map<String, Integer> claims(BurningEventService events, RunSettings settings) {
        try {
            return events.rewardClaims(settings.run().id());
        } catch (SQLException e) {
            log.error("[Burning events] The reward claims of run " + settings.run().id() + " couldn't be read", e);
            throw answer(Response.Status.INTERNAL_SERVER_ERROR, "The run's reward claims couldn't be read. Try "
                    + "again.", Map.of());
        }
    }

    private static Map<String, Object> event(BurningEventData shipped, RunSettings run, Track track, RunPhase phase,
                                             boolean editable, int contract, Map<String, Integer> claims) {
        RunOverrides overrides = run.view().overrides();
        Set<Track> heldTracks = run.run().config().tracks();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("track", track.name());
        List<Map<String, Object>> settings = new ArrayList<>();
        for (EventSetting setting : EventSettings.of(track, heldTracks)) {
            Optional<String> shippedValue = EventSettings.runDefault(shipped, overrides, setting.key());
            if (shippedValue.isPresent() && setting.shownAt(contract)) {
                settings.add(setting(setting, shippedValue.get(), overrides, editable
                        && setting.editableIn().contains(phase)));
            }
        }
        m.put("settings", settings);
        if (track == Track.TERA_BLINK) {
            m.put("dialogue", dialogue(shipped, overrides));
            m.put("summons", summons(overrides));
        }
        List<RunRewards.SlotSpec> specs = RunRewards.specsFor(track);
        if (EventRunContract.hasPasses(contract)) {
            if (!specs.isEmpty() && (!(track == Track.HYPER_MAX || track == Track.BEYOND) || shipped.available(track))) {
                m.put("rewards", rewardSlots(run.view(), track, editable, claims, contract));
            }
        } else if ((track == Track.HYPER_MAX || track == Track.BEYOND) && shipped.available(track)) {
            m.put("rewards", EventRunContract.editsRewards(contract)
                    ? rewardSlots(run.view(), track, editable, claims, contract) : rewards(shipped, track));
        }
        return m;
    }

    private static Map<String, Object> setting(EventSetting setting, String shipped, RunOverrides overrides,
                                               boolean editable) {
        Optional<String> own = overrides.rule(setting.key());
        String value = own.orElse(shipped);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(KEY, setting.key());
        m.put("group", setting.group());
        m.put("kind", setting.kind().name());
        m.put("label", setting.label());
        m.put("help", setting.help());
        m.put("unit", setting.unit());
        m.put("min", number(setting.min()));
        m.put("max", number(setting.max()));
        m.put("pairKey", setting.pairKey());
        m.put("default", shipped);
        m.put(VALUE, value);
        m.put("changed", own.isPresent());
        m.put("editable", editable);
        m.put("gmsHint", setting.gmsHint());
        if (setting.kind() == Kind.FIELD || setting.kind() == Kind.QUEST) {
            m.put("name", gameName(setting.kind(), value));
        }
        if (setting.kind() == Kind.CHOICE) {
            m.put("choices", setting.choices());
        }
        return m;
    }

    /** @return the number as a whole number when it is one */
    private static Number number(double n) {
        return n == Math.rint(n) ? (Number) (long) n : (Number) n;
    }

    /** @return the name of the map or quest a value names; null when the game data has none or the value isn't a number */
    private static String gameName(Kind kind, String value) {
        try {
            int id = Integer.parseInt(value.trim());
            return kind == Kind.FIELD ? StringData.getMapStringById(id) : StringData.getQuestStringById(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<Map<String, Object>> dialogue(BurningEventData shipped, RunOverrides overrides) {
        Map<Integer, String> names = missionNames(shipped);
        Map<Integer, List<Map<String, Object>>> byMission = new LinkedHashMap<>();
        for (Moment moment : TeraBlinkDialogue.moments()) {
            List<String> defaults = TeraBlinkDialogue.shipped(moment.mission(), moment.name()).orElse(List.of());
            Optional<List<String>> own = overrides.dialogue(moment.mission(), moment.name());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("moment", moment.name());
            m.put("label", EventSettings.label(Scope.DIALOGUE, moment.mission() + ":" + moment.name()));
            m.put("yesNo", EventSettings.yesNo(moment.name()));
            m.put("default", defaults);
            m.put("lines", own.map(lines -> lines.stream().map(TeraBlinkDialogue::escaped).toList())
                    .orElse(defaults));
            m.put("changed", own.isPresent());
            byMission.computeIfAbsent(moment.mission(), k -> new ArrayList<>()).add(m);
        }
        List<Map<String, Object>> res = new ArrayList<>();
        byMission.forEach((mission, moments) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("mission", mission);
            m.put("name", names.getOrDefault(mission, MISSION_NAME + mission));
            m.put("moments", moments);
            res.add(m);
        });
        return res;
    }

    /** @return each mission's quest name; empty when the profile's missions or the quest names aren't available */
    private static Map<Integer, String> missionNames(BurningEventData shipped) {
        Map<Integer, String> res = new LinkedHashMap<>();
        try {
            for (TeraBlinkMissions.Mission mission : TeraBlinkMissions.missions(shipped)) {
                String name = StringData.getQuestStringById(mission.quest());
                if (name != null) {
                    res.put(mission.number(), name);
                }
            }
        } catch (IllegalStateException e) {
            return Map.of();
        }
        return res;
    }

    private static Map<String, Object> summons(RunOverrides overrides) {
        NavigableMap<Integer, Stats> shipped = TeraBlinkSummons.shippedTable();
        Optional<NavigableMap<Integer, Stats>> own = overrides.summons();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("default", table(shipped));
        m.put("rows", table(own.orElse(shipped)));
        m.put("changed", own.isPresent());
        return m;
    }

    private static List<Map<String, Object>> table(NavigableMap<Integer, Stats> table) {
        List<Map<String, Object>> res = new ArrayList<>();
        table.forEach((level, stats) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(LEVEL, level);
            row.put(HP, stats.hp());
            row.put(EXP, stats.exp());
            res.add(row);
        });
        return res;
    }

    /** @return one entry per reward slot of the track: the shipped reward, the run's, and who has taken it */
    private static List<Map<String, Object>> rewardSlots(BurningEventData view, Track track, boolean editable,
                                                         Map<String, Integer> claims, int contract) {
        if (!EventRunContract.hasPasses(contract)) {
            BurningWindows.Kind kind = track == Track.BEYOND ? BurningWindows.Kind.BEYOND : BurningWindows.Kind.HYPER;
            List<String> shown = RunRewards.shownCounts(kind);
            List<Map<String, Object>> res = new ArrayList<>();
            for (Reward current : RunRewards.of(view, kind).stream()
                    .sorted(Comparator.comparingInt(Reward::level).thenComparingInt(Reward::slot)).toList()) {
                String key = RunRewards.key(kind, current.level(), current.slot());
                Optional<Reward> shippedReward = RunRewards.slotOf(key);
                if (shippedReward.isEmpty()) {
                    continue;
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put(KEY, key);
                m.put(LEVEL, current.level());
                m.put("slot", current.slot());
                m.put("default", rewardValue(RunRewards.valueOf(shippedReward.get())));
                m.put(VALUE, rewardValue(RunRewards.valueOf(current)));
                m.put("changed", view.overrides().reward(kind, current.level(), current.slot()).isPresent());
                m.put("editable", editable);
                m.put("claimedBy", claims.getOrDefault(current.key(), 0));
                m.put("shownCounts", shown);
                res.add(m);
            }
            return res;
        }
        List<Map<String, Object>> res = new ArrayList<>();
        for (RunRewards.SlotSpec spec : RunRewards.specsFor(track)) {
            Optional<RunRewards.RewardValue> own = view.overrides().reward(spec.key());
            RunRewards.RewardValue current = own.orElse(spec.shipped());
            Optional<Reward> burning = RunRewards.slotOf(spec.key());
            int level = burning.map(Reward::level).orElse(spec.index());
            int slot = burning.map(Reward::slot).orElse(spec.index());
            String claimKey = burning.map(r -> r.kind().name().toLowerCase(Locale.ROOT) + ":" + r.level()
                    + ":" + current.item()).orElse(spec.key());
            List<String> shown = spec.requiresCountPicture()
                    ? RunRewards.shownCounts(burning.orElseThrow().kind()) : List.of();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(KEY, spec.key());
            m.put("group", spec.group());
            m.put(LEVEL, level);
            m.put("slot", slot);
            m.put("default", rewardValue(spec.shipped()));
            m.put(VALUE, rewardValue(current));
            m.put("changed", own.isPresent());
            m.put("claimedBy", claims.getOrDefault(claimKey, 0));
            m.put("maxCount", RunRewards.maxCount(current.item()));
            m.put("shownCounts", shown);
            m.put("freeCount", !spec.requiresCountPicture());
            m.put("allowDuplicates", !spec.checkDuplicateInStep());
            m.put("editable", editable);
            res.add(m);
        }
        return res;
    }

    private static Map<String, Object> rewardValue(RunRewards.RewardValue value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(ITEM, value.item());
        m.put(NAME, RunRewards.name(value.item()));
        m.put(COUNT, value.count());
        m.put(SYMBOL_LEVEL, value.symbolLevel());
        return m;
    }

    /** @return the rewards of each step of the track, in the profile's order; a step with none is left out */
    private static List<Map<String, Object>> rewards(BurningEventData shipped, Track track) {
        Map<String, List<Map<String, Object>>> bySteps = new LinkedHashMap<>();
        for (Row row : shipped.rows(Table.REWARDS, track)) {
            int item = row.i("item");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("item", item);
            m.put("name", StringData.getItemStringById(item));
            m.put("quantity", row.i("quantity"));
            m.put("expiry", row.str("expiry"));
            bySteps.computeIfAbsent(row.str(MILESTONE), k -> new ArrayList<>()).add(m);
        }
        List<Map<String, Object>> res = new ArrayList<>();
        bySteps.forEach((step, items) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("step", step);
            m.put("items", items);
            res.add(m);
        });
        return res;
    }
}
