package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.ServerEvents;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunWorlds;
import net.swordie.ms.world.events.Track;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.WebApiProvidersTest;
import org.jboss.resteasy.core.SynchronousDispatcher;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * The launcher's burning event runs through the admin API (docs: the launcher's event-runs-api.md): the list with the
 * profile, tracks and worlds the form needs, and creating, editing, extending, cancelling and ending runs, every
 * refusal coded with its fields and writing nothing. The routes run in this JVM on the disposable database. Fixture:
 * Bera (Interactive) and Kronos (Heroic) open and running, Aurora not launched; the test rule profile, where Item
 * Burning Plus is unavailable.
 */
public class BurningEventAdminIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int NOT_A_WORLD = 99;
    private static final int USER = 2_000_000_911;
    private static final int CHARACTER = 2_000_000_912;
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant CLAIMS = END.plus(Duration.ofDays(7));
    private static final Instant DURING = START.plus(Duration.ofDays(2));

    private Session session;
    private BurningEventService service;
    private boolean testServer;
    private Instant clock = NOW;

    @Before
    public void runningServer() throws Exception {
        clearRuns();
        File worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"),
                List.of("world.enabled=true", "world.id=Kronos", "world.name=Kronos", "world.type=heroic",
                        "world.maxChannels=2"),
                List.of("world.enabled=false", "world.id=Aurora", "world.name=Aurora", "world.maxChannels=2"));
        session = Session.open(db, BERA, KRONOS);
        install(db, worlds, db::open);
        service = new BurningEventService(BurningEventTestProfile.write(folder.getRoot().toPath()), RunWorlds.SERVER);
    }

    @After
    public void restore() throws Exception {
        session.close();
        clearRuns();
        clearWorldRegistry(db);
        clearWorldSettings(db);
    }

    private void clearRuns() throws Exception {
        db.sql("DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private EventRunsRoute route() {
        return new EventRunsRoute() {
            @Override
            protected boolean sharesLiveDatabase() {
                return testServer;
            }

            @Override
            protected Connection connection() throws SQLException {
                return transaction(db.open());
            }

            @Override
            protected BurningEventService events() {
                return service;
            }

            @Override
            protected Instant now() {
                return clock;
            }
        };
    }

    private SettingsRoute capabilities() {
        return SettingsRouteFixture.settings(new AtomicBoolean(testServer), db::open);
    }

    private static JSONObject draft(String name, List<Integer> worlds, List<Track> tracks, Instant start, Instant end,
                                    Instant claims, Instant equipment) {
        return new JSONObject().put("name", name).put("profileId", BurningEventData.PROFILE_ID)
                .put("worlds", new JSONArray(worlds)).put("tracks", new JSONArray(tracks.stream().map(Enum::name)
                        .toList()))
                .put("start", start.toString()).put("end", end.toString()).put("claimDeadline", claims.toString())
                .put("equipmentExpiry", equipment.toString());
    }

    private static JSONObject hyper(List<Integer> worlds) {
        return draft("Winter burning", worlds, List.of(Track.HYPER_MAX, Track.BEYOND), START, END, CLAIMS, END);
    }

    private static String revision(Object revision) {
        return new JSONObject().put("expectedRevision", revision).toString();
    }

    private static String edit(Object revision, JSONObject draft) {
        return new JSONObject(draft.toString()).put("expectedRevision", revision).toString();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> run(Map<String, Object> answer) {
        return (Map<String, Object>) answer.get("run");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> runs(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("runs");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entry(Map<String, Object> answer, String list, Object id) {
        return ((List<Map<String, Object>>) answer.get(list)).stream().filter(e -> id.equals(e.get("id"))).findFirst()
                .orElseThrow(() -> new AssertionError("no " + id + " in " + answer.get(list)));
    }

    private long runRows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE);
    }

    private BurningEventRun stored(Object id) throws Exception {
        try (Connection con = db.open()) {
            return BurningEventStore.read(con, ((Number) id).longValue());
        }
    }

    /** @return the refusal's body, after checking its status and code */
    private static Map<String, Object> refusal(int status, String code, ThrowingRunnable call) {
        Response response = refused(call);
        Map<String, Object> body = body(response);
        assertEquals(body.toString(), status, response.getStatus());
        assertEquals(body.toString(), code, body.get("code"));
        assertTrue(body.toString(), body.get("err_msg") instanceof String);
        return body;
    }

    private Map<String, Object> created(JSONObject draft) {
        return run(route().create(draft.toString(), session.admin));
    }

    @Test
    public void everyRouteNeedsAnAdminLogin() throws Exception {
        EventRunsRoute route = route();
        String body = hyper(List.of(BERA)).toString();
        for (String token : new String[]{"not-a-token", session.player}) {
            assertThrows(ForbiddenException.class, () -> route.list(token));
            assertThrows(ForbiddenException.class, () -> route.create(body, token));
            assertThrows(ForbiddenException.class, () -> route.edit(1, edit(0, hyper(List.of(BERA))), token));
            assertThrows(ForbiddenException.class, () -> route.cancel(1, revision(0), token));
            assertThrows(ForbiddenException.class, () -> route.end(1, revision(0), token));
        }
        assertThrows(BadRequestException.class, () -> route.list(null));
        assertThrows(BadRequestException.class, () -> route.create(body, null));
        assertThrows(BadRequestException.class, () -> route.edit(1, edit(0, hyper(List.of(BERA))), null));
        assertThrows(BadRequestException.class, () -> route.cancel(1, revision(0), null));
        assertThrows(BadRequestException.class, () -> route.end(1, revision(0), null));
        assertEquals(0, runRows());
    }

    @Test
    public void theListHoldsWhatTheFormNeeds() throws Exception {
        Map<String, Object> answer = route().list(session.admin);

        assertEquals(Set.of("version", "zone", "serverNow", "profile", "tracks", "worlds", "runs"), answer.keySet());
        assertEquals(EventRunsRoute.VERSION, answer.get("version"));
        assertEquals(ResetClock.zone().getId(), answer.get("zone"));
        assertEquals("2026-11-12T00:00:00Z", answer.get("serverNow"));
        assertEquals(List.of(), runs(answer));

        @SuppressWarnings("unchecked")
        Map<String, Object> profile = (Map<String, Object>) answer.get("profile");
        assertEquals(BurningEventData.PROFILE_ID, profile.get("id"));
        assertEquals("v271.5 burning events (2026)", profile.get("label"));
        assertEquals("LOGIN", profile.get("quotaScope"));
        assertEquals("the profile's own limit: the test rule profile counts per login, one each",
                EventRunsRoute.quota(EventSettings.LimitScope.LOGIN, 1), profile.get("quota"));
        assertTrue(EventRunsRoute.quota(EventSettings.LimitScope.ACCOUNT_WORLD, 5)
                .contains("up to 5 characters burning at once in each world: Hyper Burning MAX, Burning Beyond and "
                        + "Tera Burning together"));
        assertTrue(EventRunsRoute.quota(EventSettings.LimitScope.LOGIN, 1).contains("one Hyper Burning MAX "
                + "character, one Burning Beyond character and one Tera Burning character"));
        assertTrue(EventRunsRoute.quota(EventSettings.LimitScope.LOGIN, 3).contains("up to 3 Hyper Burning MAX "
                + "characters, 3 Burning Beyond characters and 3 Tera Burning characters"));
        assertTrue(profile.containsKey("weeklyReset"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tracks = (List<Map<String, Object>>) answer.get("tracks");
        assertEquals(List.of("HYPER_MAX", "TERA_BLINK", "BEYOND", "ITEM_BURNING_PLUS"),
                tracks.stream().map(t -> t.get("id")).toList());
        Map<String, Object> hyper = entry(answer, "tracks", "HYPER_MAX");
        assertEquals(Set.of("id", "available", "blockers", "requires", "levelingBurn", "claimable", "withheld",
                "withheldManifest", "summary"), hyper.keySet());
        assertEquals(true, hyper.get("available"));
        assertEquals(List.of(), hyper.get("blockers"));
        assertEquals(List.of(), hyper.get("requires"));
        assertEquals(true, hyper.get("levelingBurn"));
        assertEquals(service.summary(Track.HYPER_MAX), hyper.get("summary"));
        assertEquals(List.of("HYPER_MAX"), entry(answer, "tracks", "TERA_BLINK").get("requires"));
        Map<String, Object> item = entry(answer, "tracks", "ITEM_BURNING_PLUS");
        assertEquals(false, item.get("available"));
        assertFalse(((List<?>) item.get("blockers")).isEmpty());
        assertEquals(false, item.get("levelingBurn"));

        Map<String, Object> bera = entry(answer, "worlds", BERA);
        assertEquals(Set.of("id", "name", "type", "state", "selectable", "burning", "reason"), bera.keySet());
        assertEquals("interactive", bera.get("type"));
        assertEquals("LIVE", bera.get("state"));
        assertEquals(true, bera.get("selectable"));
        assertEquals(true, bera.get("burning"));
        assertNull(bera.get("reason"));
        assertEquals("heroic", entry(answer, "worlds", KRONOS).get("type"));
        Map<String, Object> aurora = entry(answer, "worlds", AURORA);
        assertEquals("NOT_LAUNCHED", aurora.get("state"));
        assertEquals(false, aurora.get("selectable"));
        assertEquals("NOT_LAUNCHED", aurora.get("reason"));
    }

    @Test
    public void theShippedProfileStatesItsWeeklyResetAndLabel() {
        service = new BurningEventService(BurningEventData.load(), RunWorlds.SERVER);

        Map<String, Object> answer = route().list(session.admin);

        @SuppressWarnings("unchecked")
        Map<String, Object> profile = (Map<String, Object>) answer.get("profile");
        assertEquals("v271.5 burning events (2026)", profile.get("label"));
        assertEquals("Thursday 00:00 UTC", profile.get("weeklyReset"));
        for (String own : List.of("HYPER_MAX", "BEYOND")) {
            Map<String, Object> track = entry(answer, "tracks", own);
            assertEquals(own, List.of(), track.get("withheld"));
            assertEquals(own, "", track.get("withheldManifest"));
            assertEquals(own, List.of(), track.get("claimable"));
        }
        assertEquals("", entry(answer, "tracks", "TERA_BLINK").get("withheldManifest"));
    }

    @Test
    public void theListReconcilesFirst() throws Exception {
        Object id = created(hyper(List.of(BERA))).get("id");
        clock = DURING;

        Map<String, Object> row = entry(route().list(session.admin), "runs", id);

        assertEquals("ACTIVE", row.get("phase"));
        assertEquals(RunPhase.ACTIVE, stored(id).recordedPhase());
    }

    @Test
    public void theCapabilityIsAdvertised() {
        assertEquals(EventRunsRoute.VERSION, capabilities().capabilities(session.admin).get("eventRuns"));
        testServer = true;
        assertEquals(EventRunsRoute.VERSION, capabilities().capabilities(session.admin).get("eventRuns"));
    }

    @Test
    public void capabilitiesAdvertiseLauncher090Contract() throws Exception {
        Map<String, Object> caps = capabilities().capabilities(session.admin);
        assertEquals(1, caps.get("eventRuns"));
        assertEquals(1, caps.get("eventSettings"));
        assertEquals(1, caps.get("winterCountdown"));
        assertEquals(1, caps.get("eventRunPresets"));
        assertEquals(1, caps.get("eventRunRewards"));
    }

    @Test
    public void listMatchesLauncherMock() throws Exception {
        Object id = created(hyper(List.of(BERA))).get("id");
        Map<String, Object> answer = route().list(session.admin);

        assertEquals(Set.of("version", "zone", "serverNow", "profile", "tracks", "worlds", "runs"),
                answer.keySet());
        assertEquals(Set.of("id", "revision", "name", "profileId", "worlds", "tracks", "start", "end",
                "claimDeadline", "equipmentExpiry", "phase", "endedEarlyAt", "cancelledAt", "createdBy", "createdAt",
                "participants", "changedSettings"), entry(answer, "runs", id).keySet());
        assertEquals(Set.of("id", "label", "weeklyReset", "quotaScope", "quota"),
                ((Map<?, ?>) answer.get("profile")).keySet());
    }

    @Test
    public void aCreateAnswersTheListItsMessageAndTheRun() throws Exception {
        Map<String, Object> answer = route().create(hyper(List.of(KRONOS, BERA)).toString(), session.admin);

        Map<String, Object> run = run(answer);
        assertTrue(answer.get("message").toString().contains("Winter burning"));
        assertEquals(Set.of("id", "revision", "name", "profileId", "worlds", "tracks", "start", "end",
                "claimDeadline", "equipmentExpiry", "phase", "endedEarlyAt", "cancelledAt", "createdBy", "createdAt",
                "participants", "changedSettings"), run.keySet());
        assertEquals("Winter burning", run.get("name"));
        assertEquals(BurningEventData.PROFILE_ID, run.get("profileId"));
        assertEquals(List.of(BERA, KRONOS), run.get("worlds"));
        assertEquals(List.of("HYPER_MAX", "BEYOND"), run.get("tracks"));
        assertEquals(START.toString(), run.get("start"));
        assertEquals(END.toString(), run.get("end"));
        assertEquals(CLAIMS.toString(), run.get("claimDeadline"));
        assertEquals(END.toString(), run.get("equipmentExpiry"));
        assertEquals("SCHEDULED", run.get("phase"));
        assertNull(run.get("endedEarlyAt"));
        assertNull(run.get("cancelledAt"));
        assertEquals("settings-Admin", run.get("createdBy"));
        assertEquals(NOW.toString(), run.get("createdAt"));
        assertEquals(Map.of("HYPER_MAX", 0, "BEYOND", 0), run.get("participants"));
        assertEquals(run, entry(answer, "runs", run.get("id")));
        assertEquals(stored(run.get("id")).revision(), ((Number) run.get("revision")).longValue());
    }

    @Test
    public void onlyRegistryWorldsThatAreOpenCanTakePart() throws Exception {
        Map<String, Object> unknown = refusal(400, "UNKNOWN_WORLD",
                () -> created(hyper(List.of(BERA, NOT_A_WORLD))));
        assertEquals(NOT_A_WORLD, unknown.get("worldId"));
        Map<String, Object> shut = refusal(409, "WORLD_NOT_OPEN", () -> created(hyper(List.of(BERA, AURORA))));
        assertEquals(AURORA, shut.get("worldId"));
        assertEquals(0, runRows());
    }

    @Test
    public void aWorldThatStoppedBeingOpenMustLeaveAScheduledRunButStaysInAStartedOne() throws Exception {
        Map<String, Object> scheduled = created(hyper(List.of(BERA, KRONOS)));
        Map<String, Object> started = created(draft("Beyond", List.of(BERA, KRONOS), List.of(Track.BEYOND),
                END, END.plus(Duration.ofDays(7)), END.plus(Duration.ofDays(7)), END.plus(Duration.ofDays(7))));
        Server.getInstance().getWorlds().removeIf(w -> w.getWorldId().getVal() == KRONOS);

        Map<String, Object> answer = route().list(session.admin);
        assertEquals("OPENS_AT_RESTART", entry(answer, "worlds", KRONOS).get("reason"));
        assertEquals(List.of(BERA, KRONOS), entry(answer, "runs", scheduled.get("id")).get("worlds"));
        Map<String, Object> shut = refusal(409, "WORLD_NOT_OPEN", () -> route().edit(id(scheduled),
                edit(scheduled.get("revision"), hyper(List.of(BERA, KRONOS)).put("name", "Renamed")), session.admin));
        assertEquals(KRONOS, shut.get("worldId"));

        Map<String, Object> edited = run(route().edit(id(scheduled), edit(scheduled.get("revision"),
                hyper(List.of(BERA))), session.admin));
        assertEquals(List.of(BERA), edited.get("worlds"));

        clock = END.plus(Duration.ofDays(1));
        Instant later = END.plus(Duration.ofDays(30));
        Map<String, Object> extended = run(route().edit(id(started), edit(started.get("revision"),
                draft("Beyond", List.of(BERA, KRONOS), List.of(Track.BEYOND), END, END.plus(Duration.ofDays(7)),
                        later, later)), session.admin));
        assertEquals(later.toString(), extended.get("claimDeadline"));
        assertEquals(List.of(BERA, KRONOS), extended.get("worlds"));
    }

    @Test
    public void burningOffInAWorldIsShownButNoLongerRefusesARun() throws Exception {
        loadAndSave(SettingsRouteFixture.features(new AtomicBoolean(false), db::open), KRONOS,
                Map.of(Feature.BURNING, false), session.admin);

        assertEquals(false, entry(route().list(session.admin), "worlds", KRONOS).get("burning"));
        assertEquals(true, entry(route().list(session.admin), "worlds", BERA).get("burning"));
        created(hyper(List.of(BERA, KRONOS)));
        assertEquals(false, entry(route().list(session.admin), "worlds", KRONOS).get("burning"));
        assertEquals(1, runRows());
    }

    @Test
    public void anOverlapNamesTheOtherRunTheTrackAndAWorld() throws Exception {
        Map<String, Object> first = created(hyper(List.of(BERA)));

        Map<String, Object> overlap = refusal(409, "OVERLAP", () -> created(draft("Second", List.of(KRONOS, BERA),
                List.of(Track.HYPER_MAX), START.plus(Duration.ofDays(3)), END.plus(Duration.ofDays(3)),
                END.plus(Duration.ofDays(3)), END.plus(Duration.ofDays(3)))));
        assertEquals(first.get("id"), overlap.get("runId"));
        assertEquals("HYPER_MAX", overlap.get("track"));
        assertEquals(BERA, overlap.get("worldId"));
        assertEquals(1, runRows());

        created(draft("Elsewhere", List.of(KRONOS), List.of(Track.HYPER_MAX), START, END, END, END));
        created(draft("Afterwards", List.of(BERA), List.of(Track.HYPER_MAX), END, END.plus(Duration.ofDays(7)),
                END.plus(Duration.ofDays(7)), END.plus(Duration.ofDays(7))));
        assertEquals(3, runRows());
    }

    @Test
    public void everyDraftFieldIsCheckedAndNamed() throws Exception {
        assertEquals("name", refusal(400, "INVALID_NAME",
                () -> created(hyper(List.of(BERA)).put("name", "  "))).get("field"));
        assertEquals("name", refusal(400, "INVALID_NAME",
                () -> created(hyper(List.of(BERA)).put("name", "x".repeat(BurningEventService.MAX_NAME + 1))))
                .get("field"));
        assertEquals("worlds", refusal(400, "NO_WORLDS", () -> created(hyper(List.of()))).get("field"));
        assertEquals("tracks", refusal(400, "NO_TRACKS", () -> created(hyper(List.of(BERA))
                .put("tracks", new JSONArray()))).get("field"));
        assertEquals("end", refusal(400, "BAD_CHRONOLOGY", () -> created(draft("Run", List.of(BERA),
                List.of(Track.HYPER_MAX), START, START, CLAIMS, CLAIMS))).get("field"));
        assertEquals("claimDeadline", refusal(400, "BAD_CHRONOLOGY", () -> created(draft("Run", List.of(BERA),
                List.of(Track.HYPER_MAX), START, END, END.minusSeconds(1), END))).get("field"));
        assertEquals("equipmentExpiry", refusal(400, "BAD_CHRONOLOGY", () -> created(draft("Run", List.of(BERA),
                List.of(Track.HYPER_MAX), START, END, END, END.minusSeconds(1)))).get("field"));
        assertEquals("start", refusal(400, "START_IN_PAST", () -> created(draft("Run", List.of(BERA),
                List.of(Track.HYPER_MAX), NOW.minusSeconds(60), END, END, END))).get("field"));
        assertEquals("TERA_BLINK", refusal(400, "TERA_NEEDS_HYPER", () -> created(draft("Run", List.of(BERA),
                List.of(Track.TERA_BLINK), START, END, END, END))).get("track"));
        assertEquals("ITEM_BURNING_PLUS", refusal(400, "TRACK_UNAVAILABLE", () -> created(draft("Run",
                List.of(BERA), List.of(Track.ITEM_BURNING_PLUS), START, END, END, END))).get("track"));
        assertEquals("start", body(refused(() -> created(hyper(List.of(BERA)).put("start", "2026-12-04 17:00"))))
                .get("field"));
        assertEquals(400, refused(() -> created(hyper(List.of(BERA)).put("tracks", new JSONArray(List.of("GIFT")))))
                .getStatus());
        assertEquals(400, refused(() -> route().create("not json", session.admin)).getStatus());
        assertEquals(0, runRows());

        clock = NOW.plusSeconds(30);
        created(draft("This minute", List.of(BERA), List.of(Track.HYPER_MAX), NOW, END, END, END));
        assertEquals(1, runRows());
    }

    @Test
    public void anUnsupportedProfileIsRefusedNotGivenAsAnAllowance() throws Exception {
        int gifts = ServerEvents.list().size();

        assertEquals("profileId", refusal(400, "UNKNOWN_PROFILE", () -> created(hyper(List.of(BERA))
                .put("profileId", "allowance_gift"))).get("field"));
        JSONObject missing = hyper(List.of(BERA));
        missing.remove("profileId");
        assertEquals("profileId", refusal(400, "UNKNOWN_PROFILE", () -> created(missing)).get("field"));

        assertEquals(0, runRows());
        assertEquals(gifts, ServerEvents.list().size());
    }

    private static long id(Map<String, Object> run) {
        return ((Number) run.get("id")).longValue();
    }

    @Test
    public void aStaleRevisionIsRefusedWithBothRevisions() throws Exception {
        Map<String, Object> run = created(hyper(List.of(BERA)));
        Object old = run.get("revision");
        Map<String, Object> edited = run(route().edit(id(run), edit(old, hyper(List.of(BERA, KRONOS))),
                session.admin));
        assertNotEquals(old, edited.get("revision"));

        for (ThrowingRunnable stale : List.<ThrowingRunnable>of(
                () -> route().edit(id(run), edit(old, hyper(List.of(KRONOS))), session.admin),
                () -> route().cancel(id(run), revision(old), session.admin),
                () -> route().end(id(run), revision(old), session.admin))) {
            Map<String, Object> body = refusal(409, "STALE_REVISION", stale);
            assertEquals(run.get("id"), body.get("runId"));
            assertEquals(((Number) old).longValue(), ((Number) body.get("expectedRevision")).longValue());
            assertEquals(((Number) edited.get("revision")).longValue(), ((Number) body.get("revision")).longValue());
        }
        assertEquals(List.of(BERA, KRONOS), entry(route().list(session.admin), "runs", run.get("id")).get("worlds"));

        assertEquals(999_999L, ((Number) refusal(404, "NOT_FOUND", () -> route().cancel(999_999, revision(0),
                session.admin)).get("runId")).longValue());
    }

    @Test
    public void aScheduledRunTakesAnyValidChange() throws Exception {
        Map<String, Object> run = created(hyper(List.of(BERA)));
        JSONObject changed = draft("Renamed", List.of(KRONOS), List.of(Track.HYPER_MAX, Track.TERA_BLINK),
                START.plus(Duration.ofDays(1)), END.plus(Duration.ofDays(1)), CLAIMS.plus(Duration.ofDays(1)),
                CLAIMS.plus(Duration.ofDays(1)));

        Map<String, Object> answer = route().edit(id(run), edit(run.get("revision"), changed), session.admin);

        Map<String, Object> edited = run(answer);
        assertTrue(answer.get("message").toString().contains("Renamed"));
        assertEquals("Renamed", edited.get("name"));
        assertEquals(List.of(KRONOS), edited.get("worlds"));
        assertEquals(List.of("HYPER_MAX", "TERA_BLINK"), edited.get("tracks"));
        assertEquals(START.plus(Duration.ofDays(1)).toString(), edited.get("start"));
        assertEquals("start", refusal(400, "START_IN_PAST", () -> route().edit(id(run), edit(edited.get("revision"),
                changed.put("start", NOW.minusSeconds(120).toString())), session.admin)).get("field"));
    }

    @Test
    public void aStartedRunOnlyExtendsItsDeadlines() throws Exception {
        Map<String, Object> run = created(hyper(List.of(BERA)));
        clock = DURING;
        long id = id(run);
        Object revision = run.get("revision");

        assertEquals(run.get("id"), refusal(409, "NOT_EDITABLE", () -> route().edit(id, edit(revision,
                hyper(List.of(BERA)).put("name", "Renamed")), session.admin)).get("runId"));
        refusal(409, "NOT_EDITABLE", () -> route().edit(id, edit(revision, hyper(List.of(BERA))
                .put("claimDeadline", END.toString())), session.admin));
        refusal(409, "NOT_EDITABLE", () -> route().edit(id, edit(revision, hyper(List.of(BERA, KRONOS))),
                session.admin));

        Instant later = CLAIMS.plus(Duration.ofDays(3));
        Map<String, Object> extended = run(route().edit(id, edit(revision, hyper(List.of(BERA))
                .put("claimDeadline", later.toString()).put("equipmentExpiry", later.toString())), session.admin));
        assertEquals("ACTIVE", extended.get("phase"));
        assertEquals(later.toString(), extended.get("claimDeadline"));
        assertEquals(later.toString(), extended.get("equipmentExpiry"));

        clock = END.plus(Duration.ofDays(1));
        Instant latest = later.plus(Duration.ofDays(1));
        Map<String, Object> claimOnly = run(route().edit(id, edit(extended.get("revision"), hyper(List.of(BERA))
                .put("claimDeadline", latest.toString()).put("equipmentExpiry", later.toString())), session.admin));
        assertEquals("CLAIM_ONLY", claimOnly.get("phase"));

        clock = latest.plus(Duration.ofDays(1));
        refusal(409, "NOT_EDITABLE", () -> route().edit(id, edit(claimOnly.get("revision"), hyper(List.of(BERA))
                .put("claimDeadline", latest.plus(Duration.ofDays(9)).toString())
                .put("equipmentExpiry", later.toString())), session.admin));
        assertEquals("ENDED", entry(route().list(session.admin), "runs", run.get("id")).get("phase"));
    }

    @Test
    public void cancellingIsForRunsNotStartedAndEndingForActiveOnes() throws Exception {
        Map<String, Object> scheduled = created(hyper(List.of(BERA)));
        Map<String, Object> other = created(hyper(List.of(KRONOS)));

        assertEquals(scheduled.get("id"), refusal(409, "NOT_ACTIVE", () -> route().end(id(scheduled),
                revision(scheduled.get("revision")), session.admin)).get("runId"));
        Map<String, Object> answer = route().cancel(id(scheduled), revision(scheduled.get("revision")),
                session.admin);
        Map<String, Object> cancelled = run(answer);
        assertTrue(answer.get("message").toString().contains("Winter burning"));
        assertEquals("CANCELLED", cancelled.get("phase"));
        assertEquals(NOW.toString(), cancelled.get("cancelledAt"));
        assertNull(cancelled.get("endedEarlyAt"));

        clock = DURING;
        assertEquals(other.get("id"), refusal(409, "NOT_CANCELLABLE", () -> route().cancel(id(other),
                revision(other.get("revision")), session.admin)).get("runId"));
        Map<String, Object> ended = run(route().end(id(other), revision(other.get("revision")), session.admin));
        assertEquals("CLAIM_ONLY", ended.get("phase"));
        assertEquals(DURING.toString(), ended.get("endedEarlyAt"));
        assertNull(ended.get("cancelledAt"));
        assertEquals(DURING, stored(other.get("id")).endedEarlyAt());
    }

    @Test
    public void aCloneIsANewRunWithoutTheOriginalsParticipantsOrClaims() throws Exception {
        Map<String, Object> original = created(hyper(List.of(BERA)));
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + original.get("id") + ", " + USER + ", 'HYPER_MAX', " + CHARACTER + ", " + BERA + ", 200, "
                + DURING.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + DURING.toEpochMilli() + ")");
        db.sql("INSERT INTO " + BurningEventStore.CLAIMS_TABLE + " (run_id, user_id, track, claim_key, character_id, "
                + "world_id, state, created_at_ms) VALUES (" + original.get("id") + ", " + USER + ", 'HYPER_MAX', "
                + "'level:220', " + CHARACTER + ", " + BERA + ", 'APPLIED', " + DURING.toEpochMilli() + ")");
        clock = END.plus(Duration.ofDays(1));
        Map<String, Object> before = entry(route().list(session.admin), "runs", original.get("id"));
        assertEquals(Map.of("HYPER_MAX", 1, "BEYOND", 0), before.get("participants"));

        Instant start = END.plus(Duration.ofDays(2));
        Map<String, Object> answer = route().create(draft("Winter burning (copy)", List.of(BERA),
                List.of(Track.HYPER_MAX, Track.BEYOND), start, start.plus(Duration.ofDays(14)),
                start.plus(Duration.ofDays(14)), start.plus(Duration.ofDays(14))).toString(), session.admin);

        Map<String, Object> clone = run(answer);
        assertNotEquals(original.get("id"), clone.get("id"));
        assertEquals(Map.of("HYPER_MAX", 0, "BEYOND", 0), clone.get("participants"));
        assertEquals("SCHEDULED", clone.get("phase"));
        assertEquals(before, entry(answer, "runs", original.get("id")));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE + " WHERE run_id = "
                + clone.get("id")));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE + " WHERE run_id = "
                + original.get("id")));
    }

    @Test
    public void aTestServerSharingTheLiveDatabaseListsButNeverWrites() throws Exception {
        Map<String, Object> run = created(hyper(List.of(BERA)));
        testServer = true;
        long id = id(run);
        String revision = revision(run.get("revision"));

        assertEquals(1, runs(route().list(session.admin)).size());
        for (ThrowingRunnable write : List.<ThrowingRunnable>of(
                () -> created(hyper(List.of(KRONOS))),
                () -> route().edit(id, edit(run.get("revision"), hyper(List.of(KRONOS))), session.admin),
                () -> route().cancel(id, revision, session.admin),
                () -> route().end(id, revision, session.admin))) {
            refusal(403, "READ_ONLY_TEST_SERVER", write);
        }
        assertEquals(1, runRows());
        assertEquals(stored(run.get("id")).revision(), ((Number) run.get("revision")).longValue());
    }

    private MockHttpResponse send(SynchronousDispatcher dispatcher, MockHttpRequest request, String body) {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON_TYPE).content(body.getBytes(StandardCharsets.UTF_8));
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request.header(ApiConstants.TOKEN_HEADER, session.admin), response);
        return response;
    }

    @Test
    public void theRoutesAnswerThroughTheDispatcherAsJson() throws Exception {
        SynchronousDispatcher dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(route());

        MockHttpResponse made = send(dispatcher, MockHttpRequest.post("/admin/event-runs"),
                hyper(List.of(BERA)).toString());
        assertEquals(made.getContentAsString(), 200, made.getStatus());
        JSONObject run = new JSONObject(made.getContentAsString()).getJSONObject("run");
        assertEquals(START.toString(), run.getString("start"));
        assertTrue(run.isNull("endedEarlyAt"));
        long id = run.getLong("id");

        MockHttpResponse list = send(dispatcher, MockHttpRequest.get("/admin/event-runs"), null);
        assertEquals(200, list.getStatus());
        assertEquals(1, new JSONObject(list.getContentAsString()).getJSONArray("runs").length());

        MockHttpResponse stale = send(dispatcher, MockHttpRequest.post("/admin/event-runs/" + id + "/cancel"),
                revision(run.getLong("revision") + 1));
        assertEquals(409, stale.getStatus());
        JSONObject refusal = new JSONObject(stale.getContentAsString());
        assertEquals("STALE_REVISION", refusal.getString("code"));
        assertEquals(id, refusal.getLong("runId"));

        MockHttpResponse edited = send(dispatcher, MockHttpRequest.put("/admin/event-runs/" + id),
                edit(run.getLong("revision"), hyper(List.of(BERA, KRONOS))));
        assertEquals(edited.getContentAsString(), 200, edited.getStatus());
        MockHttpResponse cancelled = send(dispatcher, MockHttpRequest.post("/admin/event-runs/" + id + "/cancel"),
                revision(new JSONObject(edited.getContentAsString()).getJSONObject("run").getLong("revision")));
        assertEquals("CANCELLED", new JSONObject(cancelled.getContentAsString()).getJSONObject("run")
                .getString("phase"));
        MockHttpResponse end = send(dispatcher, MockHttpRequest.post("/admin/event-runs/" + id + "/end"),
                revision(0));
        assertEquals(409, end.getStatus());
    }

    @Test
    public void theOldGiftActionStillWorksAndIsNoRun() throws Exception {
        AdminRoute admin = new AdminRoute();
        Map<String, Object> gift = admin.scheduleEvent(Map.of("name", "Gift from the route test", "at",
                "2030-01-01T18:00", "burnType", "hyper", "amount", 1), session.admin);
        Object giftId = null;
        try {
            assertTrue(gift.get("message").toString().startsWith("Scheduled"));
            @SuppressWarnings("unchecked")
            Map<String, Object> row = ((List<Map<String, Object>>) admin.events(session.admin).get("events")).stream()
                    .filter(e -> "Gift from the route test".equals(e.get("name"))).findFirst().orElseThrow();
            giftId = row.get("id");
            assertEquals(ServerEvents.SCHEDULED, row.get("status"));
            assertEquals(List.of(), runs(route().list(session.admin)));
            assertEquals("Event cancelled.", admin.cancelEvent(((Number) giftId).intValue(), session.admin)
                    .get("message"));
        } finally {
            if (giftId != null) {
                db.sql("DELETE FROM server_events WHERE id = " + giftId);
            }
        }
        assertEquals(0, runRows());
    }
}
