package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.client.User;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.webapi.ApiConstants;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The launcher's per-world settings: what this server offers and the shared tab's save. Needs the login token of an
 * Admin account, like the other admin calls. The worlds are listed and changed by {@link WorldsRoute}.
 * <p>
 * GET /api/admin/settings/capabilities  {worldSettings, sharedSettingsSave, settingsVersion, worldManagement,
 *                                       eventRuns, eventSettings, winterCountdown, eventRunPresets,
 *                                       eventRunRewards, winterCountdownRewards}; the flags are false on a test server that
 *                                       shares the live database (test.readMostly), which never saves; a server without
 *                                       the Worlds tab's routes has no worldManagement; eventRuns, eventSettings and
 *                                       winterCountdown are the versions of {@link EventRunsRoute}'s,
 *                                       {@link EventRunSettingsRoute}'s and {@link WinterCountdownRoute}'s contracts,
 *                                       also on a test server, which lists runs and their settings;
 *                                       eventRunPresets 1 says the run routes answer {@code ?contract=2}, and
 *                                       eventRunRewards 1 {@code ?contract=3}; winterCountdownRewards 1 says the
 *                                       Winter route answers {@code ?contract=2} and saves a world's rewards
 * PUT /api/admin/settings/shared        {"features": {"autosave_minutes": 5}, "rates": {"exp": 2}}: the shared settings
 *                                       and the rates sent, saved in one transaction (either group may be left out,
 *                                       not both); answers both groups and how each applies
 */
@Path("/admin/settings")
public class SettingsRoute extends BaseResource {

    /** The per-world settings API; version 1 had one set of game settings for the whole server. */
    private static final int SETTINGS_VERSION = 2;
    /** Run presets: the run routes answer {@code ?contract=2} (switches, choices and the tracks added with them). */
    static final int EVENT_RUN_PRESETS = 1;
    /** Step rewards: the run routes answer {@code ?contract=3} (Hyper and Beyond rewards, one slot at a time). */
    static final int EVENT_RUN_REWARDS = 1;
    /** Event run passes: the run routes answer {@code ?contract=4} (pass tracks, initialSettings, generalized rewards). */
    static final int EVENT_RUN_PASSES = 1;
    /** Winter Countdown rewards per world: the Winter route answers {@code ?contract=2} and takes the rewards save. */
    static final int WINTER_COUNTDOWN_REWARDS = 1;
    static final String FEATURES = "features";
    static final String RATES = "rates";

    @GET
    @Path("/capabilities")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> capabilities(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        boolean saves = !sharesLiveDatabase();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("worldSettings", saves);
        res.put("sharedSettingsSave", saves);
        res.put("settingsVersion", SETTINGS_VERSION);
        res.put("worldManagement", saves);
        res.put("eventRuns", EventRunsRoute.VERSION);
        res.put("eventSettings", EventRunSettingsRoute.VERSION);
        res.put("winterCountdown", WinterCountdownRoute.VERSION);
        res.put("winterCountdownRewards", WINTER_COUNTDOWN_REWARDS);
        res.put("eventRunPresets", EVENT_RUN_PRESETS);
        res.put("eventRunRewards", EVENT_RUN_REWARDS);
        res.put("eventRunPasses", EVENT_RUN_PASSES);
        return res;
    }

    @PUT
    @Path("/shared")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> saveShared(String json, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        SettingsWrites.refuseWrites(sharesLiveDatabase());
        JSONObject body = SettingsWrites.jsonBody(json);
        SettingsWrites.onlyParts(body, "The shared settings save", List.of(FEATURES, RATES));
        Map<Feature, Object> features = SettingsWrites.validateFeatures(SettingsWrites.part(body, FEATURES),
                Scope.SERVER);
        Map<Rate, Double> rates = SettingsWrites.validateRates(SettingsWrites.part(body, RATES));
        if (features.isEmpty() && rates.isEmpty()) {
            throw new BadRequestException("Nothing was sent: send the shared settings (features), the rates, or both.");
        }
        SettingsSave.Saved saved = SettingsSave.saveTogether(this::connection, null, features, rates,
                admin.getName());
        Map<String, Object> res = SettingsViews.serverView(saved.sharedRows(), SettingsSave.message(saved),
                saved.reloadFailed());
        res.put("scope", "shared");
        res.put("outcome", saved.outcome().name());
        Map<String, Object> status = new LinkedHashMap<>();
        status.put(FEATURES, res.get("applicationStatus"));
        status.put(RATES, SettingsViews.ratesStatus(saved.savedRates()).name());
        res.put("applicationStatus", status);
        res.put(RATES, SettingsViews.rateRows(saved.savedRates()));
        return res;
    }
}
