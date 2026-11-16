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
 * GET /api/admin/settings/capabilities  {worldSettings, sharedSettingsSave, settingsVersion, worldManagement}; all
 *                                       false on a test server that shares the live database (test.readMostly),
 *                                       which never saves; a server without the Worlds tab's routes has no
 *                                       worldManagement
 * PUT /api/admin/settings/shared        {"features": {"autosave_minutes": 5}, "rates": {"exp": 2}}: the shared settings
 *                                       and the rates sent, saved in one transaction (either group may be left out,
 *                                       not both); answers both groups and how each applies
 */
@Path("/admin/settings")
public class SettingsRoute extends BaseResource {

    /** The per-world settings API; version 1 had one set of game settings for the whole server. */
    private static final int SETTINGS_VERSION = 2;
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
