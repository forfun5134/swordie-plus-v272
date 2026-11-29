package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;

import net.swordie.ms.world.settings.UserPresetStore;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureService.State;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.constants.ServerFeatures.Feature.AUTOSAVE_MINUTES;
import static net.swordie.ms.mockutil.SettingsRouteFixture.*;
import static org.junit.Assert.*;

/**
 * The admins' own presets through the admin API: saved from a world, listed after the built-in ones, applied through
 * the world's normal save, replaced, renamed and deleted. The routes run in this JVM on the disposable database.
 */
public class UserPresetsRouteIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Session session;
    private WorldFeatureService service;
    private final AtomicBoolean testServer = new AtomicBoolean();

    @Before
    public void runningServer() throws Exception {
        File worlds = standardWorlds(db, folder);
        session = Session.open(db, BERA, KRONOS);
        service = install(db, worlds, db::open);
        db.migrate(UserPresetStore.MIGRATION);
        db.sql("DELETE FROM " + UserPresetStore.TABLE);
    }

    @After
    public void restore() throws Exception {
        db.sql("DELETE FROM " + UserPresetStore.TABLE);
        session.close();
        clearWorldSettings(db);
    }

    private FeaturesRoute features() {
        return SettingsRouteFixture.features(testServer, db::open);
    }

    private static String named(String name, Map<Feature, ?> values) {
        return new JSONObject(values(values)).put("name", name).toString();
    }

    private Map<String, Object> create(String name, int worldId, Map<Feature, ?> values) {
        return features().createPreset(named(name, values), String.valueOf(worldId), session.admin);
    }

    private static long id(Map<String, Object> answer) {
        return ((Number) answer.get("id")).longValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> presetValues(Map<String, Object> preset) {
        return (Map<String, String>) preset.get("values");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> skipped(Map<String, Object> preset) {
        return (List<Map<String, Object>>) preset.get("skipped");
    }

    private static Map<String, Object> named(List<Map<String, Object>> presets, String name) {
        return presets.stream().filter(p -> name.equals(p.get("name"))).findFirst().orElseThrow();
    }

    private long savedPresets() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + UserPresetStore.TABLE);
    }

    private static String code(ThrowingRunnable call) {
        return (String) body(refused(call)).get("code");
    }

    // ------------------------------------------------------------------------------------------------ tests

    @Test
    public void everyPresetCallNeedsAnAdmin() throws Exception {
        long id = id(create("Mine", BERA, Map.of()));
        String world = String.valueOf(BERA);
        for (String token : new String[]{null, "not-a-token", session.player}) {
            List<ThrowingRunnable> calls = List.of(
                    () -> features().presets(world, token),
                    () -> features().createPreset(named("Other", Map.of()), world, token),
                    () -> features().overwritePreset(values(Map.of()), String.valueOf(id), world, token),
                    () -> features().renamePreset("{\"name\":\"Other\"}", String.valueOf(id), null, token),
                    () -> features().deletePreset(String.valueOf(id), null, token));
            for (ThrowingRunnable call : calls) {
                Class<? extends Exception> expected = token == null ? BadRequestException.class
                        : ForbiddenException.class;
                assertThrows(expected, call);
            }
        }
        assertEquals(1, savedPresets());
        assertEquals("Mine", named(presets(features().presets(world, session.admin)), "Mine").get("name"));
    }

    @Test
    public void savedFromAWorldListedAfterTheBuiltInsAndAppliedThroughTheWorldSave() throws Exception {
        State before = service.state(BERA);
        int other = otherLiveValue(before.profile());
        Map<String, Object> saved = create("  Fast spawns  ", BERA, Map.of(LIVE, other));
        assertEquals("SAVED", saved.get("outcome"));
        assertEquals("saving a preset leaves the world as it is", before, service.state(BERA));
        @SuppressWarnings("unchecked") Map<String, Object> preset = (Map<String, Object>) saved.get("preset");
        assertEquals("the name is trimmed", "Fast spawns", preset.get("name"));
        assertEquals(true, preset.get("user"));
        assertEquals(id(saved), ((Number) preset.get("id")).longValue());
        assertEquals("interactive", preset.get("worldType"));
        assertEquals(ADMIN_USER, preset.get("createdBy"));
        assertNotNull(preset.get("createdAt"));
        assertEquals("the form's value in place of the saved one", text(LIVE, other), presetValues(preset)
                .get(LIVE.getKey()));
        assertEquals(text(RESTART, before.profile().saved().get(RESTART)), presetValues(preset).get(RESTART.getKey()));
        assertFalse("a preset holds no shared setting", presetValues(preset).containsKey(AUTOSAVE_MINUTES.getKey()));
        assertFalse("nor one the type has no use for", presetValues(preset).containsKey(HEROIC_ONLY.getKey()));
        assertEquals(List.of(), skipped(preset));

        Map<String, Object> world = features().features("world", String.valueOf(BERA), session.admin);
        List<Map<String, Object>> listed = presets(world);
        Map<String, Object> last = listed.get(listed.size() - 1);
        assertEquals("the saved ones come after the built-in ones", "Fast spawns", last.get("name"));
        assertEquals(false, named(listed, Preset.GMS_LIKE.getName()).get("user"));
        assertEquals(1, world.get("savedPresets"));
        assertEquals(UserPresetStore.MAX_PRESETS, world.get("maxSavedPresets"));
        assertEquals(listed, presets(features().presets(String.valueOf(BERA), session.admin)));

        Map<String, Object> applied = features().save(new JSONObject().put("expectedRevision",
                before.profile().revision()).put("values", new JSONObject(presetValues(last))).toString(), "world",
                String.valueOf(BERA), session.admin);
        assertEquals("SAVED", applied.get("outcome"));
        assertEquals(other, service.state(BERA).profile().saved().get(LIVE));
    }

    @Test
    public void aKeyThatIsNoSettingAnyMoreIsSkippedAndListed() throws Exception {
        long id = id(create("Old", BERA, Map.of()));
        JSONObject stored;
        try (Connection con = db.open()) {
            stored = new JSONObject((String) HeroicTestDatabase.rows(con, "SELECT values_json FROM "
                    + UserPresetStore.TABLE + " WHERE id = " + id).get(0).get(0));
        }
        stored.put("retired_setting", "1");
        stored.put(LIVE.getKey(), "not a number");
        stored.put(AUTOSAVE_MINUTES.getKey(), "5");
        try (Connection con = db.open(); var ps = con.prepareStatement("UPDATE " + UserPresetStore.TABLE
                + " SET values_json = ? WHERE id = ?")) {
            ps.setString(1, stored.toString());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        Map<String, Object> preset = named(presets(features().presets(String.valueOf(BERA), session.admin)), "Old");
        Map<String, String> values = presetValues(preset);
        assertFalse(values.containsKey("retired_setting"));
        assertFalse(values.containsKey(LIVE.getKey()));
        assertFalse(values.containsKey(AUTOSAVE_MINUTES.getKey()));
        assertTrue(values.containsKey(RESTART.getKey()));
        Map<String, String> reasons = new LinkedHashMap<>();
        skipped(preset).forEach(s -> reasons.put((String) s.get("key"), (String) s.get("reason")));
        assertEquals(Map.of("retired_setting", "UNKNOWN_SETTING", LIVE.getKey(), "INVALID_VALUE",
                AUTOSAVE_MINUTES.getKey(), "SHARED_SETTING"), reasons);

        long revision = service.state(BERA).profile().revision();
        Map<String, Object> applied = features().save(new JSONObject().put("expectedRevision", revision)
                .put("values", new JSONObject(values)).toString(), "world", String.valueOf(BERA), session.admin);
        assertNotNull("what is left applies through the normal save", applied.get("outcome"));
    }

    @Test
    public void aHeroicWorldsPresetOnAnInteractiveWorldLeavesOutTheHeroicSettings() throws Exception {
        Map<String, Object> saved = create("Heroic mine", KRONOS, Map.of());
        @SuppressWarnings("unchecked") Map<String, Object> onKronos = (Map<String, Object>) saved.get("preset");
        assertEquals("heroic", onKronos.get("worldType"));
        assertTrue(presetValues(onKronos).containsKey(HEROIC_ONLY.getKey()));
        Map<String, Object> onBera = named(presets(features().presets(String.valueOf(BERA), session.admin)),
                "Heroic mine");
        assertFalse(presetValues(onBera).containsKey(HEROIC_ONLY.getKey()));
        assertEquals("left out quietly, as the built-in ones do", List.of(), skipped(onBera));
    }

    @Test
    public void replacedWithAWorldsSettings() throws Exception {
        State bera = service.state(BERA);
        long id = id(create("Mine", BERA, Map.of()));
        int other = otherLiveValue(bera.profile());
        Map<String, Object> replaced = features().overwritePreset(values(Map.of(LIVE, other)), String.valueOf(id),
                String.valueOf(BERA), session.admin);
        assertEquals("SAVED", replaced.get("outcome"));
        @SuppressWarnings("unchecked") Map<String, Object> preset = (Map<String, Object>) replaced.get("preset");
        assertEquals(text(LIVE, other), presetValues(preset).get(LIVE.getKey()));
        assertEquals("Mine", preset.get("name"));
        assertEquals(1, savedPresets());

        Response gone = refused(() -> features().overwritePreset(values(Map.of()), String.valueOf(id + 1000),
                String.valueOf(BERA), session.admin));
        assertEquals(404, gone.getStatus());
        assertEquals("PRESET_NOT_FOUND", body(gone).get("code"));
    }

    @Test
    public void aTakenNameIsRefusedWithThePresetItBelongsTo() throws Exception {
        long id = id(create("Mine", BERA, Map.of()));
        Response taken = refused(() -> create("MINE", BERA, Map.of()));
        assertEquals(409, taken.getStatus());
        assertEquals("PRESET_NAME_TAKEN", body(taken).get("code"));
        assertEquals(id, ((Number) body(taken).get("id")).longValue());
        Response builtIn = refused(() -> create(Preset.GMS_LIKE.getName().toLowerCase(), BERA, Map.of()));
        assertEquals(409, builtIn.getStatus());
        assertEquals(true, body(builtIn).get("builtIn"));
        assertEquals(1, savedPresets());
    }

    @Test
    public void renamed() throws Exception {
        long mine = id(create("Mine", BERA, Map.of()));
        create("Other", BERA, Map.of());
        Map<String, Object> renamed = features().renamePreset("{\"name\":\" Weekend \"}", String.valueOf(mine),
                String.valueOf(BERA), session.admin);
        assertEquals("SAVED", renamed.get("outcome"));
        assertEquals("Weekend", named(presets(renamed), "Weekend").get("name"));
        assertEquals(mine, ((Number) named(presets(renamed), "Weekend").get("id")).longValue());
        assertEquals("PRESET_NAME_TAKEN", code(() -> features().renamePreset("{\"name\":\"other\"}",
                String.valueOf(mine), null, session.admin)));
        assertEquals("PRESET_NAME_TAKEN", code(() -> features().renamePreset("{\"name\":\"Casual\"}",
                String.valueOf(mine), null, session.admin)));
        Map<String, Object> same = features().renamePreset("{\"name\":\"Weekend\"}", String.valueOf(mine), null,
                session.admin);
        assertEquals("UNCHANGED", same.get("outcome"));
        assertNull("no world, no list", same.get("presets"));
        assertEquals("PRESET_NOT_FOUND", code(() -> features().renamePreset("{\"name\":\"X\"}", "987654",
                null, session.admin)));
    }

    @Test
    public void deleted() throws Exception {
        long id = id(create("Mine", BERA, Map.of()));
        Map<String, Object> deleted = features().deletePreset(String.valueOf(id), String.valueOf(BERA),
                session.admin);
        assertEquals("SAVED", deleted.get("outcome"));
        assertEquals(id, ((Number) deleted.get("id")).longValue());
        assertTrue(presets(deleted).stream().noneMatch(p -> Boolean.TRUE.equals(p.get("user"))));
        assertEquals(0, savedPresets());
        assertEquals("PRESET_NOT_FOUND", code(() -> features().deletePreset(String.valueOf(id), null,
                session.admin)));
    }

    @Test
    public void namesAndTheLimit() throws Exception {
        String world = String.valueOf(BERA);
        String forty = "x".repeat(UserPresetStore.MAX_NAME_LENGTH);
        for (String bad : new String[]{"", "   ", forty + "y", "a\tb", "line\nbreak"}) {
            assertThrows(bad, BadRequestException.class, () -> create(bad, BERA, Map.of()));
        }
        assertThrows(BadRequestException.class, () -> features().createPreset(values(Map.of()), world,
                session.admin));
        assertThrows(BadRequestException.class, () -> features().createPreset("{\"name\":5}", world,
                session.admin));
        assertThrows("a part the save doesn't take", BadRequestException.class, () -> features().createPreset(
                "{\"name\":\"A\",\"expectedRevision\":1}", world, session.admin));
        assertThrows("an unknown setting", BadRequestException.class, () -> features().createPreset(
                "{\"name\":\"A\",\"values\":{\"no_such_setting\":1}}", world, session.admin));
        assertThrows("a shared setting", BadRequestException.class, () -> create("A", BERA,
                Map.of(AUTOSAVE_MINUTES, 9)));
        assertThrows("a value the setting doesn't take", BadRequestException.class, () -> create("A", BERA,
                Map.of(LIVE, 9999)));
        assertThrows("a change to a setting the type has no use for", BadRequestException.class, () -> create("A",
                BERA, Map.of(HEROIC_ONLY, !(Boolean) service.state(BERA).profile().saved().get(HEROIC_ONLY))));
        assertThrows("no world", BadRequestException.class, () -> features().createPreset(named("A", Map.of()),
                null, session.admin));
        assertThrows("a preset id that isn't a number", BadRequestException.class, () -> features().deletePreset(
                "first", null, session.admin));
        assertEquals(0, savedPresets());

        assertEquals(forty, ((Map<?, ?>) create(forty, BERA, Map.of()).get("preset")).get("name"));
        for (int i = 1; i < UserPresetStore.MAX_PRESETS; i++) {
            create("Preset " + i, BERA, Map.of());
        }
        Response full = refused(() -> create("One more", BERA, Map.of()));
        assertEquals(409, full.getStatus());
        assertEquals("PRESET_LIMIT", body(full).get("code"));
        assertEquals(UserPresetStore.MAX_PRESETS, savedPresets());
    }

    @Test
    public void aTestServerOnTheLiveDatabaseChangesNoPreset() throws Exception {
        long id = id(create("Mine", BERA, Map.of()));
        testServer.set(true);
        String world = String.valueOf(BERA);
        for (ThrowingRunnable call : List.<ThrowingRunnable>of(
                () -> create("Other", BERA, Map.of()),
                () -> features().overwritePreset(values(Map.of()), String.valueOf(id), world, session.admin),
                () -> features().renamePreset("{\"name\":\"Other\"}", String.valueOf(id), null, session.admin),
                () -> features().deletePreset(String.valueOf(id), null, session.admin))) {
            assertEquals("READ_ONLY_TEST_SERVER", code(call));
        }
        assertEquals("it still lists them", 1, presets(features().presets(world, session.admin)).stream()
                .filter(p -> Boolean.TRUE.equals(p.get("user"))).count());
        assertEquals(1, savedPresets());
    }
}
