package net.swordie.ms.world.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import org.json.JSONArray;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** The checks a save of a run's settings passes before anything is written, and reading stored rows back. */
public class EventSettingsValidationTest {
    private static final BurningEventData SHIPPED = BurningEventData.load();
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final long RUN = 7;
    private static final String EXIT_FIELD = "tera.exit_field";
    private static final String ITEM_QUEST = "item.prerequisite_quest";
    private static final int HENESYS = 100000000;
    private static final int FIFTH_JOB_QUEST = 1466;
    private static final int NO_SUCH_ID = 2_100_000_000;
    /** one more than an id can hold */
    private static final String TOO_LARGE = Long.toString(Integer.MAX_VALUE + 1L);
    private static final Set<Track> ALL_TRACKS = Set.of(Track.HYPER_MAX, Track.TERA_BLINK, Track.BEYOND,
            Track.ITEM_BURNING_PLUS);

    private static BurningEventRun run(Set<Track> tracks) {
        return new BurningEventRun(RUN, RunDraft.of("Run", Set.of(1), tracks, START, END, BurningEventData.PROFILE_ID),
                null, null, RunPhase.SCHEDULED, 0, "admin", NOW);
    }

    private static SettingChange rule(String key, String value) {
        return new SettingChange(Scope.RULE, key, value, false);
    }

    private static SettingChange dialogue(String key, String... lines) {
        return new SettingChange(Scope.DIALOGUE, key, new JSONArray(List.of(lines)).toString(), false);
    }

    private static SettingChange summons(String table) {
        return new SettingChange(Scope.SUMMONS, EventSettings.SUMMONS_KEY, table, false);
    }

    private static BurningEventRefusal refused(Set<Track> tracks, RunPhase phase, Track event,
                                               SettingChange... changes) {
        try {
            EventSettings.validate(SHIPPED, run(tracks), phase, event, RunOverrides.EMPTY, List.of(changes));
        } catch (BurningEventRefusal e) {
            return e;
        }
        throw new AssertionError("not refused");
    }

    private static BurningEventRefusal refused(Track event, SettingChange... changes) {
        return refused(ALL_TRACKS, RunPhase.SCHEDULED, event, changes);
    }

    private static void assertRefused(Reason reason, String key, BurningEventRefusal refusal) {
        assertEquals(refusal.getMessage(), reason, refusal.reason());
        assertEquals(refusal.getMessage(), key, refusal.key());
    }

    @Test
    public void aRewardCannotGiveAnItemAnotherSlotOfItsLevelGives() {
        GameDataAssume.dats();
        int nodestone = RunRewards.slotOf("hyper:215:1").orElseThrow().item();
        BurningEventRefusal refusal = refused(Track.HYPER_MAX, new SettingChange(Scope.REWARD, "hyper:215:2",
                RunRewards.json(new RunRewards.RewardValue(nodestone, 1, 0)), false));
        assertRefused(Reason.INVALID_SETTING, "hyper:215:2", refusal);
    }

    @Test
    public void aNumberOutOfBounds() {
        assertRefused(Reason.INVALID_SETTING, "hyper.bonus_levels",
                refused(Track.HYPER_MAX, rule("hyper.bonus_levels", "11")));
    }

    @Test
    public void notANumber() {
        assertRefused(Reason.INVALID_SETTING, "tera.entry_minutes",
                refused(Track.TERA_BLINK, rule("tera.entry_minutes", "soon")));
    }

    @Test
    public void aPairTheWrongWayRound() {
        assertRefused(Reason.INVALID_SETTING, "hyper.min_level",
                refused(Track.HYPER_MAX, rule("hyper.min_level", "270")));
    }

    @Test
    public void aPairFixedInTheSameSave() throws BurningEventRefusal {
        RunOverrides lowered = RunOverrides.of(Map.of("hyper.max_level", "200"), Map.of(), null);
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.SCHEDULED, Track.HYPER_MAX, lowered,
                List.of(rule("hyper.min_level", "250"), rule("hyper.max_level", "255")));
    }

    @Test
    public void hyperCantBurnPastTheHyperWindow() {
        assertRefused(Reason.INVALID_SETTING, "hyper.max_level",
                refused(Track.HYPER_MAX, rule("hyper.max_level", "261")));
    }

    @Test
    public void aSwitchIsOnOrOff() throws BurningEventRefusal {
        assertRefused(Reason.INVALID_SETTING, "hyper.burning_skills",
                refused(Track.HYPER_MAX, rule("hyper.burning_skills", "yes")));
        assertRefused(Reason.INVALID_SETTING, "beyond.level_rewards",
                refused(Track.BEYOND, rule("beyond.level_rewards", "ON")));
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.HYPER_MAX, RunOverrides.EMPTY,
                List.of(rule("hyper.hyper_blink", EventSetting.OFF), rule("hyper.step_records", EventSetting.ON)));
    }

    @Test
    public void aChoiceIsOneOfItsChoices() throws BurningEventRefusal {
        assertRefused(Reason.INVALID_SETTING, EventSettings.MISSION_RULE,
                refused(Track.TERA_BLINK, rule(EventSettings.MISSION_RULE, "level")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.STAGE_PROFILE,
                refused(Track.ITEM_BURNING_PLUS, rule(EventSettings.STAGE_PROFILE, "NINE")));
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.SCHEDULED, Track.ITEM_BURNING_PLUS,
                RunOverrides.EMPTY, List.of(rule(EventSettings.STAGE_PROFILE, "EIGHT"),
                        rule(EventSettings.WORLD_SCOPE, "ANY")));
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.SCHEDULED, Track.HYPER_MAX, RunOverrides.EMPTY,
                List.of(rule(EventSettings.LIMIT_SCOPE, "LOGIN"), rule(EventSettings.MAX_CHARACTERS, "1")));
    }

    @Test
    public void theBurnLimitIsOneToFiveCharacters() {
        assertRefused(Reason.INVALID_SETTING, EventSettings.MAX_CHARACTERS,
                refused(Track.HYPER_MAX, rule(EventSettings.MAX_CHARACTERS, "6")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.MAX_CHARACTERS,
                refused(Track.HYPER_MAX, rule(EventSettings.MAX_CHARACTERS, "0")));
    }

    @Test
    public void whatShapesTheRunCantChangeOnceItStarted() {
        assertRefused(Reason.NOT_EDITABLE, EventSettings.STAGE_PROFILE, refused(ALL_TRACKS, RunPhase.ACTIVE,
                Track.ITEM_BURNING_PLUS, rule(EventSettings.STAGE_PROFILE, "EIGHT")));
        assertRefused(Reason.NOT_EDITABLE, EventSettings.LIMIT_SCOPE, refused(ALL_TRACKS, RunPhase.ACTIVE,
                Track.HYPER_MAX, rule(EventSettings.LIMIT_SCOPE, "LOGIN")));
    }

    @Test
    public void theMissionRuleCanChangeWhileMissionsArePaid() throws BurningEventRefusal {
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.TERA_BLINK, RunOverrides.EMPTY,
                List.of(rule(EventSettings.MISSION_RULE, "EXP")));
        assertRefused(Reason.NOT_EDITABLE, EventSettings.MISSION_RULE, refused(ALL_TRACKS, RunPhase.CLAIM_ONLY,
                Track.TERA_BLINK, rule(EventSettings.MISSION_RULE, "LEVEL")));
    }

    @Test
    public void anUncataloguedKey() {
        assertRefused(Reason.UNKNOWN_SETTING, "hyper.window_record",
                refused(Track.HYPER_MAX, rule("hyper.window_record", "1")));
    }

    @Test
    public void aKeyOfAnotherEvent() {
        assertRefused(Reason.UNKNOWN_SETTING, "hyper.bonus_levels",
                refused(Track.TERA_BLINK, rule("hyper.bonus_levels", "5")));
    }

    @Test
    public void anEventTheRunDoesNotOffer() {
        assertEquals(Reason.UNKNOWN_SETTING, refused(Set.of(Track.HYPER_MAX), RunPhase.SCHEDULED, Track.BEYOND,
                rule("beyond.bonus_levels", "2")).reason());
    }

    @Test
    public void crestWeekOnAnActiveRun() {
        assertRefused(Reason.NOT_EDITABLE, "item.crest_week_start", refused(ALL_TRACKS, RunPhase.ACTIVE,
                Track.ITEM_BURNING_PLUS, rule("item.crest_week_start", "FRIDAY 00:00 UTC")));
    }

    @Test
    public void anEndedRun() {
        assertEquals(Reason.NOT_EDITABLE, refused(ALL_TRACKS, RunPhase.ENDED, Track.HYPER_MAX,
                rule("hyper.bonus_levels", "5")).reason());
    }

    @Test
    public void aLineWithATab() {
        assertRefused(Reason.INVALID_SETTING, "1:guide", refused(Track.TERA_BLINK, dialogue("1:guide", "a\tb")));
    }

    @Test
    public void aLineWithARawNewline() {
        assertRefused(Reason.INVALID_SETTING, "1:guide", refused(Track.TERA_BLINK, dialogue("1:guide", "a\nb")));
    }

    @Test
    public void aKeyTwiceInOneSaveIsRefused() {
        assertRefused(Reason.INVALID_SETTING, "hyper.bonus_levels", refused(Track.HYPER_MAX,
                rule("hyper.bonus_levels", "5"), rule("hyper.bonus_levels", "6")));
    }

    @Test
    public void aMomentWithAColonIsAccepted() throws BurningEventRefusal {
        SettingChange change = dialogue("3:remind:petFood", "Feed it first.");
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.TERA_BLINK, RunOverrides.EMPTY,
                List.of(change));

        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(ALL_TRACKS),
                List.of(new Stored(RUN, Scope.DIALOGUE, change.key(), change.value())), new ArrayList<>());

        assertEquals(List.of("Feed it first."), overrides.dialogue(3, "remind:petFood").orElseThrow());
        assertTrue(overrides.dialogue(3, "remind").isEmpty());
    }

    @Test
    public void aLineTooLong() {
        assertRefused(Reason.INVALID_SETTING, "1:guide",
                refused(Track.TERA_BLINK, dialogue("1:guide", "x".repeat(1001))));
    }

    @Test
    public void anEmptyYesNo() {
        assertRefused(Reason.INVALID_SETTING, "0:offer", refused(Track.TERA_BLINK, dialogue("0:offer")));
    }

    @Test
    public void aYesNoWithTwoLinesIsRefused() {
        assertRefused(Reason.INVALID_SETTING, "0:offer", refused(Track.TERA_BLINK, dialogue("0:offer", "One?", "Two?")));
    }

    @Test
    public void aYesNoWithOneLinePasses() throws BurningEventRefusal {
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.TERA_BLINK, RunOverrides.EMPTY,
                List.of(dialogue("1:guide_ask", "Shall we?")));
    }

    @Test
    public void eachPetReminderIsNamedForWhatIsLeftToDo() {
        String buff = EventSettings.label(Scope.DIALOGUE, "3:remind:petBuff");
        String food = EventSettings.label(Scope.DIALOGUE, "3:remind:petFood");
        String potion = EventSettings.label(Scope.DIALOGUE, "3:remind:petPotion");

        assertEquals(3, Set.of(buff, food, potion).size());
        assertTrue(food, food.contains("fed"));
        for (String label : List.of(buff, food, potion)) {
            assertFalse(label, label.contains("remind") || label.contains("pet" + "Food") || label.contains(":"));
        }
    }

    @Test
    public void anUnknownMapIsRefused() {
        assertRefused(Reason.INVALID_SETTING, EXIT_FIELD,
                refused(Track.TERA_BLINK, rule(EXIT_FIELD, Integer.toString(NO_SUCH_ID))));
    }

    @Test
    public void aKnownMapPasses() throws BurningEventRefusal {
        Assume.assumeTrue("no fields.dat in " + ServerConstants.DAT_DIR,
                Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "fields.dat")));
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.TERA_BLINK, RunOverrides.EMPTY,
                List.of(rule(EXIT_FIELD, Integer.toString(HENESYS))));
    }

    @Test
    public void anUnknownQuestIsRefused() {
        GameDataAssume.wz();
        assertRefused(Reason.INVALID_SETTING, ITEM_QUEST,
                refused(Track.ITEM_BURNING_PLUS, rule(ITEM_QUEST, Integer.toString(NO_SUCH_ID))));
    }

    @Test
    public void aKnownQuestPasses() throws BurningEventRefusal {
        GameDataAssume.wz();
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.ITEM_BURNING_PLUS,
                RunOverrides.EMPTY, List.of(rule(ITEM_QUEST, Integer.toString(FIFTH_JOB_QUEST))));
    }

    @Test
    public void aMapIdTooLargeForAnIdIsRefused() {
        assertRefused(Reason.INVALID_SETTING, EXIT_FIELD, refused(Track.TERA_BLINK, rule(EXIT_FIELD, TOO_LARGE)));
    }

    @Test
    public void aQuestIdTooLargeForAnIdIsRefused() {
        assertRefused(Reason.INVALID_SETTING, ITEM_QUEST,
                refused(Track.ITEM_BURNING_PLUS, rule(ITEM_QUEST, TOO_LARGE)));
    }

    @Test
    public void storedIdsThatNoLongerApplyAreIgnoredOnLoad() {
        GameDataAssume.wz();
        Stored tooLarge = new Stored(RUN, Scope.RULE, EXIT_FIELD, TOO_LARGE);
        Stored gone = new Stored(RUN, Scope.RULE, ITEM_QUEST, Integer.toString(NO_SUCH_ID));
        List<Stored> ignored = new ArrayList<>();

        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(ALL_TRACKS), List.of(tooLarge, gone), ignored);

        assertEquals(List.of(tooLarge, gone), ignored);
        assertTrue(overrides.isEmpty());
    }

    @Test
    public void anEmptyNumberIsRefused() {
        assertRefused(Reason.INVALID_SETTING, "hyper.bonus_levels",
                refused(Track.HYPER_MAX, rule("hyper.bonus_levels", "")));
    }

    @Test
    public void numbersAreStoredInTheirPlainForm() {
        assertEquals("5", EventSettings.stored(Scope.RULE, "hyper.bonus_levels", "0005"));
        assertEquals("5", EventSettings.stored(Scope.RULE, "hyper.bonus_levels", " 5 "));
        assertEquals("1.5", EventSettings.stored(Scope.RULE, "tera.mission_exp_rate", "1.50"));
        assertEquals("2", EventSettings.stored(Scope.RULE, "tera.mission_exp_rate", "02.0"));
    }

    @Test
    public void aMomentTheMissionLacks() {
        assertRefused(Reason.INVALID_SETTING, "1:offer", refused(Track.TERA_BLINK, dialogue("1:offer", "Hello")));
    }

    @Test
    public void theLineBreakEscapePasses() throws BurningEventRefusal {
        EventSettings.validate(SHIPPED, run(ALL_TRACKS), RunPhase.ACTIVE, Track.TERA_BLINK, RunOverrides.EMPTY,
                List.of(dialogue("1:guide", "First\\r\\nSecond #bblue#k")));
    }

    @Test
    public void aLevelTableOutOfOrder() {
        assertRefused(Reason.INVALID_SETTING, EventSettings.SUMMONS_KEY, refused(Track.TERA_BLINK,
                summons("[{\"level\":100,\"hp\":2,\"exp\":40000},{\"level\":90,\"hp\":2,\"exp\":33282}]")));
    }

    @Test
    public void aLevelTableWithOneRow() {
        assertRefused(Reason.INVALID_SETTING, EventSettings.SUMMONS_KEY,
                refused(Track.TERA_BLINK, summons("[{\"level\":90,\"hp\":2,\"exp\":33282}]")));
    }

    @Test
    public void aStoredRowWhoseKeyLeftTheCatalogue() {
        Stored gone = new Stored(RUN, Scope.RULE, "hyper.window_record", "1");
        Stored kept = new Stored(RUN, Scope.RULE, "hyper.bonus_levels", "5");
        List<Stored> ignored = new ArrayList<>();

        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(ALL_TRACKS), List.of(gone, kept), ignored);

        assertEquals(List.of(gone), ignored);
        assertEquals(1, overrides.size());
        assertEquals("5", overrides.rule("hyper.bonus_levels").orElseThrow());
        assertTrue(overrides.rule("hyper.window_record").isEmpty());
    }

    @Test
    public void aStoredLineBreakEscapeIsSaidAsALineBreak() {
        Stored line = new Stored(RUN, Scope.DIALOGUE, "1:guide",
                new JSONArray(List.of("First\\r\\nSecond")).toString());

        RunOverrides overrides = EventSettings.overrides(SHIPPED, run(ALL_TRACKS), List.of(line), new ArrayList<>());

        assertEquals(List.of("First\r\nSecond"), overrides.dialogue(1, "guide").orElseThrow());
    }

    @Test
    public void shinePassRulesSwitchesBoundsAndStrictlyAscendingTimeThresholds() throws BurningEventRefusal {
        Set<Track> shine = Set.of(Track.SHINE_PASS);
        EventSettings.validate(SHIPPED, run(shine), RunPhase.ACTIVE, Track.SHINE_PASS, RunOverrides.EMPTY, List.of(
                rule(EventSettings.SHINE_ALLOW_SIA, EventSetting.ON),
                rule(EventSettings.SHINE_NEW_CHARACTERS_ONLY, EventSetting.ON),
                rule(EventSettings.SHINE_PREMIUM_PASS_PRICE, "0"),
                rule(EventSettings.SHINE_FASHION_PASS_PRICE, "1000000"),
                rule(EventSettings.SHINE_FASHION_DAILY_UNLOCK, EventSetting.OFF),
                rule(EventSettings.SHINE_BONUS_EXP_PCT, "500"),
                rule(EventSettings.SHINE_BONUS_DROP_PCT, "0"),
                rule(EventSettings.SHINE_REVIVE_IN_PLACE, EventSetting.OFF),
                rule(EventSettings.SHINE_DAILY_TIME_CAP_MINUTES, "1440"),
                rule(EventSettings.SHINE_TIME_GIFT_HOURS_1, "1"),
                rule(EventSettings.SHINE_TIME_GIFT_HOURS_2, "2"),
                rule(EventSettings.SHINE_TIME_GIFT_HOURS_3, "1999"),
                rule(EventSettings.SHINE_TIME_GIFT_HOURS_4, "2000"),
                rule(EventSettings.SHINE_REWARD_EXPIRY_DAYS, "365")));

        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_ALLOW_SIA,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_ALLOW_SIA, "yes")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_BONUS_EXP_PCT,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_BONUS_EXP_PCT, "501")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_DAILY_TIME_CAP_MINUTES,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS,
                        rule(EventSettings.SHINE_DAILY_TIME_CAP_MINUTES, "0")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_TIME_GIFT_HOURS_4,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_TIME_GIFT_HOURS_4, "2001")));

        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_TIME_GIFT_HOURS_2,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_TIME_GIFT_HOURS_2, "25")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_TIME_GIFT_HOURS_2,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_TIME_GIFT_HOURS_2, "20")));
        assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_TIME_GIFT_HOURS_3,
                refused(shine, RunPhase.ACTIVE, Track.SHINE_PASS, rule(EventSettings.SHINE_TIME_GIFT_HOURS_3, "100")));

        RunOverrides current = RunOverrides.of(Map.of(EventSettings.SHINE_TIME_GIFT_HOURS_1, "60",
                EventSettings.SHINE_TIME_GIFT_HOURS_2, "70"), Map.of(), null);
        try {
            EventSettings.validate(SHIPPED, run(shine), RunPhase.ACTIVE, Track.SHINE_PASS, current,
                    List.of(new SettingChange(Scope.RULE, EventSettings.SHINE_TIME_GIFT_HOURS_2, null, true)));
            fail("expected refusal when resetting hours_2 below existing override hours_1");
        } catch (BurningEventRefusal e) {
            assertRefused(Reason.INVALID_SETTING, EventSettings.SHINE_TIME_GIFT_HOURS_2, e);
        }

        List<Stored> ignored = new ArrayList<>();
        RunOverrides loaded = EventSettings.overrides(SHIPPED, run(shine), List.of(
                new Stored(RUN, Scope.RULE, EventSettings.SHINE_TIME_GIFT_HOURS_1, "60"),
                new Stored(RUN, Scope.RULE, EventSettings.SHINE_TIME_GIFT_HOURS_2, "60"),
                new Stored(RUN, Scope.RULE, EventSettings.SHINE_BONUS_EXP_PCT, "80")), ignored);
        assertEquals(2, ignored.size());
        assertEquals("80", loaded.rule(EventSettings.SHINE_BONUS_EXP_PCT).orElseThrow());
        assertTrue(loaded.rule(EventSettings.SHINE_TIME_GIFT_HOURS_1).isEmpty());
    }
}
