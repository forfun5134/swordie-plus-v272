package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Logs;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;
import org.apache.logging.log4j.Level;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * The shared tab's save: the shared settings and the rates in one transaction, so a bad value or a failed write saves
 * neither group, through the same checks and writes as the standalone routes.
 */
public class SharedSettingsRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Session session;
    private File worlds;
    private int minutes;
    private int expRate;

    @Before
    public void runningServer() throws Exception {
        worlds = standardWorlds(db, folder);
        session = Session.open(db, BERA, KRONOS);
        install(db, worlds, db::open);
        minutes = ServerFeatures.getInt(AUTOSAVE_MINUTES) == 9 ? 10 : 9;
        expRate = savedRates().getOrDefault(Rate.EXP, Rate.EXP.getDefaultValue()) == 3 ? 4 : 3;
    }

    @After
    public void restore() throws Exception {
        session.close();
        clearWorldSettings(db);
    }

    private SettingsRoute settings(WorldFeatureService.Connections connections) {
        return SettingsRouteFixture.settings(new AtomicBoolean(), connections);
    }

    private SettingsRoute settings() {
        return settings(db::open);
    }

    private static String shared(Map<String, ?> features, Map<String, ?> rates) {
        JSONObject body = new JSONObject();
        if (features != null) {
            body.put(SettingsRoute.FEATURES, new JSONObject(features));
        }
        if (rates != null) {
            body.put(SettingsRoute.RATES, new JSONObject(rates));
        }
        return body.toString();
    }

    private List<List<Object>> featureRows() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + ServerFeatures.TABLE + " ORDER BY name");
        }
    }

    private List<List<Object>> historyRows() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + ServerFeatures.LOG_TABLE + " ORDER BY id");
        }
    }

    private List<List<Object>> rateRows() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + ServerRates.TABLE + " ORDER BY name");
        }
    }

    private Map<Rate, Double> savedRates() throws SQLException {
        try (Connection con = db.open()) {
            return ServerRates.readSaved(con);
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rateList(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get(SettingsRoute.RATES);
    }

    private static Map<String, Object> rate(Map<String, Object> answer, Rate rate) {
        return rateList(answer).stream().filter(r -> rate.getKey().equals(r.get("key"))).findFirst().orElseThrow();
    }

    @Test
    public void bothGroupsAreSavedTogether() throws Exception {
        List<List<Object>> worldsBefore = worldRows(db, BERA);
        Map<String, Object> saved = settings().saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes),
                Map.of(Rate.EXP.getKey(), expRate)), session.admin);

        assertEquals("shared", saved.get("scope"));
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        assertEquals("the shared settings only", List.of(RESET_TIME_ZONE.getKey(), AUTOSAVE_MINUTES.getKey(),
                CONNECTION_IDLE_SECONDS.getKey(), ATOMIC_CHAR_SAVE.getKey()),
                rows(saved).stream().map(r -> r.get("key")).toList());
        assertEquals((double) expRate, rate(saved, Rate.EXP).get("saved"));
        assertEquals("rates wait for the next start", ServerRates.get(Rate.EXP), rate(saved, Rate.EXP).get("active"));
        assertEquals(Map.of(SettingsRoute.FEATURES, ApplyStatus.PENDING_RESTART.name(),
                SettingsRoute.RATES, ApplyStatus.PENDING_RESTART.name()), saved.get("applicationStatus"));
        assertEquals("Saved: " + AUTOSAVE_MINUTES.getLabel() + ": " + minutes + "; " + Rate.EXP.getLabel() + " x"
                + expRate + ". Takes effect at the next start: " + AUTOSAVE_MINUTES.getLabel() + ". The new rates "
                + "take effect the next time the server starts (the buffed channel settings within a minute).",
                saved.get("message"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.TABLE + " WHERE name = '"
                + AUTOSAVE_MINUTES.getKey() + "' AND value = '" + minutes + "'"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ServerFeatures.LOG_TABLE + " WHERE name = '"
                + AUTOSAVE_MINUTES.getKey() + "' AND new_value = '" + minutes + "' AND changed_by = 'settings-Admin'"));
        assertEquals((double) expRate, savedRates().get(Rate.EXP), 0);
        assertEquals("no world is touched", worldsBefore, worldRows(db, BERA));

        Map<String, Object> ratesOnly = settings().saveShared(shared(null, Map.of(Rate.DROP.getKey(), 2)),
                session.admin);
        assertEquals(2.0, rate(ratesOnly, Rate.DROP).get("saved"));
        Map<String, Object> featuresOnly = settings().saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes),
                null), session.admin);
        assertEquals("Nothing changed.", featuresOnly.get("message"));
    }

    @Test
    public void sharedBatchRollsBackBothGroups() throws Exception {
        List<List<Object>> beforeFeatures = featureRows();
        List<List<Object>> beforeRates = rateRows();
        List<List<Object>> beforeHistory = historyRows();

        BadRequestException invalidRate = assertThrows(BadRequestException.class, () -> settings().saveShared(
                shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes), Map.of(Rate.EXP.getKey(), 0)), session.admin));
        assertEquals("EXP rate must be between 1 and 10000.", invalidRate.getMessage());
        List<List<Object>> featureRowsAfterInvalidRate = featureRows();
        assertEquals(beforeFeatures, featureRowsAfterInvalidRate);

        BadRequestException invalidFeature = assertThrows(BadRequestException.class, () -> settings().saveShared(
                shared(Map.of(AUTOSAVE_MINUTES.getKey(), AUTOSAVE_MINUTES.getMax() + 1),
                        Map.of(Rate.EXP.getKey(), expRate)), session.admin));
        assertTrue(invalidFeature.getMessage(), invalidFeature.getMessage().startsWith(AUTOSAVE_MINUTES.getLabel()));
        List<List<Object>> rateRowsAfterInvalidFeature = rateRows();
        assertEquals(beforeRates, rateRowsAfterInvalidFeature);

        // the rate write fails after the shared setting and its history row were written
        Response failed;
        try (Logs logs = Logs.settings()) {
            failed = refused(() -> settings(() -> HeroicTestDatabase.watched(db.open(), sql -> {
                if (sql.startsWith("INSERT INTO " + ServerRates.TABLE)) {
                    throw new SQLException("Injected rate write failure");
                }
            })).saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes), Map.of(Rate.EXP.getKey(), expRate)),
                    session.admin));
            logs.assertLogged(Level.ERROR, "Admin page: could not save the settings");
        }
        assertEquals(503, failed.getStatus());
        assertEquals(SettingsWrites.Problem.NOT_SAVED.name(), body(failed).get("code"));
        List<List<Object>> historyAfterInjectedWriteFailure = historyRows();
        assertEquals(beforeHistory, historyAfterInjectedWriteFailure);
        assertEquals(beforeFeatures, featureRows());
        assertEquals(beforeRates, rateRows());
    }

    @Test
    public void theSharedSaveTakesOnlySharedSettingsAndRates() throws Exception {
        List<List<Object>> before = settingsRows(db);
        Map<String, ThrowingRunnable> refusals = new LinkedHashMap<>();
        refusals.put("a world setting", () -> settings().saveShared(shared(Map.of(LIVE.getKey(), 150), null),
                session.admin));
        refusals.put("a world's id", () -> settings().saveShared(new JSONObject(shared(null,
                Map.of(Rate.EXP.getKey(), expRate))).put("worldId", BERA).toString(), session.admin));
        refusals.put("a world's values", () -> settings().saveShared(new JSONObject().put(FeaturesRoute.VALUES,
                new JSONObject().put(LIVE.getKey(), 150)).toString(), session.admin));
        refusals.put("nothing", () -> settings().saveShared(shared(Map.of(), Map.of()), session.admin));
        refusals.put("an empty body", () -> settings().saveShared("{}", session.admin));
        refusals.put("not JSON", () -> settings().saveShared("features", session.admin));
        refusals.put("features as a list", () -> settings().saveShared("{\"features\":[1]}", session.admin));
        refusals.put("an unknown rate", () -> settings().saveShared(shared(null, Map.of("nope", 1)), session.admin));
        refusals.put("an unknown setting", () -> settings().saveShared(shared(Map.of("nope", 1), null),
                session.admin));
        for (Map.Entry<String, ThrowingRunnable> e : refusals.entrySet()) {
            assertThrows(e.getKey(), BadRequestException.class, e.getValue());
        }
        BadRequestException worldSetting = assertThrows(BadRequestException.class, refusals.get("a world setting"));
        assertTrue(worldSetting.getMessage(), worldSetting.getMessage().contains("is a world setting"));
        for (String token : new String[]{"not-a-token", session.player}) {
            assertThrows(ForbiddenException.class, () -> settings().saveShared(shared(null,
                    Map.of(Rate.EXP.getKey(), expRate)), token));
        }
        assertThrows(BadRequestException.class, () -> settings().saveShared(shared(null,
                Map.of(Rate.EXP.getKey(), expRate)), null));
        assertEquals(before, settingsRows(db));
    }

    @Test
    public void aCommitThatThrowsIsReadBackBeforeAnswering() throws Exception {
        try (Logs logs = Logs.settings()) {
            Map<String, Object> saved = settings(firstThen(db, SettingsRouteFixture::lostCommitAcknowledgement,
                    new AtomicBoolean())).saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes),
                    Map.of(Rate.EXP.getKey(), expRate)), session.admin);
            assertEquals("the save happened; the reply was lost", SettingsWrites.Outcome.SAVED.name(),
                    saved.get("outcome"));
            assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
            assertEquals((double) expRate, savedRates().get(Rate.EXP), 0);

            List<List<Object>> rows = settingsRows(db);
            int other = minutes + 1;
            Response notSaved = refused(() -> settings(firstThen(db, SettingsRouteFixture::refusedCommit,
                    new AtomicBoolean())).saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), other),
                    Map.of(Rate.EXP.getKey(), expRate + 1)), session.admin));
            assertEquals(503, notSaved.getStatus());
            assertEquals(SettingsWrites.Problem.NOT_SAVED.name(), body(notSaved).get("code"));
            assertEquals(rows, settingsRows(db));

            Response unsure = refused(() -> settings(firstThen(db,
                    SettingsRouteFixture::lostCommitAcknowledgement, new AtomicBoolean(true)))
                    .saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), other), null), session.admin));
            assertEquals(500, unsure.getStatus());
            assertEquals(SettingsWrites.Problem.OUTCOME_UNKNOWN.name(), body(unsure).get("code"));
            assertEquals("no world in the save: load the shared settings again", "LOAD_SHARED",
                    body(unsure).get("retry"));
            assertNull(body(unsure).get("worldId"));
            logs.assertLogged(Level.ERROR, "Admin page: the database didn't confirm saving the settings");
            logs.assertLogged(Level.ERROR, "Admin page: the shared settings couldn't be read back");
        }
    }

    /** A save whose later reads fail is answered with what it did, from what it wrote, not with an error. */
    @Test
    public void aCommittedSharedSaveIsAnsweredWithItsOutcome() throws Exception {
        Map<String, Object> saved = settings(firstThen(db, con -> con, new AtomicBoolean(true))).saveShared(
                shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes), Map.of(Rate.EXP.getKey(), expRate)), session.admin);
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
        assertEquals((double) expRate, rate(saved, Rate.EXP).get("saved"));
        assertEquals((double) expRate, savedRates().get(Rate.EXP), 0);
    }

    /** Nothing changes in either group, rates sent at their stored values included: nothing to save or announce. */
    @Test
    public void aSaveThatChangesNothingIsUnchanged() throws Exception {
        String batch = shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes), Map.of(Rate.EXP.getKey(), expRate));
        settings().saveShared(batch, session.admin);
        List<List<Object>> rows = settingsRows(db);
        Map<String, Object> again = settings().saveShared(batch, session.admin);
        assertEquals(SettingsWrites.Outcome.UNCHANGED.name(), again.get("outcome"));
        assertEquals("Nothing changed.", again.get("message"));
        assertEquals(rows, settingsRows(db));
        Map<String, Object> ratesAgain = settings().saveShared(shared(null, Map.of(Rate.EXP.getKey(), expRate)),
                session.admin);
        assertEquals(SettingsWrites.Outcome.UNCHANGED.name(), ratesAgain.get("outcome"));
        assertEquals("Nothing changed.", ratesAgain.get("message"));
        assertEquals(rows, settingsRows(db));
    }

    /** The shared settings saved but not read back still say what happens next: the next start applies them. */
    @Test
    public void aSharedSaveWhoseReloadFailsSaysWhatHappensNext() throws Exception {
        Map<String, Object> saved;
        try (Logs logs = Logs.of("net.swordie.ms.constants.ServerFeatures", "net.swordie.webapi.routes");
             AutoCloseable pool = brokenPool()) {
            saved = settings().saveShared(shared(Map.of(AUTOSAVE_MINUTES.getKey(), minutes), null), session.admin);
            logs.assertLogged(Level.WARN, "[Features] could not read the server_features table");
            logs.assertLogged(Level.WARN, "[Features] Kept the settings in effect.");
        }
        assertEquals(SettingsWrites.Outcome.SAVED.name(), saved.get("outcome"));
        assertEquals(ApplyStatus.SAVED_NOT_APPLIED.name(),
                ((Map<?, ?>) saved.get("applicationStatus")).get(SettingsRoute.FEATURES));
        assertEquals("Saved: " + AUTOSAVE_MINUTES.getLabel() + ": " + minutes + ". The shared settings couldn't be "
                + "read back, so the ones in effect were kept (see the server log). Takes effect at the next start: "
                + AUTOSAVE_MINUTES.getLabel() + ". Loading the shared settings again shows what is saved.",
                saved.get("message"));
        assertNull("no retry: the next start applies them", saved.get("retry"));
        assertEquals(minutes, row(saved, AUTOSAVE_MINUTES).get("saved"));
    }

    @Test
    public void theStandaloneRatesRouteKeepsItsContract() throws Exception {
        AdminRoute admin = new AdminRoute();
        List<List<Object>> before = rateRows();
        Map<String, ThrowingRunnable> refusals = new LinkedHashMap<>();
        refusals.put("No rates were sent.", () -> admin.setRates(Map.of(), session.admin));
        refusals.put("No rates were sent. ", () -> admin.setRates(Map.of(FeaturesRoute.VALUES, Map.of()),
                session.admin));
        refusals.put("Unknown rate: nope", () -> admin.setRates(Map.of(FeaturesRoute.VALUES, Map.of("nope", 1)),
                session.admin));
        refusals.put("EXP rate must be a number.", () -> admin.setRates(Map.of(FeaturesRoute.VALUES,
                Map.of("exp", "x")), session.admin));
        refusals.put("EXP rate must be between 1 and 10000.", () -> admin.setRates(Map.of(FeaturesRoute.VALUES,
                Map.of("exp", 0)), session.admin));
        refusals.put("EXP rate must be a whole number.", () -> admin.setRates(Map.of(FeaturesRoute.VALUES,
                Map.of("exp", 1.5)), session.admin));
        for (Map.Entry<String, ThrowingRunnable> e : refusals.entrySet()) {
            assertEquals(e.getKey().trim(), assertThrows(BadRequestException.class, e.getValue()).getMessage());
        }
        assertEquals(before, rateRows());

        Map<String, Object> saved = admin.setRates(Map.of(FeaturesRoute.VALUES, Map.of("exp", expRate)),
                session.admin);
        assertEquals(List.of("rates", "message"), List.copyOf(saved.keySet()));
        assertEquals("Saved. The new rates take effect the next time the server starts (the buffed channel settings "
                + "within a minute).", saved.get("message"));
        assertEquals(List.of("key", "label", "description", "active", "saved", "default", "min", "max", "decimal"),
                List.copyOf(rate(saved, Rate.EXP).keySet()));
        assertEquals((double) expRate, rate(saved, Rate.EXP).get("saved"));
        assertEquals(admin.rates(session.admin), Map.of("rates", saved.get("rates")));
    }

    @Test
    public void theHelpersUseTheCallersTransactionAndPublishNothing() throws Exception {
        List<List<Object>> before = settingsRows(db);
        Object autosave = ServerFeatures.get(AUTOSAVE_MINUTES);
        double exp = ServerRates.get(Rate.EXP);
        try (Connection con = transaction(db.open())) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            SettingsWrites.saveSharedFeatures(caller, Map.of(AUTOSAVE_MINUTES, minutes), "helper");
            SettingsWrites.saveRates(caller, Map.of(Rate.EXP, (double) expRate), "helper");
            assertEquals(String.valueOf(minutes), ServerFeatures.readRaw(con).get(AUTOSAVE_MINUTES.getKey()));
            assertEquals((double) expRate, ServerRates.readSaved(con).get(Rate.EXP), 0);
            assertEquals(autosave, ServerFeatures.get(AUTOSAVE_MINUTES));
            assertEquals(exp, ServerRates.get(Rate.EXP), 0);
            assertThrows(IllegalArgumentException.class, () -> SettingsWrites.saveSharedFeatures(caller,
                    Map.of(LIVE, 150), "helper"));
            con.rollback();
        }
        assertEquals(before, settingsRows(db));
    }
}
