package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.SettingChange;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.CharDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

/**
 * Enrollment on the disposable database: one Heroic and one Interactive registry world in one run, characters of one
 * login in both, and fault injection around the commit. Every row this test makes uses ids from 2_000_001_000 up.
 */
public class BurningEventEnrollmentIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final WorldId HEROIC = WorldId.Euboot;
    private static final WorldId INTERACTIVE = WorldId.ArcaneKR;
    private static final int OTHER_WORLD = WorldId.Bera.getVal();
    private static final WorldId UNTOUCHED = WorldId.Aurora;
    private static final String NEW_MAX_LEVEL = "hyper.new_max_level";
    private static final int NEW_RANGE_END = 100;
    private static final int ABOVE_THE_RANGE = 150;
    private static final int FIRST_ID = 2_000_001_000;
    private static final int LAST_ID = FIRST_ID + 999;
    /** where the server's own save numbers the rows of the characters it makes in this class */
    private static final int SAVED_IDS = FIRST_ID + 500;
    private static final int USER = FIRST_ID;
    private static final int LATE_USER = FIRST_ID + 1;
    private static final int OTHER_USER = FIRST_ID + 2;
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int FACE = 20000;
    private static final int HAIR = 30000;
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant AT = START.plus(Duration.ofHours(6));
    private static final long BEFORE_THE_RUN = START.minus(Duration.ofDays(90)).toEpochMilli();
    private static final long DURING_THE_RUN = START.plus(Duration.ofHours(1)).toEpochMilli();
    private static final String SCOPES = "burning-event:%";
    private static final int SWITCH_BURNER_LEVEL = 150;
    private static final int HYPER_LEVEL = 220;
    private static final int BEYOND_LEVEL = 262;
    private static final int ACCOUNT_LIMIT = 5;

    private BurningEventData profile;
    private BurningEventService service;
    private BurningEventRun run;
    private int nextId = FIRST_ID + 100;

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.writeWithItem(folder.getRoot().toPath());
        db.sql("DROP TABLE IF EXISTS " + RunOverrideStore.TABLE);
        db.migrate(RunOverrideStore.MIGRATION);
        db.migrate(BurningEventEnrollment.CHARACTERS_MIGRATION);
        clear();
        for (WorldId world : List.of(HEROIC, INTERACTIVE)) {
            // a row another class left behind would make the insert fail
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', '"
                    + (world == HEROIC ? "heroic" : "interactive") + "', 1, TRUE)");
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, true));
        }
        service = new BurningEventService(profile);
        run = service.schedule(new RunDraft("Burning", Set.of(HEROIC.getVal(), INTERACTIVE.getVal()),
                Set.of(Track.HYPER_MAX, Track.BEYOND, Track.ITEM_BURNING_PLUS), START, END, END, END,
                BurningEventData.PROFILE_ID), NOW, "admin");
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clear();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + HEROIC.getVal() + ", "
                + INTERACTIVE.getVal() + ", " + UNTOUCHED.getVal() + ")");
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM " + SwordieCoinRewards.TABLE + " WHERE accid BETWEEN " + FIRST_ID + " AND " + LAST_ID);
        db.clearCharacters(FIRST_ID, LAST_ID, FIRST_ID, LAST_ID);
    }

    /** A stored character of the login in that world, and the object the server would hold for it. */
    private Char character(int user, WorldId world, int level, Long createdAtMs) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job,name) VALUES(" + id + "," + level + "," + HERO + ",'Burn" + id
                        + "')",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + user + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + user + ","
                        + id + "," + id + "," + (createdAtMs == null ? "NULL" : createdAtMs) + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        return loaded(id, user, world, level);
    }

    /** The server's object for a stored character, as a new login would load it. */
    private static Char loaded(int id, int user, WorldId world, int level) {
        WorldType type = world == HEROIC ? WorldType.Reboot : WorldType.Normal;
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, type));
        chr.setId(id);
        chr.setUserId(user);
        chr.setAccount(new Account(id, world.getVal()));
        chr.getAvatarData().getCharacterStat().setId(id);
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        chr.getAvatarData().getCharacterStat().setName("Burn" + id);
        return chr;
    }

    private static Connection open() throws SQLException {
        return HikariCPDataSource.getConnection();
    }

    private BurningEventEnrollment enrollment() {
        return enrollment(BurningEventEnrollment.NO_FAULTS, BurningEventEnrollmentIntegrationTest::open);
    }

    private BurningEventEnrollment enrollment(BurningEventEnrollment.Faults faults,
                                              EconomicTransaction.Connections connections) {
        return new BurningEventEnrollment(connections, faults, () -> AT);
    }

    private EventContext context(Char chr, Track track) {
        return service.context(chr, track, AT).orElseThrow();
    }

    private ActionResult enroll(Char chr, Track track) {
        return enrollment().apply(chr, context(chr, track));
    }

    private long count(String table) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + table);
    }

    private List<List<Object>> enrollments() throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT user_id, track, character_id, world_id, enrolled_level, "
                    + "creation_evidence, character_created_at_ms, state FROM " + BurningEventStore.ENROLLMENTS_TABLE
                    + " ORDER BY user_id, track");
        }
    }

    private List<List<Object>> recipients() throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT track, seq, character_id, world_id, enrolled_level, "
                    + "release_reason FROM " + BurningEventEnrollment.RECIPIENTS_TABLE + " ORDER BY track, seq");
        }
    }

    private void delete(Char chr, boolean hook) throws Exception {
        db.sql("DELETE FROM characters WHERE id = " + chr.getId());
        if (hook) {
            try (Connection con = open()) {
                BurningEventEnrollment.onCharacterDeleted(HeroicTestDatabase.callerTransaction(con), chr.getId());
                con.commit();
            }
        }
    }

    private static void completeQuest(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = new Quest(questId, QuestStatus.Completed);
        qm.getQuests().put(questId, quest);
    }

    /** A connection whose commit runs, then reports a failure as a lost acknowledgement would. */
    private static Connection acknowledgementLost(Connection real) {
        return (Connection) Proxy.newProxyInstance(BurningEventEnrollmentIntegrationTest.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    try {
                        Object result = method.invoke(real, args);
                        if (method.getName().equals("commit")) {
                            throw new SQLException("the acknowledgement was lost");
                        }
                        return result;
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    /** A connection whose commit fails before it reaches the database. */
    private static Connection commitFails(Connection real) {
        return (Connection) Proxy.newProxyInstance(BurningEventEnrollmentIntegrationTest.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    if (method.getName().equals("commit")) {
                        throw new SQLException("the commit failed");
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    @Test
    public void anExistingCharacterEnrollsOnceAndKeepsItsEnrollmentLevel() throws Exception {
        Char chr = character(USER, HEROIC, 235, BEFORE_THE_RUN);
        List<List<Object>> allowances;
        try (Connection con = db.open()) {
            allowances = HeroicTestDatabase.rows(con, "SELECT * FROM " + SwordieCoinRewards.TABLE + " ORDER BY 1");
        }

        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
        assertEquals(ActionResult.ALREADY_APPLIED, enroll(chr, Track.HYPER_MAX));

        assertEquals(List.of(List.of(USER, Track.HYPER_MAX.name(), chr.getId(), HEROIC.getVal(), 235, "EXISTING",
                BEFORE_THE_RUN, "ENROLLED")), enrollments());
        assertEquals(1, recipients().size());
        BurningEventEnrollment.Enrollment held = chr.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX)
                .orElseThrow();
        assertEquals(235, held.enrolledLevel());
        assertEquals(CreationEvidence.EXISTING, held.evidence());
        assertEquals(AT, held.enrolledAt());
        // the legacy burn allowance is a different thing: nothing of it is spent or seeded
        try (Connection con = db.open()) {
            assertEquals(allowances, HeroicTestDatabase.rows(con, "SELECT * FROM " + SwordieCoinRewards.TABLE
                    + " ORDER BY 1"));
        }
        // the run's burn is v272's own burn on the character, so the client, skills and counts see one burn
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_HYPER_MAX, cs.getBurningType());
        assertEquals(235, cs.getBurningStartLevel());
        assertFalse(cs.isBurningEnded());
        assertTrue(BurningModule.isRunBurn(chr));
    }

    @Test
    public void aCharacterMadeDuringTheRunEnrollsAsNew() throws Exception {
        Char chr = character(USER, INTERACTIVE, 12, DURING_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));

        assertEquals(List.of(List.of(USER, Track.HYPER_MAX.name(), chr.getId(), INTERACTIVE.getVal(), 12, "NEW",
                DURING_THE_RUN, "ENROLLED")), enrollments());
    }

    @Test
    public void aCharacterWithoutACreationRecordIsAnExistingOne() throws Exception {
        Char low = character(USER, HEROIC, 10, null);
        Char high = character(OTHER_USER, HEROIC, 210, null);

        assertEquals(ActionResult.INELIGIBLE, enroll(low, Track.HYPER_MAX));
        assertEquals(ActionResult.APPLIED, enroll(high, Track.HYPER_MAX));

        assertEquals("UNKNOWN", enrollments().get(0).get(5));
        assertNull(enrollments().get(0).get(6));
    }

    @Test
    public void aLoginMadeDuringTheRunJoinsIt() throws Exception {
        Char chr = character(LATE_USER, INTERACTIVE, 1, DURING_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void oneLoginGetsOneHyperDesignationAcrossItsWorlds() throws Exception {
        Char heroic = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        Char interactive = character(USER, INTERACTIVE, 15, DURING_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(heroic, Track.HYPER_MAX));
        assertEquals(ActionResult.INELIGIBLE, enroll(interactive, Track.HYPER_MAX));

        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertTrue(interactive.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isEmpty());
    }

    @Test
    public void simultaneousEnrollmentsInTwoWorldsTakeOneDesignation() throws Exception {
        Char heroic = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        Char interactive = character(USER, INTERACTIVE, 15, DURING_THE_RUN);
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BurningEventEnrollment paused = enrollment(point -> {
            if (point.equals(BurningEventEnrollment.FAULT_WRITTEN)) {
                written.countDown();
                try {
                    if (!release.await(30, TimeUnit.SECONDS)) {
                        throw new SQLException("never released");
                    }
                } catch (InterruptedException e) {
                    throw new SQLException(e);
                }
            }
        }, BurningEventEnrollmentIntegrationTest::open);
        EventContext heroicContext = context(heroic, Track.HYPER_MAX);
        EventContext interactiveContext = context(interactive, Track.HYPER_MAX);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<ActionResult> first = pool.submit(() -> paused.apply(heroic, heroicContext));
            assertTrue(written.await(30, TimeUnit.SECONDS));
            Future<ActionResult> second = pool.submit(() -> enrollment().apply(interactive, interactiveContext));
            Thread.sleep(500);
            assertFalse("the second world must wait for the first world's transaction", second.isDone());
            release.countDown();

            assertEquals(ActionResult.APPLIED, first.get(30, TimeUnit.SECONDS));
            assertEquals(ActionResult.INELIGIBLE, second.get(30, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        assertEquals(List.of(List.of(USER, Track.HYPER_MAX.name(), heroic.getId(), HEROIC.getVal(), 220, "EXISTING",
                BEFORE_THE_RUN, "ENROLLED")), enrollments());
        assertEquals(1, recipients().size());
    }

    @Test
    public void hyperAndBeyondAreSeparateDesignations() throws Exception {
        Char hyper = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        Char beyond = character(USER, INTERACTIVE, 262, BEFORE_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(hyper, Track.HYPER_MAX));
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        assertEquals(ActionResult.INELIGIBLE, enroll(character(USER, HEROIC, 264, BEFORE_THE_RUN), Track.BEYOND));

        assertEquals(2, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void aFailedSaveChangesNothingAndCanBeRetried() throws Exception {
        Char chr = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        BurningEventEnrollment failing = enrollment(point -> {
            if (point.equals(BurningEventEnrollment.FAULT_WRITTEN)) {
                throw new SQLException("disk full");
            }
        }, BurningEventEnrollmentIntegrationTest::open);

        assertEquals(ActionResult.RETRY, failing.apply(chr, context(chr, Track.HYPER_MAX)));

        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(0, count(BurningEventEnrollment.RECIPIENTS_TABLE));
        assertFalse(CharacterMutation.isQuarantined(chr));
        assertTrue(chr.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isEmpty());
        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
    }

    @Test
    public void aCommitThatFailsIsRetryable() throws Exception {
        Char chr = character(USER, INTERACTIVE, 220, BEFORE_THE_RUN);

        assertEquals(ActionResult.RETRY, enrollment(BurningEventEnrollment.NO_FAULTS,
                () -> commitFails(open())).apply(chr, context(chr, Track.HYPER_MAX)));

        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertFalse(CharacterMutation.isQuarantined(chr));
        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
    }

    @Test
    public void aLostCommitAcknowledgementIsReconciled() throws Exception {
        Char chr = character(USER, HEROIC, 220, BEFORE_THE_RUN);

        assertEquals(ActionResult.APPLIED, enrollment(BurningEventEnrollment.NO_FAULTS,
                () -> acknowledgementLost(open())).apply(chr, context(chr, Track.HYPER_MAX)));

        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(1, count(BurningEventEnrollment.RECIPIENTS_TABLE));
        assertTrue(chr.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isPresent());
        assertEquals(ActionResult.ALREADY_APPLIED, enroll(chr, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void anUnknownOutcomeQuarantinesTheCharacterUntilItLogsInAgain() throws Exception {
        Char chr = character(USER, INTERACTIVE, 220, BEFORE_THE_RUN);
        AtomicInteger opened = new AtomicInteger();
        EconomicTransaction.Connections unreachable = () -> {
            if (opened.getAndIncrement() > 0) {
                throw new SQLException("the database went away");
            }
            return acknowledgementLost(open());
        };

        assertEquals(ActionResult.RETRY, enrollment(BurningEventEnrollment.NO_FAULTS, unreachable)
                .apply(chr, context(chr, Track.HYPER_MAX)));

        assertTrue(CharacterMutation.isQuarantined(chr));
        // nothing unconfirmed was published: what the object reports now is read back from the commit
        assertFalse(chr.getBurningEvents().isLoaded());
        assertTrue(chr.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isPresent());
        assertEquals(ActionResult.RETRY, enroll(chr, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));

        Char again = loaded(chr.getId(), USER, INTERACTIVE, 220);
        assertTrue(again.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isPresent());
        assertEquals(ActionResult.ALREADY_APPLIED, enroll(again, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void aDeletedHyperCharacterCanBeReplacedAndItsClaimsStayUsed() throws Exception {
        Char first = character(USER, HEROIC, 230, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(first, Track.HYPER_MAX));
        db.sql("INSERT INTO " + BurningEventStore.CLAIMS_TABLE + " (run_id, user_id, track, claim_key, character_id, "
                + "world_id, state, created_at_ms) VALUES (" + run.id() + ", " + USER + ", '" + Track.HYPER_MAX.name()
                + "', 'level:240', " + first.getId() + ", " + HEROIC.getVal() + ", 'APPLIED', " + AT.toEpochMilli()
                + ")");

        delete(first, true);
        assertEquals("RELEASED", enrollments().get(0).get(7));
        Char replacement = character(USER, INTERACTIVE, 20, DURING_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(replacement, Track.HYPER_MAX));

        assertEquals(List.of(List.of(USER, Track.HYPER_MAX.name(), replacement.getId(), INTERACTIVE.getVal(), 20,
                "NEW", DURING_THE_RUN, "ENROLLED")), enrollments());
        assertEquals(List.of(
                List.of(Track.HYPER_MAX.name(), 1, first.getId(), HEROIC.getVal(), 230, "DELETED"),
                new ArrayList<>(Arrays.asList(Track.HYPER_MAX.name(), 2, replacement.getId(),
                        INTERACTIVE.getVal(), 20, null))), recipients());
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE
                + " WHERE claim_key = 'level:240' AND character_id = " + first.getId()));
    }

    @Test
    public void aDeletionTheHookMissedIsReleasedAtTheNextEnrollment() throws Exception {
        Char first = character(USER, HEROIC, 230, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(first, Track.HYPER_MAX));

        delete(first, false);
        Char replacement = character(USER, HEROIC, 240, BEFORE_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(replacement, Track.HYPER_MAX));
        assertEquals("DELETED", recipients().get(0).get(5));
        assertEquals(replacement.getId(), enrollments().get(0).get(2));
    }

    @Test
    public void theHookReleasesNothingWhileTheCharacterExists() throws Exception {
        Char chr = character(USER, HEROIC, 230, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
        List<List<Object>> before = enrollments();

        try (Connection con = open()) {
            BurningEventEnrollment.onCharacterDeleted(HeroicTestDatabase.callerTransaction(con), chr.getId());
            con.commit();
        }

        assertEquals(before, enrollments());
        assertEquals(ActionResult.INELIGIBLE, enroll(character(USER, INTERACTIVE, 210, BEFORE_THE_RUN),
                Track.HYPER_MAX));
    }

    @Test
    public void beyondAndItemParticipationOutliveTheCharacter() throws Exception {
        Char beyond = character(USER, HEROIC, 262, BEFORE_THE_RUN);
        Char item = character(USER, INTERACTIVE, 220, DURING_THE_RUN);
        completeQuest(item, BurningEventTestProfile.ITEM_PREREQUISITE_QUEST);
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        assertEquals(ActionResult.APPLIED, enroll(item, Track.ITEM_BURNING_PLUS));
        List<List<Object>> before = enrollments();

        delete(beyond, true);
        delete(item, true);
        Char nextBeyond = character(USER, HEROIC, 263, BEFORE_THE_RUN);
        Char nextItem = character(USER, INTERACTIVE, 230, DURING_THE_RUN);
        completeQuest(nextItem, BurningEventTestProfile.ITEM_PREREQUISITE_QUEST);

        assertEquals(ActionResult.INELIGIBLE, enroll(nextBeyond, Track.BEYOND));
        assertEquals(ActionResult.INELIGIBLE, enroll(nextItem, Track.ITEM_BURNING_PLUS));
        assertEquals(before, enrollments());
    }

    @Test
    public void aSpoofedOwnerEnrollsNothing() throws Exception {
        Char mine = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        Char theirs = character(OTHER_USER, HEROIC, 220, BEFORE_THE_RUN);
        EventContext theirContext = context(theirs, Track.HYPER_MAX);

        // a context made for another character
        assertEquals(ActionResult.INELIGIBLE, enrollment().apply(mine, theirContext));
        // the object claims another login than the database records
        Char liar = loaded(theirs.getId(), USER, HEROIC, 220);
        assertEquals(ActionResult.INELIGIBLE, enrollment().apply(liar, context(liar, Track.HYPER_MAX)));
        // the object claims an account the character isn't in
        Char wrongAccount = loaded(mine.getId(), USER, HEROIC, 220);
        wrongAccount.setAccount(new Account(theirs.getId(), HEROIC.getVal()));
        assertEquals(ActionResult.INELIGIBLE, enrollment().apply(wrongAccount,
                context(wrongAccount, Track.HYPER_MAX)));
        // the object claims another world of the run than the account is in
        Char otherWorld = loaded(mine.getId(), USER, INTERACTIVE, 220);
        assertEquals(ActionResult.INELIGIBLE, enrollment().apply(otherWorld, context(otherWorld, Track.HYPER_MAX)));

        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void enrollmentIsOpenOnlyWhileTheRunIsActiveWhateverTheBurningSetting() throws Exception {
        Char chr = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        EventContext ctx = context(chr, Track.HYPER_MAX);

        assertEquals(ActionResult.INELIGIBLE, new BurningEventEnrollment(BurningEventEnrollmentIntegrationTest::open,
                BurningEventEnrollment.NO_FAULTS, () -> START.minusSeconds(1)).apply(chr, ctx));
        assertEquals(ActionResult.INELIGIBLE, new BurningEventEnrollment(BurningEventEnrollmentIntegrationTest::open,
                BurningEventEnrollment.NO_FAULTS, () -> END).apply(chr, ctx));
        // a world outside the run
        Char elsewhere = loaded(chr.getId(), USER, WorldId.Bera, 220);
        assertEquals(ActionResult.INELIGIBLE, enrollment().apply(elsewhere, new EventContext(run, profile,
                Track.HYPER_MAX, USER, chr.getId(), OTHER_WORLD, AT)));
        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));

        // the run governs the burn in its worlds: the world's switch is not consulted
        FeatureOverrides.setWorld(HEROIC.getVal(), Map.of(Feature.BURNING, false));
        assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void aWorldSwitchBurnIsNotEnrolledAndIsNotChanged() throws Exception {
        Char chr = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        cs.setBurningStartLevel(200);

        assertEquals(ActionResult.INELIGIBLE, enroll(chr, Track.HYPER_MAX));
        assertEquals("This character is burning already: one burn at a time.",
                enrollment().join(chr, context(chr, Track.HYPER_MAX)).reason());
        assertEquals(BurningModule.TYPE_HYPER_MAX, cs.getBurningType());
        assertEquals(200, cs.getBurningStartLevel());
        assertFalse(cs.isBurningEnded());
        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void theServerRecordsACreationOnceAndOlderCharactersStayUnknown() throws Exception {
        Char made = character(USER, HEROIC, 1, null);
        Char historical = character(OTHER_USER, HEROIC, 1, null);
        Instant createdAt = Instant.ofEpochMilli(DURING_THE_RUN);
        made.setCreatedAt(createdAt);

        CharDao.recordCreation(made);
        made.setCreatedAt(createdAt.plus(Duration.ofDays(1)));
        CharDao.recordCreation(made);
        CharDao.recordCreation(historical);

        assertEquals(DURING_THE_RUN, db.scalar("SELECT created_at_ms FROM characters WHERE id = " + made.getId()));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM characters WHERE created_at_ms IS NULL AND id = "
                + historical.getId()));
    }

    @Test
    public void aCharacterTheServerMakesIsRecordedSavedAndReloadedAsNew() throws Exception {
        // the save numbers new rows itself: inside this class's range, which clear() takes away again
        for (String table : List.of("characters", "inventories", "avatardata", "characterstats", "extendsp")) {
            db.sql("ALTER TABLE " + table + " AUTO_INCREMENT = " + SAVED_IDS);
        }
        Instant before = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Char made = made();
        Char madeAlone = made();

        save(() -> new CharDao().saveOrUpdate(made.getAccount(), made));
        save(() -> new CharDao().saveOrUpdate(madeAlone));
        Instant after = Instant.now();

        for (Char chr : List.of(made, madeAlone)) {
            assertTrue("saved", chr.getId() >= FIRST_ID);
            long stored = db.scalar("SELECT created_at_ms FROM characters WHERE id = " + chr.getId());
            assertEquals(chr.getCreatedAt().toEpochMilli(), stored);
            assertFalse(chr.getCreatedAt().isBefore(before) || chr.getCreatedAt().isAfter(after));
            Char reloaded = new CharDao().getById(chr.getId());
            assertEquals(chr.getCreatedAt(), reloaded.getCreatedAt());
        }
        // a character from before the server kept the record loads with none
        db.sql("UPDATE characters SET created_at_ms = NULL WHERE id = " + made.getId());
        assertNull(new CharDao().getById(made.getId()).getCreatedAt());
    }

    /** A character as the creation screen makes it, in an account of its own. */
    private Char made() throws Exception {
        int account = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0", "REPLACE INTO accounts(id,userid,worldid) VALUES(" + account + "," + USER
                + "," + INTERACTIVE.getVal() + ")", "SET FOREIGN_KEY_CHECKS=1");
        Char chr = new Char(new Account(account, INTERACTIVE.getVal()), "Made" + account, 0, 0,
                JobEnum.BEGINNER.getJobId(), (short) 0, (byte) 0, (byte) 0, FACE, HAIR, new int[]{FACE, HAIR});
        chr.setUserId(USER);
        return chr;
    }

    /** Saves; parts these test characters don't have may fail on their own after the characters row is written. */
    private static void save(Runnable save) {
        try {
            save.run();
        } catch (DatabaseException e) {
            assertFalse(e.getMessage(), e.getMessage().contains("characters row"));
        }
    }

    @Test
    public void aDesignationWithoutHistoryStillBelongsToItsCharacter() throws Exception {
        Char chr = character(USER, HEROIC, 220, BEFORE_THE_RUN);
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, state, state_changed_at_ms) VALUES ("
                + run.id() + ", " + USER + ", '" + Track.ITEM_BURNING_PLUS.name() + "', " + chr.getId() + ", "
                + HEROIC.getVal() + ", 220, " + AT.toEpochMilli() + ", 'EXISTING', 'ENROLLED', " + AT.toEpochMilli()
                + ")");

        BurningEventEnrollment.Enrollment held = chr.getBurningEvents().enrollment(run.id(), Track.ITEM_BURNING_PLUS)
                .orElseThrow();

        assertEquals(0, held.recipient());
        assertEquals(220, held.enrolledLevel());
    }

    @Test
    public void theCharacterSelectDialogEnrollsInARunningEvent() throws Exception {
        Char chr = character(USER, INTERACTIVE, 220, BEFORE_THE_RUN);
        Char outside = loaded(nextId++, USER, WorldId.Bera, 220);

        assertEquals(Optional.of(ActionResult.APPLIED), enrollment().atCharacterSelect(service, chr, Track.HYPER_MAX));
        assertEquals(Optional.empty(), enrollment().atCharacterSelect(service, outside, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    /** Saves a run's settings while it is active, as the host's page does. */
    private void save(BurningEventRun target, Track event, String key, String value) throws Exception {
        assertEquals(RunPhase.ACTIVE, target.phase(AT));
        service.saveSettings(target.id(), service.run(target.id()).orElseThrow().revision(), event,
                List.of(new SettingChange(RunOverrideStore.Scope.RULE, key, value, false)), AT, "admin");
    }

    /** A second run, of the same event in a world of its own, that keeps the shipped settings. */
    private BurningEventRun untouchedRun() throws Exception {
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + UNTOUCHED.getVal(),
                "INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) VALUES ("
                        + UNTOUCHED.getVal() + ", 'W" + UNTOUCHED.getVal() + "', 'interactive', 1, TRUE)");
        FeatureOverrides.setWorld(UNTOUCHED.getVal(), Map.of(Feature.BURNING, true));
        return service.schedule(new RunDraft("Untouched", Set.of(UNTOUCHED.getVal()), Set.of(Track.HYPER_MAX), START,
                END, END, END, BurningEventData.PROFILE_ID), NOW, "admin");
    }

    @Test
    public void aRunsJoinRangeDecidesEnrollment() throws Exception {
        BurningEventRun untouched = untouchedRun();
        save(run, Track.HYPER_MAX, NEW_MAX_LEVEL, String.valueOf(NEW_RANGE_END));
        Char above = character(USER, INTERACTIVE, ABOVE_THE_RANGE, DURING_THE_RUN);
        Char within = character(OTHER_USER, INTERACTIVE, NEW_RANGE_END, DURING_THE_RUN);
        Char elsewhere = character(LATE_USER, UNTOUCHED, ABOVE_THE_RANGE, DURING_THE_RUN);

        assertEquals(ActionResult.INELIGIBLE, enroll(above, Track.HYPER_MAX));
        assertTrue(above.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isEmpty());
        assertEquals(0, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(ActionResult.APPLIED, enroll(within, Track.HYPER_MAX));
        assertEquals(ActionResult.APPLIED, enroll(elsewhere, Track.HYPER_MAX));

        assertEquals(untouched.id(), context(elsewhere, Track.HYPER_MAX).run().id());
        assertEquals(ABOVE_THE_RANGE, elsewhere.getBurningEvents().enrollment(untouched.id(), Track.HYPER_MAX)
                .orElseThrow().enrolledLevel());
        assertEquals(2, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void aJoinedCharacterStaysJoinedAfterTheRangeChanges() throws Exception {
        Char joined = character(USER, INTERACTIVE, ABOVE_THE_RANGE, DURING_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(joined, Track.HYPER_MAX));

        save(run, Track.HYPER_MAX, NEW_MAX_LEVEL, String.valueOf(NEW_RANGE_END));

        assertEquals(ActionResult.ALREADY_APPLIED, enroll(joined, Track.HYPER_MAX));
        assertEquals(ABOVE_THE_RANGE, joined.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).orElseThrow()
                .enrolledLevel());
        assertEquals(List.of(List.of(USER, Track.HYPER_MAX.name(), joined.getId(), INTERACTIVE.getVal(),
                ABOVE_THE_RANGE, "NEW", DURING_THE_RUN, "ENROLLED")), enrollments());
        Char later = character(OTHER_USER, INTERACTIVE, ABOVE_THE_RANGE, DURING_THE_RUN);
        assertEquals(ActionResult.INELIGIBLE, enroll(later, Track.HYPER_MAX));
        assertEquals(1, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    /** Sets the run's burn limit while it is still scheduled, as the host's page does. */
    private void burnLimit(EventSettings.LimitScope scope, int characters) throws Exception {
        assertEquals(RunPhase.SCHEDULED, run.phase(NOW));
        service.saveSettings(run.id(), service.run(run.id()).orElseThrow().revision(), Track.HYPER_MAX, List.of(
                new SettingChange(RunOverrideStore.Scope.RULE, EventSettings.LIMIT_SCOPE, scope.name(), false),
                new SettingChange(RunOverrideStore.Scope.RULE, EventSettings.MAX_CHARACTERS,
                        String.valueOf(characters), false)), NOW, "admin");
    }

    /** A world's account of the login, whose character list the server holds. */
    private Account account(int user, WorldId world) throws Exception {
        Account account = new Account(nextId++, world.getVal());
        db.sql("SET FOREIGN_KEY_CHECKS=0", "REPLACE INTO accounts(id,userid,worldid) VALUES(" + account.getId() + ","
                + user + "," + world.getVal() + ")", "SET FOREIGN_KEY_CHECKS=1");
        return account;
    }

    /** A stored character of that account, in the account's character list. */
    private Char inAccount(Account account, int user, WorldId world, int level) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job,name) VALUES(" + id + "," + level + "," + HERO + ",'Burn" + id
                        + "')",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + user + ","
                        + account.getId() + "," + id + "," + BEFORE_THE_RUN + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = loaded(id, user, world, level);
        account.addCharacter(chr);
        return chr;
    }

    /** A character of the account that burns by the world's switch, not by the run. */
    private Char switchBurner(Account account, int user, WorldId world) throws Exception {
        Char chr = inAccount(account, user, world, SWITCH_BURNER_LEVEL);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        cs.setBurningStartLevel(SWITCH_BURNER_LEVEL);
        return chr;
    }

    /** An enrollment that stops after writing its rows until it is released. */
    private BurningEventEnrollment pausedAfterWriting(CountDownLatch written, CountDownLatch release) {
        return enrollment(point -> {
            if (point.equals(BurningEventEnrollment.FAULT_WRITTEN)) {
                written.countDown();
                try {
                    if (!release.await(30, TimeUnit.SECONDS)) {
                        throw new SQLException("never released");
                    }
                } catch (InterruptedException e) {
                    throw new SQLException(e);
                }
            }
        }, BurningEventEnrollmentIntegrationTest::open);
    }

    @Test
    public void loginScopeOnePerLogin() throws Exception {
        Char heroic = character(USER, HEROIC, HYPER_LEVEL, BEFORE_THE_RUN);
        Char interactive = character(USER, INTERACTIVE, HYPER_LEVEL, BEFORE_THE_RUN);
        Char beyond = character(USER, INTERACTIVE, BEYOND_LEVEL, BEFORE_THE_RUN);

        assertEquals(ActionResult.APPLIED, enroll(heroic, Track.HYPER_MAX));
        BurningEventEnrollment.Answer second = enrollment().answer(interactive, context(interactive, Track.HYPER_MAX));

        assertEquals(ActionResult.INELIGIBLE, second.result());
        assertTrue(second.reason(), second.reason().startsWith("This login's Hyper Burning MAX character of this run "
                + "is #b" + heroic.getName() + "#k"));
        assertEquals(second.reason(), BurningEventEnrollment.blocker(interactive, context(interactive, Track.HYPER_MAX)));
        // each event has its own: the login's Beyond character is another place
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        assertEquals(2, count(BurningEventStore.ENROLLMENTS_TABLE));
    }

    @Test
    public void accountWorldFive() throws Exception {
        burnLimit(EventSettings.LimitScope.ACCOUNT_WORLD, ACCOUNT_LIMIT);
        Account account = account(USER, INTERACTIVE);
        Char switched = switchBurner(account, USER, INTERACTIVE);
        List<Char> hyper = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            hyper.add(inAccount(account, USER, INTERACTIVE, HYPER_LEVEL));
        }
        Char beyond = inAccount(account, USER, INTERACTIVE, BEYOND_LEVEL);

        // a run burner is also a burning character on the account's list: it counts once
        for (Char chr : hyper) {
            assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
        }
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        assertEquals(ACCOUNT_LIMIT, BurningModule.getActiveBurningChars(account, 0).size());

        Char sixth = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        BurningEventEnrollment.Answer refused = enrollment().answer(sixth, context(sixth, Track.HYPER_MAX));
        assertEquals(ActionResult.INELIGIBLE, refused.result());
        assertTrue(refused.reason(), refused.reason().startsWith("Your account already has " + ACCOUNT_LIMIT
                + " Burning characters in this world"));
        assertTrue(refused.reason(), refused.reason().contains(switched.getName()));
        assertTrue(refused.reason(), refused.reason().contains(hyper.get(0).getName()));
        assertEquals(refused.reason(), BurningEventEnrollment.blocker(sixth, context(sixth, Track.HYPER_MAX)));
        assertTrue(sixth.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).isEmpty());

        // the login's account in another world of the run has places of its own
        assertEquals(ActionResult.APPLIED, enroll(character(USER, HEROIC, HYPER_LEVEL, BEFORE_THE_RUN),
                Track.HYPER_MAX));

        // a deleted Hyper character frees its place, and its replacement takes it
        Char gone = hyper.get(0);
        account.getCharacters().remove(gone);
        delete(gone, true);
        assertEquals(ActionResult.APPLIED, enroll(sixth, Track.HYPER_MAX));
        assertEquals(5, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE character_id = " + gone.getId()));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE + " WHERE state = '"
                + BurningEventEnrollment.Enrollment.State.ENROLLED.name() + "' AND character_id = " + sixth.getId()));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventEnrollment.RECIPIENTS_TABLE
                + " WHERE release_reason = 'DELETED' AND character_id = " + gone.getId()));
        // the login's fifth recipient of the event: three here, one in the other world, then this one
        assertEquals(5, sixth.getBurningEvents().enrollment(run.id(), Track.HYPER_MAX).orElseThrow().recipient());
    }

    /** The account the login screen holds for that login in that world. */
    private Account loginAccount(int user, WorldId world) throws Exception {
        Account account = account(user, world);
        User login = new User();
        login.setId(user);
        account.setUser(login);
        return account;
    }

    @Test
    public void aLoginWhosePlaceIsTakenIsNotOfferedTheBurnForANewCharacter() throws Exception {
        Account account = loginAccount(USER, HEROIC);
        Account other = loginAccount(OTHER_USER, HEROIC);
        assertNull(BurningEventEnrollment.newCharacterBlocker(service, account, Track.HYPER_MAX, AT));

        Char holder = character(USER, INTERACTIVE, HYPER_LEVEL, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(holder, Track.HYPER_MAX));

        String reason = BurningEventEnrollment.newCharacterBlocker(service, account, Track.HYPER_MAX, AT);
        assertNotNull(reason);
        assertTrue(reason, reason.startsWith("This login's Hyper Burning MAX character of this run is #b"
                + holder.getName() + "#k"));
        assertNull(BurningEventEnrollment.newCharacterBlocker(service, other, Track.HYPER_MAX, AT));
        assertNull(BurningEventEnrollment.newCharacterBlocker(service, account, Track.HYPER_MAX, END.plusSeconds(1)));
    }

    @Test
    public void anAccountWorldAtItsMostIsNotOfferedTheBurnForANewCharacter() throws Exception {
        Account account = loginAccount(USER, INTERACTIVE);
        fivePlacesTaken(account);

        String reason = BurningEventEnrollment.newCharacterBlocker(service, account, Track.HYPER_MAX, AT);
        assertNotNull(reason);
        assertTrue(reason, reason.startsWith("Your account already has " + ACCOUNT_LIMIT + " Burning characters"));
        assertNull(BurningEventEnrollment.newCharacterBlocker(service, loginAccount(USER, HEROIC), Track.HYPER_MAX,
                AT));
    }

    /** Five of the account's places taken: a world-switch burner, three Hyper and one Beyond run burner. */
    private List<Char> fivePlacesTaken(Account account) throws Exception {
        burnLimit(EventSettings.LimitScope.ACCOUNT_WORLD, ACCOUNT_LIMIT);
        List<Char> res = new ArrayList<>(List.of(switchBurner(account, USER, INTERACTIVE)));
        for (int i = 0; i < 3; i++) {
            Char chr = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
            assertEquals(ActionResult.APPLIED, enroll(chr, Track.HYPER_MAX));
            res.add(chr);
        }
        Char beyond = inAccount(account, USER, INTERACTIVE, BEYOND_LEVEL);
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        res.add(beyond);
        return res;
    }

    @Test
    public void accountWorldADeletedBeyondCharacterFreesItsPlace() throws Exception {
        Account account = account(USER, INTERACTIVE);
        Char beyond = fivePlacesTaken(account).get(4);
        Char sixth = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        assertEquals(ActionResult.INELIGIBLE, enroll(sixth, Track.HYPER_MAX));

        account.getCharacters().remove(beyond);
        delete(beyond, true);

        assertNull(BurningEventEnrollment.blocker(sixth, context(sixth, Track.HYPER_MAX)));
        assertEquals(ActionResult.APPLIED, enroll(sixth, Track.HYPER_MAX));
    }

    @Test
    public void accountWorldARunBurnerAtItsCapFreesItsPlace() throws Exception {
        Account account = account(USER, INTERACTIVE);
        Char capped = fivePlacesTaken(account).get(1);
        Char sixth = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        Char switching = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        String full = "Your account already has " + ACCOUNT_LIMIT + " Burning characters";
        assertTrue(BurningModule.getBlocker(switching, BurningModule.TYPE_TERA).startsWith(full));

        // what a level up to the run's cap leaves on the stat
        CharacterStat cs = capped.getAvatarData().getCharacterStat();
        cs.setLevel(BurningModule.HYPER_MAX_LEVEL);
        cs.setBurningEnded(true);

        String worldSwitch = BurningModule.getBlocker(switching, BurningModule.TYPE_TERA);
        assertTrue(String.valueOf(worldSwitch), worldSwitch == null || !worldSwitch.startsWith(full));
        assertNull(BurningEventEnrollment.blocker(sixth, context(sixth, Track.HYPER_MAX)));
        assertEquals(ActionResult.APPLIED, enroll(sixth, Track.HYPER_MAX));
    }

    @Test
    public void loginScopeKeepsADeletedBeyondCharactersPlace() throws Exception {
        Char beyond = character(USER, HEROIC, BEYOND_LEVEL, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(beyond, Track.BEYOND));
        delete(beyond, true);
        Char next = character(USER, INTERACTIVE, BEYOND_LEVEL, BEFORE_THE_RUN);

        BurningEventEnrollment.Answer refused = enrollment().answer(next, context(next, Track.BEYOND));

        assertEquals(ActionResult.INELIGIBLE, refused.result());
        assertEquals("This login's Burning Beyond character of this run was deleted.", refused.reason());
    }

    @Test
    public void aRefusalNeverNamesACharacterByItsNumber() throws Exception {
        burnLimit(EventSettings.LimitScope.LOGIN, 2);
        Char kept = character(USER, HEROIC, BEYOND_LEVEL, BEFORE_THE_RUN);
        Char gone = character(USER, HEROIC, BEYOND_LEVEL, BEFORE_THE_RUN);
        assertEquals(ActionResult.APPLIED, enroll(kept, Track.BEYOND));
        assertEquals(ActionResult.APPLIED, enroll(gone, Track.BEYOND));
        delete(gone, true);
        Char third = character(USER, INTERACTIVE, BEYOND_LEVEL, BEFORE_THE_RUN);

        BurningEventEnrollment.Answer refused = enrollment().answer(third, context(third, Track.BEYOND));

        assertEquals(ActionResult.INELIGIBLE, refused.result());
        assertFalse(refused.reason(), refused.reason().contains(String.valueOf(gone.getId())));
        assertTrue(refused.reason(), refused.reason().contains(kept.getName()));
        assertTrue(refused.reason(), refused.reason().contains("a deleted character"));
    }

    @Test
    public void migrationTwiceIsHarmless() throws Exception {
        db.migrate(BurningEventEnrollment.CHARACTERS_MIGRATION);
        db.migrate(BurningEventEnrollment.CHARACTERS_MIGRATION);

        assertEquals(List.of("run_id", "user_id", "track", "character_id"),
                primaryKey(BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(List.of("run_id", "user_id", "track", "seq"), primaryKey(BurningEventEnrollment.RECIPIENTS_TABLE));
        assertEquals(List.of("run_id", "user_id", "track", "claim_key"), primaryKey(BurningEventStore.CLAIMS_TABLE));
        // the history keeps every recipient of a place, the deleted ones too: no key ties it to a place's row
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM information_schema.referential_constraints WHERE "
                + "constraint_schema = DATABASE() AND table_name = '" + BurningEventEnrollment.RECIPIENTS_TABLE
                + "' AND referenced_table_name = '" + BurningEventStore.ENROLLMENTS_TABLE + "'"));
    }

    private List<String> primaryKey(String table) throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT column_name FROM information_schema.key_column_usage WHERE "
                    + "table_schema = DATABASE() AND table_name = '" + table + "' AND constraint_name = 'PRIMARY' "
                    + "ORDER BY ordinal_position").stream().map(row -> ((String) row.get(0)).toLowerCase()).toList();
        }
    }

    /** Four of the account's five places taken: three run burners and a world-switch burner. */
    private Account fourPlacesTaken() throws Exception {
        burnLimit(EventSettings.LimitScope.ACCOUNT_WORLD, ACCOUNT_LIMIT);
        Account account = account(USER, INTERACTIVE);
        switchBurner(account, USER, INTERACTIVE);
        for (int i = 0; i < 3; i++) {
            assertEquals(ActionResult.APPLIED, enroll(inAccount(account, USER, INTERACTIVE, HYPER_LEVEL),
                    Track.HYPER_MAX));
        }
        return account;
    }

    @Test
    public void simultaneousEnrollAtLimit() throws Exception {
        Account account = fourPlacesTaken();
        Char hyper = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        Char beyond = inAccount(account, USER, INTERACTIVE, BEYOND_LEVEL);
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BurningEventEnrollment paused = pausedAfterWriting(written, release);
        EventContext hyperContext = context(hyper, Track.HYPER_MAX);
        EventContext beyondContext = context(beyond, Track.BEYOND);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<ActionResult> first = pool.submit(() -> paused.apply(hyper, hyperContext));
            assertTrue(written.await(30, TimeUnit.SECONDS));
            Future<ActionResult> second = pool.submit(() -> enrollment().apply(beyond, beyondContext));
            Thread.sleep(500);
            assertFalse("the fifth place is decided one enrollment at a time", second.isDone());
            release.countDown();

            assertEquals(ActionResult.APPLIED, first.get(30, TimeUnit.SECONDS));
            assertEquals(ActionResult.INELIGIBLE, second.get(30, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        assertEquals(4, count(BurningEventStore.ENROLLMENTS_TABLE));
        assertTrue(beyond.getBurningEvents().enrollment(run.id(), Track.BEYOND).isEmpty());
    }

    @Test
    public void aWorldSwitchBurnWaitsForTheEnrollmentOfTheFifthPlace() throws Exception {
        Account account = fourPlacesTaken();
        Char enrolling = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        Char switching = inAccount(account, USER, INTERACTIVE, HYPER_LEVEL);
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BurningEventEnrollment paused = pausedAfterWriting(written, release);
        EventContext ctx = context(enrolling, Track.HYPER_MAX);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<ActionResult> first = pool.submit(() -> paused.apply(enrolling, ctx));
            assertTrue(written.await(30, TimeUnit.SECONDS));
            // Tera Burning is a world-switch burn no run holds
            Future<String> second = pool.submit(() -> BurningModule.startBurning(switching, BurningModule.TYPE_TERA));
            Thread.sleep(500);
            assertFalse("a world-switch burn waits for the enrollment's decision", second.isDone());
            release.countDown();

            assertEquals(ActionResult.APPLIED, first.get(30, TimeUnit.SECONDS));
            String refused = second.get(30, TimeUnit.SECONDS);
            assertNotNull(refused);
            assertTrue(refused, refused.startsWith("Your account already has " + ACCOUNT_LIMIT + " Burning characters"));
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        assertEquals(BurningModule.TYPE_NONE, switching.getAvatarData().getCharacterStat().getBurningType());
    }
}
