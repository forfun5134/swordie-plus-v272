package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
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
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRefusal;
import net.swordie.ms.world.registry.WorldRegistryService;
import net.swordie.ms.world.registry.WorldRegistryService.Edit;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.routes.SettingsWrites.Problem;
import net.swordie.webapi.routes.SettingsWrites.Retry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLTransactionRollbackException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The launcher's Worlds tab: the world registry's worlds, and creating, editing, launching, closing, reopening and
 * deleting them. Needs the login token of an Admin account. A change is saved in the registry and takes effect at the
 * next start: it never restarts the server or touches a running world. A test server that shares the live database
 * (test.readMostly) lists the worlds and refuses every change.
 * <p>
 * GET    /api/admin/settings/worlds         {worlds: [row], loginPort, maxChannels, oldRelayPorts: [first, last],
 *        notice?}: every world of the registry by id, and a world only accounts are in while it has characters
 *        ({@link WorldViews#row}); notice is what the last start did with the type changes saved for live worlds
 * GET    /api/admin/settings/worlds/names   {names: [{id, name}]}: the names a new world can have
 * POST   /api/admin/settings/worlds         {"worldId": 46, "type": "heroic", "channels": 2}: the new world's row
 * PUT    /api/admin/settings/worlds/46      {"expectedRevision": 0, "worldId": 48, "type": "interactive",
 *        "channels": 3}: any of the three; the row, under its new id after a rename
 * POST   /api/admin/settings/worlds/46/open   {"expectedRevision": 0}: launch, reopen or keep open; the row
 * POST   /api/admin/settings/worlds/46/close  {"expectedRevision": 1}: close or cancel a launch; the row
 * DELETE /api/admin/settings/worlds/46?expectedRevision=2  {deleted: 46}
 * <p>
 * A refused change writes nothing and answers {err_msg, code, worldId, ...} with the code's status
 * ({@link SettingsWrites.Problem}).
 */
@Path("/admin/settings/worlds")
public class WorldsRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger();
    static final String EXPECTED_REVISION = "expectedRevision";
    static final String WORLD_ID = "worldId";
    static final String TYPE = "type";
    static final String CHANNELS = "channels";
    /** MySQL's error for a second row with the same key: another create of the same world committed first. */
    private static final int ER_DUP_ENTRY = 1062;
    private static final int ER_LOCK_WAIT_TIMEOUT = 1205;
    private static final int ER_LOCK_DEADLOCK = 1213;
    private static final Map<String, String> DETAIL_NAMES = Map.of("expected", EXPECTED_REVISION, "actual",
            "revision");
    private static final String NOTHING_SAVED = " Nothing was saved.";

    @FunctionalInterface
    private interface Change<T> {
        T apply(WorldRegistryService registry) throws WorldRefusal, SQLException;
    }

    /** Whether the records read back after a failed write are as the change leaves them, from those before it. */
    @FunctionalInterface
    private interface Saved {
        boolean shows(Map<Integer, WorldRecord> before, Map<Integer, WorldRecord> now);
    }

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> list(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        WorldFeatureService service = ServerFeatures.getWorldFeatures();
        Map<Integer, WorldRecord> records;
        Map<Integer, Integer> characters;
        try (Connection con = connection()) {
            records = WorldRegistryStore.readAll(con);
            characters = WorldRegistryStore.characterCounts(con);
            con.rollback();
        } catch (SQLException e) {
            throw unreadable(e);
        }
        List<Map<String, Object>> worlds = new ArrayList<>();
        for (WorldRecord record : records.values()) {
            int count = characters.getOrDefault(record.worldId(), 0);
            if (WorldViews.listed(record, count)) {
                worlds.add(WorldViews.row(record, service, count));
            }
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("worlds", worlds);
        res.put("loginPort", ServerConstants.LOGIN_PORT);
        res.put("maxChannels", WorldRules.MAX_CHANNELS);
        res.put("oldRelayPorts", WorldViews.oldRelayPorts(ServerConstants.LOGIN_PORT));
        List<String> notices = service.startNotices();
        if (!notices.isEmpty()) {
            res.put("notice", String.join(" ", notices));
        }
        return res;
    }

    @GET
    @Path("/names")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> names(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        Collection<WorldRecord> records;
        try (Connection con = connection()) {
            records = WorldRegistryStore.readAll(con).values();
            con.rollback();
        } catch (SQLException e) {
            throw unreadable(e);
        }
        List<Map<String, Object>> names = new ArrayList<>();
        for (WorldId world : WorldNames.available(records)) {
            Map<String, Object> name = new LinkedHashMap<>();
            name.put("id", world.getVal());
            name.put("name", WorldNames.label(world.getVal()));
            names.add(name);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("names", names);
        return res;
    }

    @POST
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> create(String json, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "Creating a world", List.of(WORLD_ID, TYPE, CHANNELS));
        int worldId = wholeNumber(body, WORLD_ID);
        WorldType type = type(body);
        int channels = wholeNumber(body, CHANNELS);
        WorldId name = worldNumber(worldId);
        WorldRecord made = write(worldId, worldId, registry -> registry.create(name, type, channels,
                admin.getName()), (before, now) -> {
                    WorldRecord old = before.get(worldId);
                    WorldRecord record = now.get(worldId);
                    return record != null && !record.deleted() && !record.open() && record.type() == type
                            && record.channels() == channels
                            && record.revision() == (old == null ? 0 : old.revision() + 1);
                });
        log.info(String.format("[Admin] %s: created world %d (%s): %s, %d channel(s)", admin.getName(), worldId,
                made.name(), WorldConfig.typeName(made.type()), made.channels()));
        return row(made);
    }

    @PUT
    @Path("/{id}")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> edit(@PathParam("id") int worldId, String json,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "Editing a world", List.of(EXPECTED_REVISION, WORLD_ID, TYPE, CHANNELS));
        long expected = SettingsWrites.revision(body, EXPECTED_REVISION);
        Integer target = body.has(WORLD_ID) ? wholeNumber(body, WORLD_ID) : null;
        WorldType type = body.has(TYPE) ? type(body) : null;
        Integer channels = body.has(CHANNELS) ? wholeNumber(body, CHANNELS) : null;
        if (target == null && type == null && channels == null) {
            throw new BadRequestException("Nothing to change was sent: send the world's new worldId, type or "
                    + "channels.");
        }
        Edit edit = new Edit(target == null ? null : worldNumber(target), type, channels);
        int changed = target == null ? worldId : target;
        WorldRecord saved = write(worldId, changed, registry -> registry.edit(worldId, expected, edit,
                admin.getName()), (before, now) -> edited(now, worldId, changed, expected, type, channels));
        if (saved.worldId() != worldId || saved.revision() != expected) {
            log.info(String.format("[Admin] %s: changed world %d: now world %d (%s), %s%s, %d channel(s)",
                    admin.getName(), worldId, saved.worldId(), saved.name(), WorldConfig.typeName(saved.type()),
                    saved.pendingType() == null ? "" : ", " + WorldConfig.typeName(saved.pendingType())
                            + " from the next start", saved.channels()));
        }
        return row(saved);
    }

    /** Launches, reopens, or keeps open a world that closes at the next start. */
    @POST
    @Path("/{id}/open")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> open(@PathParam("id") int worldId, String json,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        return setOpen(worldId, json, token, true);
    }

    /** Closes a world, or cancels its launch. */
    @POST
    @Path("/{id}/close")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> close(@PathParam("id") int worldId, String json,
                                     @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        return setOpen(worldId, json, token, false);
    }

    @DELETE
    @Path("/{id}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> delete(@PathParam("id") int worldId,
                                      @QueryParam(EXPECTED_REVISION) String expectedRevision,
                                      @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        long expected = SettingsWrites.revision(expectedRevision, EXPECTED_REVISION);
        write(worldId, worldId, registry -> {
            registry.delete(worldId, expected, admin.getName());
            return null;
        }, (before, now) -> now.get(worldId) != null && now.get(worldId).deleted()
                && now.get(worldId).revision() == expected + 1);
        log.info(String.format("[Admin] %s: deleted world %d and its game settings", admin.getName(), worldId));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("deleted", worldId);
        return res;
    }

    /** @return the registry service of this start; null until its world settings are ready */
    protected WorldRegistryService registry() {
        return Server.getInstance().getWorldRegistry();
    }

    /**
     * The answer to a refused change: the reason's code and status, and what it is about.
     *
     * @param worldId the world the request is about, when the refusal doesn't name one
     */
    static WebApplicationException refusal(WorldRefusal refusal, int worldId) {
        Problem problem = switch (refusal.reason()) {
            case STALE_REVISION -> Problem.STALE_REVISION;
            case WORLD_NOT_FOUND -> Problem.WORLD_NOT_FOUND;
            case NAME_TAKEN -> Problem.NAME_TAKEN;
            case NAME_NOT_OFFERED -> Problem.NAME_NOT_OFFERED;
            case NAME_LOCKED -> Problem.NAME_LOCKED;
            case TYPE_LOCKED -> Problem.TYPE_LOCKED;
            case HAS_HAD_CHARACTER -> Problem.HAS_HAD_CHARACTER;
            case WORLD_RUNNING -> Problem.WORLD_RUNNING;
            case CHANNELS_OUT_OF_RANGE -> Problem.CHANNELS_OUT_OF_RANGE;
            case PORT_PROBLEM -> Problem.PORT_PROBLEM;
        };
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(WORLD_ID, worldId);
        refusal.details().forEach((key, value) -> details.put(DETAIL_NAMES.getOrDefault(key, key), value));
        boolean recorded = refusal.details().containsKey(WorldRefusal.REVISION);
        if (problem == Problem.STALE_REVISION || recorded) {
            details.put(SettingsWrites.RETRY, Retry.LOAD_WORLDS.name());
        }
        return problem.refuse(refusal.getMessage() + (recorded ? ": load the worlds again." : "." + NOTHING_SAVED),
                details);
    }

    private Map<String, Object> setOpen(int worldId, String json, String token, boolean open) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, open ? "Opening a world" : "Closing a world", List.of(EXPECTED_REVISION));
        long expected = SettingsWrites.revision(body, EXPECTED_REVISION);
        WorldRecord saved = write(worldId, worldId, registry -> registry.setOpen(worldId, expected, open,
                admin.getName()), (before, now) -> now.get(worldId) != null && now.get(worldId).open() == open
                && now.get(worldId).revision() == expected + 1);
        if (saved.revision() != expected) {
            log.info(String.format("[Admin] %s: %s world %d (%s) from the next start", admin.getName(),
                    open ? "opened" : "closed", worldId, saved.name()));
        }
        return row(saved);
    }

    /**
     * Makes a change through the registry service; a refusal, a lost race and a failed write are answered with their
     * code. A saved change also rewrites features-active.json, whose worlds may have changed.
     *
     * @param worldId the world changed
     * @param target  the world the change ends at: a rename's new number, otherwise worldId
     * @param saved   how the records look once the change is saved, for the answer after a commit the database
     *                didn't confirm
     */
    private <T> T write(int worldId, int target, Change<T> change, Saved saved) {
        WorldRegistryService registry = registry();
        if (registry == null) {
            throw Problem.REGISTRY_UNAVAILABLE.refuse("The world registry isn't ready yet: the server is still "
                    + "starting." + NOTHING_SAVED + " Try again in a moment.", Map.of(WORLD_ID, target));
        }
        Set<Integer> written = new LinkedHashSet<>(List.of(worldId, target));
        Map<Integer, WorldRecord> before = snapshot(written);
        T result;
        try {
            result = change.apply(registry);
        } catch (WorldRefusal e) {
            throw refusal(e, target);
        } catch (SQLException e) {
            throw failed(e, target, before, saved);
        }
        DefinitionsExport.writeActive();
        return result;
    }

    /** A write the database refused: a lost race is retryable; otherwise reading back tells whether it was saved. */
    private WebApplicationException failed(SQLException e, int target, Map<Integer, WorldRecord> before,
                                           Saved saved) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(WORLD_ID, target);
        details.put(SettingsWrites.RETRY, Retry.LOAD_WORLDS.name());
        if (e.getErrorCode() == ER_DUP_ENTRY) {
            return Problem.NAME_TAKEN.refuse("Someone else made world " + target + " at the same moment."
                    + NOTHING_SAVED, details);
        }
        if (e instanceof SQLTransactionRollbackException || e.getErrorCode() == ER_LOCK_DEADLOCK
                || e.getErrorCode() == ER_LOCK_WAIT_TIMEOUT) {
            return Problem.STALE_REVISION.refuse("Someone else changed world " + target + " at the same moment: "
                    + "load the worlds again." + NOTHING_SAVED, details);
        }
        log.error(String.format("Admin page: the change to world %d failed; reading it back", target), e);
        Map<Integer, WorldRecord> now;
        try {
            now = snapshot(before.keySet());
        } catch (WebApplicationException unread) {
            now = null;
        }
        if (before.equals(now)) {
            return Problem.NOT_SAVED.refuse("The world registry couldn't be written (" + e.getMessage() + ")."
                    + NOTHING_SAVED + " Try again.", Map.of(WORLD_ID, target));
        }
        if (now != null && saved.shows(before, now)) {
            return Problem.OUTCOME_UNKNOWN.refuse("The database didn't confirm the change to world " + target + " ("
                    + e.getMessage() + "), but reading it back shows the world as the change leaves it, so it looks "
                    + "saved: load the worlds again to confirm.", details);
        }
        return Problem.OUTCOME_UNKNOWN.refuse("The database didn't confirm the change to world " + target + " ("
                + e.getMessage() + "), and reading it back couldn't tell whether it was saved: load the worlds "
                + "again to see.", details);
    }

    /** @return whether an edit is saved as sent: the record moved on from expected, with the type and count sent */
    private static boolean edited(Map<Integer, WorldRecord> now, int worldId, int target, long expected,
                                  WorldType type, Integer channels) {
        WorldRecord record = now.get(target);
        if (record == null || record.deleted()) {
            return false;
        }
        boolean moved;
        if (target == worldId) {
            moved = record.revision() == expected + 1;
        } else {
            WorldRecord old = now.get(worldId);
            moved = record.revision() > expected && (old == null || old.deleted());
        }
        WorldType effective = record.pendingType() != null ? record.pendingType() : record.type();
        return moved && (type == null || type == effective) && (channels == null || record.channels() == channels);
    }

    /** @return these worlds' records as they stand, null for a world without one */
    private Map<Integer, WorldRecord> snapshot(Collection<Integer> worldIds) {
        Map<Integer, WorldRecord> records = new HashMap<>();
        try (Connection con = connection()) {
            for (int worldId : worldIds) {
                records.put(worldId, WorldRegistryStore.read(con, worldId));
            }
            con.rollback();
        } catch (SQLException e) {
            throw unreadable(e);
        }
        return records;
    }

    /** The world's row after a saved change; characters it couldn't count are null rather than an error. */
    private Map<String, Object> row(WorldRecord record) {
        Integer characters;
        try (Connection con = connection()) {
            characters = WorldRegistryStore.characterCounts(con).getOrDefault(record.worldId(), 0);
            con.rollback();
        } catch (SQLException e) {
            log.error(String.format("Admin page: world %d's change was saved, but its characters couldn't be "
                    + "counted", record.worldId()), e);
            characters = null;
        }
        return WorldViews.row(record, ServerFeatures.getWorldFeatures(), characters);
    }

    private static WebApplicationException unreadable(SQLException e) {
        log.error("Admin page: could not read the world registry", e);
        return Problem.REGISTRY_UNAVAILABLE.refuse("The world registry couldn't be read (" + e.getMessage() + ")."
                + NOTHING_SAVED + " Try again.", Map.of());
    }

    /** @throws WebApplicationException NAME_NOT_OFFERED: no world has this number */
    private static WorldId worldNumber(int worldId) {
        return Arrays.stream(WorldId.values()).filter(world -> world.getVal() == worldId).findFirst()
                .orElseThrow(() -> Problem.NAME_NOT_OFFERED.refuse("World " + worldId + " isn't one the client shows "
                        + "at world select." + NOTHING_SAVED, Map.of(WORLD_ID, worldId)));
    }

    private static int wholeNumber(JSONObject body, String name) {
        Object value = body.opt(name);
        if (value == null) {
            throw new BadRequestException(name + " is missing.");
        }
        if (!(value instanceof Integer number)) {
            throw new BadRequestException(name + " must be a whole number, not " + value + ".");
        }
        return number;
    }

    private static WorldType type(JSONObject body) {
        Object value = body.opt(TYPE);
        if (value instanceof String text) {
            try {
                return WorldConfig.parseWorldType(text);
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("type must be interactive or heroic, not " + text + ".");
            }
        }
        throw new BadRequestException(value == null ? "type is missing: interactive or heroic."
                : "type must be interactive or heroic, not " + value + ".");
    }
}
