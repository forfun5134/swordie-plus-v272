package net.swordie.ms.world.events;

import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurnAllowance;
import net.swordie.ms.client.character.BurnType;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.BurningTestClock;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A run against v272's world switches, on the disposable database: while a run holds a track in a world and is
 * ACTIVE it alone decides that burn there; one character never has two burns; a run's end stops its burn without
 * charging an allowance. Every row this test makes uses ids from 2_000_004_000 up.
 */
public class RunBurnsTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId WORLD = WorldId.Bera;
    private static final int FIRST_ID = 2_000_004_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int HERO = 112;
    private static final String SCOPES = "burning-event:%";
    private static final String BURNING_OFF = "Burning characters are turned off on this server.";

    private Instant now;
    private Instant start;
    private Instant end;
    private int nextId = FIRST_ID + 100;
    private Supplier<Instant> realClock;
    private Runnable realAllowance;

    @Before
    public void setUp() throws Exception {
        realClock = BurningTestClock.use(Instant::now);
        realAllowance = BurningTestClock.memoryAllowance();
        clear();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + WORLD.getVal());
        db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) VALUES ("
                + WORLD.getVal() + ", 'W" + WORLD.getVal() + "', 'interactive', 1, TRUE)");
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.BURNING, true));
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        start = now.minus(Duration.ofHours(1));
        end = now.plus(Duration.ofDays(14));
        BurningEventService.get().reconcile(now);
    }

    @After
    public void tearDown() throws Exception {
        try {
            if (realAllowance != null) {
                realAllowance.run();
            }
            if (realClock != null) {
                BurningTestClock.use(realClock);
            }
            FeatureOverrides.clear();
            clear();
        } finally {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + WORLD.getVal());
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, LAST_ID);
    }

    /** Hyper Burning MAX and Burning Beyond in the world, open now; the server's own service reads it after. */
    private BurningEventRun startRun() throws Exception {
        BurningEventRun run = new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED)
                .schedule(RunDraft.of("Burning", Set.of(WORLD.getVal()), Set.of(Track.HYPER_MAX, Track.BEYOND), start,
                        end, BurningEventData.PROFILE_ID), start.minusSeconds(60));
        BurningEventService.get().reconcile(now);
        return run;
    }

    /** A stored character of its own login, made long before the run, as its login would load it. */
    private Char character(int level) throws Exception {
        int id = nextId++;
        long created = start.minus(Duration.ofDays(90)).toEpochMilli();
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + id + "," + WORLD.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + id + ","
                        + id + "," + id + "," + created + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = WorldTestUtil.player(new World(WORLD, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal));
        chr.setId(id);
        chr.setUserId(id);
        Account acc = new Account(id, WORLD.getVal());
        acc.setUnion(new Union());
        chr.setAccount(acc);
        acc.getCharacters().add(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setId(id);
        cs.setLevel(level);
        cs.setJob(HERO);
        cs.setName("Run" + id);
        return chr;
    }

    private static int hyperLeft(Char chr) {
        return BurnAllowance.left(chr.getAccount(), BurnType.HYPER, ServerFeatures.forWorld(WORLD.getVal()));
    }

    private long enrollments() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE);
    }

    private static void at(Instant instant) {
        BurningTestClock.use(() -> instant);
    }

    private long phaseRecordedAt(long runId) throws Exception {
        return db.scalar("SELECT phase_recorded_at_ms FROM " + BurningEventStore.RUNS_TABLE + " WHERE id = " + runId);
    }

    @Test
    public void worldSwitchOffStillEnrollsWhileRunGoverns() throws Exception {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.BURNING, false));
        startRun();
        Char chr = character(220);
        int left = hyperLeft(chr);

        assertNull(BurningModule.getBlocker(chr, BurningModule.TYPE_HYPER_MAX));
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));

        assertEquals("a run's burn spends no allowance", left, hyperLeft(chr));
        assertEquals(1, enrollments());
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_HYPER_MAX, cs.getBurningType());
        assertEquals(220, cs.getBurningStartLevel());
        assertTrue(BurningModule.isRunBurn(chr));
        assertEquals(4, BurningModule.getExtraLevels(chr, 221));
        assertNotNull("one designation per login and run", BurningModule.getBlocker(chr, BurningModule.TYPE_HYPER_MAX));
        assertTrue(RunBurns.governing(chr, Track.HYPER_MAX, now).isPresent());
    }

    @Test
    public void worldSwitchBurnIsNotEnrolled() throws Exception {
        Char chr = character(210);
        Char young = character(20);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertNull("a v272 world-switch burn, before any run", BurningModule.startBurning(chr,
                BurningModule.TYPE_HYPER_MAX));
        assertNull("a new character's, from level 10", BurningModule.startBurning(young, BurningModule.TYPE_HYPER_MAX));
        int startLevel = cs.getBurningStartLevel();
        int left = hyperLeft(chr);
        int before = BurningModule.getExtraLevels(young, 50);
        int beforeHere = BurningModule.getExtraLevels(chr, 211);
        assertFalse(BurningModule.isRunBurn(chr));

        startRun();
        EventContext ctx = RunBurns.governing(chr, Track.HYPER_MAX, now).orElseThrow();
        BurningEventEnrollment.Answer answer = BurningEventEnrollment.join(chr, ctx);

        assertEquals(ActionResult.INELIGIBLE, answer.result());
        assertEquals("This character is burning already: one burn at a time.", answer.reason());
        assertNotNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        assertNotNull(BurningModule.getBlocker(chr, BurningModule.TYPE_HYPER_MAX));
        assertNotNull(BurningModule.startBurning(young, BurningModule.TYPE_HYPER_MAX));
        assertEquals(0, enrollments());
        assertEquals("the run adds nothing on top", 4, before);
        assertEquals(before, BurningModule.getExtraLevels(young, 50));
        assertEquals(4, beforeHere);
        assertEquals(beforeHere, BurningModule.getExtraLevels(chr, 211));
        assertFalse(BurningModule.isRunBurn(young));
        assertEquals(BurningModule.TYPE_HYPER_MAX, cs.getBurningType());
        assertEquals(startLevel, cs.getBurningStartLevel());
        assertFalse(cs.isBurningEnded());
        assertFalse(BurningModule.isRunBurn(chr));
        assertEquals(left, hyperLeft(chr));
    }

    @Test
    public void runEndStopsTheRunBurn() throws Exception {
        BurningEventRun run = startRun();
        Char chr = character(220);
        Char offline = character(230);
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        assertNull(BurningModule.startBurning(offline, BurningModule.TYPE_HYPER_MAX));
        int left = hyperLeft(chr);
        int offlineLeft = hyperLeft(offline);
        assertEquals(4, BurningModule.getExtraLevels(chr, 221));

        Instant after = end.plusSeconds(1);
        at(after);

        assertEquals("the run part adds nothing once the run has ended", 0, BurningModule.getExtraLevels(chr, 221));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_NONE, cs.getBurningType());
        assertFalse(cs.isBurningEnded());
        assertFalse(BurningModule.isRunBurn(chr));
        assertEquals("nothing charged for the run part", left, hyperLeft(chr));

        // a character away across the end: its login check stops the burn
        BurningModule.syncRunBurn(offline);
        assertEquals(BurningModule.TYPE_NONE, offline.getAvatarData().getCharacterStat().getBurningType());
        assertFalse(BurningModule.isRunBurn(offline));
        assertEquals(offlineLeft, hyperLeft(offline));

        // the world's switch governs again: a burn of its own, which spends one allowance
        assertNull(BurningModule.getBlocker(chr, BurningModule.TYPE_HYPER_MAX));
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        assertEquals(left - 1, hyperLeft(chr));
        assertFalse(BurningModule.isRunBurn(chr));
        assertEquals(4, BurningModule.getExtraLevels(chr, 221));

        // a restart across the end minute moves the recorded phase once
        BurningEventService.get().reconcile(end.minus(Duration.ofMinutes(1)));
        assertEquals(RunPhase.ACTIVE, BurningEventService.get().run(run.id()).orElseThrow().recordedPhase());
        Instant past = end.plus(Duration.ofMinutes(1));
        BurningEventService.get().reconcile(past);
        RunPhase ended = BurningEventService.get().run(run.id()).orElseThrow().recordedPhase();
        assertNotEquals(RunPhase.ACTIVE, ended);
        assertEquals(past.toEpochMilli(), phaseRecordedAt(run.id()));
        new BurningEventService(BurningEventService.get().profile()).reconcile(past.plus(Duration.ofMinutes(1)));
        assertEquals(ended, BurningEventService.get().run(run.id()).orElseThrow().recordedPhase());
        assertEquals("only one phase change", past.toEpochMilli(), phaseRecordedAt(run.id()));
    }

    @Test
    public void aRunHyperBurnAtItsCapMovesOnToTheRunsBeyondAsItsOneBurn() throws Exception {
        startRun();
        Char chr = character(250);
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        assertNotNull("Beyond starts at 260", BurningModule.getBlocker(chr, BurningModule.TYPE_BEYOND));
        chr.getAvatarData().getCharacterStat().setLevel(260);
        assertEquals("no Hyper bonus past its cap", 0, BurningModule.getExtraLevels(chr, 261));

        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_BEYOND));

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_BEYOND, cs.getBurningType());
        assertEquals(260, cs.getBurningStartLevel());
        assertTrue(BurningModule.isRunBurn(chr));
        assertEquals(1, BurningModule.getExtraLevels(chr, 261));
        assertEquals(2, enrollments());
    }

    @Test
    public void aDesignationWhoseBurnNeverReachedTheStatsIsWrittenAgain() throws Exception {
        startRun();
        Char chr = character(220);
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        // the commit happened, the save didn't: the next login loads stats without the burn
        Char reloaded = character(220);
        reloaded.setId(chr.getId());
        reloaded.setUserId(chr.getUserId());
        reloaded.getAvatarData().getCharacterStat().setId(chr.getId());

        BurningModule.syncRunBurn(reloaded);

        CharacterStat cs = reloaded.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_HYPER_MAX, cs.getBurningType());
        assertEquals(220, cs.getBurningStartLevel());
        assertTrue(BurningModule.isRunBurn(reloaded));
        assertEquals(1, enrollments());
    }

    @Test
    public void aRunBurnNeverCountsAsAnAllowanceUsed() throws Exception {
        startRun();
        Char chr = character(220);
        int free = ServerFeatures.forWorld(WORLD.getVal()).getInt(Feature.BURNING_FREE_HYPER);

        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));

        assertTrue(BurningModule.isRunBurn(chr));
        assertEquals("the account's first count leaves the run's burn out", free, hyperLeft(chr));
    }

    @Test
    public void anAdminEndStopsTheRunBurnOfOnlineCharactersAtOnce() throws Exception {
        BurningEventRun run = startRun();
        Char chr = character(220);
        assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        int left = hyperLeft(chr);
        World online = mock(World.class);
        when(online.getChars()).thenReturn(List.of(chr));
        Server.getInstance().getWorlds().add(online);
        try {
            BurningEventService service = BurningEventService.get();
            service.end(run.id(), service.run(run.id()).orElseThrow().revision(), Instant.now(), "admin");
        } finally {
            Server.getInstance().getWorlds().remove(online);
        }

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals("no level up or login needed", BurningModule.TYPE_NONE, cs.getBurningType());
        assertFalse(BurningModule.isRunBurn(chr));
        assertEquals(left, hyperLeft(chr));
    }

    @Test
    public void noRunMeansV272Behaviour() throws Exception {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.BURNING, false));
        Char chr = character(220);

        assertTrue(RunBurns.governing(chr, Track.HYPER_MAX, now).isEmpty());
        assertEquals(BURNING_OFF, BurningModule.getBlocker(chr, BurningModule.TYPE_HYPER_MAX));
        assertEquals(BURNING_OFF, BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        assertEquals(BurningModule.TYPE_NONE, chr.getAvatarData().getCharacterStat().getBurningType());
        assertEquals(0, enrollments());
    }
}
