package net.swordie.ms.eventlist;

import net.swordie.ms.client.character.BurningRewards;
import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.eventlist.RewardDisplay.DisplayList;
import net.swordie.ms.eventlist.RewardDisplay.Entry;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.RewardDisplayData;
import net.swordie.ms.loaders.RewardDisplayData.Slot;
import net.swordie.ms.loaders.RewardDisplayData.SlotKind;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.events.Track;
import org.junit.After;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** What the client is told to draw instead of its own UI.wz values. */
public class RewardDisplayTest {
    private static final String WINTER = "UI/UIWindowEvent4.img/2511WinterCountDown/";
    private static final String EVENT4 = "UI/UIWindowEvent4.img/";
    private static final String CHALLENGER = EVENT4 + "2606ChallengersPass/";
    private static final String EXPRESS = EVENT4 + "2601burningExpress/";
    private static final String ITEM_ELEVEN = EVENT4 + "2606ItemBurningPlus/";
    private static final String ITEM_EIGHT = EVENT4 + "itemBurningPlus/";
    private static final String EVENT = "UI/UIWindowEvent.img/";
    private static final List<String> VALUE_NAMES = List.of("itemID", "itemCount", "itemID_Reboot", "itemCount_Reboot",
            "tooltipItemID", "rewardID", "rewardStr", "start", "end", "alertTimeStart", "alertTimeEnd", "text");
    private static final List<String> WINDOW_PREFIXES = List.of(WINTER, CHALLENGER, EXPRESS, ITEM_ELEVEN, ITEM_EIGHT,
            EVENT + "HyperStepup/", EVENT + "HyperStepup2/", EVENT + "HyperStepup3/", EVENT + "QuanahBurning/",
            EVENT + "burningBeyond/");
    private static final int HYPER_LEVEL = 215, HYPER_SLOT = 1, HYPER_KEY = 151;
    private static final int POTION = 2000005, POTION_COUNT = 5, OTHER_ITEM = 2000006;
    private static final int SYMBOL = 1712002, SYMBOL_LEVEL = 10;
    private static final int BEYOND_LEVEL = 262, BEYOND_SLOT = 1;
    private static final int COUNTED_WINTER = 4, UNCOUNTED_WINTER = 5, EDITED_COUNT = 4;
    private static final int WORLD = 1;
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final String RUN_END_DAY = "2027-05-01T05:00:00Z";
    private static final int PACIFIC_OFFSET_HOURS = -8;

    @After
    public void restoreZone() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static Optional<EventContext> run(Track track, Map<String, RewardValue> rewards, Instant end) {
        return runWithRules(track, Map.of(), rewards, START, end);
    }

    private static Optional<EventContext> runWithRules(Track track, Map<String, String> rules,
                                                       Map<String, RewardValue> rewards, Instant start, Instant end) {
        BurningEventData profile = BurningEventData.load().with(RunOverrides.of(rules, Map.of(), null, rewards));
        RunDraft draft = new RunDraft("Test", Set.of(WORLD), Set.of(track), start, end,
                end.plusSeconds(86400), end.plusSeconds(86400), "p");
        BurningEventRun run = new BurningEventRun(1, draft, null, null, RunPhase.ACTIVE, 1, "t", start);
        return Optional.of(new EventContext(run, profile, track, 1, 1, WORLD, start.plusSeconds(60)));
    }

    private static Optional<EventContext> run(Map<String, RewardValue> rewards, Instant end) {
        return run(Track.HYPER_MAX, rewards, end);
    }

    private static Optional<EventContext> run(Map<String, RewardValue> rewards) {
        return run(rewards, Instant.parse("2027-02-10T07:59:00Z"));
    }

    private static Map<Integer, RewardValue> defaultWinter() {
        Map<Integer, RewardValue> winter = new HashMap<>();
        for (Slot s : RewardDisplayData.slots()) {
            if (s.kind() == SlotKind.WINTER || s.kind() == SlotKind.WINTER_TOOLTIP) {
                winter.put(s.level(), new RewardValue(s.clientItem(),
                        s.clientText().isEmpty() ? 1 : Integer.parseInt(s.clientText()), 0));
            }
        }
        return winter;
    }

    private static Map<Integer, RewardValue> winterWith(int slot, RewardValue value) {
        Map<Integer, RewardValue> winter = defaultWinter();
        winter.put(slot, value);
        return winter;
    }

    private static Slot winterSlot(int level) {
        return RewardDisplayData.slots().stream()
                .filter(s -> s.kind() == SlotKind.WINTER && s.level() == level).findFirst().orElseThrow();
    }

    private static Slot tooltipSlot() {
        return RewardDisplayData.slots().stream().filter(s -> s.kind() == SlotKind.WINTER_TOOLTIP).findFirst()
                .orElseThrow();
    }

    private static DisplayList nothingEdited() {
        return RewardDisplay.build(Optional.empty(), defaultWinter(), WinterSchedule.CLIENT, true);
    }

    private static Entry find(DisplayList list, String path) {
        return list.entries().stream().filter(e -> e.path().equals(path)).findFirst().orElse(null);
    }

    private static List<Slot> slotsOf(SlotKind kind, int level, int slotNumber, int span) {
        return RewardDisplayData.slots().stream().filter(s -> s.kind() == kind && s.level() == level
                && s.qrexKey() != RewardDisplayData.NO_KEY && s.qrexKey() % span == slotNumber).toList();
    }

    private static WinterSchedule world(int start, int dday, int end) {
        WinterSchedule schedule = WinterSchedule.of(FeatureOverrides.worldValues(Map.of(Feature.WINTER_START, start,
                Feature.WINTER_DDAY, dday, Feature.WINTER_END, end)));
        assertNotNull(schedule);
        return schedule;
    }

    @Test
    public void noRunDefaultWinterIsEmpty() {
        assertEquals(List.of(), nothingEdited().entries());
    }

    @Test
    public void everyStepSlotFindsItsShippedReward() {
        for (Slot s : RewardDisplayData.slots()) {
            if ((s.kind() == SlotKind.HYPER || s.kind() == SlotKind.BEYOND)
                    && s.qrexKey() != RewardDisplayData.NO_KEY) {
                assertNotNull(s.path(), RewardDisplay.rewardOf(BurningRewards.all(), s));
            }
        }
    }

    @Test
    public void editedHyperSlotGivesBothValues() {
        Optional<EventContext> run = run(Map.of(RunRewards.key(Kind.HYPER, HYPER_LEVEL, HYPER_SLOT),
                new RewardValue(POTION, POTION_COUNT, 0)));
        DisplayList list = RewardDisplay.build(run, defaultWinter(), WinterSchedule.CLIENT, true);
        List<Slot> variants = slotsOf(SlotKind.HYPER, HYPER_LEVEL, HYPER_SLOT, RewardDisplay.HYPER_KEY_BLOCK);
        assertEquals(4, variants.size());
        for (Slot s : variants) {
            assertEquals(s.path(), POTION, find(list, s.path() + "/rewardID").number());
            assertEquals(s.path(), "5", find(list, s.path() + "/rewardStr").text());
        }
        assertTrue(variants.stream().anyMatch(s -> s.path().contains("/reward/0")));
        assertTrue(variants.stream().anyMatch(s -> s.path().contains("/burningReward/0")));
        assertEquals(variants.size() * 2, list.entries().stream().filter(e -> e.path().contains("/reward")).count());
    }

    @Test
    public void defaultRewardDifferingFromAVariantIsCorrected() {
        Slot s = new Slot("HyperStepup", SlotKind.HYPER, EVENT + "HyperStepup/step/3/reward/0", HYPER_LEVEL, HYPER_KEY,
                POTION, String.valueOf(POTION_COUNT), true);
        DisplayList list = RewardDisplay.build(List.of(s), List.of(), Optional.empty(), Optional.empty(), Map.of(), null, false);
        Reward shipped = RunRewards.shipped(Kind.HYPER, HYPER_LEVEL, HYPER_SLOT).orElseThrow();
        assertEquals(shipped.item(), find(list, s.path() + "/rewardID").number());
        assertEquals(String.valueOf(shipped.count()), find(list, s.path() + "/rewardStr").text());
    }

    @Test
    public void solErdaUsesTheIcon() {
        Optional<EventContext> run = run(Map.of(RunRewards.key(Kind.BEYOND, BEYOND_LEVEL, BEYOND_SLOT),
                new RewardValue(0, POTION_COUNT, 0)));
        DisplayList list = RewardDisplay.build(run, defaultWinter(), WinterSchedule.CLIENT, true);
        Slot s = slotsOf(SlotKind.BEYOND, BEYOND_LEVEL, BEYOND_SLOT, RewardDisplay.BEYOND_KEY_BLOCK).get(0);
        assertEquals(RewardDisplayData.solErdaIcon(), find(list, s.path() + "/rewardID").number());
        assertEquals("5", find(list, s.path() + "/rewardStr").text());
    }

    @Test
    public void symbolShowsLevel() {
        Optional<EventContext> run = run(Map.of(RunRewards.key(Kind.HYPER, HYPER_LEVEL, HYPER_SLOT),
                new RewardValue(SYMBOL, 1, SYMBOL_LEVEL)));
        DisplayList list = RewardDisplay.build(run, defaultWinter(), WinterSchedule.CLIENT, true);
        Slot s = slotsOf(SlotKind.HYPER, HYPER_LEVEL, HYPER_SLOT, RewardDisplay.HYPER_KEY_BLOCK).get(0);
        assertEquals("Lv.10", find(list, s.path() + "/rewardStr").text());
        assertEquals(SYMBOL, find(list, s.path() + "/rewardID").number());
    }

    @Test
    public void winterSlotWithoutCountSendsNoCount() {
        Slot uncounted = winterSlot(UNCOUNTED_WINTER);
        Slot counted = winterSlot(COUNTED_WINTER);
        Map<Integer, RewardValue> winter = winterWith(UNCOUNTED_WINTER, new RewardValue(OTHER_ITEM, 1, 0));
        winter.put(COUNTED_WINTER, new RewardValue(counted.clientItem(), EDITED_COUNT, 0));
        DisplayList list = RewardDisplay.build(Optional.empty(), winter, WinterSchedule.CLIENT, true);
        assertEquals(OTHER_ITEM, find(list, uncounted.path() + "/itemID").number());
        assertNull(find(list, uncounted.path() + "/itemCount"));
        assertEquals(EDITED_COUNT, find(list, counted.path() + "/itemCount").number());
        assertNull(find(list, counted.path() + "/itemID"));
    }

    @Test
    public void winterTooltipFollowsItsSlot() {
        Slot tooltip = tooltipSlot();
        DisplayList list = RewardDisplay.build(Optional.empty(), winterWith(tooltip.level(),
                new RewardValue(OTHER_ITEM, 1, 0)), WinterSchedule.CLIENT, true);
        assertEquals(OTHER_ITEM, find(list, tooltip.path() + "/tooltipItemID").number());
        assertEquals(1, list.entries().size());
    }

    @Test
    public void winterDatesShiftWithTheWorld() {
        DisplayList list = RewardDisplay.build(Optional.empty(), defaultWinter(), world(20261201, 20261225, 20270107),
                true);
        String attend = WINTER + "button:attend/showBy/enable/conditionTree/and:0/time:0/";
        assertEquals(202612010000L, find(list, attend + "start").number());
        assertEquals(202612242359L, find(list, attend + "end").number());
    }

    @Test
    public void runEndMovesTheAlert() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        DisplayList list = RewardDisplay.build(run(Map.of(), Instant.parse(RUN_END_DAY)), defaultWinter(),
                WinterSchedule.CLIENT, true);
        String alert = EVENT + "HyperStepup/alert/";
        assertEquals(202704300000L, find(list, alert + "alertTimeStart").number());
        assertEquals(202704302359L, find(list, alert + "alertTimeEnd").number());
    }

    @Test
    public void theClientZoneDecidesTheRunEndsDay() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        DisplayList list = RewardDisplay.build(run(Map.of(), Instant.parse(RUN_END_DAY)), defaultWinter(),
                WinterSchedule.CLIENT, true);
        String alert = EVENT + "HyperStepup/alert/";
        assertEquals(202705010000L, find(list, alert + "alertTimeStart").number());
        assertEquals(202705012359L, find(list, alert + "alertTimeEnd").number());
    }

    private static final String BEYOND_WINDOW_PATH = EVENT + "burningBeyond/";

    private static Map<String, RewardValue> beyondEdit() {
        return Map.of(RunRewards.key(Kind.BEYOND, BEYOND_LEVEL, BEYOND_SLOT), new RewardValue(POTION, POTION_COUNT, 0));
    }

    @Test
    public void aBeyondOnlyRunReachesTheBeyondWindow() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        DisplayList list = RewardDisplay.build(Optional.empty(), run(Track.BEYOND, beyondEdit(),
                Instant.parse(RUN_END_DAY)), defaultWinter(), WinterSchedule.CLIENT, true);
        Slot s = slotsOf(SlotKind.BEYOND, BEYOND_LEVEL, BEYOND_SLOT, RewardDisplay.BEYOND_KEY_BLOCK).get(0);
        assertEquals(POTION, find(list, s.path() + "/rewardID").number());
        assertTrue(list.entries().stream().anyMatch(e -> e.path().startsWith(BEYOND_WINDOW_PATH)
                && e.path().endsWith("/end") && e.number() == 202704302359L));
        assertTrue(list.entries().stream().noneMatch(e -> e.path().contains("/HyperStepup")
                || e.path().contains("/QuanahBurning")));
    }

    @Test
    public void aHyperOnlyRunLeavesTheBeyondWindowAlone() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        Map<String, RewardValue> edits = new HashMap<>(beyondEdit());
        edits.put(RunRewards.key(Kind.HYPER, HYPER_LEVEL, HYPER_SLOT), new RewardValue(POTION, POTION_COUNT, 0));
        DisplayList list = RewardDisplay.build(run(Track.HYPER_MAX, edits, Instant.parse(RUN_END_DAY)),
                Optional.empty(), defaultWinter(), WinterSchedule.CLIENT, true);
        assertTrue(list.entries().stream().anyMatch(e -> e.path().contains("/HyperStepup/")));
        assertTrue(list.entries().stream().noneMatch(e -> e.path().startsWith(BEYOND_WINDOW_PATH)));
    }

    @Test
    public void winterOffSendsNoWinterEntries() {
        Map<Integer, RewardValue> winter = winterWith(COUNTED_WINTER, new RewardValue(OTHER_ITEM, EDITED_COUNT, 0));
        WinterSchedule moved = world(20261201, 20261225, 20270107);
        assertEquals(List.of(), RewardDisplay.build(Optional.empty(), winter, moved, false).entries());
        DisplayList on = RewardDisplay.build(Optional.empty(), winter, moved, true);
        assertFalse(on.entries().isEmpty());
        assertTrue(on.entries().stream().allMatch(e -> e.path().startsWith(WINTER)));
    }

    @Test
    public void equalListsHaveEqualRevisions() {
        Map<Integer, RewardValue> winter = winterWith(COUNTED_WINTER, new RewardValue(OTHER_ITEM, EDITED_COUNT, 0));
        DisplayList a = RewardDisplay.build(Optional.empty(), winter, WinterSchedule.CLIENT, true);
        DisplayList b = RewardDisplay.build(Optional.empty(), new HashMap<>(winter), WinterSchedule.CLIENT, true);
        assertEquals(a.revision(), b.revision());
        assertEquals(a, b);
        assertTrue(a.revision() != nothingEdited().revision());
    }

    @Test
    public void elevenStageItemBurningEmitsLabelDatesAndKeySlot() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        Optional<EventContext> itemRun = runWithRules(Track.ITEM_BURNING_PLUS,
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name(),
                        "item.keys_per_stage", "4"),
                Map.of("item:key", new RewardValue(POTION, POTION_COUNT, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), itemRun, defaultWinter(),
                WinterSchedule.CLIENT, true);

        String expectedDates = "2026 .11 .11 ~ 2027 .02 .09";
        assertEquals(expectedDates, find(list, ITEM_ELEVEN + "labels/label:levelDesc/text").text());
        assertEquals(expectedDates, find(list, ITEM_ELEVEN + "labels/label:bossDesc/text").text());
        assertEquals(expectedDates, find(list, ITEM_ELEVEN + "labels/label:crestDesc/text").text());
        assertEquals(POTION, find(list, ITEM_ELEVEN + "itemInfo/itemslot/itemslot:key/itemID").number());
        assertEquals(POTION_COUNT, find(list, ITEM_ELEVEN + "itemInfo/itemslot/itemslot:key/itemCount").number());
        assertNull(find(list, ITEM_EIGHT + "itemslot/itemslot:key/itemID"));
    }

    @Test
    public void elevenStageItemBurningOmitsLabelsAndKeyWhenMatchingClientDefaults() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        Optional<EventContext> itemRun = runWithRules(Track.ITEM_BURNING_PLUS,
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name()),
                Map.of(),
                Instant.parse("2026-02-12T00:00:00Z"),
                Instant.parse("2026-04-15T23:59:00Z"));
        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), itemRun, defaultWinter(),
                WinterSchedule.CLIENT, true);
        assertEquals(List.of(), list.entries());
    }

    @Test
    public void eightStageItemBurningEmitsEightStageKeySlotOnly() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        Optional<EventContext> itemRun = runWithRules(Track.ITEM_BURNING_PLUS,
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.EIGHT.name(),
                        "item.keys_per_stage", "3"),
                Map.of(),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), itemRun, defaultWinter(),
                WinterSchedule.CLIENT, true);
        assertNull(find(list, ITEM_EIGHT + "itemslot/itemslot:key/itemID")); // matches WZ default 2340001
        assertEquals(3, find(list, ITEM_EIGHT + "itemslot/itemslot:key/itemCount").number());
        assertNull(find(list, ITEM_ELEVEN + "labels/label:levelDesc/text"));
        assertNull(find(list, ITEM_ELEVEN + "itemInfo/itemslot/itemslot:key/itemCount"));
    }

    @Test
    public void everyPathIsAllowed() {
        ResetClock.useForTest(ZoneOffset.ofHours(PACIFIC_OFFSET_HOURS), Clock.systemUTC());
        Map<String, RewardValue> edits = Map.of(RunRewards.key(Kind.HYPER, HYPER_LEVEL, HYPER_SLOT),
                new RewardValue(POTION, POTION_COUNT, 0), RunRewards.key(Kind.BEYOND, BEYOND_LEVEL, BEYOND_SLOT),
                new RewardValue(0, POTION_COUNT, 0));
        Map<Integer, RewardValue> winter = winterWith(COUNTED_WINTER, new RewardValue(OTHER_ITEM, EDITED_COUNT, 0));
        winter.put(UNCOUNTED_WINTER, new RewardValue(OTHER_ITEM, 1, 0));
        winter.put(tooltipSlot().level(), new RewardValue(OTHER_ITEM, 1, 0));
        Optional<EventContext> itemRun = runWithRules(Track.ITEM_BURNING_PLUS,
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name()),
                Map.of("item:key", new RewardValue(POTION, POTION_COUNT, 0)),
                START, Instant.parse(RUN_END_DAY));
        DisplayList list = RewardDisplay.build(run(edits, Instant.parse(RUN_END_DAY)), Optional.empty(), itemRun,
                winter, world(20261201, 20261225, 20270107), true);
        assertFalse(list.entries().isEmpty());
        for (Entry e : list.entries()) {
            assertTrue(e.path(), WINDOW_PREFIXES.stream().anyMatch(e.path()::startsWith));
            assertTrue(e.path(), VALUE_NAMES.contains(e.path().substring(e.path().lastIndexOf('/') + 1)));
        }
        assertTrue(list.entries().stream().anyMatch(e -> e.path().endsWith("/alertTimeStart")));
        assertTrue(list.entries().stream().anyMatch(e -> e.path().endsWith("/tooltipItemID")));
        assertTrue(list.entries().stream().anyMatch(e -> e.path().equals(ITEM_ELEVEN + "labels/label:levelDesc/text")));
        assertTrue(list.entries().stream().anyMatch(e -> e.path().equals(ITEM_ELEVEN + "itemInfo/itemslot/itemslot:key/itemID")));

        Optional<EventContext> challengerRun = runWithRules(Track.CHALLENGER_PASS,
                Map.of(EventSettings.CHALLENGER_WORLD_SCOPE, "ANY"),
                Map.of("challenger:normal:1", new RewardValue(POTION, POTION_COUNT, 0),
                        "challenger:premium:29", new RewardValue(POTION, POTION_COUNT, 0),
                        "challenger:premium:30", new RewardValue(POTION, POTION_COUNT, 0)),
                START, Instant.parse(RUN_END_DAY));
        DisplayList challengerList = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                challengerRun, true, winter, world(20261201, 20261225, 20270107), true);
        for (Entry e : challengerList.entries()) {
            assertTrue(e.path(), WINDOW_PREFIXES.stream().anyMatch(e.path()::startsWith));
            assertTrue(e.path(), VALUE_NAMES.contains(e.path().substring(e.path().lastIndexOf('/') + 1)));
        }
        assertTrue(challengerList.entries().stream().anyMatch(e -> e.path().endsWith("/itemID_Reboot")));
        assertTrue(challengerList.entries().stream().anyMatch(e -> e.path().endsWith("/itemCount_Reboot")));
    }

    @Test
    public void challengerPassHasAllNinetySlotsAndRoutesLv1To29InsideScrollBoxAndLv30Outside() {
        List<Slot> cpSlots = RewardDisplayData.slots().stream()
                .filter(s -> "2606ChallengersPass".equals(s.window()))
                .toList();
        assertEquals(90, cpSlots.size());

        Optional<EventContext> challengerRun = runWithRules(Track.CHALLENGER_PASS,
                Map.of(EventSettings.CHALLENGER_WORLD_SCOPE, "ANY"),
                Map.of("challenger:normal:1", new RewardValue(POTION, POTION_COUNT, 0),
                        "challenger:exp:29", new RewardValue(POTION, 1, 0),
                        "challenger:normal:30", new RewardValue(OTHER_ITEM, 7, 0),
                        "challenger:exp:30", new RewardValue(OTHER_ITEM, 3, 0),
                        "challenger:premium:30", new RewardValue(POTION, 12, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                challengerRun, false, defaultWinter(), WinterSchedule.CLIENT, true);

        String scroll = CHALLENGER + "scrollBox:reward/rewardSlot/";
        assertEquals(POTION, find(list, scroll + "itemslot:normal1/itemID").number());
        assertNull("normal1 shipped count is already 5", find(list, scroll + "itemslot:normal1/itemCount"));
        assertEquals(POTION, find(list, scroll + "itemslot:exp29/itemID").number());
        assertEquals(1, find(list, scroll + "itemslot:exp29/itemCount").number());
        assertEquals(OTHER_ITEM, find(list, CHALLENGER + "rewardNormal/itemslot:normal30/itemID").number());
        assertEquals(7, find(list, CHALLENGER + "rewardNormal/itemslot:normal30/itemCount").number());
        assertEquals(OTHER_ITEM, find(list, CHALLENGER + "rewardExp/itemslot:exp30/itemID").number());
        assertEquals(3, find(list, CHALLENGER + "rewardExp/itemslot:exp30/itemCount").number());
        assertEquals(POTION, find(list, CHALLENGER + "rewardPremium/itemslot:premium30/itemID").number());
        assertEquals(12, find(list, CHALLENGER + "rewardPremium/itemslot:premium30/itemCount").number());
        assertEquals(9, list.entries().size());
    }

    @Test
    public void challengerPassHeroicPremium29EmitsRebootKeysWhileInteractiveAndUnchangedDoNot() {
        Optional<EventContext> unedited = runWithRules(Track.CHALLENGER_PASS, Map.of(), Map.of(),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        assertEquals(List.of(), RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                unedited, true, defaultWinter(), WinterSchedule.CLIENT, true).entries());

        Optional<EventContext> edited = runWithRules(Track.CHALLENGER_PASS, Map.of(),
                Map.of("challenger:premium:29", new RewardValue(POTION, POTION_COUNT, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        String p29 = CHALLENGER + "scrollBox:reward/rewardSlot/itemslot:premium29/";

        DisplayList interactive = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                edited, false, defaultWinter(), WinterSchedule.CLIENT, true);
        assertEquals(POTION, find(interactive, p29 + "itemID").number());
        assertEquals(POTION_COUNT, find(interactive, p29 + "itemCount").number());
        assertNull(find(interactive, p29 + "itemID_Reboot"));
        assertNull(find(interactive, p29 + "itemCount_Reboot"));

        DisplayList heroic = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                edited, true, defaultWinter(), WinterSchedule.CLIENT, true);
        assertEquals(POTION, find(heroic, p29 + "itemID").number());
        assertEquals(POTION_COUNT, find(heroic, p29 + "itemCount").number());
        assertEquals(POTION, find(heroic, p29 + "itemID_Reboot").number());
        assertEquals(POTION_COUNT, find(heroic, p29 + "itemCount_Reboot").number());

        // Setting Heroic premium:29 explicitly back to Bonus Bright Cube (2730018) still overrides Heroic WZ itemID_Reboot
        Optional<EventContext> interactiveCube = runWithRules(Track.CHALLENGER_PASS, Map.of(),
                Map.of("challenger:premium:29", new RewardValue(2730018, 20, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        DisplayList heroicOverrideToBonus = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                interactiveCube, true, defaultWinter(), WinterSchedule.CLIENT, true);
        assertNull(find(heroicOverrideToBonus, p29 + "itemID"));
        assertEquals(2730018, find(heroicOverrideToBonus, p29 + "itemID_Reboot").number());
    }

    @Test
    public void burningExpressHasAll42SlotsAndEmitsOnlyOverriddenItemAndCountWithinWhitelist() {
        List<Slot> expressSlots = RewardDisplayData.slots().stream()
                .filter(s -> "2601burningExpress".equals(s.window()))
                .toList();
        assertEquals(42, expressSlots.size());
        assertEquals(21, expressSlots.stream().filter(s -> s.kind() == SlotKind.EXPRESS_GENERAL).count());
        assertEquals(21, expressSlots.stream().filter(s -> s.kind() == SlotKind.EXPRESS_SPECIAL).count());

        Optional<EventContext> unedited = runWithRules(Track.BURNING_EXPRESS, Map.of(), Map.of(),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        assertEquals(List.of(), RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), unedited, false, defaultWinter(), WinterSchedule.CLIENT, true).entries());

        Optional<EventContext> edited = runWithRules(Track.BURNING_EXPRESS, Map.of(),
                Map.of("express:general:1", new RewardValue(POTION, 5, 0),
                        "express:special:4", new RewardValue(OTHER_ITEM, 12, 0),
                        "express:general:21", new RewardValue(POTION, 20, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), edited, false, defaultWinter(), WinterSchedule.CLIENT, true);

        String base = EXPRESS + "scrollBox:0/rewardSlot/";
        assertEquals(POTION, find(list, base + "general/itemslot:1/itemID").number());
        assertNull("general:1 shipped count is already 5", find(list, base + "general/itemslot:1/itemCount"));
        assertEquals(OTHER_ITEM, find(list, base + "special/itemslot:4/itemID").number());
        assertEquals(12, find(list, base + "special/itemslot:4/itemCount").number());
        assertEquals(POTION, find(list, base + "general/itemslot:21/itemID").number());
        assertEquals(20, find(list, base + "general/itemslot:21/itemCount").number());
        assertEquals(5, list.entries().size());
        for (Entry e : list.entries()) {
            assertTrue(e.path(), e.path().startsWith(EXPRESS));
            String leaf = e.path().substring(e.path().lastIndexOf('/') + 1);
            assertTrue(e.path(), Set.of("itemID", "itemCount").contains(leaf));
        }
    }

    @Test
    public void shinePassHasAll57SlotsAndEmitsOnlyOverriddenItemAndCountWithinWhitelist() {
        String shineWindow = "ErelLight_Pass";
        String timeWindow = "ErelLight_premiumTimeGift";
        String shinePrefix = "UI/UIWindowGL.img/" + shineWindow + "/";
        String timePrefix = "UI/UIWindowGL.img/" + timeWindow + "/";

        List<Slot> passSlots = RewardDisplayData.slots().stream()
                .filter(s -> shineWindow.equals(s.window()) || timeWindow.equals(s.window()))
                .toList();
        assertEquals(57, passSlots.size());
        assertEquals(15, passSlots.stream().filter(s -> s.kind() == SlotKind.SHINE_NORMAL).count());
        assertEquals(15, passSlots.stream().filter(s -> s.kind() == SlotKind.SHINE_PREMIUM).count());
        assertEquals(9, passSlots.stream().filter(s -> s.kind() == SlotKind.SHINE_COMPLETE).count());
        assertEquals(14, passSlots.stream().filter(s -> s.kind() == SlotKind.SHINE_FASHION).count());
        assertEquals(4, passSlots.stream().filter(s -> s.kind() == SlotKind.SHINE_TIME).count());

        Optional<EventContext> unedited = runWithRules(Track.SHINE_PASS, Map.of(), Map.of(),
                START, Instant.parse("2027-02-09T23:59:00Z"));
        assertEquals(List.of(), RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), unedited, false, defaultWinter(), WinterSchedule.CLIENT, true)
                .entries());

        Optional<EventContext> edited = runWithRules(Track.SHINE_PASS, Map.of(),
                Map.of("shine:normal:0", new RewardValue(POTION, POTION_COUNT, 0),
                        "shine:premium:15", new RewardValue(OTHER_ITEM, 3, 0),
                        "shine:complete:30", new RewardValue(POTION, 30, 0),
                        "shine:complete:36", new RewardValue(OTHER_ITEM, 1, 0),
                        "shine:fashion:39", new RewardValue(POTION, 2, 0),
                        "shine:time:0", new RewardValue(OTHER_ITEM, 5, 0)),
                START, Instant.parse("2027-02-09T23:59:00Z"));

        DisplayList list = RewardDisplay.build(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), edited, false, defaultWinter(), WinterSchedule.CLIENT, true);
        DisplayList combinedList = RewardDisplay.build(edited, defaultWinter(), WinterSchedule.CLIENT, true);
        for (Entry e : list.entries()) {
            assertTrue(e.path(), combinedList.entries().contains(e));
        }
        assertEquals(POTION, find(list, shinePrefix + "itemslot:0/itemID").number());
        assertEquals(POTION_COUNT, find(list, shinePrefix + "itemslot:0/itemCount").number());
        assertEquals(OTHER_ITEM, find(list, shinePrefix + "itemslot:15/itemID").number());
        assertEquals(3, find(list, shinePrefix + "itemslot:15/itemCount").number());
        assertEquals(POTION, find(list, shinePrefix + "itemslot:30/itemID").number());
        assertNull("complete:30 shipped WZ count is already 30", find(list, shinePrefix + "itemslot:30/itemCount"));
        assertEquals(OTHER_ITEM, find(list, shinePrefix + "itemslot:36/itemID").number());
        assertNull("complete:36 shipped WZ count is already 1", find(list, shinePrefix + "itemslot:36/itemCount"));
        assertEquals(POTION, find(list, shinePrefix + "itemslot:39/itemID").number());
        assertEquals(2, find(list, shinePrefix + "itemslot:39/itemCount").number());
        assertEquals(OTHER_ITEM, find(list, timePrefix + "itemslot/itemslot:0/itemID").number());
        assertNull("time:0 has no itemCountPos so no itemCount emitted",
                find(list, timePrefix + "itemslot/itemslot:0/itemCount"));
        assertEquals(9, list.entries().size());
        for (Entry e : list.entries()) {
            assertTrue(e.path(), e.path().startsWith(shinePrefix) || e.path().startsWith(timePrefix));
            String leaf = e.path().substring(e.path().lastIndexOf('/') + 1);
            assertTrue(e.path(), Set.of("itemID", "itemCount").contains(leaf));
        }
    }
}
