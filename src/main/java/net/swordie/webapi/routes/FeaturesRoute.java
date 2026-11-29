package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.UserPresetStore;
import net.swordie.ms.world.settings.UserPresetStore.UserPreset;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldFeatureStore.SettingRefusedException;
import net.swordie.ms.world.settings.WorldFeatureStore.StaleRevisionException;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.routes.SettingsWrites.Outcome;
import net.swordie.webapi.routes.SettingsWrites.Problem;
import net.swordie.webapi.routes.SettingsWrites.Retry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The launcher's game settings, each world's and the ones every world shares. Needs the login token of an Admin
 * account, like the other admin calls.
 * <p>
 * GET  /api/admin/features?scope=world&worldId=1  one world's settings: {scope, worldId, world, revision,
 *      applicationStatus, categories, features, presets}. A row's default is the world's initial default (what a reset
 *      goes back to); active is null while the world isn't running; applicable is false for a setting its type has no
 *      use for, which keeps its saved value
 * PUT  /api/admin/features?scope=world&worldId=1  {"expectedRevision": 3, "values": {"auto_loot": "0", ...}}: saves the
 *      world settings sent (null: back to the initial default) unless someone saved the world after revision 3 (409)
 * POST /api/admin/features/reload?scope=world&worldId=1  reads the world's saved settings again and puts them in
 *      effect, the retry after "saved, not applied yet"; writes nothing
 * GET  /api/admin/features/presets?worldId=1  the presets world 1 can apply: the built-in ones, then the ones the admins
 *      saved ({id, name, user: true, values, skipped}); applying one fills the form and the world's PUT saves it
 * POST /api/admin/features/presets?worldId=1  {"name": "Mine", "values": {...}}: a new preset of world 1's settings,
 *      with the values sent (the form's, saved or not) in place of the saved ones; 409 PRESET_NAME_TAKEN with the id of
 *      the preset of that name, 409 PRESET_LIMIT at the most presets
 * PUT  /api/admin/features/presets/7?worldId=1  {"values": {...}}: preset 7 holds world 1's settings from now on
 * PUT  /api/admin/features/presets/7/name  {"name": "Other"}: renames preset 7; DELETE /api/admin/features/presets/7
 *      deletes it. Both take an optional worldId, and answer with that world's presets
 * GET  /api/admin/features?scope=server  the settings every world shares (auto-save, reset time zone), and the saved
 *      keys none of them uses
 * PUT  /api/admin/features?scope=server  {"values": {"autosave_minutes": "5"}}: a value equal to the default removes
 *      its row, so it follows the default
 * GET/PUT /api/admin/features  without a scope, for launchers from before each world had its own settings: the one
 *      world's settings and the shared ones as one list, only while the world registry has exactly one world
 *      (closed ones count); otherwise 409, a world-aware launcher is needed
 * <p>
 * A save checks the whole batch before writing anything and logs each change in the same transaction. A test server
 * that shares the live database (test.readMostly) refuses every save.
 */
@Path("/admin/features")
public class FeaturesRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger();
    static final String EXPECTED_REVISION = "expectedRevision";
    static final String VALUES = "values";
    private static final String NOTHING_SENT = "No settings were sent.";
    private static final String PRESET_ID = "id";

    /** One preset change in its own transaction. */
    private interface PresetWork<T> {
        T run(Connection con) throws SQLException;
    }

    /** The presets a world lists, and why the saved ones are missing from it when they couldn't be read. */
    private record PresetList(List<Map<String, Object>> rows, int saved, String problem) {
    }

    /** What a request is for: one world's settings, the shared ones, or with no scope an old launcher's single set. */
    private record Target(Scope scope, Integer worldId) {
        boolean legacy() {
            return scope == null;
        }
    }

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> features(@QueryParam("scope") String scope, @QueryParam("worldId") String worldId,
                                        @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        Target target = target(scope, worldId);
        if (target.scope() == Scope.SERVER) {
            return SettingsViews.serverView(readSharedRows(), null, false);
        }
        WorldFeatureService service = ServerFeatures.getWorldFeatures();
        if (target.legacy()) {
            WorldConfig.Descriptor world = onlyWorld(service);
            return legacyView(readSharedRows(), world, stateOf(service, world), null);
        }
        WorldConfig.Descriptor world = configuredWorld(service, target.worldId());
        return worldView(world, service, stateOf(service, world), null, null);
    }

    @PUT
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> save(String json, @QueryParam("scope") String scope,
                                    @QueryParam("worldId") String worldId,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        Target target = target(scope, worldId);
        if (target.legacy()) {
            return saveLegacy(json, admin);
        }
        if (target.scope() == Scope.SERVER) {
            return saveShared(json, admin);
        }
        return saveWorld(target.worldId(), json, admin);
    }

    @POST
    @Path("/reload")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> reload(@QueryParam("scope") String scope, @QueryParam("worldId") String worldId,
                                      @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        Target target = target(scope, worldId);
        if (target.scope() != Scope.WORLD) {
            throw new BadRequestException("Only a world's settings are reloaded here: send scope=world and its "
                    + "worldId.");
        }
        WorldFeatureService service = ServerFeatures.getWorldFeatures();
        WorldConfig.Descriptor world = configuredWorld(service, target.worldId());
        requireProfile(service, world);
        State state;
        try {
            state = service.reload(world.worldId());
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("Admin page: could not reload world %d's settings", world.worldId()), e);
            throw Problem.RELOAD_FAILED.refuse(SettingsWrites.worldName(world) + "'s settings couldn't be read ("
                    + e.getMessage() + "), so the ones in effect were kept: try again.",
                    Map.of("worldId", world.worldId()));
        }
        DefinitionsExport.writeActive();
        return worldView(world, service, state, null, "Reloaded " + SettingsWrites.worldName(world)
                + "'s saved settings." + SettingsSave.statusNote(world, state));
    }

    // ------------------------------------------------------------------------------------------------- saving

    private Map<String, Object> saveWorld(int worldId, String json, User admin) {
        WorldFeatureService service = ServerFeatures.getWorldFeatures();
        WorldConfig.Descriptor world = configuredWorld(service, worldId);
        Profile current = stateOf(service, world).profile();
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "A world's save", List.of(EXPECTED_REVISION, VALUES));
        long expected = SettingsWrites.revision(body, EXPECTED_REVISION);
        Map<String, Object> raw = SettingsWrites.part(body, VALUES);
        if (raw.isEmpty()) {
            throw new BadRequestException(NOTHING_SENT);
        }
        Map<Feature, Object> values = SettingsWrites.validateFeatures(raw, Scope.WORLD);
        if (current.revision() != expected) {
            throw stale(world, expected, current.revision());
        }
        Map<Feature, Object> sent = SettingsWrites.withInitialDefaults(values, current);
        SettingsWrites.requireApplicable(world, current.saved(), sent);
        State saved;
        try {
            saved = service.save(worldId, expected, sent, admin.getName());
        } catch (StaleRevisionException e) {
            SettingsWrites.catchUp(service, worldId, e.getActual());
            throw stale(world, expected, e.getActual());
        } catch (SettingRefusedException e) {
            throw SettingsWrites.badSetting(e.getFeature(), e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("Admin page: saving world %d's settings failed; reading them back", worldId), e);
            Outcome outcome = SettingsWrites.worldReadBack(service, worldId, expected, sent);
            if (outcome == Outcome.NOT_SAVED) {
                Map<String, Object> details = new LinkedHashMap<>();
                details.put("worldId", worldId);
                details.put("revision", expected);
                throw Problem.NOT_SAVED.refuse(SettingsWrites.worldName(world) + "'s settings couldn't be saved ("
                        + e.getMessage() + "). Nothing was saved: try again.", details);
            }
            if (outcome == Outcome.UNKNOWN) {
                throw SettingsSave.unknown(world);
            }
            saved = service.state(worldId);
        }
        boolean changed = saved.profile().revision() != expected;
        if (changed) {
            DefinitionsExport.writeActive();
        }
        List<String> described = SettingsSave.worldChanges(current, saved.profile(), sent);
        String message = described.isEmpty() ? SettingsSave.NOTHING_CHANGED : "Saved " + SettingsWrites.worldName(world)
                + ": " + String.join("; ", described) + "." + SettingsSave.statusNote(world, saved);
        return worldView(world, service, saved, changed ? Outcome.SAVED : Outcome.UNCHANGED, message);
    }

    private Map<String, Object> saveShared(String json, User admin) {
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "The shared settings save", List.of(VALUES));
        Map<String, Object> raw = SettingsWrites.part(body, VALUES);
        if (raw.isEmpty()) {
            throw new BadRequestException(NOTHING_SENT);
        }
        Map<Feature, Object> values = SettingsWrites.validateFeatures(raw, Scope.SERVER);
        SettingsSave.Saved saved = SettingsSave.saveTogether(this::connection, null, values, Map.of(),
                admin.getName());
        Map<String, Object> res = SettingsViews.serverView(saved.sharedRows(), SettingsSave.message(saved),
                saved.reloadFailed());
        res.put("outcome", saved.outcome().name());
        return res;
    }

    /** An old launcher's save: the one world's settings and the shared ones in one transaction, without a revision. */
    private Map<String, Object> saveLegacy(String json, User admin) {
        WorldFeatureService service = ServerFeatures.getWorldFeatures();
        WorldConfig.Descriptor world = onlyWorld(service);
        requireProfile(service, world);
        JSONObject values = SettingsWrites.jsonBody(json).optJSONObject(VALUES);
        Map<String, Object> raw = values == null ? Map.of() : values.toMap();
        if (raw.isEmpty()) {
            throw new BadRequestException(NOTHING_SENT);
        }
        Map<String, Object> worldRaw = new LinkedHashMap<>();
        Map<String, Object> sharedRaw = new LinkedHashMap<>();
        raw.forEach((key, value) -> {
            Feature f = Feature.getByKey(key);
            (f != null && f.getScope() == Scope.SERVER ? sharedRaw : worldRaw).put(key, value);
        });
        Map<Feature, Object> worldValues = SettingsWrites.validateFeatures(worldRaw, Scope.WORLD);
        Map<Feature, Object> sharedValues = SettingsWrites.validateFeatures(sharedRaw, Scope.SERVER);
        SettingsSave.Saved saved = SettingsSave.saveTogether(this::connection,
                new SettingsSave.WorldPart(service, world, worldValues), sharedValues, Map.of(), admin.getName());
        return legacyView(saved.sharedRows(), world, service.state(world.worldId()), SettingsSave.message(saved));
    }

    private static WebApplicationException stale(WorldConfig.Descriptor world, long expected, long actual) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("worldId", world.worldId());
        details.put(EXPECTED_REVISION, expected);
        details.put("revision", actual);
        return Problem.STALE_REVISION.refuse(String.format("%s's game settings are at revision %d, not %d: someone "
                + "saved them in the meantime. Nothing was saved: load them again and make your changes again.",
                SettingsWrites.worldName(world), actual, expected), details);
    }

    // ---------------------------------------------------------------------------------------------- requests

    private static Target target(String scope, String worldId) {
        if (scope == null) {
            if (worldId != null) {
                throw new BadRequestException("A worldId needs scope=world.");
            }
            return new Target(null, null);
        }
        Scope parsed = null;
        for (Scope s : Scope.values()) {
            if (s.name().equalsIgnoreCase(scope.trim())) {
                parsed = s;
            }
        }
        if (parsed == null) {
            throw new BadRequestException("Unknown scope \"" + scope + "\": world or server.");
        }
        if (parsed == Scope.SERVER) {
            if (worldId != null) {
                throw new BadRequestException("The shared settings (scope=server) are the same for every world: "
                        + "send no worldId.");
            }
            return new Target(Scope.SERVER, null);
        }
        if (worldId == null) {
            throw new BadRequestException("scope=world needs the worldId of the world.");
        }
        try {
            return new Target(Scope.WORLD, Integer.parseInt(worldId.trim()));
        } catch (NumberFormatException e) {
            throw new BadRequestException("worldId must be a world's number, not \"" + worldId + "\".");
        }
    }

    private static WorldConfig.Descriptor configuredWorld(WorldFeatureService service, int worldId) {
        WorldConfig.Descriptor world = service.configured().get(worldId);
        if (world == null) {
            throw new NotFoundException("World " + worldId + " has no game settings to show: it isn't in the world "
                    + "registry, or only accounts are in it and its settings wait for the start that reopens it. See "
                    + "the launcher's Worlds tab.");
        }
        return world;
    }

    private static State stateOf(WorldFeatureService service, WorldConfig.Descriptor world) {
        try {
            return service.state(world.worldId());
        } catch (IllegalArgumentException e) {
            throw new NotFoundException(SettingsWrites.worldName(world) + " has no game settings yet: start the "
                    + "server once to set them up.");
        }
    }

    private static void requireProfile(WorldFeatureService service, WorldConfig.Descriptor world) {
        stateOf(service, world);
    }

    /** @return the registry's one world, for an old launcher's call */
    private static WorldConfig.Descriptor onlyWorld(WorldFeatureService service) {
        WorldConfig.Descriptor world = DefinitionsExport.onlyConfiguredWorld(service);
        if (world == null) {
            int count = service.configured().size();
            throw Problem.WORLD_AWARE_LAUNCHER_REQUIRED.refuse(String.format("This server has %d worlds in its "
                    + "registry, each with its own game settings, so there is no single set to show or save: a "
                    + "world-aware launcher is required. Update the launcher to see and change each world's settings; "
                    + "the rates still work here. Nothing was saved.", count), Map.of("configuredWorlds", count));
        }
        return world;
    }

    private Map<String, String> readSharedRows() {
        try (Connection con = connection()) {
            Map<String, String> raw = ServerFeatures.readRaw(con);
            con.rollback();
            return raw;
        } catch (SQLException e) {
            log.error("Admin page: could not read the server features", e);
            throw new BadRequestException("Could not read the " + ServerFeatures.TABLE + " table (MySQL: "
                    + e.getMessage() + "). It's made by the V156 migration when the server starts.");
        }
    }

    // --------------------------------------------------------------------------------------------- answers

    private Map<String, Object> worldView(WorldConfig.Descriptor world, WorldFeatureService service,
                                          State state, Outcome outcome, String message) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("scope", SettingsViews.scopeName(Scope.WORLD));
        res.put("worldId", world.worldId());
        res.put("world", WorldViews.identity(world.worldId(), world.name(), world.type(), service));
        res.put("revision", state.profile().revision());
        res.put("applicationStatus", state.status().name());
        if (state.status() == ApplyStatus.SAVED_NOT_APPLIED) {
            res.put(SettingsWrites.RETRY, Retry.RELOAD_WORLD.name());
        }
        if (outcome != null) {
            res.put("outcome", outcome.name());
        }
        if (message != null) {
            res.put("message", message);
        }
        res.put("categories", SettingsViews.categories());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Feature f : SettingsViews.ordered()) {
            if (f.getScope() == Scope.WORLD) {
                rows.add(worldRow(f, state, world.type()));
            }
        }
        res.put("features", rows);
        putPresets(res, presetList(world.type()));
        return res;
    }

    /** An old launcher's list: the one world's settings and the shared ones, in the format it has always read. */
    private Map<String, Object> legacyView(Map<String, String> raw, WorldConfig.Descriptor world, State state,
                                           String message) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Feature f : SettingsViews.ordered()) {
            rows.add(f.getScope() == Scope.SERVER ? SettingsViews.serverRow(f, raw.get(f.getKey()))
                    : worldRow(f, state, world.type()));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        if (message != null) {
            res.put("message", message);
        }
        if (state.status() == ApplyStatus.SAVED_NOT_APPLIED) {
            res.put("worldId", world.worldId());
            res.put(SettingsWrites.RETRY, Retry.RELOAD_WORLD.name());
        }
        res.put("categories", SettingsViews.categories());
        res.put("features", rows);
        res.put("unused", SettingsViews.unused(raw));
        res.put("presets", presetList(world.type()).rows());
        return res;
    }

    /** A world setting: savedRow is true while its saved value differs from the world's initial default. */
    private static Map<String, Object> worldRow(Feature f, State state, WorldType type) {
        Object saved = state.profile().saved().get(f);
        Object initial = state.profile().defaults().get(f);
        return SettingsViews.row(f, initial, saved, !saved.equals(initial), false,
                state.enabled() ? state.runtime().get(f) : null, f.isApplicableTo(type, state.profile().saved()));
    }

    /**
     * The presets a world of this type can apply: the built-in ones (the Heroic one only on a Heroic world), then the
     * saved ones, each with only the world settings that apply to the type, so applying one never stages a shared
     * setting or a change to a setting the world keeps as it is. Saved presets that can't be read are left out and
     * the answer says why.
     */
    private PresetList presetList(WorldType type) {
        List<Map<String, Object>> rows = UserPresets.builtIn(type);
        try (Connection con = connection()) {
            List<UserPreset> saved = UserPresetStore.list(con);
            con.rollback();
            saved.forEach(p -> rows.add(UserPresets.row(p, type)));
            return new PresetList(rows, saved.size(), null);
        } catch (SQLException e) {
            log.error("Admin page: could not read the saved presets", e);
            return new PresetList(rows, 0, "Your presets couldn't be read (" + e.getMessage() + "): only the built-in "
                    + "ones are listed.");
        }
    }

    private static void putPresets(Map<String, Object> res, PresetList presets) {
        res.put("presets", presets.rows());
        res.put("savedPresets", presets.saved());
        res.put("maxSavedPresets", UserPresetStore.MAX_PRESETS);
        if (presets.problem() != null) {
            res.put("presetsProblem", presets.problem());
        }
    }

    // ---------------------------------------------------------------------------------------------- presets

    @GET
    @Path("/presets")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> presets(@QueryParam("worldId") String worldId,
                                       @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        return presetView(presetWorld(worldId, true), null, null, null);
    }

    @POST
    @Path("/presets")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> createPreset(String json, @QueryParam("worldId") String worldId,
                                            @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        WorldConfig.Descriptor world = presetWorld(worldId, true);
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "A new preset", List.of(UserPresets.NAME, VALUES));
        String name = UserPresets.validName(UserPresets.namePart(body));
        refuseBuiltInName(name);
        Map<String, String> held = heldValues(world, body);
        long id = inTransaction("save the preset " + name, con -> {
            UserPreset taken = UserPresetStore.byName(con, name);
            if (taken != null) {
                throw nameTaken(taken);
            }
            if (UserPresetStore.lockedCount(con) >= UserPresetStore.MAX_PRESETS) {
                throw Problem.PRESET_LIMIT.refuse("You have " + UserPresetStore.MAX_PRESETS + " presets, the most "
                        + "there can be: delete one or replace one. Nothing was saved.",
                        Map.of("maxSavedPresets", UserPresetStore.MAX_PRESETS));
            }
            try {
                return UserPresetStore.insert(con, name, world.type(), held, admin.getId());
            } catch (SQLIntegrityConstraintViolationException e) {
                throw Problem.PRESET_NAME_TAKEN.refuse("Someone saved a preset named " + name + " at the same "
                        + "moment. Nothing was saved.", Map.of(UserPresets.NAME, name));
            }
        });
        return presetView(world, id, Outcome.SAVED, "Saved " + SettingsWrites.worldName(world) + "'s settings as the "
                + "preset " + name + ".");
    }

    @PUT
    @Path("/presets/{id}")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> overwritePreset(String json, @PathParam("id") String id,
                                               @QueryParam("worldId") String worldId,
                                               @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        long presetId = presetId(id);
        WorldConfig.Descriptor world = presetWorld(worldId, true);
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "Replacing a preset", List.of(VALUES));
        Map<String, String> held = heldValues(world, body);
        String name = inTransaction("replace preset " + presetId, con -> {
            UserPreset preset = existing(con, presetId);
            UserPresetStore.replaceValues(con, presetId, world.type(), held);
            return preset.name();
        });
        return presetView(world, presetId, Outcome.SAVED, "The preset " + name + " now holds "
                + SettingsWrites.worldName(world) + "'s settings.");
    }

    @PUT
    @Path("/presets/{id}/name")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> renamePreset(String json, @PathParam("id") String id,
                                            @QueryParam("worldId") String worldId,
                                            @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        long presetId = presetId(id);
        WorldConfig.Descriptor world = presetWorld(worldId, false);
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "Renaming a preset", List.of(UserPresets.NAME));
        String name = UserPresets.validName(UserPresets.namePart(body));
        refuseBuiltInName(name);
        String before = inTransaction("rename preset " + presetId, con -> {
            UserPreset preset = existing(con, presetId);
            UserPreset taken = UserPresetStore.byName(con, name);
            if (taken != null && taken.id() != presetId) {
                throw nameTaken(taken);
            }
            try {
                UserPresetStore.rename(con, presetId, name);
            } catch (SQLIntegrityConstraintViolationException e) {
                throw Problem.PRESET_NAME_TAKEN.refuse("Someone saved a preset named " + name + " at the same "
                        + "moment. Nothing was renamed.", Map.of(UserPresets.NAME, name));
            }
            return preset.name();
        });
        boolean same = before.equals(name);
        return presetView(world, presetId, same ? Outcome.UNCHANGED : Outcome.SAVED,
                same ? SettingsSave.NOTHING_CHANGED : "Renamed the preset " + before + " to " + name + ".");
    }

    @DELETE
    @Path("/presets/{id}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> deletePreset(@PathParam("id") String id, @QueryParam("worldId") String worldId,
                                            @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        long presetId = presetId(id);
        WorldConfig.Descriptor world = presetWorld(worldId, false);
        String name = inTransaction("delete preset " + presetId, con -> {
            UserPreset preset = existing(con, presetId);
            UserPresetStore.delete(con, presetId);
            return preset.name();
        });
        Map<String, Object> res = presetView(world, null, Outcome.SAVED, "Deleted the preset " + name + ".");
        res.put(PRESET_ID, presetId);
        return res;
    }

    /** @return the world's presets, with the one just changed as "preset"; without a world only the outcome */
    private Map<String, Object> presetView(WorldConfig.Descriptor world, Long changed, Outcome outcome,
                                           String message) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (outcome != null) {
            res.put("outcome", outcome.name());
        }
        if (message != null) {
            res.put("message", message);
        }
        if (changed != null) {
            res.put(PRESET_ID, changed);
        }
        if (world == null) {
            return res;
        }
        res.put("worldId", world.worldId());
        PresetList presets = presetList(world.type());
        putPresets(res, presets);
        if (changed != null) {
            presets.rows().stream().filter(p -> changed.equals(p.get(PRESET_ID))).findFirst()
                    .ifPresent(p -> res.put("preset", p));
        }
        return res;
    }

    /** @return the world a preset call names; null when it may name none and doesn't */
    private static WorldConfig.Descriptor presetWorld(String worldId, boolean required) {
        if (worldId == null && !required) {
            return null;
        }
        if (worldId == null) {
            throw new BadRequestException("Send the worldId of the world whose settings the preset is for.");
        }
        return configuredWorld(ServerFeatures.getWorldFeatures(), target("world", worldId).worldId());
    }

    private static long presetId(String id) {
        try {
            return Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException("A preset's id is a number, not \"" + id + "\".");
        }
    }

    /** @return what a preset saved from this world holds: its world settings, the values sent in place of the saved */
    private static Map<String, String> heldValues(WorldConfig.Descriptor world, JSONObject body) {
        Profile current = stateOf(ServerFeatures.getWorldFeatures(), world).profile();
        Map<Feature, Object> values = SettingsWrites.validateFeatures(SettingsWrites.part(body, VALUES), Scope.WORLD);
        Map<Feature, Object> sent = SettingsWrites.withInitialDefaults(values, current);
        SettingsWrites.requireApplicable(world, current.saved(), sent);
        return UserPresets.held(current, sent);
    }

    private static void refuseBuiltInName(String name) {
        if (UserPresets.builtInNamed(name) != null) {
            throw Problem.PRESET_NAME_TAKEN.refuse(name + " is a built-in preset's name: pick another one. Nothing "
                    + "was saved.", Map.of(UserPresets.NAME, name, "builtIn", true));
        }
    }

    private static WebApplicationException nameTaken(UserPreset taken) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put(PRESET_ID, taken.id());
        details.put(UserPresets.NAME, taken.name());
        return Problem.PRESET_NAME_TAKEN.refuse("You already have a preset named " + taken.name() + ". Nothing was "
                + "saved.", details);
    }

    private static UserPreset existing(Connection con, long id) throws SQLException {
        UserPreset preset = UserPresetStore.lock(con, id);
        if (preset == null) {
            throw Problem.PRESET_NOT_FOUND.refuse("There is no preset " + id + " any more: someone deleted it. "
                    + "Load the presets again.", Map.of(PRESET_ID, id));
        }
        return preset;
    }

    /** Runs one preset change and commits it; a refusal or a failure rolls it back and writes nothing. */
    private <T> T inTransaction(String what, PresetWork<T> work) {
        try (Connection con = connection()) {
            try {
                T res = work.run(con);
                con.commit();
                return res;
            } catch (SQLException | RuntimeException e) {
                UnitOfWork.rollback(con, e);
                throw e;
            }
        } catch (SQLException e) {
            log.error("Admin page: could not " + what, e);
            throw Problem.NOT_SAVED.refuse("The presets couldn't be changed (" + e.getMessage() + "). Load them "
                    + "again and try again.", Map.of());
        }
    }
}
