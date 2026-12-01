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
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.python.util.PythonInterpreter;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
        var eight = RunEntries.overlay(runs(run, true), chr(WORLD, 0), entry, NOW);
        var eleven = RunEntries.overlay(runs(run, false), chr(WORLD, 0), entry, NOW);
        assertEquals(ItemBurningWindow.UI, eight.ui());
        assertEquals(entry.ui(), eleven.ui());

        assertArrayEquals(entry.shownIf(), eleven.shownIf());
        assertArrayEquals(entry.states(), eleven.states());
        assertArrayEquals(entry.alertIf(), eleven.alertIf());

        assertArrayEquals(EventListConditions.encode(
                "{\"expr\":[0,[[17,\"!=\",100],[1,[[4,102705,\"==\",\"start\",0,\"1\"],[33,[[53,[3,\"1\"]],[59,11,\"start\",1]]]]]]]}"),
                eight.shownIf());
        assertArrayEquals(EventListConditions.encode("{\"expr\":[4,102705,\"==\",\"start\",1,\"0\"]}"),
                eight.states()[0]);
        assertArrayEquals(EventListConditions.encode("{\"expr\":[4,102705,\"==\",\"start\",1,\"1\"]}"),
                eight.states()[1]);
        assertArrayEquals(EventListConditions.encode("{\"sets\":[[[2,102705,\"same\",\"r7\",\"1\"]]]}"),
                eight.states()[2]);
        assertArrayEquals(EventListConditions.encode("{\"expr\":[1,["
                + "[0,[[4,102705,\"==\",\"step\",0,\"0\"],[2,102707,2,\"\",4,0],[2,102715,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"1\"],[2,102708,2,\"\",4,0],[2,102716,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"2\"],[2,102709,2,\"\",4,0],[2,102717,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"3\"],[2,102710,2,\"\",4,0],[2,102718,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"4\"],[2,102711,2,\"\",4,0],[2,102719,2,\"\",4,0],[2,102790,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"5\"],[2,102712,2,\"\",4,0],[2,102720,2,\"\",4,0],[2,102791,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"6\"],[2,102713,2,\"\",4,0],[2,102721,2,\"\",4,0],[2,102792,2,\"\",4,0]]],"
                + "[0,[[4,102705,\"==\",\"step\",0,\"7\"],[4,102705,\"!=\",\"r7\",1,\"1\"],[2,102714,2,\"\",4,0],[2,102722,2,\"\",4,0],[2,102793,2,\"\",4,0]]]"
                + "]]}"), eight.alertIf());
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
    public void anEightStageRunOpensTheItemBurningWindowOrStartsJoinScript() {
        Char chr = chr(WORLD, 0);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);
        var ibp = runs(run(Track.ITEM_BURNING_PLUS, START, END, null), true);
        try (var window = mockStatic(ItemBurningWindow.class)) {
            window.when(() -> ItemBurningWindow.open(chr)).thenReturn(true);
            assertTrue(RunEntries.onClick(ibp, chr, 1, 2, false, NOW));
            window.verify(() -> ItemBurningWindow.open(chr));
            verify(sm, never()).startScript(anyInt(), any(), any());
        }
        try (var window = mockStatic(ItemBurningWindow.class)) {
            window.when(() -> ItemBurningWindow.open(chr)).thenReturn(false);
            assertTrue(RunEntries.onClick(ibp, chr, 1, 2, true, NOW));
            verify(sm).startScript(RunEntries.MAPLE_ADMINISTRATOR, RunEntries.ITEM_BURNING_JOIN_SCRIPT, ScriptType.Npc);
            verify(chr, never()).chatMessage(eq(ChatType.Notice2), any());
        }
    }

    private static List<String> runJoinScript(boolean hasWindow, boolean canJoin, String refusal, String joinResult,
                                              boolean answerYes) {
        List<String> sent = new ArrayList<>();
        try (var py = new PythonInterpreter()) {
            py.execfile("src/test/resources/flows/script_stand_in.py");
            py.exec(String.join("\n",
                    "class JoinStandIn(StandIn):",
                    "    def __init__(self, out, player, has_window, can_join, refusal, join_result):",
                    "        StandIn.__init__(self, out, player, {}, {}, set())",
                    "        self._has_window = has_window",
                    "        self._can_join = can_join",
                    "        self._refusal = refusal",
                    "        self._join_result = join_result",
                    "    def hasItemBurningWindow(self):",
                    "        return self._has_window",
                    "    def openItemBurningWindow(self):",
                    "        self.line('open_window')",
                    "    def canJoinItemBurning(self):",
                    "        return self._can_join",
                    "    def itemBurningJoinRefusal(self):",
                    "        return self._refusal",
                    "    def joinItemBurning(self):",
                    "        self.line('join')",
                    "        return self._join_result",
                    "def run_join(out, player, has_window, can_join, refusal, join_result, yes):",
                    "    sm = JoinStandIn(out, player, has_window, can_join, refusal, join_result)",
                    "    sm.answers = [('yesno', ['>yes' if yes else '>no'], yes)]",
                    "    try:",
                    "        execfile('scripts/npc/itemBurningJoin.py', {'sm': sm, 'chr': player})",
                    "    except StopScript:",
                    "        pass"));
            py.set("out", sent);
            py.set("player", mock(Char.class));
            py.set("has_window", hasWindow);
            py.set("can_join", canJoin);
            py.set("refusal", refusal);
            py.set("join_result", joinResult);
            py.set("yes", answerYes);
            py.exec("run_join(out, player, has_window, can_join, refusal, join_result, yes)");
        }
        return sent;
    }

    @Test
    public void itemBurningJoinScriptHandlesJoinRefusalAndWindow() {
        List<String> joined = runJoinScript(false, true, "", "", true);
        assertTrue("expected join call: " + joined, joined.contains("join"));
        assertTrue("expected box prompt: " + joined,
                joined.stream().anyMatch(l -> l.contains("Item Burning Box")));

        List<String> refused = runJoinScript(false, false, "Item Burning Plus is for characters made during the event.",
                "", true);
        assertFalse("must not join when ineligible: " + refused, refused.contains("join"));
        assertTrue("expected refusal text: " + refused,
                refused.stream().anyMatch(l -> l.contains("characters made during the event")));

        List<String> active = runJoinScript(true, false, "", "", true);
        assertTrue("expected window open: " + active, active.contains("open_window"));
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
