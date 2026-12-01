package net.swordie.ms.world.events;

import jakarta.ws.rs.core.Response;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.webapi.routes.EventRunSettingsRoute;
import net.swordie.webapi.routes.EventRunsRoute;
import org.json.JSONArray;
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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * Contract 4 event runs: new pass tracks, initialSettings on create, v272-any-world preset, generalized RunRewards
 * slots, and isolation from contracts 1-3.
 */
public class EventRunContract4Test {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final int CONTRACT_2 = 2;
    private static final int CONTRACT_3 = 3;
    private static final int CONTRACT_4 = 4;
    private static final int POTION = 2000005;
    private static final int HIDDEN_COUNT = 3;
    private static final int CHALLENGER_KEY = 2340001;

    private Session session;
    private BurningEventService service;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + RunOverrideStore.TABLE);
        db.migrate(RunOverrideStore.MIGRATION);
        clearRuns();
        File worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"));
        session = Session.open(db, BERA);
        install(db, worlds, db::open);
        service = new BurningEventService(BurningEventData.load(), RunWorlds.SERVER);
    }

    @After
    public void tearDown() throws Exception {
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

    private EventRunsRoute runsRoute() {
        return new EventRunsRoute() {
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
        };
    }

    private EventRunSettingsRoute settingsRoute() {
        return new EventRunSettingsRoute() {
            @Override
            protected BurningEventService events() {
                return service;
            }

            @Override
            protected Instant now() {
                return NOW;
            }
        };
    }

    private static JSONObject draftBody(Set<String> tracks) {
        return new JSONObject().put("name", "Contract 4 Run").put("profileId", BurningEventData.PROFILE_ID)
                .put("worlds", new JSONArray(List.of(BERA))).put("tracks", new JSONArray(tracks))
                .put("start", START.toString()).put("end", END.toString()).put("claimDeadline", END.toString())
                .put("equipmentExpiry", END.toString());
    }

    private static Map<String, Object> refusal(int status, String code, ThrowingRunnable call) {
        Response response = refused(call);
        Map<String, Object> body = body(response);
        assertEquals(body.toString(), status, response.getStatus());
        assertEquals(body.toString(), code, body.get("code"));
        assertTrue(body.toString(), body.get("err_msg") instanceof String);
        return body;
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

    private static JSONObject rewardEntry(JSONObject answer, Track track, String key) {
        JSONArray rewards = event(answer, track).getJSONArray("rewards");
        for (int i = 0; i < rewards.length(); i++) {
            if (rewards.getJSONObject(i).getString("key").equals(key)) {
                return rewards.getJSONObject(i);
            }
        }
        throw new AssertionError("no " + key + " in " + rewards);
    }

    @Test
    public void contract4AndCapabilitiesAreKnown() {
        assertEquals(4, EventRunContract.PASSES);
        assertTrue(EventRunContract.known(EventRunContract.PASSES));
        assertFalse(EventRunContract.known(5));
        assertTrue(EventRunContract.hasPasses(EventRunContract.PASSES));
        assertFalse(EventRunContract.hasPasses(EventRunContract.REWARDS));
        for (Track t : List.of(Track.CHALLENGER_PASS, Track.BURNING_EXPRESS, Track.SHINE_PASS)) {
            assertTrue(EventRunContract.shows(t, EventRunContract.PASSES));
            assertFalse(EventRunContract.shows(t, EventRunContract.REWARDS));
            assertFalse(t.levelingBurn());
            assertFalse(t.requiresChallengerWorld());
            assertTrue(t.requires().isEmpty());
        }
        Map<String, Object> caps = SettingsRouteFixture.settings(new AtomicBoolean(false), db::open)
                .capabilities(session.admin);
        assertEquals(1, caps.get("eventRunPasses"));
    }

    @Test
    public void elevenStageItemRunOnBeraNeedsInitialSettingsOrAnyWorldPreset() throws Exception {
        JSONObject withoutScope = draftBody(Set.of("ITEM_BURNING_PLUS")).put("contract", CONTRACT_4);
        refusal(400, "NEEDS_CHALLENGER_WORLD", () -> runsRoute().create(withoutScope.toString(), session.admin));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));

        JSONObject withInitial = draftBody(Set.of("ITEM_BURNING_PLUS"))
                .put("contract", CONTRACT_4)
                .put("initialSettings", new JSONObject().put(EventSettings.WORLD_SCOPE, "ANY"));
        Map<String, Object> created = runsRoute().create(withInitial.toString(), session.admin);
        long id = ((Number) ((Map<?, ?>) created.get("run")).get("id")).longValue();
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(service.profile(id)));

        JSONObject withPreset = draftBody(Set.of("ITEM_BURNING_PLUS"))
                .put("contract", CONTRACT_4)
                .put("start", START.plus(Duration.ofDays(30)).toString())
                .put("end", END.plus(Duration.ofDays(30)).toString())
                .put("claimDeadline", END.plus(Duration.ofDays(30)).toString())
                .put("equipmentExpiry", END.plus(Duration.ofDays(30)).toString())
                .put("preset", "v272-any-world");
        Map<String, Object> presetCreated = runsRoute().create(withPreset.toString(), session.admin);
        long presetId = ((Number) ((Map<?, ?>) presetCreated.get("run")).get("id")).longValue();
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(service.profile(presetId)));
    }

    @Test
    public void challengerPassOnBeraNeedsInitialSettingsOrAnyWorldPreset() throws Exception {
        JSONObject withoutScope = draftBody(Set.of("CHALLENGER_PASS")).put("contract", CONTRACT_4);
        refusal(400, "NEEDS_CHALLENGER_WORLD", () -> runsRoute().create(withoutScope.toString(), session.admin));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));

        JSONObject withPreset = draftBody(Set.of("CHALLENGER_PASS"))
                .put("contract", CONTRACT_4)
                .put("preset", "v272-any-world");
        Map<String, Object> created = runsRoute().create(withPreset.toString(), session.admin);
        long id = ((Number) ((Map<?, ?>) created.get("run")).get("id")).longValue();
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.challengerWorldScope(service.profile(id)));
    }

    @Test
    public void initialSettingsValidationAndContractGating() throws Exception {
        JSONObject onContract3 = draftBody(Set.of("HYPER_MAX")).put("contract", CONTRACT_3)
                .put("initialSettings", new JSONObject().put("hyper.bonus_levels", 3));
        Response c3 = refused(() -> runsRoute().create(onContract3.toString(), session.admin));
        assertEquals(400, c3.getStatus());

        JSONObject nonObject = draftBody(Set.of("HYPER_MAX")).put("contract", CONTRACT_4)
                .put("initialSettings", new JSONArray().put("hyper.bonus_levels"));
        refusal(400, "INVALID_SETTING", () -> runsRoute().create(nonObject.toString(), session.admin));

        JSONObject booleanValue = draftBody(Set.of("HYPER_MAX")).put("contract", CONTRACT_4)
                .put("initialSettings", new JSONObject().put("hyper.bonus_levels", true));
        refusal(400, "INVALID_SETTING", () -> runsRoute().create(booleanValue.toString(), session.admin));

        JSONObject wrongTrack = draftBody(Set.of("HYPER_MAX")).put("contract", CONTRACT_4)
                .put("initialSettings", new JSONObject().put("beyond.bonus_levels", 2));
        refusal(400, "UNKNOWN_SETTING", () -> runsRoute().create(wrongTrack.toString(), session.admin));

        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.RUNS_TABLE));
    }

    @Test
    public void contracts1To3OmitPassTracksAndItemKeyAndPreserveContract4Data() throws Exception {
        GameDataAssume.dats();
        JSONObject create = draftBody(Set.of("HYPER_MAX", "ITEM_BURNING_PLUS", "CHALLENGER_PASS", "BURNING_EXPRESS",
                "SHINE_PASS"))
                .put("contract", CONTRACT_4)
                .put("initialSettings", new JSONObject()
                        .put(EventSettings.WORLD_SCOPE, "ANY")
                        .put(EventSettings.CHALLENGER_WORLD_SCOPE, "ANY"));
        Map<String, Object> created = runsRoute().create(create.toString(), session.admin);
        long id = ((Number) ((Map<?, ?>) created.get("run")).get("id")).longValue();
        long rev = service.run(id).orElseThrow().revision();

        settingsRoute().save(id, new JSONObject().put("expectedRevision", rev).put("event", "ITEM_BURNING_PLUS")
                .put("changes", new JSONArray().put(new JSONObject().put("scope", "REWARD").put("key", "item:key")
                        .put("value", new JSONObject().put("item", POTION).put("count", HIDDEN_COUNT)
                                .put("symbolLevel", 0))))
                .toString(), session.admin, CONTRACT_4);

        for (int oldContract : new int[]{CONTRACT_2, CONTRACT_3}) {
            JSONObject listed = new JSONObject(runsRoute().list(session.admin, oldContract));
            JSONArray trackIds = listed.getJSONArray("tracks");
            for (int i = 0; i < trackIds.length(); i++) {
                String tid = trackIds.getJSONObject(i).getString("id");
                assertFalse(tid, Set.of("CHALLENGER_PASS", "BURNING_EXPRESS", "SHINE_PASS").contains(tid));
            }
            JSONObject runRow = listed.getJSONArray("runs").getJSONObject(0);
            List<Object> runTracks = runRow.getJSONArray("tracks").toList();
            assertEquals(List.of("HYPER_MAX", "ITEM_BURNING_PLUS"), runTracks);
            assertEquals("contract " + oldContract + " counts item.world_scope but hides item:key",
                    1, runRow.getInt("changedSettings"));

            JSONObject settings = new JSONObject(settingsRoute().settings(id, session.admin, oldContract));
            assertEquals(2, settings.getJSONArray("events").length());
            assertFalse("contract " + oldContract + " omits rewards on ITEM_BURNING_PLUS",
                    event(settings, Track.ITEM_BURNING_PLUS).has("rewards"));
            assertEquals(0, settings.getJSONArray("ignored").length());

            refusal(400, "UNKNOWN_SETTING", () -> settingsRoute().save(id,
                    new JSONObject().put("expectedRevision", service.run(id).orElseThrow().revision())
                            .put("event", "ITEM_BURNING_PLUS")
                            .put("changes", new JSONArray().put(new JSONObject().put("scope", "REWARD")
                                    .put("key", "item:key").put("reset", true)))
                            .toString(), session.admin, oldContract));

            JSONObject edit = draftBody(Set.of("HYPER_MAX", "ITEM_BURNING_PLUS"))
                    .put("name", "Edited On " + oldContract)
                    .put("expectedRevision", service.run(id).orElseThrow().revision())
                    .put("contract", oldContract);
            runsRoute().edit(id, edit.toString(), session.admin);
            assertEquals("contract 4 tracks preserved",
                    Set.of(Track.HYPER_MAX, Track.ITEM_BURNING_PLUS, Track.CHALLENGER_PASS, Track.BURNING_EXPRESS,
                            Track.SHINE_PASS),
                    service.run(id).orElseThrow().config().tracks());
            assertTrue("contract 4 reward override preserved",
                    service.profile(id).overrides().rewards().containsKey("item:key"));
        }
        JSONObject listed4 = new JSONObject(runsRoute().list(session.admin, CONTRACT_4));
        assertEquals("contract 4 counts item.world_scope, challenger.world_scope, and item:key",
                3, listed4.getJSONArray("runs").getJSONObject(0).getInt("changedSettings"));
    }

    @Test
    public void contract4EmitsGeneralizedRewardSlotsAndSavesItemKeyWithArbitraryCount() throws Exception {
        GameDataAssume.dats();
        JSONObject create = draftBody(Set.of("HYPER_MAX", "ITEM_BURNING_PLUS"))
                .put("contract", CONTRACT_4)
                .put("initialSettings", new JSONObject().put(EventSettings.WORLD_SCOPE, "ANY"));
        long id = ((Number) ((Map<?, ?>) runsRoute().create(create.toString(), session.admin).get("run"))
                .get("id")).longValue();

        JSONObject view = new JSONObject(settingsRoute().settings(id, session.admin, CONTRACT_4));
        assertEquals(CONTRACT_4, view.getInt("version"));

        JSONObject itemSlot = rewardEntry(view, Track.ITEM_BURNING_PLUS, "item:key");
        assertEquals("Stage Key", itemSlot.getString("group"));
        assertEquals(1, itemSlot.getInt("level"));
        assertEquals(1, itemSlot.getInt("slot"));
        assertEquals(CHALLENGER_KEY, itemSlot.getJSONObject("default").getInt("item"));
        assertEquals(2, itemSlot.getJSONObject("default").getInt("count"));
        assertTrue(itemSlot.getBoolean("freeCount"));
        assertTrue(itemSlot.getBoolean("allowDuplicates"));
        assertEquals(0, itemSlot.getJSONArray("shownCounts").length());
        assertTrue(itemSlot.getInt("maxCount") >= 1);
        assertTrue(itemSlot.getBoolean("editable"));
        assertFalse(itemSlot.getBoolean("changed"));

        JSONObject hyperSlot = rewardEntry(view, Track.HYPER_MAX, "hyper:215:1");
        assertFalse(hyperSlot.getBoolean("freeCount"));
        assertFalse(hyperSlot.getBoolean("allowDuplicates"));
        assertTrue(hyperSlot.getString("group").contains("215"));
        assertTrue(hyperSlot.getJSONArray("shownCounts").length() > 0);

        long rev = service.run(id).orElseThrow().revision();
        JSONObject saved = new JSONObject(settingsRoute().save(id,
                new JSONObject().put("expectedRevision", rev).put("event", "ITEM_BURNING_PLUS")
                        .put("changes", new JSONArray().put(new JSONObject().put("scope", "REWARD")
                                .put("key", "item:key")
                                .put("value", new JSONObject().put("item", POTION).put("count", HIDDEN_COUNT)
                                        .put("symbolLevel", 0))))
                        .toString(), session.admin, CONTRACT_4));
        JSONObject updated = rewardEntry(saved, Track.ITEM_BURNING_PLUS, "item:key");
        assertTrue(updated.getBoolean("changed"));
        assertEquals(POTION, updated.getJSONObject("value").getInt("item"));
        assertEquals(HIDDEN_COUNT, updated.getJSONObject("value").getInt("count"));

        long revAfter = service.run(id).orElseThrow().revision();
        JSONObject reset = new JSONObject(settingsRoute().save(id,
                new JSONObject().put("expectedRevision", revAfter).put("event", "ITEM_BURNING_PLUS")
                        .put("changes", new JSONArray().put(new JSONObject().put("scope", "REWARD")
                                .put("key", "item:key").put("reset", true)))
                        .toString(), session.admin, CONTRACT_4));
        assertFalse(rewardEntry(reset, Track.ITEM_BURNING_PLUS, "item:key").getBoolean("changed"));
    }

    @Test
    public void contract3FillPreservesItemKeyAndBatch95ChangesFitsMaxChanges() throws Exception {
        GameDataAssume.dats();
        JSONObject create = draftBody(Set.of("HYPER_MAX", "ITEM_BURNING_PLUS"))
                .put("contract", CONTRACT_4)
                .put("preset", "v272-any-world")
                .put("initialSettings", new JSONObject().put("item.min_level", 210));
        long id = ((Number) ((Map<?, ?>) runsRoute().create(create.toString(), session.admin).get("run"))
                .get("id")).longValue();
        assertEquals("210", service.profile(id).rule("item.min_level"));
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(service.profile(id)));

        settingsRoute().save(id, new JSONObject().put("expectedRevision", service.run(id).orElseThrow().revision())
                .put("event", "ITEM_BURNING_PLUS")
                .put("changes", new JSONArray().put(new JSONObject().put("scope", "REWARD").put("key", "item:key")
                        .put("value", new JSONObject().put("item", POTION).put("count", HIDDEN_COUNT)
                                .put("symbolLevel", 0))))
                .toString(), session.admin, CONTRACT_4);

        settingsRoute().fill(id, new JSONObject().put("expectedRevision", service.run(id).orElseThrow().revision())
                .put("preset", "271.5").toString(), session.admin, CONTRACT_3);
        assertTrue("contract 3 fill preserves item:key",
                service.profile(id).overrides().rewards().containsKey("item:key"));

        JSONArray ninetyFive = new JSONArray();
        for (int i = 0; i < 95; i++) {
            ninetyFive.put(new JSONObject().put("scope", "REWARD").put("key", "hyper:215:1")
                    .put("value", new JSONObject().put("item", POTION).put("count", 1).put("symbolLevel", 0)));
        }
        Map<String, Object> duplicateCheck = refusal(400, "INVALID_SETTING", () -> settingsRoute().save(id,
                new JSONObject().put("expectedRevision", service.run(id).orElseThrow().revision())
                        .put("event", "HYPER_MAX").put("changes", ninetyFive).toString(),
                session.admin, CONTRACT_4));
        assertTrue(duplicateCheck.get("err_msg").toString().contains("appears twice"));
    }
}
