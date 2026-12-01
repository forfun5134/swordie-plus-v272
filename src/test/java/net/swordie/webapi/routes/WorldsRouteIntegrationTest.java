package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.DefinitionsExport;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Logs;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRefusal;
import net.swordie.ms.world.registry.WorldRegistryService;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.WebApi;
import net.swordie.webapi.WebApiProvidersTest;
import org.apache.logging.log4j.Level;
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
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.SQLTransactionRollbackException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The launcher's Worlds tab through the admin API: the registry's worlds listed with their saved and running state,
 * and created, edited, launched, closed and deleted, with every refusal coded and writing nothing. The routes run in
 * this JVM on the disposable database; no port is opened. Fixture: Bera running, Kronos closed with one character,
 * Aurora not launched (the client doesn't show it), and an account without characters in Kradia.
 */
public class WorldsRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final int CHALLENGER = WorldId.Burning.getVal();
    private static final int YETI = WorldId.ArcaneKR.getVal();
    private static final int CHALLENGER_HEROIC = WorldId.Challenger.getVal();
    private static final int LUNA = WorldId.LunaEU.getVal();
    private static final int QUANAH = WorldId.Quanah.getVal();
    private static final int SCANIA = WorldId.Scania2.getVal();
    private static final int HYPERION = WorldId.Hyperion.getVal();
    /** No world file and not offered: only an account with a character is in it. */
    private static final int BROA = WorldId.Broa.getVal();
    private static final int UNKNOWN_WORLD = 99;
    private static final int FIRST_ACCOUNT = 2_000_000_910;
    private static final int FIRST_CHARACTER = 2_000_000_950;
    private static final int FIXTURE_ROWS = 40;
    private static final String SOLIS_HEROIC = "{\"worldId\":46,\"type\":\"heroic\",\"channels\":2}";

    private Session session;
    private File worlds;
    private WorldFeatureService service;
    private WorldRegistryService registry;
    private boolean testServer;
    private int accounts;
    private int characters;

    @Before
    public void runningServer() throws Exception {
        worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"),
                List.of("world.enabled=false", "world.id=Kronos", "world.name=Kronos", "world.type=heroic",
                        "world.maxChannels=2"),
                List.of("world.enabled=false", "world.id=Aurora", "world.name=Aurora", "world.maxChannels=2"));
        removeFixtureRows();
        for (int worldId : List.of(KRONOS, SOLIS, CHALLENGER, YETI, CHALLENGER_HEROIC, BROA, RETAINED)) {
            assertEquals("another test left characters in world " + worldId, 0, characterCount(worldId));
        }
        account(KRONOS, 1);
        account(RETAINED, 0);
        session = Session.open(db, BERA);
        start();
    }

    @After
    public void restore() throws Exception {
        session.close();
        removeFixtureRows();
        clearWorldRegistry(db);
        clearWorldSettings(db);
    }

    // ---------------------------------------------------------------------------------------------- list

    @Test
    public void listKeepsTheOldFieldsAndAddsTheNewOnes() throws Exception {
        Map<String, Object> answer = route().list(session.admin);

        assertEquals(Set.of("worlds", "loginPort", "maxChannels", "oldRelayPorts"), answer.keySet());
        assertEquals(Set.of("id", "name", "type", "enabled", "active", "profileAvailable", "state", "channels",
                "runningChannels", "ports", "runningPorts", "characters", "online", "nameEditable", "typeEditable",
                "deletable", "reopenable", "lockedReasons", "pendingType", "typeUnverified", "revision"),
                row(answer, BERA).keySet());
        assertEquals("by id; the account-only world without characters isn't listed", List.of(BERA, AURORA, KRONOS),
                ids(answer));
        assertEquals(ServerConstants.LOGIN_PORT, answer.get("loginPort"));
        assertEquals(WorldRules.MAX_CHANNELS, answer.get("maxChannels"));
        assertEquals("world 1's channels 1 and 20 at this login port, 8585-8604 at 8484",
                List.of(ports(BERA, 1).get(0), ports(BERA, 20).get(19)), answer.get("oldRelayPorts"));

        Map<String, Object> bera = row(answer, BERA);
        assertEquals("LIVE", bera.get("state"));
        assertEquals(ports(BERA, 2), bera.get("ports"));
        assertEquals(2, bera.get("channels"));
        assertEquals(RUNNING_CHANNELS, bera.get("runningChannels"));
        assertEquals(ports(BERA, RUNNING_CHANNELS), bera.get("runningPorts"));
        assertEquals(0, bera.get("online"));
        assertEquals(false, bera.get("nameEditable"));
        assertEquals(false, bera.get("deletable"));
        assertEquals("already open", false, bera.get("reopenable"));
        assertEquals("WAS_LAUNCHED", locked(bera).get("name"));
        assertEquals("WORLD_RUNNING", locked(bera).get("delete"));

        Map<String, Object> aurora = row(answer, AURORA);
        assertEquals("NOT_LAUNCHED", aurora.get("state"));
        assertNull(aurora.get("runningChannels"));
        assertNull(aurora.get("runningPorts"));
        assertEquals(0, aurora.get("characters"));
        assertEquals(true, aurora.get("nameEditable"));
        assertEquals(true, aurora.get("typeEditable"));
        assertEquals(true, aurora.get("deletable"));
        assertEquals("the client doesn't show world 17", false, aurora.get("reopenable"));
        assertEquals(Map.of("reopen", "NAME_NOT_OFFERED"), locked(aurora));
        assertNull(aurora.get("pendingType"));
        assertEquals(false, aurora.get("typeUnverified"));
        assertEquals(read(AURORA).revision(), aurora.get("revision"));
    }

    @Test
    public void launcher0412StillReadsTheList() throws Exception {
        Map<String, Object> answer = route().list(session.admin);
        assertEquals(oldFields(BERA, "Bera", "interactive", true, true, true), old(row(answer, BERA)));
        assertEquals(oldFields(AURORA, "Aurora", "interactive", false, false, true), old(row(answer, AURORA)));
        assertEquals(oldFields(KRONOS, "Kronos", "heroic", false, false, true), old(row(answer, KRONOS)));

        route().close(BERA, expected(revisionOf(BERA)), session.admin);

        Map<String, Object> bera = row(route().list(session.admin), BERA);
        assertEquals("a close waits for the restart: this start still runs Bera",
                oldFields(BERA, "Bera", "interactive", true, true, true), old(bera));
        assertEquals("CLOSES_AT_RESTART", bera.get("state"));
        assertTrue("Keep open", (Boolean) bera.get("reopenable"));
        assertTrue(exported(DefinitionsExport.active(service), BERA).getBoolean("enabled"));
        assertTrue(exported(DefinitionsExport.definitions(service), BERA).getBoolean("enabled"));
        assertFalse(exported(DefinitionsExport.active(service), KRONOS).getBoolean("enabled"));
    }

    @Test
    public void closedWorldWithCharactersShowsItsCount() throws Exception {
        Map<String, Object> kronos = row(route().list(session.admin), KRONOS);
        assertEquals("CLOSED", kronos.get("state"));
        assertEquals(1, kronos.get("characters"));
        assertEquals(false, kronos.get("nameEditable"));
        assertEquals(false, kronos.get("typeEditable"));
        assertEquals(false, kronos.get("deletable"));
        assertEquals(true, kronos.get("reopenable"));
        assertEquals(Map.of("name", "WAS_LAUNCHED", "type", "HAS_HAD_CHARACTER", "delete", "HAS_HAD_CHARACTER"),
                locked(kronos));

        account(BROA, 1);
        start();

        Map<String, Object> broa = row(route().list(session.admin), BROA);
        assertEquals("CLOSED", broa.get("state"));
        assertEquals(true, broa.get("typeUnverified"));
        assertEquals("the import guessed its type", true, broa.get("typeEditable"));
        assertEquals(1, broa.get("characters"));
        assertEquals(false, broa.get("reopenable"));
        assertEquals("NAME_NOT_OFFERED", locked(broa).get("reopen"));
        assertEquals("HAS_HAD_CHARACTER", locked(broa).get("delete"));
        assertEquals("its settings wait for a start that opens it", false, broa.get("profileAvailable"));
        assertFalse(ids(route().list(session.admin)).contains(RETAINED));
    }

    @Test
    public void anOpenWorldTheClientDoesNotShowSaysAClosedOneCouldNotBeReopened() throws Exception {
        session.close();
        worlds = freshWorlds(db, folder,
                List.of("world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2"),
                List.of("world.enabled=true", "world.id=Aurora", "world.name=Aurora", "world.maxChannels=2"));
        start();
        session = Session.open(db, BERA, AURORA);

        Map<String, Object> aurora = row(route().list(session.admin), AURORA);
        assertEquals("LIVE", aurora.get("state"));
        assertEquals("already open", false, aurora.get("reopenable"));
        assertEquals("closed, the client couldn't show it again", "NAME_NOT_OFFERED", locked(aurora).get("reopen"));
        assertFalse(locked(row(route().list(session.admin), BERA)).containsKey("reopen"));

        Map<String, Object> closing = route().close(AURORA, expected(revisionOf(aurora)), session.admin);
        assertEquals("CLOSES_AT_RESTART", closing.get("state"));
        assertEquals("Keep open while it still runs", true, closing.get("reopenable"));
        assertFalse(locked(closing).containsKey("reopen"));
    }

    @Test
    public void aCharacterTheRecordMissedLocksTheDelete() throws Exception {
        route().create(SOLIS_HEROIC, session.admin);
        account(SOLIS, 1);

        Map<String, Object> solis = row(route().list(session.admin), SOLIS);
        assertEquals(1, solis.get("characters"));
        assertEquals(false, solis.get("deletable"));
        assertEquals("HAS_HAD_CHARACTER", locked(solis).get("delete"));
        try (Logs logs = Logs.of("net.swordie.ms.world.registry")) {
            Response recorded = refused(() -> route().delete(SOLIS, String.valueOf(revisionOf(solis)),
                    session.admin));
            Map<String, Object> answer = body(recorded);
            assertEquals(409, recorded.getStatus());
            assertEquals("HAS_HAD_CHARACTER", answer.get("code"));
            assertEquals(SOLIS, answer.get("worldId"));
            assertEquals("the record's revision after the character was recorded", read(SOLIS).revision(),
                    answer.get("revision"));
            assertEquals(revisionOf(solis) + 1, read(SOLIS).revision());
            assertEquals("LOAD_WORLDS", answer.get("retry"));
            assertEquals("World 46 has characters, so it can't be deleted; its record didn't count them and now does "
                    + "(revision " + read(SOLIS).revision() + "): load the worlds again.", answer.get("err_msg"));
            logs.assertLogged(Level.WARN, "[World registry] settings-Admin couldn't delete world 46");
        }
        assertTrue("the delete recorded the character", read(SOLIS).hadCharacter());
        Map<String, Object> plain = refusal(409, "HAS_HAD_CHARACTER", SOLIS, () -> route().delete(SOLIS,
                String.valueOf(revisionOf(SOLIS)), session.admin));
        assertFalse("a refusal that wrote nothing", plain.containsKey("revision") || plain.containsKey("retry"));
    }

    @Test
    public void namesAreTheOfferedOnesNotInUse() throws Exception {
        // Quanah is offered since 0ae2cdc80
        assertEquals(Map.of("names", List.of(name(SCANIA, "Scania"), name(LUNA, "Luna"), name(QUANAH, "Quanah"),
                name(SOLIS, "Solis"), name(CHALLENGER, "Challenger-Interactive"), name(YETI, "Yeti x Pink Bean"),
                name(CHALLENGER_HEROIC, "Challenger-Heroic"), name(HYPERION, "Hyperion"))),
                route().names(session.admin));

        route().create(SOLIS_HEROIC, session.admin);

        assertFalse(route().names(session.admin).toString().contains("Solis"));
    }

    @Test
    public void aStartNoticeIsShown() throws Exception {
        Method notices = WorldFeatureService.class.getDeclaredMethod("setStartNotices", List.class);
        notices.setAccessible(true);
        notices.invoke(service, List.of("World 52 (Challenger-Heroic) stays interactive: the change was dropped.",
                "World 46 (Solis) is heroic now."));

        assertEquals("World 52 (Challenger-Heroic) stays interactive: the change was dropped. World 46 (Solis) is "
                + "heroic now.", route().list(session.admin).get("notice"));
    }

    // -------------------------------------------------------------------------------------------- writes

    @Test
    public void createThenLaunchThenCancel() throws Exception {
        try (Logs logs = Logs.of("net.swordie.webapi.routes")) {
            Map<String, Object> made = route().create(SOLIS_HEROIC, session.admin);

            assertEquals(made, row(route().list(session.admin), SOLIS));
            assertEquals("NOT_LAUNCHED", made.get("state"));
            assertEquals(oldFields(SOLIS, "Solis", "heroic", false, false, true), old(made));
            assertEquals(2, made.get("channels"));
            assertEquals(ports(SOLIS, 2), made.get("ports"));
            assertNull(made.get("runningChannels"));
            assertNull(made.get("runningPorts"));
            assertEquals(0, made.get("characters"));
            assertEquals(0, made.get("online"));
            assertEquals(true, made.get("nameEditable"));
            assertEquals(true, made.get("typeEditable"));
            assertEquals(true, made.get("deletable"));
            assertEquals(true, made.get("reopenable"));
            assertEquals(Map.of(), made.get("lockedReasons"));
            assertNull(made.get("pendingType"));
            assertEquals(0L, made.get("revision"));
            assertEquals(Preset.HEROIC, stored(db, SOLIS).initialPreset());

            Map<String, Object> opened = route().open(SOLIS, expected(revisionOf(made)), session.admin);
            assertEquals("OPENS_AT_RESTART", opened.get("state"));
            assertEquals("this start doesn't run it", false, opened.get("enabled"));
            assertEquals(false, opened.get("reopenable"));

            Map<String, Object> cancelled = route().close(SOLIS, expected(revisionOf(opened)), session.admin);
            assertEquals("NOT_LAUNCHED", cancelled.get("state"));
            assertEquals(revisionOf(opened) + 1, revisionOf(cancelled));

            logs.assertLogged(Level.INFO, "[Admin] settings-Admin: created world 46 (Solis)");
            logs.assertLogged(Level.INFO, "[Admin] settings-Admin: opened world 46 (Solis)");
            logs.assertLogged(Level.INFO, "[Admin] settings-Admin: closed world 46 (Solis)");
        }
    }

    @Test
    public void editRenamesRetypesAndRecounts() throws Exception {
        Map<String, Object> made = route().create(SOLIS_HEROIC, session.admin);

        Map<String, Object> renamed = route().edit(SOLIS, edit(revisionOf(made), "\"worldId\":48"), session.admin);
        assertEquals(CHALLENGER, renamed.get("id"));
        assertEquals("Challenger-Interactive", renamed.get("name"));
        assertEquals("heroic", renamed.get("type"));
        assertEquals(ports(CHALLENGER, 2), renamed.get("ports"));
        assertEquals(List.of(BERA, AURORA, KRONOS, CHALLENGER), ids(route().list(session.admin)));

        Map<String, Object> retyped = route().edit(CHALLENGER, edit(revisionOf(renamed), "\"type\":\"interactive\""),
                session.admin);
        assertEquals("interactive", retyped.get("type"));
        assertEquals(Preset.GMS_LIKE, stored(db, CHALLENGER).initialPreset());

        Map<String, Object> recounted = route().edit(CHALLENGER, edit(revisionOf(retyped), "\"channels\":3"),
                session.admin);
        assertEquals(3, recounted.get("channels"));
        assertEquals(ports(CHALLENGER, 3), recounted.get("ports"));

        Map<String, Object> unchanged = route().edit(CHALLENGER, edit(revisionOf(recounted), "\"channels\":3"),
                session.admin);
        assertEquals("nothing changed, nothing written", recounted, unchanged);
    }

    @Test
    public void aTypeChangeOnARunningWorldWaitsForTheRestart() throws Exception {
        Map<String, Object> made = route().create("{\"worldId\":52,\"type\":\"interactive\",\"channels\":1}",
                session.admin);
        Map<String, Object> opened = route().open(CHALLENGER_HEROIC, expected(revisionOf(made)), session.admin);
        World running = mock(World.class);
        when(running.getWorldId()).thenReturn(WorldId.Challenger);
        Server.getInstance().getWorlds().add(running);
        try {
            Map<String, Object> pending = route().edit(CHALLENGER_HEROIC, edit(revisionOf(opened),
                    "\"type\":\"heroic\""), session.admin);
            assertEquals("LIVE", pending.get("state"));
            assertEquals("interactive", pending.get("type"));
            assertEquals("heroic", pending.get("pendingType"));
            assertEquals(0, pending.get("runningChannels"));

            Map<String, Object> cancelled = route().edit(CHALLENGER_HEROIC, edit(revisionOf(pending),
                    "\"type\":\"interactive\""), session.admin);
            assertNull(cancelled.get("pendingType"));
        } finally {
            Server.getInstance().getWorlds().remove(running);
        }
    }

    @Test
    public void aSavedChannelCountDoesNotTouchTheRunningWorld() throws Exception {
        route().edit(BERA, edit(revisionOf(BERA), "\"channels\":3"), session.admin);

        Map<String, Object> bera = row(route().list(session.admin), BERA);
        assertEquals(3, bera.get("channels"));
        assertEquals(ports(BERA, 3), bera.get("ports"));
        assertEquals(2, bera.get("runningChannels"));
        assertEquals(ports(BERA, 2), bera.get("runningPorts"));
        assertEquals("LIVE", bera.get("state"));
    }

    @Test
    public void deleteForgetsTheWorld() throws Exception {
        Map<String, Object> made = route().create("{\"worldId\":50,\"type\":\"interactive\",\"channels\":1}",
                session.admin);

        assertEquals(Map.of("deleted", YETI), route().delete(YETI, String.valueOf(revisionOf(made)), session.admin));

        assertFalse(ids(route().list(session.admin)).contains(YETI));
        assertTrue(route().names(session.admin).toString().contains("Yeti x Pink Bean"));
        assertTrue(read(YETI).deleted());
        assertNull(stored(db, YETI));
    }

    @Test
    public void twoAdminsOneWins() throws Exception {
        long rev = revisionOf(route().create(SOLIS_HEROIC, session.admin));
        route().open(SOLIS, expected(rev), session.admin);

        Map<String, Object> stale = body(refused(() -> route().edit(SOLIS, edit(rev, "\"channels\":3"),
                session.otherAdmin)));

        assertEquals("STALE_REVISION", stale.get("code"));
        assertEquals("LOAD_WORLDS", stale.get("retry"));
        assertEquals(rev + 1, stale.get("revision"));
        assertEquals(rev, stale.get("expectedRevision"));
        assertEquals(2, row(route().list(session.admin), SOLIS).get("channels"));
        try (Logs logs = Logs.of("net.swordie.webapi.routes")) {
            assertEquals(3, route().edit(SOLIS, edit(rev + 1, "\"channels\":3"), session.otherAdmin).get("channels"));
            logs.assertLogged(Level.INFO, "[Admin] settings-OtherAdmin: changed world 46: now world 46 (Solis)");
        }
    }

    // ---------------------------------------------------------------------------------------------- refusals

    @Test
    public void everyRefusalHasItsCodeAndWritesNothing() throws Exception {
        List<List<Object>> registryBefore = registryRows();
        List<List<Object>> settingsBefore = settingsRows(db);
        long bera = revisionOf(BERA);
        long kronos = revisionOf(KRONOS);
        long aurora = revisionOf(AURORA);

        refusal(409, "NAME_TAKEN", BERA, () -> route().create(create(BERA, "interactive", 2), session.admin));
        refusal(409, "NAME_TAKEN", KRONOS, () -> route().create(create(KRONOS, "heroic", 2), session.admin));
        refusal(400, "NAME_NOT_OFFERED", AURORA, () -> route().create(create(AURORA, "interactive", 2),
                session.admin));
        refusal(400, "NAME_NOT_OFFERED", UNKNOWN_WORLD, () -> route().create(create(UNKNOWN_WORLD, "interactive", 2),
                session.admin));
        Map<String, Object> channels = refusal(400, "CHANNELS_OUT_OF_RANGE", CHALLENGER,
                () -> route().create(create(CHALLENGER, "interactive", WorldRules.MAX_CHANNELS + 1), session.admin));
        assertEquals(WorldRules.MAX_CHANNELS, channels.get("max"));
        assertEquals(WorldRules.MIN_CHANNELS, channels.get("min"));
        Map<String, Object> stale = refusal(409, "STALE_REVISION", BERA,
                () -> route().close(BERA, expected(bera + 1), session.admin));
        assertEquals(bera, stale.get("revision"));
        assertEquals(bera + 1, stale.get("expectedRevision"));
        assertEquals("LOAD_WORLDS", stale.get("retry"));
        assertEquals(409, refused(() -> route().delete(KRONOS, String.valueOf(kronos), session.admin)).getStatus());
        Map<String, Object> hadCharacter = refusal(409, "HAS_HAD_CHARACTER", KRONOS, () -> route().delete(KRONOS,
                String.valueOf(kronos), session.admin));
        assertFalse(hadCharacter.containsKey("revision") || hadCharacter.containsKey("retry"));
        refusal(409, "WORLD_RUNNING", BERA, () -> route().delete(BERA, String.valueOf(bera), session.admin));
        refusal(409, "NAME_LOCKED", BERA, () -> route().edit(BERA, edit(bera, "\"worldId\":46"), session.admin));
        refusal(409, "NAME_LOCKED", KRONOS, () -> route().edit(KRONOS, edit(kronos, "\"worldId\":46"),
                session.admin));
        refusal(409, "TYPE_LOCKED", KRONOS, () -> route().edit(KRONOS, edit(kronos, "\"type\":\"interactive\""),
                session.admin));
        refusal(409, "NAME_TAKEN", KRONOS, () -> route().edit(AURORA, edit(aurora, "\"worldId\":45"),
                session.admin));
        refusal(400, "NAME_NOT_OFFERED", UNKNOWN_WORLD, () -> route().edit(AURORA, edit(aurora, "\"worldId\":99"),
                session.admin));
        refusal(400, "NAME_NOT_OFFERED", AURORA, () -> route().open(AURORA, expected(aurora), session.admin));
        refusal(404, "WORLD_NOT_FOUND", UNKNOWN_WORLD, () -> route().open(UNKNOWN_WORLD, expected(0),
                session.admin));
        refusal(404, "WORLD_NOT_FOUND", UNKNOWN_WORLD, () -> route().edit(UNKNOWN_WORLD, edit(0, "\"channels\":2"),
                session.admin));
        refusal(404, "WORLD_NOT_FOUND", UNKNOWN_WORLD, () -> route().delete(UNKNOWN_WORLD, "0", session.admin));

        assertEquals(registryBefore, registryRows());
        assertEquals(settingsBefore, settingsRows(db));
    }

    @Test
    public void everyRefusalReasonHasItsStatus() throws Exception {
        int port = ports(SOLIS, 2).get(1);
        WorldRefusal reserved = assertThrows(WorldRefusal.class,
                () -> WorldRules.checkChannels(SOLIS, 2, ServerConstants.LOGIN_PORT, Set.of(port)));

        Map<String, Object> answer = body(WorldsRoute.refusal(reserved, SOLIS).getResponse());

        assertEquals(400, WorldsRoute.refusal(reserved, SOLIS).getResponse().getStatus());
        assertEquals("PORT_PROBLEM", answer.get("code"));
        assertEquals(SOLIS, answer.get("worldId"));
        assertEquals(port, answer.get("port"));
        for (WorldRefusal.Reason reason : WorldRefusal.Reason.values()) {
            assertNotNull(reason.name(), SettingsWrites.Problem.valueOf(reason.name()));
        }
    }

    @Test
    public void badRequestsAreRefusedAndWriteNothing() throws Exception {
        List<List<Object>> registryBefore = registryRows();
        List<List<Object>> settingsBefore = settingsRows(db);
        long aurora = revisionOf(AURORA);
        List<ThrowingRunnable> calls = List.of(
                () -> route().create("not json", session.admin),
                () -> route().create("{\"worldId\":46,\"type\":\"heroic\",\"channels\":2,\"name\":\"Elysium\"}",
                        session.admin),
                () -> route().create("{\"type\":\"heroic\",\"channels\":2}", session.admin),
                () -> route().create("{\"worldId\":46,\"channels\":2}", session.admin),
                () -> route().create("{\"worldId\":46,\"type\":\"heroic\"}", session.admin),
                () -> route().create("{\"worldId\":46,\"type\":\"reboot\",\"channels\":2}", session.admin),
                () -> route().create("{\"worldId\":46,\"type\":\"heroic\",\"channels\":\"two\"}", session.admin),
                () -> route().create("{\"worldId\":46,\"type\":\"heroic\",\"channels\":2.5}", session.admin),
                () -> route().create("{\"worldId\":\"Solis\",\"type\":\"heroic\",\"channels\":2}", session.admin),
                () -> route().edit(AURORA, "{\"channels\":3}", session.admin),
                () -> route().edit(AURORA, expected(aurora), session.admin),
                () -> route().edit(AURORA, edit(aurora, "\"open\":true"), session.admin),
                () -> route().open(AURORA, "{}", session.admin),
                () -> route().close(AURORA, edit(aurora, "\"channels\":2"), session.admin),
                () -> route().delete(AURORA, null, session.admin),
                () -> route().delete(AURORA, "x", session.admin),
                () -> route().delete(AURORA, "-1", session.admin));
        for (ThrowingRunnable call : calls) {
            assertThrows(BadRequestException.class, call);
        }
        assertEquals(registryBefore, registryRows());
        assertEquals(settingsBefore, settingsRows(db));
    }

    @Test
    public void notAnAdmin() throws Exception {
        List<List<Object>> registryBefore = registryRows();
        for (String token : new String[]{null, "not-a-token", session.player}) {
            List<ThrowingRunnable> calls = List.of(
                    () -> route().list(token),
                    () -> route().names(token),
                    () -> route().create(SOLIS_HEROIC, token),
                    () -> route().edit(AURORA, edit(0, "\"channels\":3"), token),
                    () -> route().open(AURORA, expected(0), token),
                    () -> route().close(BERA, expected(0), token),
                    () -> route().delete(AURORA, "0", token));
            Class<? extends Exception> expected = token == null ? BadRequestException.class
                    : ForbiddenException.class;
            for (ThrowingRunnable call : calls) {
                assertThrows(expected, call);
            }
        }
        assertEquals(registryBefore, registryRows());
    }

    @Test
    public void readOnlyTestServer() throws Exception {
        assertEquals(Map.ofEntries(
                Map.entry("worldSettings", true),
                Map.entry("sharedSettingsSave", true),
                Map.entry("settingsVersion", 2),
                Map.entry("worldManagement", true),
                Map.entry("eventRuns", EventRunsRoute.VERSION),
                Map.entry("eventSettings", EventRunSettingsRoute.VERSION),
                Map.entry("winterCountdown", WinterCountdownRoute.VERSION),
                Map.entry("eventRunPresets", 1),
                Map.entry("eventRunRewards", 1),
                Map.entry("eventRunPasses", 1),
                Map.entry("winterCountdownRewards", 1)), settings().capabilities(session.admin));
        testServer = true;
        assertEquals(false, settings().capabilities(session.admin).get("worldManagement"));
        List<List<Object>> registryBefore = registryRows();
        long aurora = revisionOf(AURORA);
        List<ThrowingRunnable> writes = List.of(
                () -> route().create(SOLIS_HEROIC, session.admin),
                () -> route().edit(AURORA, edit(aurora, "\"channels\":3"), session.admin),
                () -> route().open(KRONOS, expected(revisionOf(KRONOS)), session.admin),
                () -> route().close(BERA, expected(revisionOf(BERA)), session.admin),
                () -> route().delete(AURORA, String.valueOf(aurora), session.admin));
        for (ThrowingRunnable write : writes) {
            Response refused = refused(write);
            assertEquals(403, refused.getStatus());
            assertEquals("READ_ONLY_TEST_SERVER", body(refused).get("code"));
        }
        assertEquals("the tab is shown, without actions", List.of(BERA, AURORA, KRONOS),
                ids(route().list(session.admin)));
        assertEquals(8, ((List<?>) route().names(session.admin).get("names")).size());
        assertEquals(registryBefore, registryRows());
    }

    // ------------------------------------------------------------------------------- failures and races

    @Test
    public void aSavedChangeIsAnsweredAsSavedWhenTheSettingsCantFollow() throws Exception {
        try (Connection con = transaction(db.open())) {
            WorldRegistryStore.insert(con, new WorldRecord(YETI, "Yeti x Pink Bean", WorldType.Normal, 1, false, null,
                    false, null, false, false, 0), "test");
            con.commit();
        }
        try (Logs logs = Logs.of("net.swordie.ms.world.registry")) {
            Map<String, Object> opened = route().open(YETI, expected(0), session.admin);

            assertEquals("OPENS_AT_RESTART", opened.get("state"));
            assertEquals(1L, opened.get("revision"));
            logs.assertLogged(Level.ERROR, "[World registry] World 50's change was saved");
        }
        assertTrue(read(YETI).open());
    }

    @Test
    public void twoCreatesOfOneWorldAtOnce() throws Exception {
        CyclicBarrier bothLocked = new CyclicBarrier(2);
        WorldsRoute racing = routeOn(() -> HeroicTestDatabase.watched(db.open(), sql -> {
            if (sql.startsWith(REGISTRY_INSERT)) {
                try {
                    bothLocked.await(WAIT_SECONDS, TimeUnit.SECONDS);
                } catch (InterruptedException | BrokenBarrierException | TimeoutException e) {
                    throw new SQLException("Injected: the other create never came", e);
                }
            }
        }));
        Callable<Map<String, Object>> create = () -> racing.create(SOLIS_HEROIC, session.admin);
        List<Map<String, Object>> made = new ArrayList<>();
        List<Response> refusals = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (Future<Map<String, Object>> result : pool.invokeAll(List.of(create, create), WAIT_SECONDS,
                    TimeUnit.SECONDS)) {
                try {
                    made.add(result.get());
                } catch (ExecutionException e) {
                    assertTrue(String.valueOf(e.getCause()), e.getCause() instanceof WebApplicationException);
                    refusals.add(((WebApplicationException) e.getCause()).getResponse());
                }
            }
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, made.size());
        assertEquals(1, refusals.size());
        assertEquals(409, refusals.get(0).getStatus());
        Map<String, Object> lost = body(refusals.get(0));
        assertTrue(lost.toString(), lost.get("code").equals("NAME_TAKEN")
                || lost.get("code").equals("STALE_REVISION") && "LOAD_WORLDS".equals(lost.get("retry")));
        assertEquals(0L, read(SOLIS).revision());
        assertEquals(Preset.HEROIC, stored(db, SOLIS).initialPreset());
        assertEquals(made.get(0), row(route().list(session.admin), SOLIS));
    }

    @Test
    public void aCreateThatLostTheRaceIsRetryableAndWritesNothing() throws Exception {
        List<List<Object>> registryBefore = registryRows();
        Map<SQLException, String> lost = new LinkedHashMap<>();
        lost.put(new SQLIntegrityConstraintViolationException("Injected: Duplicate entry '46' for key 'PRIMARY'",
                "23000", 1062), "NAME_TAKEN");
        lost.put(new SQLTransactionRollbackException("Injected: Deadlock found when trying to get lock", "40001",
                1213), "STALE_REVISION");
        for (Map.Entry<SQLException, String> race : lost.entrySet()) {
            WorldsRoute failing = routeOn(() -> HeroicTestDatabase.watched(db.open(), sql -> {
                if (sql.startsWith(REGISTRY_INSERT)) {
                    throw race.getKey();
                }
            }));
            Response refused = refused(() -> failing.create(SOLIS_HEROIC, session.admin));
            assertEquals(409, refused.getStatus());
            assertEquals(race.getValue(), body(refused).get("code"));
            assertEquals(SOLIS, body(refused).get("worldId"));
            assertEquals("LOAD_WORLDS", body(refused).get("retry"));
        }
        assertEquals(registryBefore, registryRows());
        assertNull(stored(db, SOLIS));
    }

    @Test
    public void aFailedWriteSaysWhetherItWasSaved() throws Exception {
        List<List<Object>> registryBefore = registryRows();
        WorldsRoute unreachable = routeOn(() -> HeroicTestDatabase.watched(db.open(), sql -> {
            if (sql.startsWith(REGISTRY_INSERT)) {
                throw new SQLException("Injected: the database went away");
            }
        }));
        WorldsRoute lostAcknowledgement = routeOn(() -> lostCommitAcknowledgement(db.open()));
        try (Logs logs = Logs.of("net.swordie.webapi.routes")) {
            Response notSaved = refused(() -> unreachable.create(SOLIS_HEROIC, session.admin));
            assertEquals(503, notSaved.getStatus());
            assertEquals("NOT_SAVED", body(notSaved).get("code"));
            assertEquals(registryBefore, registryRows());

            Response looksSaved = refused(() -> lostAcknowledgement.create(SOLIS_HEROIC, session.admin));
            assertEquals(500, looksSaved.getStatus());
            assertEquals("OUTCOME_UNKNOWN", body(looksSaved).get("code"));
            assertEquals("LOAD_WORLDS", body(looksSaved).get("retry"));
            assertEquals("the commit went through", 0L, read(SOLIS).revision());
            assertEquals("The database didn't confirm the change to world 46 (Injected: the commit's acknowledgement "
                    + "was lost), but reading it back shows the world as the change leaves it, so it looks saved: "
                    + "load the worlds again to confirm.", body(looksSaved).get("err_msg"));

            WorldsRoute unreadable = SettingsRouteFixture.worlds(new AtomicBoolean(), firstThen(db, con -> con,
                    new AtomicBoolean(true)), registry(() -> lostCommitAcknowledgement(db.open()), service));
            Response unknown = refused(() -> unreadable.create(create(CHALLENGER, "interactive", 1),
                    session.admin));
            assertEquals(500, unknown.getStatus());
            assertEquals("OUTCOME_UNKNOWN", body(unknown).get("code"));
            assertEquals("LOAD_WORLDS", body(unknown).get("retry"));
            assertEquals("The database didn't confirm the change to world 48 (Injected: the commit's acknowledgement "
                    + "was lost), and reading it back couldn't tell whether it was saved: load the worlds again to "
                    + "see.", body(unknown).get("err_msg"));
            logs.assertLogged(Level.ERROR, "Admin page: the change to world 46 failed; reading it back");
            logs.assertLogged(Level.ERROR, "Admin page: could not read the world registry");
        }
    }

    // ------------------------------------------------------------------------------------------ over HTTP

    @Test
    public void theRoutesAnswerThroughTheDispatcher() throws Exception {
        SynchronousDispatcher dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(settings());
        dispatcher.getRegistry().addSingletonResource(route());

        MockHttpResponse list = send(dispatcher, MockHttpRequest.get("/admin/settings/worlds"));
        assertEquals(200, list.getStatus());
        JSONArray listed = new JSONObject(list.getContentAsString()).getJSONArray("worlds");
        assertEquals(BERA, listed.getJSONObject(0).getInt("id"));
        assertEquals("LIVE", listed.getJSONObject(0).getString("state"));
        assertEquals(200, send(dispatcher, MockHttpRequest.get("/admin/settings/worlds/names")).getStatus());
        assertTrue(new JSONObject(send(dispatcher, MockHttpRequest.get("/admin/settings/capabilities"))
                .getContentAsString()).getBoolean("worldManagement"));

        MockHttpResponse made = send(dispatcher, json(MockHttpRequest.post("/admin/settings/worlds"), SOLIS_HEROIC));
        assertEquals(200, made.getStatus());
        long revision = new JSONObject(made.getContentAsString()).getLong("revision");
        MockHttpResponse edited = send(dispatcher, json(MockHttpRequest.put("/admin/settings/worlds/46"),
                edit(revision, "\"channels\":3")));
        assertEquals(3, new JSONObject(edited.getContentAsString()).getInt("channels"));
        MockHttpResponse opened = send(dispatcher, json(MockHttpRequest.post("/admin/settings/worlds/46/open"),
                expected(revision + 1)));
        assertEquals("OPENS_AT_RESTART", new JSONObject(opened.getContentAsString()).getString("state"));
        MockHttpResponse closed = send(dispatcher, json(MockHttpRequest.post("/admin/settings/worlds/46/close"),
                expected(revision + 2)));
        assertEquals("NOT_LAUNCHED", new JSONObject(closed.getContentAsString()).getString("state"));
        MockHttpResponse stale = send(dispatcher, json(MockHttpRequest.post("/admin/settings/worlds/46/close"),
                expected(revision)));
        assertEquals(409, stale.getStatus());
        assertEquals("STALE_REVISION", new JSONObject(stale.getContentAsString()).getString("code"));
        MockHttpResponse notOffered = send(dispatcher, json(MockHttpRequest.post("/admin/settings/worlds"),
                create(AURORA, "interactive", 2)));
        assertEquals(400, notOffered.getStatus());
        assertEquals("NAME_NOT_OFFERED", new JSONObject(notOffered.getContentAsString()).getString("code"));
        MockHttpResponse deleted = send(dispatcher, MockHttpRequest.delete("/admin/settings/worlds/46"
                + "?expectedRevision=" + (revision + 3)));
        assertEquals(Map.of("deleted", SOLIS), new JSONObject(deleted.getContentAsString()).toMap());

        Field paths = WebApi.class.getDeclaredField("LAUNCHER_PATHS");
        paths.setAccessible(true);
        String path = WorldsRoute.class.getAnnotation(Path.class).value().replaceAll("^/+|/+$", "");
        assertTrue("a test server's launcher API lists the worlds", ((Set<?>) paths.get(null)).contains(path));
    }

    // ------------------------------------------------------------------------------------------ helpers

    private static final String REGISTRY_INSERT = "INSERT INTO " + WorldRegistryStore.TABLE + " (";

    /** A start: the world files and the accounts' worlds imported, the settings installed, a registry service. */
    private void start() throws Exception {
        service = install(db, worlds, db::open);
        // the shared test database keeps other tests' accounts: only the fixture's account-only worlds are kept
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE type_unverified AND world_id NOT IN (" + BROA
                + ", " + RETAINED + ")");
        registry = registry(db::open, service);
    }

    private WorldsRoute route() {
        return SettingsRouteFixture.worlds(new AtomicBoolean(testServer), db::open, registry);
    }

    private WorldsRoute routeOn(WorldFeatureService.Connections connections) {
        return SettingsRouteFixture.worlds(new AtomicBoolean(testServer), db::open,
                registry(connections, service));
    }

    private SettingsRoute settings() {
        return SettingsRouteFixture.settings(new AtomicBoolean(testServer), db::open);
    }

    private MockHttpResponse send(SynchronousDispatcher dispatcher, MockHttpRequest request) {
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request.header(ApiConstants.TOKEN_HEADER, session.admin), response);
        return response;
    }

    private static MockHttpRequest json(MockHttpRequest request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON_TYPE).content(body.getBytes(StandardCharsets.UTF_8));
    }

    /** Fails unless the call is refused with this status and code, about this world; @return the answer's body */
    private static Map<String, Object> refusal(int status, String code, int worldId, ThrowingRunnable call) {
        Response refused = refused(call);
        Map<String, Object> body = body(refused);
        assertEquals(body.toString(), status, refused.getStatus());
        assertEquals(code, body.get("code"));
        assertEquals(worldId, body.get("worldId"));
        assertTrue(String.valueOf(body.get("err_msg")), String.valueOf(body.get("err_msg"))
                .endsWith("Nothing was saved."));
        return body;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> listed(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("worlds");
    }

    private static List<Integer> ids(Map<String, Object> answer) {
        return listed(answer).stream().map(r -> (Integer) r.get("id")).toList();
    }

    private static Map<String, Object> row(Map<String, Object> answer, int worldId) {
        return listed(answer).stream().filter(r -> r.get("id").equals(worldId)).findFirst()
                .orElseThrow(() -> new AssertionError("world " + worldId + " isn't listed: " + ids(answer)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> locked(Map<String, Object> row) {
        return (Map<String, Object>) row.get("lockedReasons");
    }

    /** @return the six fields launcher 0.4.12 reads */
    private static Map<String, Object> old(Map<String, Object> row) {
        Map<String, Object> old = new LinkedHashMap<>();
        for (String key : List.of("id", "name", "type", "enabled", "active", "profileAvailable")) {
            old.put(key, row.get(key));
        }
        return old;
    }

    private static Map<String, Object> oldFields(int id, String name, String type, boolean enabled, boolean active,
                                                 boolean profileAvailable) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("type", type);
        m.put("enabled", enabled);
        m.put("active", active);
        m.put("profileAvailable", profileAvailable);
        return m;
    }

    private static Map<String, Object> name(int id, String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        return m;
    }

    private static JSONObject exported(JSONObject export, int worldId) {
        JSONArray worlds = export.getJSONArray("worlds");
        for (int i = 0; i < worlds.length(); i++) {
            if (worlds.getJSONObject(i).getInt("id") == worldId) {
                return worlds.getJSONObject(i);
            }
        }
        throw new AssertionError("world " + worldId + " isn't exported: " + worlds);
    }

    private long revisionOf(int worldId) throws SQLException {
        return read(worldId).revision();
    }

    private static long revisionOf(Map<String, Object> row) {
        return ((Number) row.get("revision")).longValue();
    }

    private static String expected(long revision) {
        return "{\"expectedRevision\":" + revision + "}";
    }

    private static String edit(long revision, String change) {
        return "{\"expectedRevision\":" + revision + "," + change + "}";
    }

    private static String create(int worldId, String type, int channels) {
        return "{\"worldId\":" + worldId + ",\"type\":\"" + type + "\",\"channels\":" + channels + "}";
    }

    private static List<Integer> ports(int worldId, int channels) {
        return WorldRules.ports(ServerConstants.LOGIN_PORT, worldId, channels);
    }

    private WorldRecord read(int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return WorldRegistryStore.read(con, worldId);
        }
    }

    private List<List<Object>> registryRows() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + WorldRegistryStore.TABLE + " ORDER BY world_id");
        }
    }

    private long characterCount(int worldId) throws SQLException {
        return db.scalar("SELECT COUNT(*) FROM characters c JOIN accounts a ON c.accid = a.id WHERE a.worldid = "
                + worldId);
    }

    private void account(int worldId, int characterCount) throws SQLException {
        int account = FIRST_ACCOUNT + accounts++;
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("INSERT INTO accounts (id, worldid) VALUES (" + account + ", " + worldId + ")");
            for (int i = 0; i < characterCount; i++) {
                int character = FIRST_CHARACTER + characters++;
                s.execute("INSERT INTO characters (id, accid, avatardata) VALUES (" + character + ", " + account + ", "
                        + character + ")");
            }
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private void removeFixtureRows() throws SQLException {
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("DELETE FROM characters WHERE id >= " + FIRST_CHARACTER + " AND id < "
                    + (FIRST_CHARACTER + FIXTURE_ROWS));
            s.execute("DELETE FROM accounts WHERE id >= " + FIRST_ACCOUNT + " AND id < "
                    + (FIRST_ACCOUNT + FIXTURE_ROWS));
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }
}
