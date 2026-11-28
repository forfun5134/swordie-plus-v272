package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.eventlist.WinterRewardStore;
import net.swordie.ms.eventlist.WinterSchedule;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * Winter Countdown through the admin API: the launcher's read of every world and the rewards, and the world settings
 * save refusing dates out of order. The routes run in this JVM on the disposable database; no port is opened.
 */
public class WinterCountdownRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Session session;
    private boolean readOnly;
    private WorldFeatureService service;

    @Before
    public void runningServer() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + WinterRewardStore.TABLE, "DROP TABLE IF EXISTS "
                + WinterRewardStore.REVISION_TABLE);
        db.migrate(WinterRewardStore.MIGRATION);
        readOnly = false;
        File worlds = standardWorlds(db, folder);
        session = Session.open(db, BERA, KRONOS);
        service = install(db, worlds, db::open);
    }

    @After
    public void restore() throws Exception {
        session.close();
        clearWorldSettings(db);
    }

    private WinterCountdownRoute route() {
        return new WinterCountdownRoute() {
            @Override
            protected Connection connection() throws SQLException {
                return transaction(db.open());
            }

            @Override
            protected LocalDateTime now() {
                return LocalDateTime.of(2026, 11, 15, 12, 0);
            }

            @Override
            protected boolean sharesLiveDatabase() {
                return readOnly;
            }
        };
    }

    private FeaturesRoute features() {
        return SettingsRouteFixture.features(new AtomicBoolean(false), db::open);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> world(Map<String, Object> answer, int id) {
        return ((List<Map<String, Object>>) answer.get("worlds")).stream().filter(w -> w.get("id").equals(id))
                .findFirst().orElseThrow();
    }

    @Test
    public void listsEveryWorldWithItsSettingsAndTheRewards() throws Exception {
        Profile kronos = service.state(KRONOS).profile();
        features().save(worldSave(kronos.revision(), Map.of(Feature.WINTER_COUNTDOWN, false,
                Feature.WINTER_PASS_PRICE, 500)), "world", String.valueOf(KRONOS), session.admin);
        Profile bera = service.state(BERA).profile();
        features().save(worldSave(bera.revision(), Map.of(Feature.WINTER_START, 20271101, Feature.WINTER_DDAY,
                20271120, Feature.WINTER_END, 20271203)), "world", String.valueOf(BERA), session.admin);

        Map<String, Object> answer = route().winterCountdown(session.admin);
        assertEquals(1, answer.get("version"));
        assertEquals(Map.of("start", "2026-10-07", "dday", "2026-11-11", "end", "2026-11-24"), answer.get("clientDates"));
        assertEquals(101, answer.get("minLevel"));

        Map<String, Object> b = world(answer, BERA);
        assertEquals(true, b.get("enabled"));
        assertEquals("2027-11-01", b.get("start"));
        assertEquals("2027-11-20", b.get("dday"));
        assertEquals("2027-12-03", b.get("end"));
        assertEquals("BEFORE", b.get("phase"));
        assertEquals(true, b.get("differsFromClient"));
        assertEquals(3000, b.get("passPrice"));
        assertEquals(2000, b.get("killsPerFill"));
        assertEquals(5, b.get("fillsPerWeek"));
        assertNotNull(b.get("name"));
        assertNotNull(b.get("type"));
        assertNotNull(b.get("state"));

        Map<String, Object> k = world(answer, KRONOS);
        assertEquals(false, k.get("enabled"));
        assertEquals("OFF", k.get("phase"));
        assertEquals(500, k.get("passPrice"));
        assertEquals(false, k.get("differsFromClient"));

        List<?> rewards = (List<?>) answer.get("rewards");
        Map<?, ?> first = (Map<?, ?>) rewards.get(0);
        assertEquals(1, first.get("step"));
        assertEquals("Countdown Gift 1", first.get("name"));
        Map<?, ?> item = (Map<?, ?>) ((List<?>) first.get("items")).get(0);
        assertEquals(2450163, item.get("item"));
        assertEquals(5, item.get("quantity"));
        assertEquals("the client's 33 slots", WinterRewardStore.LAST_SLOT, rewards.size());
        assertTrue(item.containsKey("name"));
    }

    private static final int CONTRACT_2 = 2, UNKNOWN_CONTRACT = 3;
    private static final int POTION = 2000005, OTHER_POTION = 2000006;
    private static final int SLOT_ONE = 1, UNSHOWN_SLOT = 5, TOOLTIP_SLOT = 31;
    private static final int NO_SUCH_WORLD = 99;
    private static final int CLIENT_SLOT_ONE_ITEM = 2450163, CLIENT_SLOT_ONE_COUNT = 5;

    private static String save(int revision, JSONObject... changes) {
        return new JSONObject().put("expectedRevision", revision).put("changes", new JSONArray(changes)).toString();
    }

    private static JSONObject set(int slot, int item, int count) {
        return new JSONObject().put("slot", slot).put("value", new JSONObject().put("item", item).put("count", count)
                .put("symbolLevel", 0));
    }

    private static JSONObject reset(int slot) {
        return new JSONObject().put("slot", slot).put("reset", true);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> slot(Map<String, Object> world, int slot) {
        return ((List<Map<String, Object>>) world.get("rewards")).stream().filter(r -> r.get("slot").equals(slot))
                .findFirst().orElseThrow();
    }

    @Test
    public void rewardsPerWorldAtContract2() throws Exception {
        Map<String, Object> answer = route().winterCountdown(session.admin, CONTRACT_2);

        assertEquals(CONTRACT_2, answer.get("version"));
        assertFalse("the top-level list is gone", answer.containsKey("rewards"));
        Map<String, Object> bera = world(answer, BERA);
        assertEquals(0, bera.get("rewardsRevision"));
        assertEquals(WinterRewardStore.LAST_SLOT, ((List<?>) bera.get("rewards")).size());
        Map<String, Object> one = slot(bera, SLOT_ONE);
        assertEquals(Set.of("slot", "name", "default", "value", "changed", "maxCount", "countShown"),
                one.keySet());
        assertEquals("Countdown Gift 1", one.get("name"));
        assertEquals(false, one.get("changed"));
        assertEquals(one.get("default"), one.get("value"));
        Map<?, ?> value = (Map<?, ?>) one.get("value");
        assertEquals(CLIENT_SLOT_ONE_ITEM, value.get("item"));
        assertEquals(CLIENT_SLOT_ONE_COUNT, value.get("count"));
        assertEquals(0, value.get("symbolLevel"));
        assertTrue(value.containsKey("name"));
        assertEquals("a slot with no count picture", 1, slot(bera, UNSHOWN_SLOT).get("maxCount"));
        assertTrue((int) one.get("maxCount") > 1);
        assertEquals(false, slot(bera, UNSHOWN_SLOT).get("countShown"));
        assertEquals(true, one.get("countShown"));
        assertEquals(true, slot(bera, 4).get("countShown"));
        assertEquals(false, slot(bera, TOOLTIP_SLOT).get("countShown"));
        assertEquals(1, slot(bera, TOOLTIP_SLOT).get("maxCount"));
    }

    @Test
    public void countOnTooltipSlotRefused() throws Exception {
        Response refused = SettingsRouteFixture.refused(() -> route().saveRewards(BERA,
                save(0, set(TOOLTIP_SLOT, POTION, 2)), session.admin));
        assertEquals(400, refused.getStatus());
        assertEquals("COUNT_RANGE", SettingsRouteFixture.body(refused).get("problem"));
        assertEquals(TOOLTIP_SLOT, SettingsRouteFixture.body(refused).get("slot"));
    }

    @Test
    public void contract1AnswerIsUnchanged() throws Exception {
        for (Map<String, Object> answer : List.of(route().winterCountdown(session.admin),
                route().winterCountdown(session.admin, 1))) {
            assertEquals(1, answer.get("version"));
            assertFalse(world(answer, BERA).containsKey("rewards"));
            assertFalse(world(answer, BERA).containsKey("rewardsRevision"));
            assertEquals(WinterRewardStore.LAST_SLOT, ((List<?>) answer.get("rewards")).size());
            assertFalse(((Map<?, ?>) ((List<?>) answer.get("rewards")).get(0)).containsKey("countShown"));
        }
    }

    @Test
    public void contract1RewardsAreTheClientsEvenWhenAWorldChangedOne() throws Exception {
        route().saveRewards(BERA, save(0, set(SLOT_ONE, POTION, 3)), session.admin);

        Map<?, ?> first = (Map<?, ?>) ((List<?>) route().winterCountdown(session.admin).get("rewards")).get(0);
        Map<?, ?> item = (Map<?, ?>) ((List<?>) first.get("items")).get(0);
        assertEquals(CLIENT_SLOT_ONE_ITEM, item.get("item"));
    }

    @Test
    public void contract3Refused() {
        Response refused = SettingsRouteFixture.refused(() -> route().winterCountdown(session.admin, UNKNOWN_CONTRACT));
        assertEquals(400, refused.getStatus());
        assertEquals("contract", SettingsRouteFixture.body(refused).get("field"));
    }

    @Test
    public void saveRaisesRewardsRevision() throws Exception {
        Map<String, Object> saved = route().saveRewards(BERA, save(0, set(SLOT_ONE, POTION, 3)), session.admin);

        assertEquals(1, saved.get("rewardsRevision"));
        Map<String, Object> one = slot(saved, SLOT_ONE);
        assertEquals(true, one.get("changed"));
        assertEquals(POTION, ((Map<?, ?>) one.get("value")).get("item"));
        Map<String, Object> read = route().winterCountdown(session.admin, CONTRACT_2);
        assertEquals(1, world(read, BERA).get("rewardsRevision"));
        assertEquals(0, world(read, KRONOS).get("rewardsRevision"));
        assertEquals(false, slot(world(read, KRONOS), SLOT_ONE).get("changed"));

        Map<String, Object> back = route().saveRewards(BERA, save(1, reset(SLOT_ONE)), session.admin);
        assertEquals(2, back.get("rewardsRevision"));
        assertEquals(false, slot(back, SLOT_ONE).get("changed"));
    }

    @Test
    public void aStaleRevisionIsRefusedAndWritesNothing() throws Exception {
        route().saveRewards(BERA, save(0, set(SLOT_ONE, POTION, 3)), session.admin);

        Response refused = SettingsRouteFixture.refused(() -> route().saveRewards(BERA,
                save(0, set(2, OTHER_POTION, 1)), session.admin));

        assertEquals(409, refused.getStatus());
        assertEquals("STALE_REVISION", SettingsRouteFixture.body(refused).get("code"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
    }

    @Test
    public void unknownWorldAndReadOnlyServerRefused() throws Exception {
        Response none = SettingsRouteFixture.refused(() -> route().saveRewards(NO_SUCH_WORLD,
                save(0, set(SLOT_ONE, POTION, 3)), session.admin));
        assertEquals(404, none.getStatus());
        assertEquals("NOT_FOUND", SettingsRouteFixture.body(none).get("code"));

        readOnly = true;
        Response blocked = SettingsRouteFixture.refused(() -> route().saveRewards(BERA,
                save(0, set(SLOT_ONE, POTION, 3)), session.admin));
        assertEquals("READ_ONLY_TEST_SERVER", SettingsRouteFixture.body(blocked).get("code"));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
    }

    @Test
    public void countOnSlotWithoutCountRefused() throws Exception {
        Response refused = SettingsRouteFixture.refused(() -> route().saveRewards(BERA,
                save(0, set(UNSHOWN_SLOT, POTION, 4)), session.admin));
        assertEquals(400, refused.getStatus());
        assertEquals("COUNT_RANGE", SettingsRouteFixture.body(refused).get("problem"));
        assertEquals(UNSHOWN_SLOT, SettingsRouteFixture.body(refused).get("slot"));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));

        Map<String, Object> saved = route().saveRewards(BERA, save(0, set(UNSHOWN_SLOT, POTION, 1)), session.admin);
        assertEquals(POTION, ((Map<?, ?>) slot(saved, UNSHOWN_SLOT).get("value")).get("item"));
    }

    @Test
    public void oneBadChangeRefusesTheWholeSave() throws Exception {
        Response refused = SettingsRouteFixture.refused(() -> route().saveRewards(BERA,
                save(0, set(SLOT_ONE, POTION, 3), set(2, 2_100_000_000, 1)), session.admin));
        assertEquals("ITEM_UNKNOWN", SettingsRouteFixture.body(refused).get("problem"));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
    }

    @Test
    public void capabilitiesAdvertiseWinterRewards() {
        Map<String, Object> caps = SettingsRouteFixture.settings(new AtomicBoolean(false), db::open)
                .capabilities(session.admin);
        assertEquals(1, caps.get("winterCountdownRewards"));
        assertEquals(1, caps.get("winterCountdown"));
    }

    @Test
    public void onlyAnAdminReadsIt() {
        for (String token : new String[]{null, "not-a-token", session.player}) {
            Exception refused = assertThrows(Exception.class, () -> route().winterCountdown(token));
            assertTrue(refused.getClass().getName(), refused instanceof WebApplicationException);
            if (session.player.equals(token)) {
                assertTrue(refused instanceof ForbiddenException);
            }
        }
    }

    @Test
    public void theCapabilitiesAdvertiseIt() {
        assertEquals(WinterCountdownRoute.VERSION, SettingsRouteFixture.settings(new AtomicBoolean(false), db::open)
                .capabilities(session.admin).get("winterCountdown"));
    }

    @Test
    public void aSaveWithDatesOutOfOrderIsRefusedNamingTheSettingAndWritesNothing() throws Exception {
        Profile bera = service.state(BERA).profile();
        List<List<Object>> before = settingsRows(db);
        BadRequestException early = assertThrows(BadRequestException.class, () -> features().save(
                worldSave(bera.revision(), Map.of(Feature.WINTER_DDAY, 20261007)), "world", String.valueOf(BERA),
                session.admin));
        assertTrue(early.getMessage(), early.getMessage().contains(Feature.WINTER_DDAY.getLabel()));
        BadRequestException shortEnd = assertThrows(BadRequestException.class, () -> features().save(
                worldSave(bera.revision(), Map.of(Feature.WINTER_END, 20261120)), "world", String.valueOf(BERA),
                session.admin));
        assertTrue(shortEnd.getMessage(), shortEnd.getMessage().contains(Feature.WINTER_END.getLabel()));
        BadRequestException notADate = assertThrows(BadRequestException.class, () -> features().save(
                worldSave(bera.revision(), Map.of(Feature.WINTER_START, 20260230)), "world", String.valueOf(BERA),
                session.admin));
        assertTrue(notADate.getMessage(), notADate.getMessage().contains(Feature.WINTER_START.getLabel())
                && notADate.getMessage().contains("yyyyMMdd"));
        assertEquals(before, settingsRows(db));
        assertEquals(WinterSchedule.CLIENT, WinterSchedule.of(service.state(BERA).profile().saved()));
        assertEquals("each refusal names its setting", List.of(Feature.WINTER_DDAY.getKey(),
                Feature.WINTER_END.getKey(), Feature.WINTER_START.getKey()), List.of(key(early), key(shortEnd),
                key(notADate)));
        assertEquals(400, early.getResponse().getStatus());
        assertEquals(early.getMessage(), ((Map<?, ?>) early.getResponse().getEntity()).get("err_msg"));
    }

    private static Object key(BadRequestException refused) {
        return ((Map<?, ?>) refused.getResponse().getEntity()).get("key");
    }
}
