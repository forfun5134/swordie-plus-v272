package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class RunEntriesScopeAndInjectionTest {

    private static final int BERA = 1;
    private static final int CHALLENGER = 48;
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2027-01-15T23:59:00Z");
    private static final Instant CLAIM = Instant.parse("2027-01-22T23:59:00Z");
    private static final Instant NOW = Instant.parse("2026-11-21T12:00:00Z");
    private static final Instant CLAIM_ONLY_NOW = Instant.parse("2027-01-18T12:00:00Z");

    private final List<RunEntries.Injector> registered = new ArrayList<>();

    @Before
    public void setUpWorlds() {
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
    }

    @After
    public void tearDown() {
        for (RunEntries.Injector injector : registered) {
            RunEntries.unregisterInjector(injector);
        }
        registered.clear();
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static BurningEventRun run(Set<Integer> worlds, Set<Track> tracks, Instant start, Instant end,
                                       Instant claimDeadline) {
        var draft = new RunDraft("Test", worlds, tracks, start, end, claimDeadline, claimDeadline,
                BurningEventData.PROFILE_ID);
        return new BurningEventRun(1, draft, null, null, RunPhase.SCHEDULED, 1, "t", start);
    }

    private static Char chr(int worldId) {
        Char chr = mock(Char.class);
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getWorldId()).thenReturn(worldId);
        return chr;
    }

    private static boolean hasWorld(EventList.Entry entry, int worldId) {
        return Arrays.stream(entry.worlds()).anyMatch(w -> w == worldId);
    }

    @Test
    public void mixedItemRunWithChallengerScopeExcludesBeraAndIncludesChallenger() {
        BurningEventRun mixed = run(Set.of(BERA, CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), START, END, END);
        BurningEventData challengerOnly = BurningEventData.load();

        BurningEventService mockService = mock(BurningEventService.class);
        when(mockService.itemRunIn(BERA, NOW)).thenReturn(Optional.of(mixed));
        when(mockService.itemRunIn(CHALLENGER, NOW)).thenReturn(Optional.of(mixed));
        when(mockService.profile(mixed)).thenReturn(challengerOnly);

        EventList.Entry v272 = EventList.find(1, 2);
        assertFalse(hasWorld(v272, BERA));
        assertTrue(hasWorld(v272, CHALLENGER));

        try (var svc = mockStatic(BurningEventService.class)) {
            svc.when(BurningEventService::get).thenReturn(mockService);

            assertTrue(RunEntries.SERVER.holding(BERA, Track.ITEM_BURNING_PLUS, NOW).isEmpty());
            assertTrue(RunEntries.SERVER.holding(CHALLENGER, Track.ITEM_BURNING_PLUS, NOW).isPresent());

            EventList.Entry beraEntry = RunEntries.overlay(RunEntries.SERVER, chr(BERA), v272, NOW);
            assertSame(v272, beraEntry);
            assertFalse(hasWorld(beraEntry, BERA));

            EventList.Entry chalEntry = RunEntries.overlay(RunEntries.SERVER, chr(CHALLENGER), v272, NOW);
            assertNotSame(v272, chalEntry);
            assertTrue(hasWorld(chalEntry, CHALLENGER));
            assertTrue(chalEntry.eligibility().contains("Challenger World"));
        }
    }

    @Test
    public void mixedItemRunWithAnyScopeIncludesBeraAndRewritesEligibility() {
        BurningEventRun mixed = run(Set.of(BERA, CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), START, END, END);
        BurningEventData shipped = BurningEventData.load();
        BurningEventData anyScope = shipped.with(RunOverrides.of(
                Map.of(EventSettings.WORLD_SCOPE, "ANY", "item.min_level", "150"), Map.of(), null));
        BurningEventData noQuest = shipped.with(RunOverrides.of(
                Map.of(EventSettings.WORLD_SCOPE, "ANY", "item.min_level", "101", "item.prerequisite_quest", "0"),
                Map.of(), null));

        BurningEventService mockService = mock(BurningEventService.class);
        when(mockService.itemRunIn(BERA, NOW)).thenReturn(Optional.of(mixed));
        when(mockService.profile(mixed)).thenReturn(anyScope);

        EventList.Entry v272 = EventList.find(1, 2);
        try (var svc = mockStatic(BurningEventService.class)) {
            svc.when(BurningEventService::get).thenReturn(mockService);

            assertTrue(RunEntries.SERVER.holding(BERA, Track.ITEM_BURNING_PLUS, NOW).isPresent());
            EventList.Entry beraEntry = RunEntries.overlay(RunEntries.SERVER, chr(BERA), v272, NOW);
            assertTrue(hasWorld(beraEntry, BERA));
            assertFalse("eligibility must drop Challenger World: " + beraEntry.eligibility(),
                    beraEntry.eligibility().contains("Challenger World"));
            assertTrue(beraEntry.eligibility().contains("Lv. 150+"));
            assertTrue(beraEntry.eligibility().contains("A Greater Power"));

            when(mockService.profile(mixed)).thenReturn(noQuest);
            EventList.Entry noQuestEntry = RunEntries.overlay(RunEntries.SERVER, chr(BERA), v272, NOW);
            assertFalse(noQuestEntry.eligibility().contains("Challenger World"));
            assertFalse(noQuestEntry.eligibility().contains("A Greater Power"));
            assertTrue(noQuestEntry.eligibility().contains("Lv. 101+"));
        }
    }

    @Test
    public void challengerPassWorldScopeFiltersNonChallengerWorldsUnlessAny() {
        BurningEventRun mixed = run(Set.of(BERA, CHALLENGER), Set.of(Track.CHALLENGER_PASS), START, END, END);
        BurningEventData shipped = BurningEventData.load();
        BurningEventData anyScope = shipped.with(RunOverrides.of(
                Map.of("challenger.world_scope", "ANY"), Map.of(), null));

        BurningEventService mockService = mock(BurningEventService.class);
        when(mockService.openIn(BERA, Track.CHALLENGER_PASS, NOW)).thenReturn(Optional.of(mixed));
        when(mockService.openIn(CHALLENGER, Track.CHALLENGER_PASS, NOW)).thenReturn(Optional.of(mixed));
        when(mockService.profile(mixed)).thenReturn(shipped);

        EventList.Entry passEntry = EventList.find(1, 1);
        assertNotNull(passEntry);
        assertFalse(hasWorld(passEntry, BERA));

        try (var svc = mockStatic(BurningEventService.class)) {
            svc.when(BurningEventService::get).thenReturn(mockService);

            assertTrue(RunEntries.SERVER.holding(BERA, Track.CHALLENGER_PASS, NOW).isEmpty());
            assertTrue(RunEntries.SERVER.holding(CHALLENGER, Track.CHALLENGER_PASS, NOW).isPresent());
            assertSame(passEntry, RunEntries.overlay(RunEntries.SERVER, chr(BERA), passEntry, NOW));

            when(mockService.profile(mixed)).thenReturn(anyScope);
            assertTrue(RunEntries.SERVER.holding(BERA, Track.CHALLENGER_PASS, NOW).isPresent());
            EventList.Entry overlaid = RunEntries.overlay(RunEntries.SERVER, chr(BERA), passEntry, NOW);
            assertTrue(hasWorld(overlaid, BERA));
        }
    }

    @Test
    public void claimOnlyOverlayUsesClaimDeadlineAsVisibleEndAndMentionsBothDatesInPeriod() {
        ResetClock.useForTest(ZoneOffset.ofHours(-8), Clock.systemUTC());
        BurningEventRun runWithClaim = run(Set.of(BERA), Set.of(Track.HYPER_MAX), START, END, CLAIM);
        RunEntries.Runs runs = new RunEntries.Runs() {
            @Override
            public Optional<BurningEventRun> holding(int worldId, Track track, Instant at) {
                return track == Track.HYPER_MAX && worldId == BERA ? Optional.of(runWithClaim) : Optional.empty();
            }

            @Override
            public boolean eightStages(BurningEventRun r) {
                return false;
            }
        };

        EventList.Entry shown = RunEntries.overlay(runs, chr(BERA), EventList.find(2, 1), CLAIM_ONLY_NOW);
        assertEquals("202701221559", shown.end());
        assertTrue(shown.period(), shown.period().contains("01/15/2027 (Fri) 11:59 PM UTC"));
        assertTrue(shown.period(), shown.period().contains("01/22/2027 (Fri) 11:59 PM UTC"));
        assertTrue(shown.period(), shown.period().contains("[Claim Period]"));
    }

    @Test
    public void dynamicInjectionEncodesEntryAndRoutesClicksBeforeV272Lookup() {
        assertNull("2/90 must not exist in event-list-272.tsv", EventList.find(2, 90));
        EventList.Entry template = EventList.find(2, 1);
        String uniqueTitle = "Injected Test Pass";
        EventList.Entry injectedEntry = new EventList.Entry(2, 90, uniqueTitle, "Dynamic description",
                "All characters", "Until 01/15/2027 (Fri) 11:59 PM UTC", "202611111400", "202701152359",
                "202611111400", "", new EventList.Action(EventList.ActionKind.NONE, ""),
                new EventList.Action(EventList.ActionKind.NONE, ""), template.coverFlags(), 0,
                template.icon(), template.background(), "", 0, new int[0], new int[0], new int[0],
                template.shownIf(), template.states(), template.alertIf(), new int[0], template.endFlags(), 0,
                new EventList.Click(EventList.ClickKind.NONE, 0));

        AtomicBoolean clicked = new AtomicBoolean();
        RunEntries.Injector injector = new RunEntries.Injector() {
            @Override
            public List<EventList.Entry> entries(RunEntries.Runs runs, Char chr, int category, Instant now) {
                return category == 2 ? List.of(injectedEntry) : List.of();
            }

            @Override
            public boolean onClick(RunEntries.Runs runs, Char chr, int category, int id, boolean participate,
                                   Instant now) {
                if (category == 2 && id == 90 && participate) {
                    clicked.set(true);
                    return true;
                }
                return false;
            }
        };
        registered.add(injector);
        RunEntries.registerInjector(injector);

        Char player = chr(BERA);
        OutPacket out = new OutPacket();
        EventList.encodeGroups(out, null, e -> e, cat -> RunEntries.injected(player, cat, NOW));
        String encoded = new String(out.getData(), StandardCharsets.ISO_8859_1);
        assertTrue("Encoded groups must include injected title", encoded.contains(uniqueTitle));

        try (var winter = mockStatic(WinterCountdown.class)) {
            winter.when(() -> WinterCountdown.listEntry(any())).thenReturn(EventList.find(3, 7));
            OutPacket packet = EventListPacket.list(player, null, List.of());
            String packetText = new String(packet.getData(), StandardCharsets.ISO_8859_1);
            assertTrue("EventListPacket.list(chr, ...) must include injected entry", packetText.contains(uniqueTitle));
        }

        EventListClicks.onEntry(player, 2, 90, true);
        assertTrue("Click on injected entry 2/90 must reach RunEntries.onClick", clicked.get());
    }

    @Test
    public void injectingIntoHiddenGroupCategory5MarksGroupShown() {
        EventList.Group cat5 = EventList.groups().stream().filter(g -> g.category() == 5).findFirst().orElseThrow();
        assertFalse("event-list-groups-272.tsv ships category 5 with shown=false", cat5.shown());

        EventList.Entry template = EventList.find(5, 0);
        EventList.Entry dynamicPass = new EventList.Entry(5, 90, "Dynamic Pass", "Desc", "All", "Until end",
                "202611111400", "202701152359", "202611111400", "",
                new EventList.Action(EventList.ActionKind.SCRIPT, "dynamicPass"),
                new EventList.Action(EventList.ActionKind.SCRIPT, "dynamicPass"),
                template.coverFlags(), 140080, template.icon(), template.background(), "", 1,
                new int[0], new int[0], new int[]{BERA}, template.shownIf(), template.states(),
                template.alertIf(), new int[0], template.endFlags(), 0,
                new EventList.Click(EventList.ClickKind.UI, 140080));

        OutPacket withoutExtra = new OutPacket();
        EventList.encodeGroups(withoutExtra, null, e -> e, cat -> List.of());
        OutPacket withExtra = new OutPacket();
        EventList.encodeGroups(withExtra, null, e -> e, cat -> cat == 5 ? List.of(dynamicPass) : List.of());

        String marker = "Event Pass" + new String(new byte[]{0, 0}, StandardCharsets.ISO_8859_1);
        String plainBytes = new String(withoutExtra.getData(), StandardCharsets.ISO_8859_1);
        String extraBytes = new String(withExtra.getData(), StandardCharsets.ISO_8859_1);
        int plainIdx = plainBytes.indexOf(marker);
        int extraIdx = extraBytes.indexOf(marker);
        assertTrue(plainIdx > 0);
        assertTrue(extraIdx > 0);
        assertEquals(0, plainBytes.charAt(plainIdx + marker.length()));
        assertEquals(1, extraBytes.charAt(extraIdx + marker.length()));
    }
}
