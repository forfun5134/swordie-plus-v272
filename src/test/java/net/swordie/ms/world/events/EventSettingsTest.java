package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.EventSetting.Kind;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EventSettingsTest {
    @Test
    public void everyCataloguedKeyHasAShippedDefault() {
        BurningEventData shipped = BurningEventData.load();
        for (EventSetting s : EventSettings.all()) {
            assertFalse(s.key(), EventSettings.defaultValue(shipped, s.key()).isEmpty());
        }
    }

    @Test
    public void theDefaultsAreTodaysValues() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals("4", EventSettings.defaultValue(shipped, "hyper.bonus_levels"));
        assertEquals("1", EventSettings.defaultValue(shipped, "tera.mission_exp_rate"));
    }

    @Test
    public void theHatsDefaultsAreV272s() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals("v272's door (its game data's HP)", "70000000",
                EventSettings.defaultValue(shipped, "tera.wave.door_hp"));
        assertEquals("v272's Black Knight", "73912500", EventSettings.defaultValue(shipped, "tera.wave.boss_hp"));
    }

    @Test
    public void theV272ExtrasAreSwitchesShippedOn() {
        BurningEventData shipped = BurningEventData.load();
        List<String> extras = List.of("hyper.burning_skills", "beyond.burning_skills", "hyper.hyper_blink",
                "hyper.level_rewards", "beyond.level_rewards", "hyper.existing_window", "hyper.start_greeting",
                "hyper.step_records");
        for (String key : extras) {
            EventSetting s = EventSettings.of(key).orElseThrow(() -> new AssertionError(key));
            assertEquals(key, Kind.SWITCH, s.kind());
            assertEquals(key, EventSetting.ON, EventSettings.defaultValue(shipped, key));
        }
        assertEquals(Track.BEYOND, EventSettings.of("beyond.burning_skills").orElseThrow().track());
        assertEquals(Track.BEYOND, EventSettings.of("beyond.level_rewards").orElseThrow().track());
    }

    @Test
    public void theChoicesShipV272s() {
        BurningEventData shipped = BurningEventData.load();
        Map<String, List<String>> choices = Map.of(
                EventSettings.LIMIT_SCOPE, List.of("ACCOUNT_WORLD", "LOGIN"),
                EventSettings.MISSION_RULE, List.of("LEVEL", "EXP"),
                EventSettings.STAGE_PROFILE, List.of("ELEVEN", "EIGHT"),
                EventSettings.WORLD_SCOPE, List.of("ANY", "CHALLENGER"));
        choices.forEach((key, values) -> {
            EventSetting s = EventSettings.of(key).orElseThrow(() -> new AssertionError(key));
            assertEquals(key, Kind.CHOICE, s.kind());
            assertEquals(key, values, s.choices());
        });
        assertEquals(Track.HYPER_MAX, EventSettings.of(EventSettings.LIMIT_SCOPE).orElseThrow().track());
        assertEquals("ACCOUNT_WORLD", EventSettings.defaultValue(shipped, EventSettings.LIMIT_SCOPE));
        assertEquals(EventSettings.MissionRule.LEVEL, EventSettings.missionRule(shipped));
        assertEquals(EventSettings.StageProfile.ELEVEN, EventSettings.stageProfile(shipped));
        assertEquals(EventSettings.WorldScope.CHALLENGER, EventSettings.worldScope(shipped));
    }

    @Test
    public void theBurnLimitShipsV272sAccountLimit() {
        EventSetting s = EventSettings.of(EventSettings.MAX_CHARACTERS).orElseThrow();
        assertEquals(Track.HYPER_MAX, s.track());
        assertEquals(Kind.WHOLE, s.kind());
        assertEquals(1, (int) s.min());
        assertEquals(BurningModule.MAX_BURNING_PER_ACCOUNT, (int) s.max());
        assertEquals(Integer.toString(BurningModule.MAX_BURNING_PER_ACCOUNT),
                EventSettings.defaultValue(BurningEventData.load(), EventSettings.MAX_CHARACTERS));
    }

    @Test
    public void theWorldScopeFollowsTheStagesUnlessSet() {
        BurningEventData shipped = BurningEventData.load();
        BurningEventData eight = shipped.with(RunOverrides.of(Map.of(EventSettings.STAGE_PROFILE, "EIGHT"), Map.of(),
                null));
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(eight));
        BurningEventData set = shipped.with(RunOverrides.of(Map.of(EventSettings.STAGE_PROFILE, "EIGHT",
                EventSettings.WORLD_SCOPE, "CHALLENGER"), Map.of(), null));
        assertEquals(EventSettings.WorldScope.CHALLENGER, EventSettings.worldScope(set));
        BurningEventData any = shipped.with(RunOverrides.of(Map.of(EventSettings.WORLD_SCOPE, "ANY"), Map.of(), null));
        assertEquals(EventSettings.WorldScope.ANY, EventSettings.worldScope(any));
    }

    @Test
    public void hyperBurnsNoFurtherThanTheHyperWindow() {
        assertEquals(BurningModule.HYPER_MAX_LEVEL, (int) EventSettings.of("hyper.max_level").orElseThrow().max());
        assertEquals(BurningModule.HYPER_MAX_LEVEL, (int) EventSettings.of("hyper.min_level").orElseThrow().max());
    }

    @Test
    public void aKeyThatIdentifiesGameDataIsNotCatalogued() {
        assertTrue(EventSettings.of("hyper.window_record").isEmpty());
        assertTrue(EventSettings.of("tera.mission_quests").isEmpty());
    }

    @Test
    public void aPairKeyIsCataloguedOnTheSameTrack() {
        for (EventSetting s : EventSettings.all()) {
            if (s.pairKey() == null) {
                continue;
            }
            EventSetting pair = EventSettings.of(s.pairKey()).orElseThrow(() -> new AssertionError(s.pairKey()));
            assertEquals(s.key(), s.track(), pair.track());
        }
    }

    @Test
    public void theUnitsAndHelpReadAsTheLauncherShowsThem() {
        for (EventSetting s : EventSettings.all()) {
            assertFalse(s.key(), s.unit().equals("level"));
        }
        assertEquals("×", EventSettings.of("tera.mission_exp_rate").orElseThrow().unit());
        assertTrue(EventSettings.of("item.crest_week_start").orElseThrow().help().contains("THURSDAY 00:00 UTC"));
        assertTrue(EventSettings.of("tera.exit_field").orElseThrow().help().startsWith("This map"));
    }

    @Test
    public void theCrestWeekAndWhatShapesTheRunAreLockedOnceTheRunHasStarted() {
        Set<String> locked = Set.of("item.crest_week_start", EventSettings.CHALLENGER_WEEKLY_RESET,
                EventSettings.STAGE_PROFILE, EventSettings.LIMIT_SCOPE);
        for (EventSetting s : EventSettings.all()) {
            assertEquals(s.key(), !locked.contains(s.key()), s.editableIn().contains(RunPhase.ACTIVE));
        }
    }

    @Test
    public void theMissionRuleChangesUntilTheRunStopsPayingMissions() {
        assertEquals(Set.of(RunPhase.SCHEDULED, RunPhase.ACTIVE),
                EventSettings.of(EventSettings.MISSION_RULE).orElseThrow().editableIn());
    }
}
