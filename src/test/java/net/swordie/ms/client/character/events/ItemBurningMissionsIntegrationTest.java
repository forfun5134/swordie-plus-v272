package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.client.character.events.EventBossEncounters.Difficulty;
import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;
import net.swordie.ms.client.character.events.ItemBurningWindow.Quests;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static net.swordie.ms.client.character.events.ItemBurningFixture.HEROIC;
import static net.swordie.ms.client.character.events.ItemBurningFixture.INTERACTIVE;
import static net.swordie.ms.world.events.BurningEventTestProfile.CHALLENGER_KEY;
import static net.swordie.ms.world.events.BurningEventTestProfile.CREST_RECORD;
import static net.swordie.ms.world.events.BurningEventTestProfile.KEYS_PER_STAGE;
import static org.junit.Assert.*;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

/**
 * Item Burning Plus missions on the burning test schema: boss evidence (solo, practice, higher difficulties, replays and
 * other runs), the weekly crest ledger and stage claims that spend crests and give keys with the upgrade, in both world
 * types. Uses the shipped stage, crest and key data ({@link BurningEventTestProfile#writeForMissions}).
 */
public class ItemBurningMissionsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int FIRST_ID = 2_000_011_000;
    private static final int FIRST_INVENTORY = 2_000_012_000;
    private static final int RANGE = 999;
    private static final int USER = FIRST_ID;
    private static final int OTHER_USER = FIRST_ID + 1;
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int TOP_LEVEL = 280;
    /** the shipped item.min_level */
    private static final int ITEM_MIN_LEVEL = 200;
    /** a map without an instance helper (Henesys), where the test fights happen */
    private static final int FIGHT_MAP = 100000000;
    private static final Encounter CHAOS_ZAKUM = new Encounter("Zakum", Difficulty.CHAOS);
    private static final Encounter CHAOS_VELLUM = new Encounter("Vellum", Difficulty.CHAOS);
    private static final Encounter NORMAL_LOTUS = new Encounter("Lotus", Difficulty.NORMAL);
    private static final Encounter EASY_LUCID = new Encounter("Lucid", Difficulty.EASY);
    private static final Encounter HARD_LUCID = new Encounter("Lucid", Difficulty.HARD);
    private static final Encounter HARD_VERUS = new Encounter("Verus Hilla", Difficulty.HARD);
    private static final Encounter NORMAL_SEREN = new Encounter("Chosen Seren", Difficulty.NORMAL);
    private static final Encounter EASY_KALOS = new Encounter("Kalos the Guardian", Difficulty.EASY);
    private static final Encounter NORMAL_ADVERSARY = new Encounter("First Adversary", Difficulty.NORMAL);
    private static final Encounter EASY_ADVERSARY = new Encounter("First Adversary", Difficulty.EASY);
    private static final Encounter HARD_SEREN = new Encounter("Chosen Seren", Difficulty.HARD);

    private ItemBurningFixture f;

    @BeforeClass
    public static void needsGameData() {
        if (!Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "strings", "items.dat"))) {
            Assume.assumeTrue("No game data in " + ServerConstants.DAT_DIR + "", false);
        }
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
    }

    @Before
    public void setUp() throws Exception {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        f = new ItemBurningFixture(db, FIRST_ID, FIRST_INVENTORY, RANGE);
        f.schedule(BurningEventTestProfile.writeForMissions(folder.getRoot().toPath(), false));
    }

    @After
    public void tearDown() throws Exception {
        f.clear();
    }

    private Instant clock;

    private ItemBurningMissions missions() {
        return new ItemBurningMissions(ItemBurningFixture::open, ItemBurningEquipment.NO_FAULTS, () -> clock,
                () -> f.profile, id -> null);
    }

    private Char enrolled(int user, WorldId world) throws Exception {
        Char chr = f.character(user, world, HERO, TOP_LEVEL);
        f.issued(chr, f.at());
        clock = f.at().plus(Duration.ofHours(1));
        return chr;
    }

    private EventBossClear clear(Char chr, Encounter encounter, Instant at, boolean practice) {
        return new EventBossClear(f.run.id(), UUID.randomUUID().toString(), at, chr.getAccount().getWorldId(),
                encounter, Set.of(chr.getId()), chr.getId(), practice);
    }

    private ActionResult record(Char chr, Encounter encounter) {
        return missions().recordNow(clear(chr, encounter, clock, false));
    }

    private ActionResult claim(Char chr, int stage) {
        return missions().claimNow(chr, f.context(chr, clock), stage);
    }

    private int crests(Char chr) throws Exception {
        try (Connection con = db.open()) {
            return ItemBurningMissions.balance(con, f.run.id(), chr.getId());
        }
    }

    private int stage(Char chr) throws Exception {
        return (int) db.scalar("SELECT stage FROM " + ItemBurningProgress.PROGRESS_TABLE + " WHERE character_id = "
                + chr.getId());
    }

    private int keys(Char chr) {
        return chr.getConsumeInventory().getItems().stream().filter(i -> i.getItemId() == CHALLENGER_KEY)
                .mapToInt(Item::getQuantity).sum();
    }

    /** the start of the crest week after the one the instant falls in */
    private static Instant nextWeek(Instant at) {
        return ItemBurningMissions.weekStart("THURSDAY 00:00 UTC").of(at).plus(Duration.ofDays(7));
    }

    private void recordAll(Char chr, Encounter... encounters) {
        for (Encounter e : encounters) {
            assertEquals(e.toString(), ActionResult.APPLIED, record(chr, e));
        }
    }

    @Test
    public void stagesNeedTheirLevelAndSoloBossInOrderAndTheFirstFourGiveTwoKeys() throws Exception {
        for (var world : List.of(HEROIC, INTERACTIVE)) {
            Char chr = enrolled(world == HEROIC ? USER : OTHER_USER, world);

            assertEquals("no Chaos Zakum yet", ActionResult.INELIGIBLE, claim(chr, 1));
            recordAll(chr, CHAOS_ZAKUM);
            assertEquals("stages go in order", ActionResult.INELIGIBLE, claim(chr, 2));
            assertEquals(ActionResult.APPLIED, claim(chr, 1));
            assertEquals(KEYS_PER_STAGE, keys(chr));
            assertEquals(ActionResult.ALREADY_APPLIED, claim(chr, 1));
            assertEquals("a claim gives its keys once", KEYS_PER_STAGE, keys(chr));
            recordAll(chr, CHAOS_VELLUM, NORMAL_LOTUS, EASY_LUCID);
            for (int stage = 2; stage <= 4; stage++) {
                assertEquals("stage " + stage, ActionResult.APPLIED, claim(chr, stage));
            }
            assertEquals(4, stage(chr));
            assertEquals(4 * KEYS_PER_STAGE, keys(chr));
            assertEquals(4 * KEYS_PER_STAGE, db.scalar("SELECT SUM(quantity) FROM items WHERE itemId = "
                    + CHALLENGER_KEY + " AND inventoryid = " + chr.getConsumeInventory().getId()));
            assertTrue("the keys expire with the equipment", chr.getConsumeInventory().getItems().stream()
                    .filter(i -> i.getItemId() == CHALLENGER_KEY)
                    .allMatch(i -> i.getDateExpire().toMillis() == f.itemsExpire.toEpochMilli()));
            assertEquals("stage 5 needs Hard Verus Hilla", ActionResult.INELIGIBLE, claim(chr, 5));
        }
    }

    @Test
    public void aLevelBelowTheStageRefusesItAndChangesNothing() throws Exception {
        Char chr = f.character(USER, HEROIC, HERO, 209);
        f.issued(chr, f.at());
        clock = f.at().plus(Duration.ofHours(1));
        recordAll(chr, CHAOS_ZAKUM, CHAOS_VELLUM);
        assertEquals(ActionResult.APPLIED, claim(chr, 1));
        assertEquals(ActionResult.INELIGIBLE, claim(chr, 2));
        assertEquals(1, stage(chr));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.STAGE_CLAIMS_TABLE));
    }

    @Test
    public void laterBossesRecordedEarlyCountAndAHigherDifficultyStandsIn() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        recordAll(chr, NORMAL_ADVERSARY, HARD_LUCID, CHAOS_ZAKUM, CHAOS_VELLUM, NORMAL_LOTUS);

        for (int stage = 1; stage <= 4; stage++) {
            assertEquals("stage " + stage, ActionResult.APPLIED, claim(chr, stage));
        }
        assertEquals(4, stage(chr));
        assertEquals("Normal First Adversary (1,500) is credited this week", 1500, crests(chr));
    }

    @Test
    public void aPartyClearIsNoSoloClearEvenWhenTheHelperLeftBeforeTheKill() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        Char helper = f.character(OTHER_USER, HEROIC, HERO, TOP_LEVEL);
        EventBossClear carried = new EventBossClear(f.run.id(), "carried", clock, HEROIC.getVal(), CHAOS_ZAKUM,
                Set.of(chr.getId(), helper.getId()), chr.getId(), false);

        assertEquals(ActionResult.INELIGIBLE, missions().recordNow(carried));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE));
        assertEquals(ActionResult.INELIGIBLE, claim(chr, 1));
    }

    @Test
    public void practiceClearsMeetObjectivesWithoutCrestsAndCooldownsOffDontMatter() throws Exception {
        FeatureOverrides.setWorld(HEROIC.getVal(), Map.of(Feature.BOSS_COOLDOWNS, false, Feature.BURNING, false));
        Char chr = enrolled(USER, HEROIC);

        assertEquals(ActionResult.APPLIED, missions().recordNow(clear(chr, CHAOS_ZAKUM, clock, true)));
        assertEquals(ActionResult.APPLIED, missions().recordNow(clear(chr, HARD_SEREN, clock, true)));

        assertEquals(ActionResult.APPLIED, claim(chr, 1));
        assertEquals("practice gives no crests", 0, crests(chr));
        assertEquals(2, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE + " WHERE practice"));
    }

    @Test
    public void aReplayedFightIsRecordedOnceAndAnotherRunsEvidenceNeverCounts() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        EventBossClear lucid = clear(chr, HARD_LUCID, clock, false);

        assertEquals(ActionResult.APPLIED, missions().recordNow(lucid));
        assertEquals(ActionResult.ALREADY_APPLIED, missions().recordNow(lucid));
        assertEquals("the same fight's second monster", ActionResult.ALREADY_APPLIED, missions().recordNow(
                new EventBossClear(lucid.runId(), lucid.encounterId(), lucid.completedAt().plusSeconds(1),
                        lucid.worldId(), lucid.encounter(), lucid.participants(), lucid.recipient(), false)));
        assertEquals(100, crests(chr));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE));

        // a later run: its own enrolled character; the first run's fight never reaches it
        Instant start = f.end.plus(Duration.ofDays(2));
        BurningEventRun later = f.service.schedule(new RunDraft("Again", Set.of(HEROIC.getVal()),
                Set.of(Track.ITEM_BURNING_PLUS), start, start.plus(Duration.ofDays(14)),
                start.plus(Duration.ofDays(14)), start.plus(Duration.ofDays(14)), BurningEventData.PROFILE_ID),
                f.start, "admin");
        assertEquals("evidence of a run the character isn't in", ActionResult.INELIGIBLE, missions().recordNow(
                new EventBossClear(later.id(), "other", clock, HEROIC.getVal(), CHAOS_ZAKUM, Set.of(chr.getId()),
                        chr.getId(), false)));
        assertEquals("a fight after the run ended", ActionResult.INELIGIBLE, missions().recordNow(
                clear(chr, CHAOS_ZAKUM, f.end.plusSeconds(1), false)));
        assertEquals("a fight before the character joined", ActionResult.INELIGIBLE, missions().recordNow(
                clear(chr, CHAOS_ZAKUM, f.start.plusSeconds(1), false)));
        assertEquals("a fight from the future", ActionResult.INELIGIBLE, missions().recordNow(
                clear(chr, CHAOS_ZAKUM, clock.plusSeconds(60), false)));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE));
    }

    @Test
    public void aRunScheduledRightAfterKeepsTheEarlierRunsStagesAndAFightCountsOnlyForTheActiveRun()
            throws Exception {
        Char chr = enrolled(USER, HEROIC);
        recordAll(chr, CHAOS_ZAKUM);
        Instant after = f.end.plus(Duration.ofHours(1));
        BurningEventRun next = f.service.schedule(new RunDraft("Next", Set.of(HEROIC.getVal()),
                Set.of(Track.ITEM_BURNING_PLUS), f.end, f.end.plus(Duration.ofDays(14)),
                f.end.plus(Duration.ofDays(14)), f.end.plus(Duration.ofDays(14)), BurningEventData.PROFILE_ID),
                f.start, "admin");

        assertEquals("while its run is active a fight is the run's evidence", List.of(f.run.id()), evidenceRuns(chr,
                clock));
        assertEquals("once the next run is active, a fight counts for no run: the character is only in the earlier one",
                List.of(), evidenceRuns(chr, after));
        assertEquals(next.id(), f.service.active(chr, Track.ITEM_BURNING_PLUS, after).orElseThrow().run().id());
        EventContext own = f.service.own(chr, Track.ITEM_BURNING_PLUS, after).orElseThrow();
        assertEquals("its stages stay with the run it took part in", f.run.id(), own.run().id());

        clock = after;
        assertEquals(ActionResult.APPLIED, missions().claimNow(chr, own, 1));
        assertEquals(1, stage(chr));
        assertEquals(KEYS_PER_STAGE, keys(chr));
        assertEquals("claims of the earlier run close at its deadline", List.of(),
                f.service.held(chr, Track.ITEM_BURNING_PLUS, f.claimsEnd));
        assertEquals(1, f.service.held(chr, Track.ITEM_BURNING_PLUS, f.claimsEnd.minusSeconds(1)).size());
    }

    private List<Long> evidenceRuns(Char chr, Instant at) {
        return ItemBurningMissions.evidence(f.service, BossConstants.HARD_ZAKUM_BODY, UUID.randomUUID().toString(),
                HEROIC.getVal(), chr, false, at).stream().map(EventBossClear::runId).toList();
    }

    @Test
    public void aClearThatCantBeConfirmedIsTriedAgainLaterAndRecordedOnce() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        int[] opened = {0};
        List<Runnable> later = new ArrayList<>();
        ItemBurningMissions failingFirst = new ItemBurningMissions(() -> {
            if (opened[0]++ == 0) {
                throw new SQLException("the database is away");
            }
            return ItemBurningFixture.open();
        }, ItemBurningEquipment.NO_FAULTS, () -> clock, () -> f.profile, id -> null, later::add);

        failingFirst.recordWithRetries(clear(chr, CHAOS_ZAKUM, clock, false), 1);
        assertEquals("nothing recorded yet, one retry waiting", 0, proofs("Zakum"));
        assertEquals(1, later.size());
        later.remove(0).run();
        assertEquals(1, proofs("Zakum"));
        assertEquals("a recorded clear isn't tried again", List.of(), later);

        ItemBurningMissions alwaysAway = new ItemBurningMissions(() -> {
            throw new SQLException("the database is away");
        }, ItemBurningEquipment.NO_FAULTS, () -> clock, () -> f.profile, id -> null, later::add);
        alwaysAway.recordWithRetries(clear(chr, HARD_LUCID, clock, false), 1);
        int attempts = 1;
        while (!later.isEmpty()) {
            later.remove(0).run();
            attempts++;
        }
        assertEquals("tried a few times, then only logged", ItemBurningMissions.RECORD_ATTEMPTS, attempts);
        assertEquals(0, proofs("Lucid"));
    }

    @Test
    public void aWeekCreditsItsHighestBossLowThenHighOrHighThenLow() throws Exception {
        Char chr = enrolled(USER, INTERACTIVE);
        Instant week1 = clock;
        recordAll(chr, HARD_LUCID);
        assertEquals(100, crests(chr));
        recordAll(chr, NORMAL_SEREN);
        assertEquals("low then high: the difference", 300, crests(chr));
        recordAll(chr, HARD_LUCID);
        assertEquals(300, crests(chr));

        clock = nextWeek(week1).plus(Duration.ofHours(1));
        recordAll(chr, NORMAL_ADVERSARY);
        assertEquals(1800, crests(chr));
        recordAll(chr, HARD_LUCID, EASY_KALOS);
        assertEquals("high then low: nothing more", 1800, crests(chr));

        assertEquals(List.of(List.of(300, "Chosen Seren"), List.of(1500, "First Adversary")), rows(
                "SELECT credited, boss FROM " + ItemBurningProgress.CREST_WEEKS_TABLE + " ORDER BY week_start_ms"));
    }

    @Test
    public void theBalanceOutlivesTheWeekAndLaterStagesSpendTheirCrests() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        recordAll(chr, CHAOS_ZAKUM, CHAOS_VELLUM, NORMAL_LOTUS, EASY_LUCID, HARD_VERUS);
        assertEquals(200, crests(chr));
        Instant week = clock;
        for (int w = 1; w <= 3; w++) {
            clock = nextWeek(week).plus(Duration.ofHours(1));
            week = clock;
            recordAll(chr, w == 1 ? HARD_VERUS : NORMAL_SEREN);
        }
        assertEquals("200 + 200 + 300 + 300 over four weeks", 1000, crests(chr));
        for (int stage = 1; stage <= 4; stage++) {
            assertEquals(ActionResult.APPLIED, claim(chr, stage));
        }

        assertEquals(ActionResult.APPLIED, claim(chr, 5));
        assertEquals("stage 5 spends 600", 400, crests(chr));
        assertEquals("no keys after stage 4", 4 * KEYS_PER_STAGE, keys(chr));
        assertEquals("800 needed, 400 held", ActionResult.INELIGIBLE, claim(chr, 6));
        assertEquals(5, stage(chr));
        Quest record = chr.getQuestManager().getQuestById(CREST_RECORD);
        assertNotNull("the client's crest record", record);
        assertEquals("400", record.getProperty("crest"));

        chr.getQuestManager().getQuests().remove(CREST_RECORD);
        chr.getItemBurning().forget();
        f.equipment(() -> clock).enter(chr);
        assertEquals("channel entry writes it from the rows", "400", chr.getQuestManager()
                .getQuestById(CREST_RECORD).getProperty("crest"));
    }

    @Test
    public void theJoinIsOfferedOnlyToACharacterNothingBarsAndARefusalSaysWhy() throws Exception {
        Instant made = f.start.plus(Duration.ofMinutes(30));
        BurningEventService.get().reconcile(Instant.now());
        try {
            Char low = f.character(USER, HEROIC, HERO, ITEM_MIN_LEVEL - 1);
            low.setCreatedAt(made);
            assertFalse("level " + (ITEM_MIN_LEVEL - 1), low.getScriptManager().canJoinItemBurning());
            String why = low.getScriptManager().joinItemBurning();
            assertEquals(BurningEventEnrollment.blocker(low, ItemBurningEquipment.context(low).orElseThrow()), why);
            assertTrue(why, why.contains(Integer.toString(ITEM_MIN_LEVEL)));
            assertNotEquals(ItemBurningEquipment.message(ActionResult.INELIGIBLE), why);
            assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROGRESS_TABLE));

            Char ready = f.character(OTHER_USER, HEROIC, HERO, TOP_LEVEL);
            ready.setCreatedAt(made);
            assertTrue(ready.getScriptManager().canJoinItemBurning());
            assertEquals("", ready.getScriptManager().joinItemBurning());
            assertFalse("in the run now", ready.getScriptManager().canJoinItemBurning());
            assertFalse("no window before the box is opened", ready.getScriptManager().hasItemBurningWindow());

            Char sibling = f.character(OTHER_USER, HEROIC, HERO, TOP_LEVEL);
            sibling.setCreatedAt(made);
            assertFalse("the login's one character is chosen", sibling.getScriptManager().canJoinItemBurning());
            Char before = f.character(USER, HEROIC, HERO, TOP_LEVEL);
            before.setCreatedAt(f.start.minus(Duration.ofDays(1)));
            assertFalse("made before the event", before.getScriptManager().canJoinItemBurning());
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    /** the window's first stage button in its claim (ABLE) state */
    private static final int ABLE_FIRST_STAGE = 2000;

    @Test
    public void theWindowsClaimButtonClaimsTheStageOnceAndTicksWhatTheCharacterMet() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        Quests quests = ItemBurningWindow.quests(BurningEventData.load()).orElseThrow();
        BurningEventService.get().reconcile(Instant.now());
        try {
            assertTrue(ItemBurningWindow.onButton(chr, ItemBurningWindow.UI, ABLE_FIRST_STAGE));
            assertEquals("no Chaos Zakum yet: nothing claimed", 0, stage(chr));
            assertEquals(ItemBurningMissions.message(ActionResult.INELIGIBLE), f.said.get(f.said.size() - 1));

            recordAll(chr, CHAOS_ZAKUM);
            assertTrue(ItemBurningWindow.refresh(chr, ItemBurningEquipment.context(chr).orElseThrow()));
            assertTrue("the solo clear ticks stage 1's boss", chr.getQuestManager()
                    .hasQuestCompleted(quests.boss().get(0)));
            assertTrue("and its level", chr.getQuestManager().hasQuestCompleted(quests.level().get(0)));
            assertFalse("stage 2's boss is not met", chr.getQuestManager().hasQuestCompleted(quests.boss().get(1)));

            assertTrue(ItemBurningWindow.onButton(chr, ItemBurningWindow.UI, ABLE_FIRST_STAGE));
            assertEquals(1, stage(chr));
            assertEquals(KEYS_PER_STAGE, keys(chr));
            assertEquals("received", "1", chr.getQuestManager().getQuestById(quests.record())
                    .getProperty(ItemBurningWindow.RECEIVED + 0));
            assertTrue(ItemBurningWindow.onButton(chr, ItemBurningWindow.UI, ABLE_FIRST_STAGE));
            assertEquals("a second press claims nothing", 1, db.scalar("SELECT COUNT(*) FROM "
                    + ItemBurningProgress.STAGE_CLAIMS_TABLE));
            assertEquals(KEYS_PER_STAGE, keys(chr));
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    @Test
    public void aClearBeforeTheResetCountsForItsOwnWeekWhenRecordedAfterIt() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        Instant reset = nextWeek(clock);
        clock = reset.plusSeconds(5);
        assertEquals(ActionResult.APPLIED, missions().recordNow(clear(chr, NORMAL_SEREN, reset.minusSeconds(1),
                false)));
        assertEquals(ActionResult.APPLIED, missions().recordNow(clear(chr, NORMAL_SEREN, reset.plusSeconds(1),
                false)));
        assertEquals("one week each", 600, crests(chr));
    }

    @Test
    public void concurrentClaimsAndClearsAtTheResetSpendOnceAndCreditOnce() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        recordAll(chr, CHAOS_ZAKUM, CHAOS_VELLUM, NORMAL_LOTUS, EASY_LUCID, HARD_VERUS);
        for (int stage = 1; stage <= 4; stage++) {
            assertEquals(ActionResult.APPLIED, claim(chr, stage));
        }
        Instant reset = nextWeek(clock);
        clock = reset.plus(Duration.ofHours(1));
        recordAll(chr, NORMAL_ADVERSARY);
        assertEquals(1700, crests(chr));

        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Callable<ActionResult>> work = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                work.add(() -> {
                    go.await();
                    return claim(chr, 5);
                });
                work.add(() -> {
                    go.await();
                    return missions().recordNow(clear(chr, NORMAL_ADVERSARY, reset.minusSeconds(1), false));
                });
            }
            List<Future<ActionResult>> results = new ArrayList<>();
            for (var w : work) {
                results.add(pool.submit(w));
            }
            go.countDown();
            int applied = 0;
            for (int i = 0; i < results.size(); i++) {
                ActionResult r = results.get(i).get();
                if (i % 2 == 0 && r == ActionResult.APPLIED) {
                    applied++;
                }
            }
            assertEquals("one claim of stage 5", 1, applied);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(5, stage(chr));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.STAGE_CLAIMS_TABLE
                + " WHERE stage = 5"));
        assertEquals("the week before the reset gets its own difference (200 -> 1500) once; stage 5 spent 600",
                200 + 1300 + 1500 - 600, crests(chr));
    }

    @Test
    public void aFullUseInventoryKeepsTheStageItsKeysAndItsUpgradeRetryable() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        recordAll(chr, CHAOS_ZAKUM);
        chr.getConsumeInventory().setSlots(0);

        assertEquals(ActionResult.FULL_INVENTORY, claim(chr, 1));
        assertEquals(0, stage(chr));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.STAGE_CLAIMS_TABLE));
        assertEquals(0, keys(chr));

        chr.getConsumeInventory().setSlots(ItemBurningFixture.SLOTS);
        assertEquals(ActionResult.APPLIED, claim(chr, 1));
        assertEquals(KEYS_PER_STAGE, keys(chr));
    }

    /** A boss of this template dies in the field of that instance, attacked by the character. */
    private static Mob boss(int templateId, Char attacker) {
        MobInfo info = new MobInfo(templateId);
        Mob mob = new Mob(templateId) {
            @Override
            public MobInfo getMobInfo() {
                return info;
            }
        };
        mob.getDamageDone().put(attacker, 1L);
        return mob;
    }

    @Test
    public void theHeroicKillBoundaryRecordsOnePracticeProofPerFightWithBossCooldownsOff() throws Exception {
        FeatureOverrides.setWorld(HEROIC.getVal(), Map.of(Feature.BOSS_COOLDOWNS, false, Feature.BURNING, false));
        Char chr = enrolled(USER, HEROIC);
        BurningEventService.get().reconcile(Instant.now());
        try {
            // practice: no rewards or cooldowns run, the event still gets its (practice) evidence
            chr.setBossPractice(true);
            Instance fight = new Instance(chr);
            Field field = new Field(BossConstants.KALOS_P2_FIELDS[0]);
            field.setInstance(fight);

            field.recordHeroicBossClear(boss(BossConstants.HARD_ZAKUM_BODY, chr));
            field.recordHeroicBossClear(boss(BossConstants.HARD_ZAKUM_BODY, chr));
            assertEquals("once per fight", 1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE
                    + " WHERE boss = 'Zakum' AND difficulty = 'Chaos' AND practice"));

            Instance carried = new Instance(chr);
            Field other = new Field(BossConstants.KALOS_P2_FIELDS[0]);
            other.setInstance(carried);
            Char helper = f.character(OTHER_USER, HEROIC, HERO, TOP_LEVEL);
            helper.setBossPractice(true);
            Mob vellum = boss(BossConstants.VELLUM_CHAOS, chr);
            vellum.getDamageDone().put(helper, 1L);
            other.recordHeroicBossClear(vellum);
            assertEquals("an attacker who isn't in the instance makes it a party fight", 0, db.scalar(
                    "SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE + " WHERE boss = 'Vellum'"));
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    /** The entry scripts' route: a (solo) party, warpInstanceIn's Instance(Party).setup into the boss map. */
    private static Instance admitted(int fieldId, Char... members) {
        Party party = new Party();
        party.setWorld(members[0].getWorld());
        for (Char member : members) {
            party.addPartyMember(member);
        }
        Instance instance = new Instance(party);
        instance.setup(fieldId, 0);
        return instance;
    }

    private static Field fieldOf(Instance instance, int fieldId) {
        Field field = new Field(fieldId);
        field.setInstance(instance);
        return field;
    }

    private long proofs(String boss) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE + " WHERE boss = '" + boss + "'");
    }

    @Test
    public void aMemberWhoLeavesTheInstanceBeforeTheKillStillMakesItAPartyFight() throws Exception {
        Char chr = enrolled(USER, HEROIC);
        Char helper = f.character(OTHER_USER, HEROIC, HERO, TOP_LEVEL);
        BurningEventService.get().reconcile(Instant.now());
        try {
            // practice: the Heroic reward recorders stay out of it, the event evidence is the same
            chr.setBossPractice(true);
            helper.setBossPractice(true);
            Instance carried = admitted(FIGHT_MAP, chr, helper);
            assertEquals(Set.of(chr.getId(), helper.getId()), carried.getCharIds());
            carried.removeChar(helper, carried.getForcedReturn(), 0, false, false);
            assertEquals("the helper left without re-entry", Set.of(chr.getId()), carried.getCharIds());

            fieldOf(carried, FIGHT_MAP).recordHeroicBossClear(boss(BossConstants.HARD_ZAKUM_BODY, chr));
            assertEquals("no solo credit for the one who stayed", 0, proofs("Zakum"));

            chr.setParty(null);
            Instance solo = admitted(FIGHT_MAP, chr);
            fieldOf(solo, FIGHT_MAP).recordHeroicBossClear(boss(BossConstants.HARD_ZAKUM_BODY, chr));
            assertEquals("a solo admission is a solo clear", 1, proofs("Zakum"));
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    /** A boss that dies in that field: to a kill (die(true)) or to its time running out (die(false)). */
    private static Mob dying(int templateId, Char attacker, Field field) {
        Mob mob = boss(templateId, attacker);
        mob.setField(field);
        return mob;
    }

    @Test
    public void theInteractiveKillRecordsTheProofAndTheCooldownStillAppliesButExpiryCountsForNothing()
            throws Exception {
        FeatureOverrides.setWorld(INTERACTIVE.getVal(), Map.of(Feature.BOSS_COOLDOWNS, true, Feature.BURNING, false));
        Char chr = enrolled(OTHER_USER, INTERACTIVE);
        BurningEventService.get().reconcile(Instant.now());
        try {
            Instance expired = admitted(FIGHT_MAP, chr);
            dying(BossConstants.VELLUM_CHAOS, chr, fieldOf(expired, FIGHT_MAP)).die(false);
            assertEquals("a boss whose time ran out is no clear", 0, proofs("Vellum"));

            chr.getAccount().getBossCooldowns().clear();
            chr.setParty(null);
            Instance fight = admitted(FIGHT_MAP, chr);
            dying(BossConstants.VELLUM_CHAOS, chr, fieldOf(fight, FIGHT_MAP)).die(true);
            assertEquals(1, proofs("Vellum"));
            assertTrue("the world's ordinary boss cooldown still applies", chr.getAccount().isOnBossCooldown(
                    BossCooldown.VellumHard, ServerFeatures.forCharacter(chr)));
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    @Test
    public void anInteractivePracticeKillMeetsTheObjectiveWithoutCrestsCooldownOrReward() throws Exception {
        FeatureOverrides.setWorld(INTERACTIVE.getVal(), Map.of(Feature.BOSS_COOLDOWNS, true, Feature.BURNING, false));
        Char chr = enrolled(OTHER_USER, INTERACTIVE);
        BurningEventService.get().reconcile(Instant.now());
        try {
            chr.setBossPractice(true);
            Instance fight = admitted(FIGHT_MAP, chr);
            dying(BossConstants.LUCID_REWARD_BOX_HARD, chr, fieldOf(fight, FIGHT_MAP)).die(true);

            assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + ItemBurningProgress.PROOFS_TABLE
                    + " WHERE boss = 'Lucid' AND difficulty = 'Hard' AND practice"));
            assertEquals("practice gives no crests", 0, crests(chr));
            assertTrue("practice sets no cooldown", chr.getAccount().getBossCooldowns().isEmpty());
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    @Test
    public void theScriptEnteredBossesKeepThePracticeFlagFromTheBossWindow() throws Exception {
        Char chr = f.character(USER, HEROIC, HERO, TOP_LEVEL);
        chr.setBossPractice(true);
        var instance = new Instance(chr);

        assertTrue("the window's practice choice is held until the entry script makes the instance",
                instance.wasBossPracticeParticipant(chr.getId()));
    }

    /** Lucid (Easy)'s Defeat quest of the Challenger World mission (challenger-missions.tsv) */
    private static final int LUCID_EASY_DEFEAT = 506093;
    private static final int SEASON = 4;

    @Test
    public void bossClearReachesBothEngines() throws Exception {
        FeatureOverrides.setWorld(INTERACTIVE.getVal(), Map.of(Feature.BOSS_COOLDOWNS, false, Feature.BURNING, false,
                Feature.CHALLENGER_WORLD, true));
        Char chr = enrolled(OTHER_USER, INTERACTIVE);
        recordAll(chr, CHAOS_ZAKUM, CHAOS_VELLUM, NORMAL_LOTUS);
        for (int stage = 1; stage <= 3; stage++) {
            assertEquals("stage " + stage, ActionResult.APPLIED, claim(chr, stage));
        }
        assertEquals("no Easy Lucid yet", ActionResult.INELIGIBLE, claim(chr, 4));
        Quest defeat = QuestData.createQuestFromId(LUCID_EASY_DEFEAT);
        defeat.setStatus(QuestStatus.Started);
        chr.getQuestManager().addQuest(defeat);
        BurningEventService.get().reconcile(Instant.now());
        LocalDateTime now = ChallengerSeason.nowUtc();
        try (MockedStatic<ChallengerSeason> season = mockStatic(ChallengerSeason.class, CALLS_REAL_METHODS)) {
            season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(1),
                    now.plusDays(1), now.minusDays(1), now.plusDays(1), 5, 64));
            chr.setParty(null);
            Instance fight = admitted(FIGHT_MAP, chr);
            Field field = fieldOf(fight, FIGHT_MAP);
            chr.setField(field);
            dying(BossConstants.LUCID_REWARD_BOX_EASY, chr, field).die(true);

            assertEquals("the 8-stage boss proof", 1, proofs("Lucid"));
            assertTrue("v272's Challenger World mission", chr.getQuestManager()
                    .hasQuestCompleted(LUCID_EASY_DEFEAT));
            assertEquals("stage 4 needs Easy Lucid, now met", ActionResult.APPLIED, claim(chr, 4));
            assertEquals(4, stage(chr));
        } finally {
            f.clear();
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    private List<List<Object>> rows(String sql) throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, sql);
        }
    }
}
