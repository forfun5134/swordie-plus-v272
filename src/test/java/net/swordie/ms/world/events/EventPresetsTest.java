package net.swordie.ms.world.events;

import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import org.junit.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/** Presets: named values a run's overrides are filled from, after which the run is just its values. */
public class EventPresetsTest {
    private static final BurningEventData SHIPPED = BurningEventData.load();
    private static final Set<Track> ALL = EnumSet.allOf(Track.class);
    private static final String P2715 = "271.5";
    private static final String V272 = "v272";
    private static final Instant NOW = Instant.parse("2026-11-21T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final long RUN = 7;
    /** 271.5's tables as commit 2f5cbf87 shipped them */
    private static final Path OLD = Path.of("src/test/resources/burning-events/2715");
    private static final String BEYOND_PREFIX = "beyond.";
    /** the 272.3 client's own Ignitia season, client data rather than a rule a run can set */
    private static final String CLIENT_IGNITIA_SEASON = "item.ignitia_season";
    private static final String WAVE_MOBS = "mobs";
    private static final String LEVEL_REWARDS = ".level_rewards";
    private static final String STEP_RECORDS = "hyper.step_records";

    private static BurningEventRun run(Set<Track> tracks) {
        return new BurningEventRun(RUN, RunDraft.of("Run", Set.of(1), tracks, START, END, BurningEventData.PROFILE_ID),
                null, null, RunPhase.SCHEDULED, 0, "admin", NOW);
    }

    /** @return the shipped profile with the rows on top, as a run that holds every event reads them */
    private static BurningEventData view(List<Stored> rows) {
        List<Stored> ignored = new ArrayList<>();
        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(ALL), rows, ignored);
        assertEquals("every preset row applies", List.of(), ignored);
        return SHIPPED.with(overrides);
    }

    private static String wave(BurningEventData view, String key) {
        String full = EventSettings.WAVE_PREFIX + key;
        return view.overrides().rule(full).orElseGet(() -> EventSettings.defaultValue(SHIPPED, full));
    }

    @Test
    public void theIdsAreThe2715AndV272Presets() {
        assertEquals(List.of(P2715, V272, "v272-any-world"), EventPresets.ids());
    }

    @Test
    public void v272IsShippedSoItsOverridesAreEmpty() throws BurningEventRefusal {
        assertEquals(List.of(), EventPresets.overrides(V272, ALL, SHIPPED));
    }

    @Test
    public void p2715ReproducesOldProfile() throws BurningEventRefusal {
        BurningEventData view = view(EventPresets.overrides(P2715, ALL, SHIPPED));

        for (DataTable.Row row : DataTable.read(OLD.resolve("rules.tsv"), "rules").rows()) {
            String key = row.str("key");
            if (key.startsWith(BEYOND_PREFIX) || key.equals(CLIENT_IGNITIA_SEASON)) {
                continue;
            }
            assertEquals(key, row.str("value").trim(), view.rule(key));
        }
        for (DataTable.Row row : DataTable.read(OLD.resolve("tera-blink-wave.tsv"), "wave").rows()) {
            if (!row.str("key").equals(WAVE_MOBS)) {
                assertEquals(row.str("key"), row.str("value").trim(), wave(view, row.str("key")));
            }
        }
        TeraBlinkSummons summons = TeraBlinkSummons.of(view);
        for (DataTable.Row row : DataTable.read(OLD.resolve("tera-blink-summons.tsv"), "summons").rows()) {
            assertEquals("level " + row.i("level"), new Stats(row.l("exp"), row.l("hp")), summons.at(row.i("level")));
        }
        assertEquals(EventSettings.MissionRule.EXP, EventSettings.missionRule(view));
        assertEquals(EventSettings.StageProfile.EIGHT, EventSettings.stageProfile(view));
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(view));
        assertEquals(EventSettings.LimitScope.LOGIN.name(), view.rule(EventSettings.LIMIT_SCOPE));
        assertEquals("1", view.rule(EventSettings.MAX_CHARACTERS));
        for (EventSetting s : EventSettings.all()) {
            if (s.track().sinceContract() < EventRunContract.PASSES
                    && s.kind() == EventSetting.Kind.SWITCH && !s.key().endsWith(LEVEL_REWARDS)
                    && !s.key().equals(STEP_RECORDS)) {
                assertEquals(s.key(), EventSetting.OFF, view.rule(s.key()));
            }
        }
    }

    @Test
    public void p2715KeepsLevelRewardsOn() throws BurningEventRefusal {
        List<Stored> rows = EventPresets.overrides(P2715, ALL, SHIPPED);

        for (Stored row : rows) {
            assertFalse(row.key(), row.key().endsWith(LEVEL_REWARDS));
            assertNotEquals(STEP_RECORDS, row.key());
        }
        BurningEventData view = view(rows);
        assertEquals(EventSetting.ON, view.rule("hyper" + LEVEL_REWARDS));
        assertEquals(EventSetting.ON, view.rule("beyond" + LEVEL_REWARDS));
        assertEquals("the gift window hides level steps without start=1", EventSetting.ON, view.rule(STEP_RECORDS));
        assertEquals("a run's own off row is not in the preset, so a fill resets it", List.of(),
                rows.stream().filter(r -> r.key().equals("hyper" + LEVEL_REWARDS) || r.key().equals(STEP_RECORDS)).toList());
    }

    @Test
    public void bothPresetsKeepTheBeyondLevelRules() throws BurningEventRefusal {
        for (Stored row : EventPresets.overrides(P2715, ALL, SHIPPED)) {
            EventSetting s = EventSettings.of(row.key()).orElse(null);
            assertFalse(row.key(), s != null && s.track() == Track.BEYOND && s.kind() == EventSetting.Kind.WHOLE);
        }
    }

    @Test
    public void presetWritesOnlyDifferences() throws BurningEventRefusal {
        List<Stored> rows = EventPresets.overrides(P2715, ALL, SHIPPED);
        assertFalse(rows.isEmpty());
        for (Stored row : rows) {
            assertFalse(row.key(), EventSettings.isDefault(SHIPPED, row.scope(), row.key(), row.value()));
        }
        for (Stored row : EventPresets.overrides(P2715, Set.of(Track.HYPER_MAX), SHIPPED)) {
            assertEquals(row.key(), Track.HYPER_MAX, EventSettings.track(row.scope(), row.key()).orElseThrow());
        }
    }

    @Test
    public void presetThenEditStaysEditable() throws BurningEventRefusal {
        List<Stored> rows = new ArrayList<>(EventPresets.overrides(P2715, ALL, SHIPPED));
        BurningEventData filled = view(rows);
        String size = EventSettings.WAVE_PREFIX + "size";
        SettingChange edit = new SettingChange(Scope.RULE, size, "12", false);
        EventSettings.validate(SHIPPED, run(ALL), RunPhase.SCHEDULED, Track.TERA_BLINK, filled.overrides(),
                List.of(edit));

        rows.removeIf(r -> r.key().equals(size));
        rows.add(new Stored(RUN, Scope.RULE, size, EventSettings.stored(Scope.RULE, size, edit.value())));
        rows.removeIf(r -> r.key().equals(EventSettings.MISSION_RULE));
        BurningEventData edited = view(rows);

        assertEquals("the edit", 12, TeraBlinkSummons.of(edited).size());
        assertEquals("a reset goes back to the shipped value, not the preset's", EventSettings.MissionRule.LEVEL,
                EventSettings.missionRule(edited));
        assertEquals("the rest keeps the preset's values", EventSettings.StageProfile.EIGHT,
                EventSettings.stageProfile(edited));
        for (Stored row : rows) {
            assertTrue("a row is a setting, never the preset: " + row.key(),
                    EventSettings.track(row.scope(), row.key()).isPresent());
        }
    }

    @Test
    public void everyPresetRowNamesItsSettingsEvent() {
        for (DataTable.Row row : EventPresets.rows()) {
            Scope scope = Scope.valueOf(row.str("scope"));
            Track track = EventSettings.track(scope, row.str("key")).orElseThrow(() -> new AssertionError(row.str("key")));
            assertEquals(row.str("key"), track.manifestKey(), row.str("track"));
        }
    }

    @Test
    public void everyEventsPresetRowsPassASave() throws BurningEventRefusal {
        for (Track event : ALL) {
            Set<Track> held = event == Track.TERA_BLINK ? Set.of(Track.HYPER_MAX, Track.TERA_BLINK) : Set.of(event);
            for (Set<Track> tracks : List.of(ALL, held)) {
                List<SettingChange> changes = new ArrayList<>();
                for (Stored row : EventPresets.overrides(P2715, tracks, SHIPPED)) {
                    if (EventSettings.trackIn(row.scope(), row.key(), tracks).orElseThrow() == event) {
                        changes.add(new SettingChange(row.scope(), row.key(), row.value(), false));
                    }
                }
                EventSettings.validate(SHIPPED, run(tracks), RunPhase.SCHEDULED, event, RunOverrides.EMPTY, changes);
            }
        }
    }

    @Test
    public void aBeyondOnlyRunHoldsTheBurnLimitAndThe2715PresetFillsIt() throws BurningEventRefusal {
        Set<Track> beyond = Set.of(Track.BEYOND);
        List<String> shown = EventSettings.of(Track.BEYOND, beyond).stream().map(EventSetting::key).toList();
        assertTrue(shown.toString(), shown.containsAll(List.of(EventSettings.LIMIT_SCOPE, EventSettings.MAX_CHARACTERS)));

        List<Stored> rows = EventPresets.overrides(P2715, beyond, SHIPPED);
        assertTrue(rows.contains(new Stored(EventPresets.NO_RUN, Scope.RULE, EventSettings.LIMIT_SCOPE, "LOGIN")));
        assertTrue(rows.contains(new Stored(EventPresets.NO_RUN, Scope.RULE, EventSettings.MAX_CHARACTERS, "1")));
        List<Stored> ignored = new ArrayList<>();
        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(beyond), rows, ignored);
        assertEquals(List.of(), ignored);
        assertEquals("LOGIN", overrides.rule(EventSettings.LIMIT_SCOPE).orElseThrow());
        EventSettings.validate(SHIPPED, run(beyond), RunPhase.ACTIVE, Track.BEYOND, RunOverrides.EMPTY,
                List.of(new SettingChange(Scope.RULE, EventSettings.MAX_CHARACTERS, "3", false)));
    }

    @Test
    public void theBurnLimitIsShownOnceWhenTheRunHoldsBoth() {
        Set<Track> both = Set.of(Track.HYPER_MAX, Track.BEYOND);
        assertTrue(EventSettings.of(Track.HYPER_MAX, both).stream()
                .anyMatch(s -> s.key().equals(EventSettings.LIMIT_SCOPE)));
        assertTrue(EventSettings.of(Track.BEYOND, both).stream()
                .noneMatch(s -> s.key().equals(EventSettings.LIMIT_SCOPE)));
        try {
            EventSettings.validate(SHIPPED, run(both), RunPhase.SCHEDULED, Track.BEYOND, RunOverrides.EMPTY,
                    List.of(new SettingChange(Scope.RULE, EventSettings.MAX_CHARACTERS, "3", false)));
            fail("saved with Hyper Burning MAX in this run");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.UNKNOWN_SETTING, e.reason());
            assertEquals(EventSettings.MAX_CHARACTERS, e.key());
        }
    }

    @Test
    public void loginCountsEachEventAndAccountWorldCountsBothTogether() throws BurningEventRefusal {
        assertTrue("271.5: one Hyper and one Beyond character per login", EventSettings.LimitScope.LOGIN.perEvent());
        assertFalse("v272: the account's characters in a world, both events together",
                EventSettings.LimitScope.ACCOUNT_WORLD.perEvent());
        String help = EventSettings.of(EventSettings.LIMIT_SCOPE).orElseThrow().help();
        assertTrue(help, help.contains("LOGIN: per login across the run's worlds, each event on its own"));
        assertTrue(help, help.contains("a deleted Hyper Burning MAX character's place is free again"));
        assertTrue("Tera Burning takes a place in the account-world count: " + help,
                help.contains("Hyper Burning MAX, Burning Beyond and Tera Burning characters together"));
        assertTrue(help, help.contains("the account's burns outside the run included"));
        assertTrue(help, help.contains("a finished or ended burn frees its place"));
        String max = EventSettings.of(EventSettings.MAX_CHARACTERS).orElseThrow().help();
        assertTrue(max, max.contains("Hyper Burning MAX, Burning Beyond and Tera Burning together"));
        assertTrue(max, max.contains("for each event on its own"));
        BurningEventData view = view(EventPresets.overrides(P2715, ALL, SHIPPED));
        assertEquals("LOGIN", view.rule(EventSettings.LIMIT_SCOPE));
        assertEquals("1", view.rule(EventSettings.MAX_CHARACTERS));
    }

    @Test
    public void unknownPresetRefused() {
        try {
            EventPresets.overrides("270", ALL, SHIPPED);
            fail("refused");
        } catch (BurningEventRefusal e) {
            assertEquals(Reason.UNKNOWN_PRESET, e.reason());
            assertEquals(EventPresets.PRESET, e.key());
        }
    }
}
