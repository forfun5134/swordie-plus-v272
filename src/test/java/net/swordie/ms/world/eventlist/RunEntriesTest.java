package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The Event List rows a run drives: its dates while it is open in the character's world, v272's rows otherwise. */
public class RunEntriesTest {

    private static final int WORLD = 1;
    private static final int AURORA = 17;
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2027-01-15T23:59:00Z");
    private static final Instant NOW = Instant.parse("2026-11-21T12:00:00Z");

    private static BurningEventRun run(Track track, Instant start, Instant end, Instant cancelled) {
        return run(track, start, end, end, cancelled);
    }

    private static BurningEventRun run(Track track, Instant start, Instant end, Instant claimDeadline,
                                       Instant cancelled) {
        var draft = new RunDraft("Test", Set.of(WORLD, AURORA), Set.of(track), start, end, claimDeadline,
                claimDeadline, "p");
        return new BurningEventRun(1, draft, null, cancelled, RunPhase.SCHEDULED, 1, "t", START);
    }

    private static RunEntries.Runs runs(BurningEventRun run, boolean eight) {
        return new RunEntries.Runs() {
            @Override
            public Optional<BurningEventRun> holding(int worldId, Track track, Instant at) {
                return Optional.ofNullable(run).filter(r -> r.includes(worldId) && r.offers(track));
            }

            @Override
            public boolean eightStages(BurningEventRun r) {
                return eight;
            }
        };
    }

    private static Char chr(int world, int burningType) {
        Char chr = mock(Char.class);
        Account account = mock(Account.class);
        AvatarData avatar = mock(AvatarData.class);
        CharacterStat stat = mock(CharacterStat.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getWorldId()).thenReturn(world);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(avatar.getCharacterStat()).thenReturn(stat);
        when(stat.getBurningType()).thenReturn(burningType);
        return chr;
    }

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void runDatesAreOnTheClientsClockInTheResetZone() {
        ResetClock.useForTest(ZoneOffset.ofHours(-8), Clock.systemUTC());
        var shown = RunEntries.overlay(runs(run(Track.HYPER_MAX, Instant.parse("2026-11-22T10:35:00Z"), END, null), false),
                chr(WORLD, 0), EventList.find(2, 1), Instant.parse("2026-11-22T12:00:00Z"));
        assertEquals("202611220235", shown.start());
        assertEquals("202701151559", shown.end());
        assertEquals("Until 01/15/2027 (Fri) 11:59 PM UTC", shown.period());
    }

    @Test
    public void runDatesReplaceStaticDates() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        var entry = EventList.find(2, 1);
        var shown = RunEntries.overlay(runs(run(Track.HYPER_MAX, START, END, null), false), chr(WORLD, 0), entry, NOW);
        assertEquals("202611111400", shown.start());
        assertEquals("202701152359", shown.end());
        assertEquals("Until 01/15/2027 (Fri) 11:59 PM UTC", shown.period());
        assertEquals(entry.title(), shown.title());
        assertEquals(entry.click(), shown.click());
    }

    @Test
    public void noRunKeepsV272Entry() {
        var entry = EventList.find(2, 1);
        assertSame(entry, RunEntries.overlay(runs(null, false), chr(WORLD, 0), entry, NOW));
    }

    @Test
    public void endedRunShowsV272Entry() {
        var entry = EventList.find(2, 1);
        var ended = run(Track.HYPER_MAX, START, END, END.plusSeconds(86400), null);
        assertSame(entry, RunEntries.overlay(runs(ended, false), chr(WORLD, 0), entry, END.plus(Duration.ofDays(30))));
        var cancelled = run(Track.HYPER_MAX, START, END, END.plusSeconds(86400), NOW);
        assertSame(entry, RunEntries.overlay(runs(cancelled, false), chr(WORLD, 0), entry, NOW));
    }

    @Test
    public void anActiveOrClaimOnlyRunShowsItsDates() {
        var entry = EventList.find(2, 1);
        var run = run(Track.HYPER_MAX, START, END, END.plusSeconds(86400), null);
        assertNotSame(entry, RunEntries.overlay(runs(run, false), chr(WORLD, 0), entry, NOW));
        assertNotSame(entry, RunEntries.overlay(runs(run, false), chr(WORLD, 0), entry, END.plusSeconds(3600)));
    }

    @Test
    public void eightStageRowCarriesTheEightStageWindowAndElevenKeepsV272s() {
        var entry = EventList.find(1, 2);
        var run = run(Track.ITEM_BURNING_PLUS, START, END, null);
        assertEquals(ItemBurningWindow.UI, RunEntries.overlay(runs(run, true), chr(WORLD, 0), entry, NOW).ui());
        assertEquals(entry.ui(), RunEntries.overlay(runs(run, false), chr(WORLD, 0), entry, NOW).ui());
    }

    @Test
    public void refreshAsksOnlyTheListedWorldsCharactersForTheListAgain() {
        Char inWorld = chr(WORLD, 0);
        Char elsewhere = chr(2, 0);
        RunEntries.refresh(Set.of(WORLD), List.of(inWorld, elsewhere));
        verify(inWorld).write(any(OutPacket.class));
        verify(elsewhere, never()).write(any(OutPacket.class));
    }

    @Test
    public void aWinterSettingChangeRefreshesThatWorld() {
        var service = mock(WorldFeatureService.class);
        var listener = ArgumentCaptor.forClass(WorldFeatureService.Listener.class);
        Char inWorld = chr(WORLD, 0);
        Char elsewhere = chr(2, 0);
        RunEntries.watchWinter(service, () -> List.of(inWorld, elsewhere));
        verify(service).addListener(listener.capture());
        listener.getValue().changed(WORLD, Set.of(Feature.WINTER_START));
        verify(inWorld, times(1)).write(any(OutPacket.class));
        listener.getValue().changed(WORLD, Set.of(Feature.BURNING));
        verify(inWorld, times(1)).write(any(OutPacket.class));
        verify(elsewhere, never()).write(any(OutPacket.class));
    }

    @Test
    public void aScheduledRunLeavesV272sEntry() {
        var entry = EventList.find(2, 1);
        var later = run(Track.HYPER_MAX, NOW.plusSeconds(3600), END, null);
        assertSame(entry, RunEntries.overlay(runs(later, false), chr(WORLD, 0), entry, NOW));
    }

    @Test
    public void aRunInAnotherWorldLeavesTheEntry() {
        var entry = EventList.find(2, 1);
        assertSame(entry, RunEntries.overlay(runs(run(Track.HYPER_MAX, START, END, null), false), chr(2, 0), entry, NOW));
    }

    @Test
    public void theRowsListedByWorldGainTheCharactersWorld() {
        var beyond = EventList.find(2, 0);
        assertFalse(Arrays.stream(beyond.worlds()).anyMatch(w -> w == AURORA));
        var shown = RunEntries.overlay(runs(run(Track.BEYOND, START, END, null), false), chr(AURORA, 0), beyond, NOW);
        assertTrue(Arrays.stream(shown.worlds()).anyMatch(w -> w == AURORA));
        assertEquals(beyond.worlds().length + 1, shown.worlds().length);
    }

    @Test
    public void winterRowUsesWorldDates() {
        var entry = EventList.find(3, 7);
        var world = new EventList.Entry(entry.category(), entry.id(), entry.title(), entry.description(),
                entry.eligibility(), "Until 12/31/2026 (Thu) 11:59 PM", "202612010000", "202612312359",
                "202612010000", entry.season(), entry.action(), entry.openAction(), entry.coverFlags(), entry.ui(),
                entry.icon(), entry.background(), entry.tag(), entry.minLevel(), entry.jobs(), entry.ranks(),
                entry.worlds(), entry.shownIf(), entry.states(), entry.alertIf(), entry.rewards(), entry.endFlags(),
                entry.stateMode(), entry.click());
        Char aurora = chr(AURORA, 0);
        Char off = chr(WORLD, 0);
        try (var winter = mockStatic(WinterCountdown.class)) {
            winter.when(() -> WinterCountdown.listEntry(aurora)).thenReturn(world);
            winter.when(() -> WinterCountdown.listEntry(off)).thenReturn(null);
            var shown = RunEntries.overlay(runs(null, false), aurora, entry, NOW);
            assertEquals("202612010000", shown.start());
            assertEquals("202612312359", shown.end());
            assertTrue(Arrays.stream(shown.worlds()).anyMatch(w -> w == AURORA));
            assertNull(RunEntries.overlay(runs(null, false), off, entry, NOW));
        }
    }

    @Test
    public void anEightStageRunOpensTheItemBurningWindow() {
        Char chr = chr(WORLD, 0);
        var ibp = runs(run(Track.ITEM_BURNING_PLUS, START, END, null), true);
        try (var window = mockStatic(ItemBurningWindow.class)) {
            window.when(() -> ItemBurningWindow.open(chr)).thenReturn(true);
            assertTrue(RunEntries.onClick(ibp, chr, 1, 2, false, NOW));
            window.verify(() -> ItemBurningWindow.open(chr));
        }
        try (var window = mockStatic(ItemBurningWindow.class)) {
            window.when(() -> ItemBurningWindow.open(chr)).thenReturn(false);
            assertTrue(RunEntries.onClick(ibp, chr, 1, 2, false, NOW));
            verify(chr).chatMessage(ChatType.Notice2, RunEntries.ITEM_BURNING_JOIN);
        }
    }

    @Test
    public void anElevenStageRunKeepsV272sClick() {
        Char chr = chr(WORLD, 0);
        try (var window = mockStatic(ItemBurningWindow.class)) {
            assertFalse(RunEntries.onClick(runs(run(Track.ITEM_BURNING_PLUS, START, END, null), false), chr, 1, 2,
                    false, NOW));
            window.verify(() -> ItemBurningWindow.open(any()), never());
        }
    }

    @Test
    public void participateJoinsTheRunsBurnOnlyForACharacterNotBurning() {
        var hyper = runs(run(Track.HYPER_MAX, START, END, null), false);
        Char fresh = chr(WORLD, BurningModule.TYPE_NONE);
        try (var burning = mockStatic(BurningModule.class)) {
            burning.when(() -> BurningModule.startBurning(eq(fresh), anyInt())).thenReturn(null);
            assertTrue(RunEntries.onClick(hyper, fresh, 2, 1, true, NOW));
            burning.verify(() -> BurningModule.startBurning(fresh, BurningModule.TYPE_HYPER_MAX));
            assertFalse(RunEntries.onClick(hyper, fresh, 2, 1, false, NOW));
        }
        Char burningNow = chr(WORLD, BurningModule.TYPE_HYPER_MAX);
        try (var burning = mockStatic(BurningModule.class)) {
            assertFalse(RunEntries.onClick(hyper, burningNow, 2, 1, true, NOW));
            burning.verify(() -> BurningModule.startBurning(any(), anyInt()), never());
        }
    }
}
