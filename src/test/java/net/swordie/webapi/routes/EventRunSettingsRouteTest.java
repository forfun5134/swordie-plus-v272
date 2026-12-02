package net.swordie.webapi.routes;

import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.client.character.BurningRewards;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.events.BurningEventClaims;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSetting.Kind;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * The per-run settings of the launcher's burning event runs through the admin API: the listing of an event's settings,
 * dialogue, summon table and rewards, a save in one call, and every refusal coded with the setting it is about. The
 * routes run in this JVM on the disposable database. Fixture: Bera open and running, the test rule profile.
 */
public class EventRunSettingsRouteTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final String ADMIN = "admin";
    private static final String DOOR_HP = "tera.wave.door_hp";
    private static final String BONUS = "hyper.bonus_levels";
    private static final String GONE_KEY = "hyper.window_record";
    private static final String MOMENT = "13:remind";
    private static final String SWITCH = "hyper.test_switch";
    private static final String CHOICE = "hyper.test_choice";

    private Session session;
    private BurningEventService service;
    private boolean testServer;
    /** the tracks a launcher at contract 1 doesn't know, standing in for a track newer than it */
    private final Set<Track> newerThanContract1 = EnumSet.noneOf(Track.class);

    @Before
    public void runningServer() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + RunOverrideStore.TABLE);
        db.migrate(RunOverrideStore.MIGRATION);
        clearRuns();
        File worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"));
        session = Session.open(db, BERA);
        install(db, worlds, db::open);
        service = new BurningEventService(BurningEventTestProfile.write(folder.getRoot().toPath()), RunWorlds.SERVER);
    }

    @After
    public void dropTestEntries() {
        EventSettings.clearTestEntries();
    }

    /** A switch and a choice of the Hyper event, in the catalogue and the profile as a preset's keys will be. */
    private void withNewKinds() throws Exception {
        Set<RunPhase> scheduled = Set.of(RunPhase.SCHEDULED);
        EventSettings.addForTest(
                new EventSetting(SWITCH, Track.HYPER_MAX, "Levelling", Kind.SWITCH, "A test switch", "", "", 0, 0, null,
                        scheduled, ""),
                new EventSetting(CHOICE, Track.HYPER_MAX, "Levelling", Kind.CHOICE, "A test choice", "", "", 0, 0, null,
                        scheduled, "", List.of("a", "b", "c")));
        Path rules = folder.getRoot().toPath().resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        Files.writeString(rules, Files.readString(rules) + SWITCH + "\ton\tRESOLVED\tH-00\n" + CHOICE
                + "\ta\tRESOLVED\tH-00\n", StandardCharsets.UTF_8);
        service = new BurningEventService(BurningEventData.read(folder.getRoot().toPath(), BurningEventData.PROFILE_ID),
                RunWorlds.SERVER);
    }

    private static void assertBadField(String field, ThrowingRunnable call) {
        Response response = refused(call);
        Map<String, Object> body = body(response);
        assertEquals(body.toString(), 400, response.getStatus());
        assertEquals(body.toString(), field, body.get("field"));
    }

    @After
    public void restore() throws Exception {
        session.close();
        clearRuns();
        clearWorldRegistry(db);
        clearWorldSettings(db);
    }

    private void clearRuns() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE);
    }

    private EventRunSettingsRoute settingsRoute() {
        return new EventRunSettingsRoute() {
            @Override
            protected boolean sharesLiveDatabase() {
                return testServer;
            }

            @Override
            protected BurningEventService events() {
                return service;
            }

            @Override
            protected Instant now() {
                return NOW;
            }

            @Override
            protected boolean shows(Track track, int contract) {
                return contract >= 2 || !newerThanContract1.contains(track);
            }
        };
    }

    private EventRunsRoute runsRoute() {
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
                return NOW;
            }

            @Override
            protected boolean shows(Track track, int contract) {
                return contract >= 2 || !newerThanContract1.contains(track);
            }
        };
    }

    private BurningEventRun run(Set<Track> tracks) throws Exception {
        return service.schedule(RunDraft.of("Winter burning", Set.of(BERA), tracks, START, END,
                BurningEventData.PROFILE_ID), NOW, ADMIN);
    }

    private BurningEventRun tera() throws Exception {
        return run(Set.of(Track.HYPER_MAX, Track.TERA_BLINK));
    }

    private long revision(BurningEventRun run) {
        return service.run(run.id()).orElseThrow().revision();
    }

    private static JSONObject json(Map<String, Object> answer) {
        return new JSONObject(answer);
    }

    private static JSONObject event(JSONObject answer, Track track) {
        JSONArray events = answer.getJSONArray("events");
        for (int i = 0; i < events.length(); i++) {
            if (events.getJSONObject(i).getString("track").equals(track.name())) {
                return events.getJSONObject(i);
            }
        }
        throw new AssertionError("no " + track + " in " + events);
    }

    private static JSONObject setting(JSONObject event, String key) {
        JSONArray settings = event.getJSONArray("settings");
        for (int i = 0; i < settings.length(); i++) {
            if (settings.getJSONObject(i).getString("key").equals(key)) {
                return settings.getJSONObject(i);
            }
        }
        throw new AssertionError("no " + key + " in " + settings);
    }

    private static JSONObject moment(JSONObject tera, String mission, String moment) {
        JSONArray missions = tera.getJSONArray("dialogue");
        for (int i = 0; i < missions.length(); i++) {
            if (missions.getJSONObject(i).getInt("mission") == Integer.parseInt(mission)) {
                JSONArray moments = missions.getJSONObject(i).getJSONArray("moments");
                for (int j = 0; j < moments.length(); j++) {
                    if (moments.getJSONObject(j).getString("moment").equals(moment)) {
                        return moments.getJSONObject(j);
                    }
                }
            }
        }
        throw new AssertionError("no " + mission + ":" + moment);
    }

    private static JSONObject rule(String key, String value) {
        return new JSONObject().put("scope", "RULE").put("key", key).put("value", value);
    }

    private static String save(long revision, Track event, JSONObject... changes) {
        return new JSONObject().put("expectedRevision", revision).put("event", event.name())
                .put("changes", new JSONArray(changes)).toString();
    }

    private static Map<String, Object> refusal(int status, String code, ThrowingRunnable call) {
        Response response = refused(call);
        Map<String, Object> body = body(response);
        assertEquals(body.toString(), status, response.getStatus());
        assertEquals(body.toString(), code, body.get("code"));
        assertTrue(body.toString(), body.get("err_msg") instanceof String);
        return body;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> runRows(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("runs");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> firstSetting(Map<String, Object> answer) {
        Map<String, Object> event = ((List<Map<String, Object>>) answer.get("events")).get(0);
        return ((List<Map<String, Object>>) event.get("settings")).get(0);
    }

    private long rows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE);
    }

    @Test
    public void theSettingsListOnlyTheRunsEvents() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.BEYOND));

        Map<String, Object> raw = settingsRoute().settings(run.id(), session.admin);
        JSONObject answer = json(raw);

        assertEquals(Set.of("version", "runId", "revision", "phase", "editable", "events", "ignored"), raw.keySet());
        assertEquals(Set.of("key", "group", "kind", "label", "help", "unit", "min", "max", "pairKey", "default",
                "value", "changed", "editable", "gmsHint"), firstSetting(raw).keySet());
        assertEquals(EventRunSettingsRoute.VERSION, answer.getInt("version"));
        assertEquals(run.id(), answer.getLong("runId"));
        assertEquals(revision(run), answer.getLong("revision"));
        assertEquals("SCHEDULED", answer.getString("phase"));
        assertTrue(answer.getBoolean("editable"));
        assertEquals(0, answer.getJSONArray("ignored").length());
        assertEquals(2, answer.getJSONArray("events").length());

        JSONObject hyper = event(answer, Track.HYPER_MAX);
        assertEquals(Set.of("track", "settings", "rewards"), hyper.keySet());
        JSONObject bonus = setting(hyper, BONUS);
        assertEquals("WHOLE", bonus.getString("kind"));
        assertEquals("4", bonus.getString("default"));
        assertEquals("4", bonus.getString("value"));
        assertFalse(bonus.getBoolean("changed"));
        assertTrue(bonus.getBoolean("editable"));
        assertEquals(0, bonus.getInt("min"));
        assertEquals(10, bonus.getInt("max"));
        for (int i = 0; i < hyper.getJSONArray("settings").length(); i++) {
            String key = hyper.getJSONArray("settings").getJSONObject(i).getString("key");
            // the burn limit is the leveling burns' shared rule, shown under Hyper
            assertTrue(key, key.startsWith("hyper.") || key.equals(EventSettings.LIMIT_SCOPE)
                    || key.equals(EventSettings.MAX_CHARACTERS));
        }
        JSONObject beyond = event(answer, Track.BEYOND);
        assertEquals(Set.of("track", "settings", "rewards"), beyond.keySet());
        assertTrue(beyond.getJSONArray("rewards").length() > 0);
        assertEquals(1, hyper.getJSONArray("rewards").length());
        JSONObject reward = hyper.getJSONArray("rewards").getJSONObject(0);
        assertEquals("220", reward.getString("step"));
        JSONObject item = reward.getJSONArray("items").getJSONObject(0);
        assertEquals(2439178, item.getInt("item"));
        assertEquals(1, item.getInt("quantity"));
        assertEquals("PERMANENT", item.getString("expiry"));
    }

    @Test
    public void aTeraBlinkRunAlsoListsItsDialogueAndSummons() throws Exception {
        BurningEventRun run = tera();

        JSONObject tera = event(json(settingsRoute().settings(run.id(), session.admin)), Track.TERA_BLINK);

        assertEquals(Set.of("track", "settings", "dialogue", "summons"), tera.keySet());
        JSONObject door = setting(tera, DOOR_HP);
        assertEquals("v272's door", "70000000", door.getString("default"));
        assertEquals("the default is the game's own", "", door.getString("gmsHint"));
        assertEquals("Monsters", door.getString("group"));
        JSONObject remind = moment(tera, "13", "remind");
        assertFalse(remind.getBoolean("yesNo"));
        assertFalse(remind.getBoolean("changed"));
        assertEquals(remind.getJSONArray("default").toString(), remind.getJSONArray("lines").toString());
        assertTrue(moment(tera, "13", "guide_ask").getBoolean("yesNo"));
        JSONObject summons = tera.getJSONObject("summons");
        assertFalse(summons.getBoolean("changed"));
        assertEquals("v272's wave monsters", 80, summons.getJSONArray("default").getJSONObject(0).getInt("level"));
        assertEquals(12500, summons.getJSONArray("default").getJSONObject(0).getInt("hp"));
        assertEquals(summons.getJSONArray("default").toString(), summons.getJSONArray("rows").toString());
    }

    @Test
    public void aSavedChangeComesBackChanged() throws Exception {
        BurningEventRun run = tera();
        JSONArray table = new JSONArray().put(new JSONObject().put("level", 1).put("hp", 5).put("exp", 7))
                .put(new JSONObject().put("level", 200).put("hp", 9).put("exp", 70));
        JSONObject lines = new JSONObject().put("scope", "DIALOGUE").put("key", MOMENT)
                .put("value", new JSONArray().put("Hand it in later."));

        JSONObject answer = json(settingsRoute().save(run.id(), save(revision(run), Track.TERA_BLINK,
                rule(DOOR_HP, "25"), lines, new JSONObject().put("scope", "SUMMONS").put("key", "table")
                        .put("value", table)), session.admin));

        assertTrue(answer.getString("message"), answer.getString("message").contains("Winter burning"));
        assertEquals(revision(run), answer.getLong("revision"));
        JSONObject tera = event(answer, Track.TERA_BLINK);
        JSONObject door = setting(tera, DOOR_HP);
        assertEquals("25", door.getString("value"));
        assertEquals("70000000", door.getString("default"));
        assertTrue(door.getBoolean("changed"));
        JSONObject remind = moment(tera, "13", "remind");
        assertTrue(remind.getBoolean("changed"));
        assertEquals("Hand it in later.", remind.getJSONArray("lines").getString(0));
        assertNotEquals(remind.getJSONArray("lines").toString(), remind.getJSONArray("default").toString());
        JSONObject summons = tera.getJSONObject("summons");
        assertTrue(summons.getBoolean("changed"));
        assertEquals(200, summons.getJSONArray("rows").getJSONObject(1).getInt("level"));
        assertEquals(3, rows());

        JSONObject back = json(settingsRoute().save(run.id(), save(revision(run), Track.TERA_BLINK,
                new JSONObject().put("scope", "RULE").put("key", DOOR_HP).put("reset", true),
                new JSONObject().put("scope", "DIALOGUE").put("key", MOMENT).put("reset", true)), session.admin));

        assertFalse(setting(event(back, Track.TERA_BLINK), DOOR_HP).getBoolean("changed"));
        assertFalse(moment(event(back, Track.TERA_BLINK), "13", "remind").getBoolean("changed"));
        assertEquals(1, rows());
    }

    @Test
    public void aBadValueIs400WithItsKey() throws Exception {
        BurningEventRun run = tera();
        long revision = revision(run);

        Map<String, Object> invalid = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(),
                save(revision, Track.TERA_BLINK, rule(DOOR_HP, "lots")), session.admin));
        assertEquals(DOOR_HP, invalid.get("key"));
        Map<String, Object> unknown = refusal(400, "UNKNOWN_SETTING", () -> settingsRoute().save(run.id(),
                save(revision, Track.TERA_BLINK, rule("tera.not_a_setting", "1")), session.admin));
        assertEquals("tera.not_a_setting", unknown.get("key"));
        refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(), save(revision, Track.TERA_BLINK,
                new JSONObject().put("scope", "RULE").put("key", DOOR_HP).put("value", "5").put("reset", true)),
                session.admin));
        assertEquals(0, rows());
    }

    @Test
    public void aStaleRevisionIs409() throws Exception {
        BurningEventRun run = tera();
        long revision = revision(run);
        settingsRoute().save(run.id(), save(revision, Track.TERA_BLINK, rule(DOOR_HP, "25")), session.admin);

        Map<String, Object> stale = refusal(409, "STALE_REVISION", () -> settingsRoute().save(run.id(),
                save(revision, Track.TERA_BLINK, rule(DOOR_HP, "30")), session.admin));

        assertEquals(run.id(), ((Number) stale.get("runId")).longValue());
        assertEquals(revision, ((Number) stale.get("expectedRevision")).longValue());
        assertEquals("25", setting(event(json(settingsRoute().settings(run.id(), session.admin)),
                Track.TERA_BLINK), DOOR_HP).getString("value"));
    }

    @Test
    public void aRunThatIsOverOrMissingIsRefused() throws Exception {
        BurningEventRun run = tera();
        runsRoute().cancel(run.id(), new JSONObject().put("expectedRevision", revision(run)).toString(),
                session.admin);

        refusal(409, "NOT_EDITABLE", () -> settingsRoute().save(run.id(), save(revision(run), Track.TERA_BLINK,
                rule(DOOR_HP, "25")), session.admin));
        assertFalse(json(settingsRoute().settings(run.id(), session.admin)).getBoolean("editable"));
        refusal(404, "NOT_FOUND", () -> settingsRoute().settings(9999, session.admin));
        refusal(404, "NOT_FOUND", () -> settingsRoute().save(9999, save(0, Track.TERA_BLINK), session.admin));
    }

    @Test
    public void aReadOnlyTestServerRefusesTheSaveAndStillLists() throws Exception {
        BurningEventRun run = tera();
        testServer = true;

        JSONObject answer = json(settingsRoute().settings(run.id(), session.admin));

        assertFalse(answer.getBoolean("editable"));
        assertFalse(setting(event(answer, Track.TERA_BLINK), DOOR_HP).getBoolean("editable"));
        refusal(403, "READ_ONLY_TEST_SERVER", () -> settingsRoute().save(run.id(),
                save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "25")), session.admin));
        assertEquals(0, rows());
    }

    @Test
    public void aNonAdminIsRefused() throws Exception {
        BurningEventRun run = tera();
        for (String token : new String[]{"not-a-token", session.player}) {
            assertThrows(ForbiddenException.class, () -> settingsRoute().settings(run.id(), token));
            assertThrows(ForbiddenException.class, () -> settingsRoute().save(run.id(),
                    save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "25")), token));
        }
        assertEquals(0, rows());
    }

    @Test
    public void anIgnoredRowIsListedAndCanBeRemoved() throws Exception {
        BurningEventRun run = tera();
        try (Connection con = db.open()) {
            RunOverrideStore.put(con, run.id(), Scope.RULE, GONE_KEY, "1", ADMIN, NOW);
        }
        service.reconcile(NOW);

        JSONObject before = json(settingsRoute().settings(run.id(), session.admin));

        assertEquals(1, before.getJSONArray("ignored").length());
        assertEquals("RULE", before.getJSONArray("ignored").getJSONObject(0).getString("scope"));
        assertEquals(GONE_KEY, before.getJSONArray("ignored").getJSONObject(0).getString("key"));
        assertEquals("A setting that no longer exists",
                before.getJSONArray("ignored").getJSONObject(0).getString("label"));

        JSONObject after = json(settingsRoute().save(run.id(), save(revision(run), Track.HYPER_MAX,
                new JSONObject().put("scope", "RULE").put("key", GONE_KEY).put("remove", true)), session.admin));

        assertEquals(0, after.getJSONArray("ignored").length());
        assertEquals(0, rows());
    }

    private void rejected(long runId, int status, String body) throws Exception {
        Response response = refused(() -> settingsRoute().save(runId, body, session.admin));
        assertEquals(body, status, response.getStatus());
        assertEquals(0, rows());
    }

    @Test
    public void malformedBodiesAreRefusedAndWriteNothing() throws Exception {
        BurningEventRun run = tera();
        long revision = revision(run);
        String change = new JSONObject().put("scope", "RULE").put("key", DOOR_HP).put("value", "25").toString();
        rejected(run.id(), 400, "this is not json");
        rejected(run.id(), 400, new JSONObject().put("event", "TERA_BLINK").put("changes", new JSONArray()).toString());
        rejected(run.id(), 400, new JSONObject().put("expectedRevision", revision).put("event", "NO_SUCH_EVENT")
                .put("changes", new JSONArray()).toString());
        rejected(run.id(), 400, new JSONObject().put("expectedRevision", revision).put("event", "TERA_BLINK")
                .put("changes", new JSONArray().put(new JSONObject().put("scope", "NOWHERE").put("key", DOOR_HP)
                        .put("value", "25"))).toString());
        rejected(run.id(), 400, new JSONObject().put("expectedRevision", revision).put("event", "TERA_BLINK")
                .put("changes", change).toString());
    }

    @Test
    public void oversizedSavesAreRefusedAndWriteNothing() throws Exception {
        BurningEventRun run = tera();
        long revision = revision(run);
        JSONObject[] many = new JSONObject[EventRunSettingsRoute.MAX_CHANGES + 1];
        Arrays.fill(many, rule(DOOR_HP, "25"));

        rejected(run.id(), 400, save(revision, Track.TERA_BLINK, many));
        rejected(run.id(), 400, save(revision, Track.TERA_BLINK,
                rule(DOOR_HP, "2".repeat(EventRunSettingsRoute.MAX_RULE_VALUE + 1))));
        rejected(run.id(), 400, new JSONObject(save(revision, Track.TERA_BLINK, rule(DOOR_HP, "25")))
                .put("padding", "x".repeat(EventRunSettingsRoute.MAX_BODY_CHARS)).toString());
        assertEquals(revision, revision(run));
    }

    @Test
    public void aNumberIsStoredAndEchoedInItsPlainForm() throws Exception {
        BurningEventRun run = tera();

        Map<String, Object> saved = settingsRoute().save(run.id(),
                save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, " 0025 ")), session.admin);

        assertEquals("25", setting(event(json(saved), Track.TERA_BLINK), DOOR_HP).getString("value"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE + " WHERE item_key = '" + DOOR_HP
                + "' AND value = '25'"));
    }

    @Test
    public void aRemoveWithNoStoredRowChangesNothing() throws Exception {
        BurningEventRun run = tera();
        long revision = revision(run);

        JSONObject answer = json(settingsRoute().save(run.id(), save(revision, Track.TERA_BLINK,
                new JSONObject().put("scope", "RULE").put("key", DOOR_HP).put("remove", true)), session.admin));

        assertFalse(setting(event(answer, Track.TERA_BLINK), DOOR_HP).getBoolean("changed"));
        assertEquals(revision, revision(run));
        assertEquals(0, rows());
    }

    @Test
    public void aNonNumericRunNumberIsNotARoute() throws Exception {
        SynchronousDispatcher dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(settingsRoute());

        assertEquals(404, send(dispatcher, MockHttpRequest.get("/admin/event-runs/abc/settings"), null).getStatus());
        assertEquals(404, send(dispatcher, MockHttpRequest.put("/admin/event-runs/abc/settings"),
                save(0, Track.TERA_BLINK, rule(DOOR_HP, "25"))).getStatus());
        assertEquals(0, rows());
    }

    @Test
    public void theRunListCountsChangedSettings() throws Exception {
        BurningEventRun run = tera();
        settingsRoute().save(run.id(), save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "25")), session.admin);

        assertEquals(1, runRows(runsRoute().list(session.admin)).get(0).get("changedSettings"));
    }

    @Test
    public void aCreateCanStartFromAnotherRunsSettings() throws Exception {
        BurningEventRun first = tera();
        settingsRoute().save(first.id(), save(revision(first), Track.TERA_BLINK, rule(DOOR_HP, "25")),
                session.admin);
        try (Connection con = db.open()) {
            RunOverrideStore.put(con, first.id(), Scope.RULE, BONUS, "99", ADMIN, NOW);
        }
        service.reconcile(NOW);
        JSONObject draft = new JSONObject().put("name", "Copy").put("profileId", BurningEventData.PROFILE_ID)
                .put("worlds", new JSONArray(List.of(BERA))).put("tracks", new JSONArray(List.of("HYPER_MAX",
                        "TERA_BLINK"))).put("start", START.plus(Duration.ofDays(30)).toString())
                .put("end", END.plus(Duration.ofDays(30)).toString())
                .put("claimDeadline", END.plus(Duration.ofDays(30)).toString())
                .put("equipmentExpiry", END.plus(Duration.ofDays(30)).toString())
                .put("settingsFrom", first.id());

        Map<String, Object> answer = runsRoute().create(draft.toString(), session.admin);

        String message = answer.get("message").toString();
        assertTrue(message, message.contains("Extra levels per level up"));
        assertFalse(message, message.contains(DOOR_HP));
        long copy = ((Number) ((Map<?, ?>) answer.get("run")).get("id")).longValue();
        assertEquals("25", setting(event(json(settingsRoute().settings(copy, session.admin)), Track.TERA_BLINK),
                DOOR_HP).getString("value"));
        assertEquals(1, ((Map<?, ?>) answer.get("run")).get("changedSettings"));

        Instant later = START.plus(Duration.ofDays(90));
        draft.put("settingsFrom", 9999).put("start", later.toString()).put("end", later.plus(Duration.ofDays(7))
                .toString()).put("claimDeadline", later.plus(Duration.ofDays(7)).toString()).put("equipmentExpiry",
                later.plus(Duration.ofDays(7)).toString());
        refusal(404, "NOT_FOUND", () -> runsRoute().create(draft.toString(), session.admin));
    }

    @Test
    public void capabilitiesAdvertiseEventSettings() {
        AtomicBoolean shared = new AtomicBoolean(false);
        assertEquals(EventRunSettingsRoute.VERSION, SettingsRouteFixture.settings(shared, db::open)
                .capabilities(session.admin).get("eventSettings"));
        shared.set(true);
        assertEquals(EventRunSettingsRoute.VERSION, SettingsRouteFixture.settings(shared, db::open)
                .capabilities(session.admin).get("eventSettings"));
    }

    @Test
    public void contract1HidesNewKinds() throws Exception {
        withNewKinds();
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));

        JSONObject one = json(settingsRoute().settings(run.id(), session.admin));
        JSONObject two = json(settingsRoute().settings(run.id(), session.admin, 2));

        assertEquals(1, one.getInt("version"));
        assertEquals(2, two.getInt("version"));
        for (String key : List.of(SWITCH, CHOICE, EventSettings.LIMIT_SCOPE)) {
            assertThrows(AssertionError.class, () -> setting(event(one, Track.HYPER_MAX), key));
        }
        assertEquals(event(one, Track.HYPER_MAX).getJSONArray("settings").length() + 3,
                event(two, Track.HYPER_MAX).getJSONArray("settings").length());
        JSONObject sw = setting(event(two, Track.HYPER_MAX), SWITCH);
        assertEquals("SWITCH", sw.getString("kind"));
        assertEquals("on", sw.getString("value"));
        JSONObject choice = setting(event(two, Track.HYPER_MAX), CHOICE);
        assertEquals("CHOICE", choice.getString("kind"));
        assertEquals(List.of("a", "b", "c"), choice.getJSONArray("choices").toList());
        assertFalse(setting(event(two, Track.HYPER_MAX), BONUS).has("choices"));
        assertBadField("contract", () -> settingsRoute().settings(run.id(), session.admin, 5));
    }

    @Test
    public void contract1SaveKeepsSwitchOverride() throws Exception {
        withNewKinds();
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        settingsRoute().save(run.id(), save(revision(run), Track.HYPER_MAX, rule(SWITCH, "off")), session.admin, 2);

        JSONObject after = json(settingsRoute().save(run.id(), save(revision(run), Track.HYPER_MAX,
                rule(BONUS, "6")), session.admin));

        assertEquals(1, after.getInt("version"));
        assertEquals(2, rows());
        JSONObject back = json(settingsRoute().settings(run.id(), session.admin, 2));
        assertEquals("off", setting(event(back, Track.HYPER_MAX), SWITCH).getString("value"));
        assertTrue(setting(event(back, Track.HYPER_MAX), SWITCH).getBoolean("changed"));
        Map<String, Object> hidden = refusal(400, "UNKNOWN_SETTING", () -> settingsRoute().save(run.id(),
                save(revision(run), Track.HYPER_MAX, rule(SWITCH, "on")), session.admin));
        assertEquals(SWITCH, hidden.get("key"));
        assertEquals(2, rows());
    }

    @Test
    public void choiceOutsideListRefusedWithKey() throws Exception {
        withNewKinds();
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        long revision = revision(run);

        Map<String, Object> choice = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(),
                save(revision, Track.HYPER_MAX, rule(CHOICE, "d")), session.admin, 2));
        assertEquals(CHOICE, choice.get("key"));
        Map<String, Object> sw = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(),
                save(revision, Track.HYPER_MAX, rule(SWITCH, "maybe")), session.admin, 2));
        assertEquals(SWITCH, sw.get("key"));
        assertEquals(0, rows());
        JSONObject ok = json(settingsRoute().save(run.id(), save(revision, Track.HYPER_MAX, rule(CHOICE, "c"),
                rule(SWITCH, "off")), session.admin, 2));
        assertEquals("c", setting(event(ok, Track.HYPER_MAX), CHOICE).getString("value"));
        assertEquals(2, rows());
    }

    private static JSONObject draftBody(Set<String> tracks) {
        return new JSONObject().put("name", "Renamed").put("profileId", BurningEventData.PROFILE_ID)
                .put("worlds", new JSONArray(List.of(BERA))).put("tracks", new JSONArray(tracks))
                .put("start", START.toString()).put("end", END.toString()).put("claimDeadline", END.toString())
                .put("equipmentExpiry", END.toString());
    }

    @Test
    public void editWithoutContractKeepsUnknownTrack() throws Exception {
        newerThanContract1.add(Track.TERA_BLINK);
        BurningEventRun run = tera();
        JSONObject edit = draftBody(Set.of("HYPER_MAX")).put("expectedRevision", revision(run));

        Map<String, Object> answer = runsRoute().edit(run.id(), edit.toString(), session.admin);

        assertEquals("Renamed", service.run(run.id()).orElseThrow().config().name());
        assertEquals(Set.of(Track.HYPER_MAX, Track.TERA_BLINK), service.run(run.id()).orElseThrow().config().tracks());
        assertEquals(List.of("HYPER_MAX"), json(answer).getJSONObject("run").getJSONArray("tracks").toList());

        assertBadField("contract", () -> runsRoute().edit(run.id(),
                edit.put("expectedRevision", revision(run)).put("contract", 5).toString(), session.admin));
        edit.put("expectedRevision", revision(run)).put("contract", 2);
        runsRoute().edit(run.id(), edit.toString(), session.admin);
        assertEquals(Set.of(Track.HYPER_MAX), service.run(run.id()).orElseThrow().config().tracks());
    }

    @Test
    public void anIgnoredNewKindRowIsListedOnlyAtContract2() throws Exception {
        withNewKinds();
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        try (Connection con = db.open()) {
            RunOverrideStore.put(con, run.id(), Scope.RULE, SWITCH, "maybe", ADMIN, NOW);
        }
        service.reconcile(NOW);

        assertEquals(0, json(settingsRoute().settings(run.id(), session.admin)).getJSONArray("ignored").length());
        JSONArray two = json(settingsRoute().settings(run.id(), session.admin, 2)).getJSONArray("ignored");
        assertEquals(1, two.length());
        assertEquals(SWITCH, two.getJSONObject(0).getString("key"));
    }

    @Test
    public void cancelAndEndAnswerAtTheContractAsked() throws Exception {
        newerThanContract1.add(Track.TERA_BLINK);
        BurningEventRun first = tera();
        BurningEventRun second = service.schedule(RunDraft.of("Later", Set.of(BERA),
                Set.of(Track.HYPER_MAX, Track.TERA_BLINK), START.plus(Duration.ofDays(60)),
                END.plus(Duration.ofDays(60)), BurningEventData.PROFILE_ID), NOW, ADMIN);
        String firstBody = new JSONObject().put("expectedRevision", revision(first)).toString();

        Map<String, Object> one = runsRoute().cancel(first.id(), firstBody, session.admin);
        assertEquals(List.of("HYPER_MAX"), json(one).getJSONObject("run").getJSONArray("tracks").toList());
        Map<String, Object> two = runsRoute().cancel(second.id(), new JSONObject()
                .put("expectedRevision", revision(second)).put("contract", 2).toString(), session.admin);
        assertEquals(List.of("HYPER_MAX", "TERA_BLINK"),
                json(two).getJSONObject("run").getJSONArray("tracks").toList());
        assertBadField("contract", () -> runsRoute().end(second.id(), new JSONObject()
                .put("expectedRevision", revision(second)).put("contract", 5).toString(), session.admin));
    }

    @Test
    public void contract1CreateRefusesATrackItDoesNotKnow() throws Exception {
        newerThanContract1.add(Track.TERA_BLINK);
        JSONObject draft = draftBody(Set.of("HYPER_MAX", "TERA_BLINK"));

        assertBadField("tracks", () -> runsRoute().create(draft.toString(), session.admin));
        runsRoute().create(draft.put("contract", 2).toString(), session.admin);
    }

    private static final String WAVE_SIZE = "tera.wave.size";
    private static final String P2715 = "271.5";

    private static String fill(long revision, String preset) {
        return new JSONObject().put("expectedRevision", revision).put("preset", preset).toString();
    }

    @Test
    public void aContract2CreateCanStartFromAPreset() throws Exception {
        Map<String, Object> answer = runsRoute().create(draftBody(Set.of("HYPER_MAX", "TERA_BLINK"))
                .put("contract", 2).put("preset", P2715).toString(), session.admin);

        assertEquals(List.of(P2715, "v272", "v272-any-world"), json(answer).getJSONArray("presets").toList());
        long id = ((Number) ((Map<?, ?>) answer.get("run")).get("id")).longValue();
        JSONObject size = setting(event(json(settingsRoute().settings(id, session.admin, 2)), Track.TERA_BLINK),
                WAVE_SIZE);
        assertEquals("10", size.getString("value"));
        assertTrue(size.getBoolean("changed"));
        assertTrue(rows() > 0);
    }

    @Test
    public void aPresetNeedsContract2AndAKnownName() throws Exception {
        JSONObject draft = draftBody(Set.of("HYPER_MAX", "TERA_BLINK")).put("preset", P2715);
        assertBadField("preset", () -> runsRoute().create(draft.toString(), session.admin));

        Map<String, Object> unknown = refusal(400, "UNKNOWN_PRESET", () -> runsRoute().create(
                draft.put("contract", 2).put("preset", "270").toString(), session.admin));
        assertEquals("preset", unknown.get("key"));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));
        assertFalse("contract 1 lists no presets", json(runsRoute().list(session.admin)).has("presets"));
    }

    @Test
    public void aFillWritesThePresetIntoTheRunsSettings() throws Exception {
        BurningEventRun run = tera();
        settingsRoute().save(run.id(), save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "25")), session.admin);

        assertBadField("contract", () -> settingsRoute().fill(run.id(), fill(revision(run), P2715), session.admin,
                null));
        Map<String, Object> filled = settingsRoute().fill(run.id(), fill(revision(run), P2715), session.admin, 2);

        JSONObject tera = event(json(filled), Track.TERA_BLINK);
        assertEquals("10", setting(tera, WAVE_SIZE).getString("value"));
        assertEquals("the preset's door, not the edit", "40", setting(tera, DOOR_HP).getString("value"));
        assertTrue(filled.get("message").toString().contains(P2715));
        JSONObject door = null;
        for (Object o : json(filled).getJSONArray("changed")) {
            if (((JSONObject) o).getString("key").equals(DOOR_HP)) {
                door = (JSONObject) o;
            }
        }
        assertNotNull("the answer lists what the fill changed", door);
        assertEquals("25", door.getString("from"));
        assertEquals("40", door.getString("to"));
        assertTrue(filled.get("message").toString(), filled.get("message").toString().contains("Door HP"));
        refusal(400, "UNKNOWN_PRESET", () -> settingsRoute().fill(run.id(), fill(revision(run), "270"),
                session.admin, 2));
        refusal(409, "STALE_REVISION", () -> settingsRoute().fill(run.id(), fill(revision(run) - 1, P2715),
                session.admin, 2));
        testServer = true;
        refusal(403, "READ_ONLY_TEST_SERVER", () -> settingsRoute().fill(run.id(), fill(revision(run), P2715),
                session.admin, 2));
    }

    @Test
    public void theRoutesAnswerThroughTheDispatcher() throws Exception {
        BurningEventRun run = tera();
        SynchronousDispatcher dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(runsRoute());
        dispatcher.getRegistry().addSingletonResource(settingsRoute());
        String path = "/admin/event-runs/" + run.id() + "/settings";

        MockHttpResponse got = send(dispatcher, MockHttpRequest.get(path), null);
        assertEquals(got.getContentAsString(), 200, got.getStatus());
        assertEquals(run.id(), new JSONObject(got.getContentAsString()).getLong("runId"));

        MockHttpResponse saved = send(dispatcher, MockHttpRequest.put(path),
                save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "25")));
        assertEquals(saved.getContentAsString(), 200, saved.getStatus());
        assertTrue(new JSONObject(saved.getContentAsString()).has("message"));

        MockHttpResponse bad = send(dispatcher, MockHttpRequest.put(path),
                save(revision(run), Track.TERA_BLINK, rule(DOOR_HP, "lots")));
        assertEquals(400, bad.getStatus());
        assertEquals(DOOR_HP, new JSONObject(bad.getContentAsString()).getString("key"));

        MockHttpResponse list = send(dispatcher, MockHttpRequest.get("/admin/event-runs"), null);
        assertEquals(200, list.getStatus());
    }

    private static final String SLOT_ONE = "hyper:215:1";
    private static final String SLOT_TWO = "hyper:215:2";
    private static final String SYMBOL_SLOT = "hyper:200:1";
    private static final String GONE_SLOT = "hyper:215:9";
    private static final int EXPERIENCE_NODESTONE = 2631527;
    private static final int POTION = 2000005;
    private static final int SHOWN_COUNT = 5;
    private static final int HIDDEN_COUNT = 3;
    private static final int SWORD = 1302000;
    private static final int ARCANE_SYMBOL = 1712002;
    private static final int PAST_ANY_SYMBOL_LEVEL = 999;
    private static final int NO_SUCH_ITEM = 2_100_000_000;
    private static final int PET = 5000000;
    private static final int CONTRACT_3 = 3;
    private static final int CONTRACT_5 = 5;

    private static JSONObject reward(String key, int item, int count, int symbolLevel) {
        return new JSONObject().put("scope", "REWARD").put("key", key).put("value",
                new JSONObject().put("item", item).put("count", count).put("symbolLevel", symbolLevel));
    }

    private static JSONObject rewardReset(String key) {
        return new JSONObject().put("scope", "REWARD").put("key", key).put("reset", true);
    }

    private static JSONObject rewardEntry(JSONObject answer, Track track, String key) {
        JSONArray rewards = event(answer, track).getJSONArray("rewards");
        for (int i = 0; i < rewards.length(); i++) {
            if (rewards.getJSONObject(i).getString("key").equals(key)) {
                return rewards.getJSONObject(i);
            }
        }
        throw new AssertionError("no " + key + " in " + rewards);
    }

    private JSONObject saveReward(BurningEventRun run, JSONObject... changes) throws Exception {
        return json(settingsRoute().save(run.id(), save(revision(run), Track.HYPER_MAX, changes), session.admin,
                CONTRACT_3));
    }

    private void refuseReward(BurningEventRun run, String problem, String key, JSONObject change) {
        Map<String, Object> body = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(),
                save(revision(run), Track.HYPER_MAX, change), session.admin, CONTRACT_3));
        assertEquals(body.toString(), problem, body.get("problem"));
        assertEquals(body.toString(), key, body.get("key"));
        try {
            assertEquals("nothing saved", 0, rows());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    public void rewardsAreEditableAtContract3() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.BEYOND));

        JSONObject answer = json(settingsRoute().settings(run.id(), session.admin, CONTRACT_3));

        assertEquals(CONTRACT_3, answer.getInt("version"));
        JSONObject slot = rewardEntry(answer, Track.HYPER_MAX, SLOT_ONE);
        assertEquals(Set.of("key", "level", "slot", "default", "value", "changed", "editable", "claimedBy",
                "shownCounts"), slot.keySet());
        assertEquals(215, slot.getInt("level"));
        assertEquals(1, slot.getInt("slot"));
        assertEquals(EXPERIENCE_NODESTONE, slot.getJSONObject("default").getInt("item"));
        assertEquals(40, slot.getJSONObject("default").getInt("count"));
        assertEquals(Set.of("item", "name", "count", "symbolLevel"), slot.getJSONObject("default").keySet());
        assertEquals(slot.getJSONObject("default").toMap(), slot.getJSONObject("value").toMap());
        assertFalse(slot.getBoolean("changed"));
        assertTrue(slot.getBoolean("editable"));
        assertEquals(0, slot.getInt("claimedBy"));
        assertTrue(slot.getJSONArray("shownCounts").toList().contains("5"));
        assertTrue("HyperStepup and QuanahBurning draw 20", slot.getJSONArray("shownCounts").toList().contains("20"));
        assertEquals("numbers first", "1", slot.getJSONArray("shownCounts").get(0));
        JSONObject sol = null;
        for (Object o : event(answer, Track.BEYOND).getJSONArray("rewards")) {
            JSONObject entry = (JSONObject) o;
            assertTrue(entry.getString("key"), entry.getString("key").startsWith("beyond:"));
            if (entry.getJSONObject("default").getInt("item") == 0) {
                sol = entry;
            }
        }
        assertNotNull(sol);
        assertEquals("Sol Erda", sol.getJSONObject("default").getString("name"));
    }

    @Test
    public void contract2AnswerIsUnchanged() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.BEYOND));
        JSONObject before = json(settingsRoute().settings(run.id(), session.admin, 2));
        JSONObject rowBefore = listRow(run.id(), 2);

        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));
        JSONObject after = json(settingsRoute().settings(run.id(), session.admin, 2));
        assertEquals(rowBefore.toString(), listRow(run.id(), 2).toString());

        before.remove("revision");
        after.remove("revision");
        assertEquals(before.toString(), after.toString());
        assertEquals(2, after.getInt("version"));
        assertEquals(Set.of("track", "settings", "rewards"), event(after, Track.HYPER_MAX).keySet());
        assertEquals("220", event(after, Track.HYPER_MAX).getJSONArray("rewards").getJSONObject(0)
                .getString("step"));
        assertEquals(0, after.getJSONArray("ignored").length());
    }

    private JSONObject listRow(long id, Integer contract) {
        for (Object o : json(runsRoute().list(session.admin, contract)).getJSONArray("runs")) {
            if (((JSONObject) o).getLong("id") == id) {
                JSONObject row = (JSONObject) o;
                row.remove("revision");
                return row;
            }
        }
        throw new AssertionError("no run " + id);
    }

    @Test
    public void rewardRowsAreNotCountedBelowContract3() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));

        for (Integer contract : new Integer[]{null, 2}) {
            assertEquals("contract " + contract, 0, listRow(run.id(), contract).getInt("changedSettings"));
            JSONObject edit = draftBody(Set.of("HYPER_MAX")).put("expectedRevision", revision(run));
            if (contract != null) {
                edit.put("contract", contract);
            }
            assertEquals("contract " + contract, 0, json(runsRoute().edit(run.id(), edit.toString(), session.admin))
                    .getJSONObject("run").getInt("changedSettings"));
        }
        assertEquals(1, listRow(run.id(), CONTRACT_3).getInt("changedSettings"));
    }

    @Test
    public void contract1AnswerIsUnchanged() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        JSONObject before = json(settingsRoute().settings(run.id(), session.admin));
        JSONObject rowBefore = listRow(run.id(), null);

        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));
        JSONObject after = json(settingsRoute().settings(run.id(), session.admin));
        assertEquals(rowBefore.toString(), listRow(run.id(), null).toString());

        before.remove("revision");
        after.remove("revision");
        assertEquals(before.toString(), after.toString());
        assertEquals(1, after.getInt("version"));
    }

    @Test
    public void rewardChangeAtContract2Refused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        for (Integer contract : new Integer[]{null, 2}) {
            Map<String, Object> body = refusal(400, "UNKNOWN_SETTING", () -> settingsRoute().save(run.id(),
                    save(revision(run), Track.HYPER_MAX, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0)), session.admin,
                    contract));
            assertEquals(SLOT_ONE, body.get("key"));
        }
        assertEquals(0, rows());
    }

    @Test
    public void rewardChangeIsSavedAndRaisesRevision() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        long before = revision(run);

        JSONObject answer = saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));

        assertTrue(revision(run) > before);
        JSONObject slot = rewardEntry(answer, Track.HYPER_MAX, SLOT_ONE);
        assertTrue(slot.getBoolean("changed"));
        assertEquals(POTION, slot.getJSONObject("value").getInt("item"));
        assertEquals(SHOWN_COUNT, slot.getJSONObject("value").getInt("count"));
        assertEquals(EXPERIENCE_NODESTONE, slot.getJSONObject("default").getInt("item"));
        assertEquals(1, rows());
    }

    @Test
    public void resetRemovesTheRow() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));
        assertEquals(1, rows());

        JSONObject answer = saveReward(run, rewardReset(SLOT_ONE));

        assertEquals(0, rows());
        assertFalse(rewardEntry(answer, Track.HYPER_MAX, SLOT_ONE).getBoolean("changed"));
    }

    @Test
    public void aRowForAGoneSlotIsIgnoredAndRemovable() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        try (Connection con = db.open()) {
            RunOverrideStore.put(con, run.id(), Scope.REWARD, GONE_SLOT,
                    "{\"item\":" + POTION + ",\"count\":1,\"symbolLevel\":0}", ADMIN, NOW);
        }
        service.reconcile(NOW);

        assertEquals(0, json(settingsRoute().settings(run.id(), session.admin, 2)).getJSONArray("ignored").length());
        JSONArray ignored = json(settingsRoute().settings(run.id(), session.admin, CONTRACT_3))
                .getJSONArray("ignored");
        assertEquals(1, ignored.length());
        assertEquals("REWARD", ignored.getJSONObject(0).getString("scope"));
        JSONObject removed = json(settingsRoute().save(run.id(), save(revision(run), Track.HYPER_MAX,
                new JSONObject().put("scope", "REWARD").put("key", GONE_SLOT).put("remove", true)),
                session.admin, CONTRACT_3));
        assertEquals(0, removed.getJSONArray("ignored").length());
        assertEquals(0, rows());
    }

    @Test
    public void contract2FillKeepsRewardRows() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));

        JSONObject filled = json(settingsRoute().fill(run.id(), fill(revision(run), P2715), session.admin, 2));

        assertEquals(2, filled.getInt("version"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE + " WHERE scope = 'REWARD'"));
        for (Object o : filled.getJSONArray("changed")) {
            assertNotEquals("REWARD", ((JSONObject) o).getString("scope"));
        }
    }

    @Test
    public void contract3FillResetsRewardRows() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));

        JSONObject filled = json(settingsRoute().fill(run.id(), fill(revision(run), P2715), session.admin,
                CONTRACT_3));

        assertEquals(CONTRACT_3, filled.getInt("version"));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + RunOverrideStore.TABLE + " WHERE scope = 'REWARD'"));
        boolean listed = false;
        for (Object o : filled.getJSONArray("changed")) {
            JSONObject change = (JSONObject) o;
            if (change.getString("scope").equals("REWARD") && change.getString("key").equals(SLOT_ONE)) {
                listed = change.getBoolean("reset");
            }
        }
        assertTrue(filled.getJSONArray("changed").toString(), listed);
    }

    @Test
    public void duplicateItemInStepRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "DUPLICATE_IN_STEP", SLOT_TWO, reward(SLOT_TWO, EXPERIENCE_NODESTONE, 1, 0));
    }

    @Test
    public void resetThatRecreatesADuplicateIsRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));
        saveReward(run, reward(SLOT_TWO, EXPERIENCE_NODESTONE, 1, 0));
        assertEquals(2, rows());

        Map<String, Object> body = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(run.id(),
                save(revision(run), Track.HYPER_MAX, rewardReset(SLOT_ONE)), session.admin, CONTRACT_3));

        assertEquals(body.toString(), "DUPLICATE_IN_STEP", body.get("problem"));
        assertEquals(body.toString(), SLOT_ONE, body.get("key"));
        assertEquals("nothing saved", 2, rows());
    }

    @Test
    public void countAboveStackRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        int above = ItemData.getItemInfoByID(POTION).getSlotMax() + 1;
        refuseReward(run, "COUNT_RANGE", SLOT_ONE, reward(SLOT_ONE, POTION, above, 0));
        refuseReward(run, "COUNT_RANGE", SLOT_ONE, reward(SLOT_ONE, POTION, 0, 0));
    }

    @Test
    public void countWithoutAPictureRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "COUNT_NOT_SHOWN", SLOT_ONE, reward(SLOT_ONE, POTION, HIDDEN_COUNT, 0));
    }

    @Test
    public void equipmentCountMustBeOne() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "COUNT_RANGE", SLOT_ONE, reward(SLOT_ONE, SWORD, 2, 0));
    }

    @Test
    public void symbolLevelOutOfRangeRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "SYMBOL_LEVEL_RANGE", SYMBOL_SLOT,
                reward(SYMBOL_SLOT, ARCANE_SYMBOL, 1, PAST_ANY_SYMBOL_LEVEL));
        refuseReward(run, "SYMBOL_LEVEL_RANGE", SYMBOL_SLOT, reward(SYMBOL_SLOT, ARCANE_SYMBOL, 1, 0));
    }

    @Test
    public void unknownSlotRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "SLOT_UNKNOWN", GONE_SLOT, reward(GONE_SLOT, POTION, 1, 0));
        refuseReward(run, "SLOT_UNKNOWN", "hyper:30:0", reward("hyper:30:0", POTION, 1, 0));
    }

    @Test
    public void unknownItemRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "ITEM_UNKNOWN", SLOT_ONE, reward(SLOT_ONE, NO_SUCH_ITEM, 1, 0));
    }

    @Test
    public void aPetIsNotARewardItem() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        refuseReward(run, "ITEM_UNKNOWN", SLOT_ONE, reward(SLOT_ONE, PET, 1, 0));
    }

    @Test
    public void aSlotAtItsDefaultIsNeverRefused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));

        JSONObject answer = saveReward(run, reward(SLOT_ONE, EXPERIENCE_NODESTONE, 40, 0));

        assertFalse(rewardEntry(answer, Track.HYPER_MAX, SLOT_ONE).getBoolean("changed"));
        assertEquals(0, rows());
    }

    @Test
    public void capabilitiesAdvertiseEventRunRewards() {
        Map<String, Object> caps = SettingsRouteFixture.settings(new AtomicBoolean(false), db::open)
                .capabilities(session.admin);
        assertEquals(1, caps.get("eventRunRewards"));
        assertEquals(1, caps.get("eventSettings"));
        assertEquals(1, caps.get("eventRunPresets"));
    }

    @Test
    public void contract5Refused() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX));
        assertBadField("contract", () -> settingsRoute().settings(run.id(), session.admin, CONTRACT_5));
        assertBadField("contract", () -> runsRoute().list(session.admin, CONTRACT_5));
    }

    private static final int FIRST_LOGIN = 41001;
    private static final int SECOND_LOGIN = 41002;
    private static final int FIRST_ACCOUNT = 91001;
    private static final int SECOND_ACCOUNT = 91002;
    private static final String BEYOND_SLOT = "beyond:261:1";

    @Test
    public void claimedByCountsTheRunsLoginsThatTookTheReward() throws Exception {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.BEYOND));
        String gift = BurningEventClaims.GIFT_PREFIX + RunRewards.slotOf(SLOT_ONE).orElseThrow().key();
        String level = RunRewards.slotOf(BEYOND_SLOT).orElseThrow().key();
        long at = NOW.toEpochMilli();
        for (int login : new int[]{FIRST_LOGIN, SECOND_LOGIN}) {
            db.sql("INSERT INTO " + BurningEventStore.CLAIMS_TABLE + " (run_id, user_id, track, claim_key, "
                    + "character_id, world_id, state, created_at_ms) VALUES (" + run.id() + ", " + login + ", '"
                    + Track.HYPER_MAX.name() + "', '" + gift + "', 1, " + BERA + ", 'APPLIED', " + at + ")");
        }
        db.sql("INSERT INTO users (id, name) VALUES (" + FIRST_LOGIN + ", 'rewardclaims1')",
                "INSERT INTO users (id, name) VALUES (" + SECOND_LOGIN + ", 'rewardclaims2')");
        db.sql("INSERT INTO accounts (id, worldid, userid) VALUES (" + FIRST_ACCOUNT + ", " + BERA + ", " + FIRST_LOGIN
                + ")", "INSERT INTO accounts (id, worldid, userid) VALUES (" + SECOND_ACCOUNT + ", " + BERA + ", "
                + SECOND_LOGIN + ")");
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + run.id() + ", " + FIRST_LOGIN + ", '" + Track.BEYOND.name() + "', 1, " + BERA + ", 260, " + at
                + ", 'EXISTING', 'ENROLLED', " + at + ")");
        for (int account : new int[]{FIRST_ACCOUNT, SECOND_ACCOUNT}) {
            db.sql("INSERT INTO " + SwordieCoinRewards.TABLE + " (accid, kind, rkey, period, amount) VALUES ("
                    + account + ", '" + BurningRewards.LEDGER_KIND + "', '" + level + "', '" + SwordieCoinRewards.EVER
                    + "', 1)");
        }
        db.sql("INSERT INTO " + SwordieCoinRewards.TABLE + " (accid, kind, rkey, period, amount) VALUES ("
                + FIRST_ACCOUNT + ", '" + BurningRewards.LEDGER_KIND + "', '"
                + RunRewards.slotOf(SLOT_ONE).orElseThrow().key() + "', '" + SwordieCoinRewards.EVER + "', 1)");
        try {
            JSONObject answer = json(settingsRoute().settings(run.id(), session.admin, CONTRACT_3));

            assertEquals(2, rewardEntry(answer, Track.HYPER_MAX, SLOT_ONE).getInt("claimedBy"));
            assertEquals(0, rewardEntry(answer, Track.HYPER_MAX, SLOT_TWO).getInt("claimedBy"));
            assertEquals("only the enrolled login of the run", 1,
                    rewardEntry(answer, Track.BEYOND, BEYOND_SLOT).getInt("claimedBy"));

            saveReward(run, reward(SLOT_ONE, POTION, SHOWN_COUNT, 0));
            assertEquals("a changed reward is a different one: nobody took it", 0,
                    rewardEntry(json(settingsRoute().settings(run.id(), session.admin, CONTRACT_3)),
                            Track.HYPER_MAX, SLOT_ONE).getInt("claimedBy"));
        } finally {
            db.sql("DELETE FROM accounts WHERE id IN (" + FIRST_ACCOUNT + ", " + SECOND_ACCOUNT + ")",
                    "DELETE FROM " + SwordieCoinRewards.TABLE + " WHERE accid IN (" + FIRST_ACCOUNT + ", "
                            + SECOND_ACCOUNT + ")",
                    "DELETE FROM users WHERE id IN (" + FIRST_LOGIN + ", " + SECOND_LOGIN + ")");
        }
    }

    private MockHttpResponse send(SynchronousDispatcher dispatcher, MockHttpRequest request, String body) {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON_TYPE).content(body.getBytes(StandardCharsets.UTF_8));
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request.header(ApiConstants.TOKEN_HEADER, session.admin), response);
        return response;
    }
}
