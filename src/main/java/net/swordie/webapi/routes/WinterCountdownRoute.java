package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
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
import net.swordie.ms.constants.FeatureDates;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.eventlist.RewardDisplaySender;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.eventlist.WinterRewardStore;
import net.swordie.ms.eventlist.WinterRewardStore.StaleRevisionException;
import net.swordie.ms.eventlist.WinterSchedule;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.Refusal;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.webapi.ApiConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Winter Countdown as the launcher's page reads it. Needs the login token of an Admin account. Each world's values
 * are its saved settings, changed through the world settings save (PUT /api/admin/features?scope=world).
 * <p>
 * GET /api/admin/events/winter-countdown  {version, clientDates: {start, dday, end}, minLevel, worlds: [{id, name,
 *                                         type, state, enabled, start, dday, end, passPrice, killsPerFill,
 *                                         fillsPerWeek, phase, differsFromClient}], rewards: [{step, name, items:
 *                                         [{item, name, quantity}]}]}; dates yyyy-MM-dd, phase BEFORE, COUNTDOWN,
 *                                         WINTER_GIFTS, ENDED or OFF
 * <p>
 * {@code ?contract=2} (capability winterCountdownRewards) answers {@code version: 2}: each world also has
 * {@code rewardsRevision} and {@code rewards} (33 entries {slot, name, default, value, changed, maxCount, countShown}, each value
 * {item, name, count, symbolLevel}), and the top-level {@code rewards} list is gone. Without it, or with
 * {@code ?contract=1}, the answer is version 1 with the client's rewards; any other contract is refused (400, field
 * contract).
 * <p>
 * PUT /api/admin/events/winter-countdown/1/rewards  {expectedRevision, changes: [{slot, value: {item, count,
 *                                         symbolLevel} | reset: true}]}: one world's slots, all saved or none;
 *                                         answers {version, worldId, rewardsRevision, rewards}. Refusals: 400
 *                                         INVALID_SETTING with problem (ITEM_UNKNOWN, COUNT_RANGE,
 *                                         SYMBOL_LEVEL_RANGE or SLOT_UNKNOWN) and slot, 404 NOT_FOUND, 409
 *                                         STALE_REVISION, 403 READ_ONLY_TEST_SERVER
 */
@Path("/admin/events/winter-countdown")
public class WinterCountdownRoute extends BaseResource {
    private static final Logger log = LogManager.getLogger();

    /** The contract version the capabilities answer advertises as winterCountdown. */
    public static final int VERSION = 1;
    /** The contract that lists each world's rewards: advertised as winterCountdownRewards. */
    public static final int REWARDS_VERSION = 2;
    static final String CONTRACT = "contract";
    private static final String SLOT = "slot";
    private static final String VALUE = "value";
    private static final String ITEM = "item";
    private static final String COUNT = "count";
    private static final String SYMBOL_LEVEL = "symbolLevel";
    private static final String NAME = "name";
    private static final String REWARDS = "rewards";
    private static final String CHANGES = "changes";
    private static final String RESET = "reset";
    private static final String CODE = "code";
    private static final int NO_SYMBOL_LEVEL = 0;
    static final String OFF = "OFF";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    protected WorldFeatureService worldFeatures() {
        return ServerFeatures.getWorldFeatures();
    }

    protected LocalDateTime now() {
        return ResetClock.now().toLocalDateTime();
    }

    public Map<String, Object> winterCountdown(String token) {
        return winterCountdown(token, null);
    }

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> winterCountdown(@HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                               @QueryParam(CONTRACT) Integer asked) {
        requireAdmin(token);
        int contract = contract(asked);
        Collection<WorldRecord> records;
        Map<Integer, Map<String, Object>> rewardsByWorld = new LinkedHashMap<>();
        try (Connection con = connection()) {
            records = WorldRegistryStore.readAll(con).values();
            if (contract >= REWARDS_VERSION) {
                for (WorldRecord record : records) {
                    rewardsByWorld.put(record.worldId(), rewardsView(con, record.worldId()));
                }
            }
            con.rollback();
        } catch (SQLException e) {
            log.error("Admin page: could not read the world registry for Winter Countdown", e);
            throw SettingsWrites.Problem.REGISTRY_UNAVAILABLE.refuse("The world registry couldn't be read ("
                    + e.getMessage() + "). Try again.", Map.of());
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("version", contract);
        Map<String, Object> client = new LinkedHashMap<>();
        client.put("start", WinterSchedule.CLIENT.start().format(DATE));
        client.put("dday", WinterSchedule.CLIENT.dday().format(DATE));
        client.put("end", WinterSchedule.CLIENT.end().format(DATE));
        res.put("clientDates", client);
        res.put("minLevel", WinterCountdown.minLevel());
        WorldFeatureService service = worldFeatures();
        List<Map<String, Object>> worlds = new ArrayList<>();
        for (WorldRecord record : records) {
            if (record.deleted() || service == null) {
                continue;
            }
            FeatureValues saved;
            try {
                saved = service.state(record.worldId()).profile().saved();
            } catch (IllegalArgumentException e) {
                continue; // no game settings yet
            }
            Map<String, Object> world = world(record, saved);
            if (contract >= REWARDS_VERSION) {
                world.putAll(rewardsByWorld.get(record.worldId()));
            }
            worlds.add(world);
        }
        res.put("worlds", worlds);
        if (contract < REWARDS_VERSION) {
            res.put(REWARDS, clientRewards());
        }
        return res;
    }

    @PUT
    @Path("/{worldId}/rewards")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> saveRewards(@PathParam("worldId") int worldId, String json,
                                           @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        EventRunProblems.refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        int expected = revision(body);
        Map<Integer, Optional<RewardValue>> changes = changes(body);
        try (Connection con = connection()) {
            WorldRecord record = WorldRegistryStore.read(con, worldId);
            if (record == null || record.deleted()) {
                con.rollback();
                throw EventRunProblems.answer(Response.Status.NOT_FOUND, "No world has the number " + worldId + ".",
                        Map.of(CODE, Reason.NOT_FOUND.name(), "worldId", worldId));
            }
            try {
                WinterRewardStore.save(con, worldId, expected, changes, admin.getName(), System.currentTimeMillis());
            } catch (StaleRevisionException e) {
                con.rollback();
                throw EventRunProblems.answer(Response.Status.CONFLICT, e.getMessage(), Map.of(CODE,
                        Reason.STALE_REVISION.name(), "worldId", worldId, EventRunProblems.EXPECTED_REVISION, expected,
                        "revision", e.current()));
            }
            con.commit();
            try {
                RewardDisplaySender.worldsChanged(List.of(worldId));
            } catch (RuntimeException e) {
                log.error("Winter Countdown rewards of world " + worldId + " are saved; the online characters see the "
                        + "new rewards at their next channel entry", e);
            }
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("version", REWARDS_VERSION);
            res.put("worldId", worldId);
            res.putAll(rewardsView(con, worldId));
            con.rollback();
            return res;
        } catch (SQLException e) {
            log.error("Admin page: " + admin.getName() + "'s change to world " + worldId
                    + "'s Winter Countdown rewards failed", e);
            throw EventRunProblems.outcomeUnknown("The database didn't confirm the change to the rewards. Reload "
                    + "them to see what is saved before changing them again.");
        }
    }

    private static int contract(Integer asked) {
        if (asked == null || asked == VERSION) {
            return VERSION;
        }
        if (asked != REWARDS_VERSION) {
            throw EventRunProblems.answer(Response.Status.BAD_REQUEST, "This server speaks the Winter Countdown "
                    + "contracts " + VERSION + " and " + REWARDS_VERSION + ".", Map.of("field", CONTRACT));
        }
        return asked;
    }

    private static int revision(JSONObject body) {
        if (!(body.opt(EventRunProblems.EXPECTED_REVISION) instanceof Integer revision)) {
            throw EventRunProblems.answer(Response.Status.BAD_REQUEST, "Send the rewards' revision as "
                    + EventRunProblems.EXPECTED_REVISION + ".", Map.of("field", EventRunProblems.EXPECTED_REVISION));
        }
        return revision;
    }

    /** @return every change, checked: one bad change refuses the whole save */
    private static Map<Integer, Optional<RewardValue>> changes(JSONObject body) {
        if (!(body.opt(CHANGES) instanceof JSONArray array)) {
            throw EventRunProblems.answer(Response.Status.BAD_REQUEST, "Send the changes as a list.",
                    Map.of("field", CHANGES));
        }
        Map<Integer, Optional<RewardValue>> res = new TreeMap<>();
        for (Object entry : array) {
            if (!(entry instanceof JSONObject change) || !(change.opt(SLOT) instanceof Integer slot)) {
                throw badChange(null, "Each change needs a slot number.");
            }
            boolean reset = Boolean.TRUE.equals(change.opt(RESET));
            if (reset == (change.opt(VALUE) != null) || res.containsKey(slot)) {
                throw badChange(slot, "Send exactly one of " + VALUE + " or " + RESET + " for each slot.");
            }
            if (WinterRewardStore.clientSlot(slot).isEmpty()) {
                throw refused(slot, new Refusal(RunRewards.Problem.SLOT_UNKNOWN, slot
                        + " isn't a Winter Countdown reward slot."));
            }
            if (reset) {
                res.put(slot, Optional.empty());
                continue;
            }
            RewardValue value = value(slot, change.opt(VALUE));
            Refusal refusal = WinterRewardStore.check(slot, value);
            if (refusal != null) {
                throw refused(slot, refusal);
            }
            res.put(slot, Optional.of(value));
        }
        return res;
    }

    private static RewardValue value(int slot, Object sent) {
        if (sent instanceof JSONObject v && v.opt(ITEM) instanceof Integer item && v.opt(COUNT) instanceof Integer count
                && (!v.has(SYMBOL_LEVEL) || v.opt(SYMBOL_LEVEL) instanceof Integer)) {
            return new RewardValue(item, count, v.optInt(SYMBOL_LEVEL, NO_SYMBOL_LEVEL));
        }
        throw badChange(slot, "A reward is an item, a count and a symbol level, all whole numbers.");
    }

    private static WebApplicationException badChange(Integer slot, String message) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(CODE, Reason.INVALID_SETTING.name());
        if (slot != null) {
            details.put(SLOT, slot);
        }
        return EventRunProblems.answer(Response.Status.BAD_REQUEST, message, details);
    }

    private static WebApplicationException refused(int slot, Refusal refusal) {
        return EventRunProblems.answer(Response.Status.BAD_REQUEST, refusal.text(), Map.of(CODE,
                Reason.INVALID_SETTING.name(), SLOT, slot, "problem", refusal.code().name()));
    }

    /** @return the world's {rewardsRevision, rewards} */
    private static Map<String, Object> rewardsView(Connection con, int worldId) throws SQLException {
        Map<Integer, RewardValue> changed = WinterRewardStore.read(con, worldId);
        List<Map<String, Object>> list = new ArrayList<>();
        WinterRewardStore.defaults().forEach((slot, client) -> {
            RewardValue value = changed.getOrDefault(slot, client);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(SLOT, slot);
            m.put(NAME, WinterCountdown.slotName(slot));
            m.put("default", rewardValue(client));
            m.put(VALUE, rewardValue(value));
            m.put("changed", changed.containsKey(slot));
            m.put("maxCount", WinterRewardStore.maxCount(slot, value.item()));
            m.put("countShown", WinterRewardStore.countShown(slot));
            list.add(m);
        });
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("rewardsRevision", WinterRewardStore.revision(con, worldId));
        res.put(REWARDS, list);
        return res;
    }

    private static Map<String, Object> rewardValue(RewardValue value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(ITEM, value.item());
        m.put(NAME, RunRewards.name(value.item()));
        m.put(COUNT, value.count());
        m.put(SYMBOL_LEVEL, value.symbolLevel());
        return m;
    }

    private Map<String, Object> world(WorldRecord record, FeatureValues v) {
        int worldId = record.worldId();
        String label = WorldNames.label(worldId);
        WinterSchedule schedule = WinterSchedule.of(v);
        boolean on = v.on(Feature.WINTER_COUNTDOWN);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", worldId);
        m.put("name", label != null ? label : record.name());
        m.put("type", WorldConfig.typeName(record.type()));
        m.put("state", WorldRules.shown(record, Server.getInstance().getWorldById(worldId) != null).name());
        m.put("enabled", on);
        m.put("start", date(v.getInt(Feature.WINTER_START)));
        m.put("dday", date(v.getInt(Feature.WINTER_DDAY)));
        m.put("end", date(v.getInt(Feature.WINTER_END)));
        m.put("passPrice", v.getInt(Feature.WINTER_PASS_PRICE));
        m.put("killsPerFill", v.getInt(Feature.WINTER_KILLS_PER_FILL));
        m.put("fillsPerWeek", v.getInt(Feature.WINTER_FILLS_PER_WEEK));
        m.put("phase", !on || schedule == null ? OFF : schedule.phase(now()).name());
        m.put("differsFromClient", schedule == null || schedule.differsFromClient());
        return m;
    }

    private static String date(int yyyyMMdd) {
        LocalDate d = FeatureDates.date(yyyyMMdd);
        return d == null ? String.valueOf(yyyyMMdd) : d.format(DATE);
    }

    /** @return the client's own rewards as contract 1 lists them: a step per slot with its item and quantity */
    private static List<Map<String, Object>> clientRewards() {
        List<Map<String, Object>> res = new ArrayList<>();
        WinterRewardStore.defaults().forEach((slot, value) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("step", slot);
            m.put(NAME, WinterCountdown.slotName(slot));
            String name = StringData.getItemStringById(value.item());
            Map<String, Object> i = new LinkedHashMap<>();
            i.put("item", value.item());
            i.put(NAME, name == null ? "" : name);
            i.put("quantity", value.symbolLevel() > 0 ? 1 : value.count());
            m.put("items", List.of(i));
            res.add(m);
        });
        return res;
    }
}
