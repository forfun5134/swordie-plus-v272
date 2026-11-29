package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunWorlds;
import net.swordie.ms.world.events.SettingChange;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.*;

/**
 * A run's Hyper and Beyond extras: while a run holds the burn, the run's switches decide the passive skills, Hyper Blink,
 * the level gifts, the existing-character window, the start greeting and the step records, and the character's world
 * switches are not consulted; where no run governs, the world's switches work as they did. Every row this test makes
 * uses ids from 2_000_009_000 up.
 */
public class RunExtrasTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId RUN_WORLD = WorldId.Euboot;
    private static final WorldId CHALLENGER = WorldId.Challenger;
    private static final WorldId PLAIN_WORLD = WorldId.ArcaneKR;
    private static final int FIRST_ID = 2_000_009_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int HERO = 112;
    private static final int BURNING_PASSIVE = 80000936;
    private static final int HYPER_BLINK = 80000937;
    private static final int BEYOND_PASSIVE = 80000940;
    private static final int START_RECORD = 101242;
    private static final int PROGRESS_RECORD = 101423;
    private static final int FIRST_GIFT_RECORD = 101244;
    private static final int EXPIRY_RECORD = 102449;
    private static final int TERA_BLINK_RECORD = 102448;
    private static final String SCOPES = "burning-event:%";
    private static final DateTimeFormatter TEXT = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a", Locale.US);

    private Supplier<Instant> realClock;
    private Runnable realAllowance;
    private Instant now;
    private Instant end;
    private BurningEventRun run;
    private int nextId = FIRST_ID + 100;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.wz();
        realClock = BurningModule.useClock(Instant::now);
        realAllowance = BurningTestClock.memoryAllowance();
        clear();
        for (WorldId world : List.of(RUN_WORLD, CHALLENGER, PLAIN_WORLD)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', 'heroic', 1, TRUE)");
        }
        worlds(false);
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        end = now.plus(Duration.ofDays(14));
        // no world runs in a test, so the server's open-world gate would refuse it; the singleton reads the run after
        run = new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED).schedule(
                new RunDraft("Burning", Set.of(RUN_WORLD.getVal(), CHALLENGER.getVal()),
                        Set.of(Track.HYPER_MAX, Track.BEYOND), now.minus(Duration.ofHours(1)), end,
                        end.plus(Duration.ofDays(7)), end.plus(Duration.ofDays(8)), BurningEventData.PROFILE_ID),
                now.minus(Duration.ofHours(2)));
        BurningEventService.get().reconcile(now);
    }

    @After
    public void tearDown() throws Exception {
        try {
            if (realAllowance != null) {
                realAllowance.run();
            }
            if (realClock != null) {
                BurningModule.useClock(realClock);
            }
            FeatureOverrides.clear();
            clear();
        } finally {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + RUN_WORLD.getVal() + ", "
                    + CHALLENGER.getVal() + ", " + PLAIN_WORLD.getVal() + ")");
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE, "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, LAST_ID);
    }

    /** Every world switch these extras had in v272, all set to {@code on}: the run must not read them. */
    private static void worlds(boolean on) {
        for (WorldId world : List.of(RUN_WORLD, CHALLENGER, PLAIN_WORLD)) {
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, true, Feature.BURNING_SKILLS, on,
                    Feature.HYPER_BLINK, on, Feature.BURNING_LEVEL_REWARDS, on,
                    Feature.CHALLENGER_WORLD, world == CHALLENGER));
        }
    }

    /** A stored character of its own login, made long before the run (or one minute into it). */
    private Char character(WorldId world, int level, boolean madeDuringTheRun) throws Exception {
        int id = nextId++;
        long created = madeDuringTheRun ? now.minus(Duration.ofMinutes(30)).toEpochMilli()
                : now.minus(Duration.ofDays(90)).toEpochMilli();
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + id + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + id + ","
                        + id + "," + id + "," + created + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        chr.setId(id);
        chr.setUserId(id);
        Account acc = new Account(id, world.getVal());
        acc.setUnion(new Union());
        chr.setAccount(acc);
        acc.getCharacters().add(chr);
        chr.setCreatedAt(Instant.ofEpochMilli(created));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setId(id);
        cs.setLevel(level);
        cs.setJob(HERO);
        cs.setName("Lvl" + id);
        chr.setField(new Field(100000000));
        return chr;
    }

    private static EventContext context(Char chr, Track track) {
        return BurningEventService.get().context(chr, track, Instant.now()).orElseThrow();
    }

    private static void enroll(Char chr, Track track) {
        assertEquals(ActionResult.APPLIED, BurningEventEnrollment.enroll(chr, context(chr, track)));
    }

    private void save(Track event, String key, String value) throws Exception {
        BurningEventService service = BurningEventService.get();
        service.saveSettings(run.id(), service.run(run.id()).orElseThrow().revision(), event,
                List.of(new SettingChange(RunOverrideStore.Scope.RULE, key, value, false)), now, "admin");
    }

    private static Set<Integer> wanted(Char chr) {
        return BurningSkills.wanted(chr);
    }

    private static String record(Char chr, int questId) {
        Quest quest = chr.getQuestManager().getQuestById(questId);
        return quest == null ? null : quest.getQRValue();
    }

    private static Optional<EventContext> runOf(Char chr) {
        return BurningModule.runOfBurn(chr);
    }

    /** A burn a world's switch gave: no run holds it. */
    private static void burnByWorld(Char chr, int type, int startLevel) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningType(type);
        cs.setBurningStartLevel(startLevel);
    }

    @Test
    public void thePassiveSkillFollowsTheRunsSwitchNotTheWorlds() throws Exception {
        worlds(false);
        Char on = character(RUN_WORLD, 210, false);
        enroll(on, Track.HYPER_MAX);
        assertEquals("the run's switch is on, the world's off", Set.of(BURNING_PASSIVE, HYPER_BLINK), wanted(on));

        save(Track.HYPER_MAX, "hyper.burning_skills", "off");
        worlds(true);
        assertEquals("the run's switch is off, the world's on", Set.of(HYPER_BLINK), wanted(on));
        assertFalse(BurningSkills.wanted(on).contains(BURNING_PASSIVE));
    }

    @Test
    public void hyperBlinkFollowsTheRunsSwitchAndTheLevelWindow() throws Exception {
        worlds(false);
        Char chr = character(RUN_WORLD, 210, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();

        assertTrue(wanted(chr).contains(HYPER_BLINK));
        cs.setLevel(199);
        assertFalse("below 200", wanted(chr).contains(HYPER_BLINK));
        cs.setLevel(200);
        assertTrue(wanted(chr).contains(HYPER_BLINK));
        cs.setLevel(259);
        assertTrue(wanted(chr).contains(HYPER_BLINK));

        save(Track.HYPER_MAX, "hyper.hyper_blink", "off");
        worlds(true);
        cs.setLevel(230);
        assertFalse("off in the run, on in the world", wanted(chr).contains(HYPER_BLINK));
        assertTrue(wanted(chr).contains(BURNING_PASSIVE));
    }

    @Test
    public void theBeyondPassiveFollowsTheBeyondRunsSwitch() throws Exception {
        worlds(false);
        Char chr = character(RUN_WORLD, 262, false);
        enroll(chr, Track.BEYOND);
        assertEquals(BurningModule.TYPE_BEYOND, chr.getAvatarData().getCharacterStat().getBurningType());
        assertEquals(Set.of(BEYOND_PASSIVE), wanted(chr));

        save(Track.BEYOND, "beyond.burning_skills", "off");
        worlds(true);
        assertEquals(Set.of(), wanted(chr));
    }

    @Test
    public void withNoRunTheWorldsSwitchesDecideAsInV272() throws Exception {
        Char chr = character(PLAIN_WORLD, 210, false);
        burnByWorld(chr, BurningModule.TYPE_HYPER_MAX, 1);
        assertTrue(runOf(chr).isEmpty());

        worlds(true);
        assertEquals(Set.of(BURNING_PASSIVE, HYPER_BLINK), wanted(chr));
        worlds(false);
        assertEquals(Set.of(), wanted(chr));
        FeatureOverrides.setWorld(PLAIN_WORLD.getVal(), Map.of(Feature.BURNING, true, Feature.HYPER_BLINK, true));
        assertEquals(Set.of(HYPER_BLINK), wanted(chr));

        FeatureOverrides.setWorld(PLAIN_WORLD.getVal(), Map.of(Feature.BURNING, true,
                Feature.BURNING_LEVEL_REWARDS, true));
        assertTrue(BurningRewards.enabled(chr, Optional.empty()));
        worlds(false);
        assertFalse(BurningRewards.enabled(chr, Optional.empty()));
    }

    @Test
    public void levelRewardsFollowTheRunsSwitchNotTheWorlds() throws Exception {
        worlds(false);
        Char beyond = character(RUN_WORLD, 262, false);
        enroll(beyond, Track.BEYOND);
        assertTrue("on in the run, off in the world", BurningRewards.enabled(beyond, runOf(beyond)));
        assertTrue("the run's Beyond burner claims in the Beyond window", BurningRewards.canClaimBeyond(beyond));
        assertEquals("from the level it joined at", 262, BurningRewards.beyondFirstLevel(beyond));
        assertEquals(262, BurningRewards.beyondReachedLevel(beyond));

        save(Track.BEYOND, "beyond.level_rewards", "off");
        worlds(true);
        assertFalse("off in the run, on in the world", BurningRewards.enabled(beyond, runOf(beyond)));
        assertFalse("nor are its Beyond gifts claimable", BurningRewards.canClaimBeyond(beyond));

        Char hyper = character(RUN_WORLD, 220, false);
        enroll(hyper, Track.HYPER_MAX);
        hyper.getAvatarData().getCharacterStat().setLevel(230);
        assertTrue(BurningGifts.levelGiftsOn(hyper));
        assertFalse(BurningGifts.claimable(hyper).isEmpty());
        save(Track.HYPER_MAX, "hyper.level_rewards", "off");
        assertFalse("the Hyper gifts follow the run's switch", BurningGifts.levelGiftsOn(hyper));
        assertTrue(BurningGifts.claimable(hyper).stream().noneMatch(r -> r.level() >= 200));
        assertFalse(BurningGifts.claim(hyper, 1, 1));
    }

    @Test
    public void aRunsKindFollowsItsTrackAndItsOwnCapNotV272sWindows() throws Exception {
        save(Track.HYPER_MAX, "hyper.max_level", "240");
        Char chr = character(RUN_WORLD, 210, false);
        enroll(chr, Track.HYPER_MAX);
        EventContext held = runOf(chr).orElseThrow();
        CharacterStat cs = chr.getAvatarData().getCharacterStat();

        assertEquals(Kind.HYPER, BurningRewards.kindAt(cs, 240, held));
        assertNull("past the run's own cap, where v272 would still pay Hyper steps", BurningRewards.kindAt(cs, 241, held));
        assertEquals(Kind.HYPER, BurningRewards.kindAt(cs, 241));
        cs.setLevel(245);
        assertNull(BurningModule.activeKind(cs, Optional.of(held)));
        assertEquals(Kind.HYPER, BurningModule.activeKind(cs));
        assertEquals(Set.of(), wanted(chr));
        cs.setLevel(239);
        assertEquals(Kind.HYPER, BurningModule.activeKind(cs, Optional.of(held)));
        assertEquals(Set.of(BURNING_PASSIVE, HYPER_BLINK), wanted(chr));
    }

    @Test
    public void theExistingWindowFollowsTheRunsSwitch() throws Exception {
        worlds(false);
        Char with = character(RUN_WORLD, 210, false);
        enroll(with, Track.HYPER_MAX);
        assertEquals("season=202606;startlevel=210", record(with, START_RECORD));

        save(Track.HYPER_MAX, "hyper.existing_window", "off");
        worlds(true);
        Char without = character(RUN_WORLD, 210, false);
        enroll(without, Track.HYPER_MAX);
        assertNull("no existing-character window record", record(without, START_RECORD));
        assertEquals(BurningModule.TYPE_HYPER_MAX, without.getAvatarData().getCharacterStat().getBurningType());
        assertEquals(210, without.getAvatarData().getCharacterStat().getBurningStartLevel());
    }

    @Test
    public void aNewCharacterKeepsTheSeasonWithTheExistingWindowOff() throws Exception {
        save(Track.HYPER_MAX, "hyper.existing_window", "off");
        Char made = character(RUN_WORLD, 1, true);
        enroll(made, Track.HYPER_MAX);
        assertEquals("the Event List's Hyper Burning MAX entry reads it", "season=202606;startlevel=1",
                record(made, START_RECORD));
    }

    @Test
    public void theStartGreetingFollowsTheRunsSwitch() throws Exception {
        Char with = character(RUN_WORLD, 210, false);
        enroll(with, Track.HYPER_MAX);
        assertTrue(BurningModule.greetingPending(with));

        save(Track.HYPER_MAX, "hyper.start_greeting", "off");
        Char without = character(RUN_WORLD, 210, false);
        enroll(without, Track.HYPER_MAX);
        assertFalse(BurningModule.greetingPending(without));
    }

    @Test
    public void theStepRecordsFollowTheRunsSwitch() throws Exception {
        Char with = character(RUN_WORLD, 210, false);
        enroll(with, Track.HYPER_MAX);
        assertEquals("before=210", record(with, PROGRESS_RECORD));
        assertEquals("start=1", record(with, 101251));
        assertNull("the gifts already earned have no record", record(with, FIRST_GIFT_RECORD));

        save(Track.HYPER_MAX, "hyper.step_records", "off");
        Char without = character(RUN_WORLD, 210, false);
        enroll(without, Track.HYPER_MAX);
        assertNull(record(without, PROGRESS_RECORD));
        assertNull(record(without, 101251));
        assertEquals("season record is still written at start", "season=202606;startlevel=210",
                record(without, START_RECORD));
    }

    @Test
    public void giftWindowSyncsStepRecordsWhenLevelRewardsAreOnEvenIfStepRecordsWereOff() throws Exception {
        save(Track.HYPER_MAX, "hyper.step_records", "off");
        Char chr = character(RUN_WORLD, 1, true);
        enroll(chr, Track.HYPER_MAX);
        assertNull("enroll skipped step records while the switch was off", record(chr, FIRST_GIFT_RECORD));

        BurningGifts.prepareHyper(chr);
        assertEquals("level_rewards is on so the gift window enables Lv. 200", "start=1",
                record(chr, FIRST_GIFT_RECORD));
        assertEquals("later levels become clickable to preview", "start=1", record(chr, 101527));

        save(Track.HYPER_MAX, "hyper.level_rewards", "off");
        Char noRewards = character(RUN_WORLD, 1, true);
        enroll(noRewards, Track.HYPER_MAX);
        BurningGifts.prepareHyper(noRewards);
        assertNull("both step_records and level_rewards off leaves steps hidden",
                record(noRewards, FIRST_GIFT_RECORD));
    }

    @Test
    public void challengerWorldUsesType100() throws Exception {
        Char chr = character(CHALLENGER, 11, true);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();

        assertEquals(BurningModule.TYPE_HYPER_CHALLENGER, cs.getBurningType());
        int[] display = BurningModule.getDisplay(cs);
        assertEquals("client type 100", 100, display[3]);
        assertEquals("the run's levels: from Lv. 11, 4 more, to 260", List.of(11, 260, 4),
                List.of(display[0], display[1], display[2]));
        assertEquals("season=202606;startlevel=11", record(chr, START_RECORD));
        assertTrue(record(chr, EXPIRY_RECORD).startsWith("100="));
        assertEquals("final=0", record(chr, TERA_BLINK_RECORD));
        assertEquals(Set.of(BURNING_PASSIVE), wanted(chr));

        Char normal = character(RUN_WORLD, 11, true);
        enroll(normal, Track.HYPER_MAX);
        assertEquals(BurningModule.TYPE_HYPER_MAX, normal.getAvatarData().getCharacterStat().getBurningType());
        assertEquals(5, BurningModule.getDisplay(normal.getAvatarData().getCharacterStat())[3]);
    }

    @Test
    public void theStatBlockShowsTheRunsLevelsAndWindow() throws Exception {
        save(Track.HYPER_MAX, "hyper.max_level", "240");
        Char chr = character(RUN_WORLD, 220, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();

        int[] display = BurningModule.getDisplay(cs);
        assertEquals(List.of(220, 240, 4), List.of(display[0], display[1], display[2]));
        long[] times = BurningModule.displayTimes(cs, LocalDateTime.now(ZoneOffset.UTC));
        assertEquals(FileTime.fromEpochMillis(end.toEpochMilli()).toClientFileTime(), times[1]);
        assertEquals(FileTime.fromEpochMillis(run.config().start().toEpochMilli()).toClientFileTime(), times[0]);
        assertTrue(BurningModule.describe(chr).contains("until level 240"));
    }

    @Test
    public void theStatBlockTimesAreTheClientsWallTimeInTheResetZone() throws Exception {
        save(Track.HYPER_MAX, "hyper.max_level", "240");
        Char chr = character(RUN_WORLD, 220, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        try {
            ResetClock.useForTest(ZoneOffset.ofHours(-8), Clock.systemUTC());
            long start = run.config().start().toEpochMilli();
            assertEquals(FileTime.fromEpochMillis(start).toClientFileTime(),
                    BurningModule.displayTimes(cs, LocalDateTime.now(ZoneOffset.UTC))[0]);
            assertEquals((start - 8 * 3_600_000L) * 10000L + 116444736000000000L,
                    BurningModule.displayTimes(cs, LocalDateTime.now(ZoneOffset.UTC))[0]);
            ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
            assertEquals(start * 10000L + 116444736000000000L,
                    BurningModule.displayTimes(cs, LocalDateTime.now(ZoneOffset.UTC))[0]);
        } finally {
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        }
    }

    @Test
    public void aFreshlyLoadedCharactersFirstStatBlockShowsTheRunsLevelsAndWindow() throws Exception {
        save(Track.HYPER_MAX, "hyper.max_level", "240");
        Char chr = character(RUN_WORLD, 220, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningRunDisplay(null); // as loaded: nothing has run for this session yet

        BurningModule.syncDisplay(chr);

        int[] display = BurningModule.getDisplay(cs);
        assertEquals(List.of(220, 240, 4), List.of(display[0], display[1], display[2]));
        long[] times = BurningModule.displayTimes(cs, LocalDateTime.now(ZoneOffset.UTC));
        assertEquals(FileTime.fromEpochMillis(end.toEpochMilli()).toClientFileTime(), times[1]);

        Char plain = character(PLAIN_WORLD, 210, false);
        burnByWorld(plain, BurningModule.TYPE_HYPER_MAX, 1);
        BurningModule.syncDisplay(plain);
        assertEquals("a world's burn keeps v272's", BurningWindows.of(Kind.HYPER).maxLevel(),
                BurningModule.getDisplay(plain.getAvatarData().getCharacterStat())[1]);
    }

    @Test
    public void aChallengerBurnStartsFromTheChallengerWindowsFirstLevel() throws Exception {
        int first = BurningWindows.of(Kind.HYPER_CHALLENGER).minLevel();
        Char chr = character(CHALLENGER, first - 1, true);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        EventContext held = runOf(chr).orElseThrow();

        assertEquals(BurningModule.TYPE_HYPER_CHALLENGER, cs.getBurningType());
        assertEquals("the level up to " + first + " gives nothing", 0,
                RunBurns.extraLevels(cs, held.profile(), Track.HYPER_MAX, first));
        assertEquals(4, RunBurns.extraLevels(cs, held.profile(), Track.HYPER_MAX, first + 1));
        assertEquals(first, BurningModule.getDisplay(cs)[0]);
        assertTrue(BurningModule.describe(chr).contains("from level " + first));
        BurningModule.syncDisplay(chr);
        assertEquals(first, BurningModule.getDisplay(cs)[0]);

        Char normal = character(RUN_WORLD, first - 1, true);
        enroll(normal, Track.HYPER_MAX);
        assertEquals("Hyper Burning MAX keeps the run's 10", 4, RunBurns.extraLevels(
                normal.getAvatarData().getCharacterStat(), held.profile(), Track.HYPER_MAX, first));
    }

    @Test
    public void theGiftTextSaysWhenTheRunsGiftsActuallyExpire() throws Exception {
        Char chr = character(RUN_WORLD, 210, false);
        enroll(chr, Track.HYPER_MAX);
        BurningEventRun config = run;

        assertEquals(TEXT.format(LocalDateTime.ofInstant(config.config().equipmentExpiry(), ZoneOffset.UTC)),
                BurningGifts.useByText(chr));
        assertEquals(TEXT.format(LocalDateTime.ofInstant(config.config().claimDeadline(), ZoneOffset.UTC)),
                BurningGifts.endText(chr));

        Char plain = character(PLAIN_WORLD, 210, false);
        burnByWorld(plain, BurningModule.TYPE_HYPER_MAX, 1);
        assertEquals("with no run it's v272's window",
                TEXT.format(BurningWindows.of(Kind.HYPER).giftsUseBy()), BurningGifts.useByText(plain));
        assertEquals(TEXT.format(BurningWindows.of(Kind.HYPER).end()), BurningGifts.endText(plain));
    }
}
