package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.events.BurningEventClaims;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.events.BurningEventProgress;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunWorlds;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.*;

/**
 * A run's Hyper burn on the disposable database, through the server's own service, enrollment and both EXP paths: a
 * run open at the real clock, the burn the enrollment writes, and the clock moved across the run's end. Every row this
 * test makes uses ids from 2_000_003_000 up.
 */
public class BurningEventLevelingIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId WORLD = WorldId.Euboot;
    private static final int FIRST_ID = 2_000_003_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int HERO = 112;
    private static final int MEGA_BURNINATOR = 2534000;
    private static final String SCOPES = "burning-event:%";
    private static final String MEDAL_QUESTS = "job-medal-quests";

    private Instant start;
    private Instant end;
    private int nextId = FIRST_ID + 100;
    private long[] curve;
    private Supplier<Instant> realClock;
    private Runnable realAllowance;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.wz();
        // what tearDown puts back is taken first, so a failing setUp can't leave the statics null
        curve = GameConstants.charExp.clone();
        realClock = BurningModule.useClock(Instant::now);
        realAllowance = BurningTestClock.memoryAllowance();
        Arrays.fill(GameConstants.charExp, 1000L);
        clear();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + WORLD.getVal());
        db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) VALUES ("
                + WORLD.getVal() + ", 'W" + WORLD.getVal() + "', 'heroic', 1, TRUE)");
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.BURNING, true));
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        start = now.minus(Duration.ofHours(1));
        end = now.plus(Duration.ofDays(14));
        // no world runs in a test, so the server's open-world gate would refuse it; the singleton reads the run after
        new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED).schedule(
                RunDraft.of("Burning", Set.of(WORLD.getVal()), Set.of(Track.HYPER_MAX, Track.BEYOND), start, end,
                        BurningEventData.PROFILE_ID), start.minusSeconds(60));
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
            if (curve != null) {
                System.arraycopy(curve, 0, GameConstants.charExp, 0, curve.length);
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
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM " + SwordieCoinRewards.TABLE + " WHERE accid BETWEEN " + FIRST_ID + " AND " + LAST_ID);
        db.clearCharacters(FIRST_ID, LAST_ID);
    }

    /** A stored character of its own login, made during the run (new) or long before it (existing). */
    private Char character(int level, boolean madeDuringTheRun) throws Exception {
        int id = nextId++;
        long created = madeDuringTheRun ? start.plusSeconds(60).toEpochMilli()
                : start.minus(Duration.ofDays(90)).toEpochMilli();
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + id + "," + WORLD.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + id + ","
                        + id + "," + id + "," + created + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        Char chr = WorldTestUtil.player(new World(WORLD, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        chr.setId(id);
        chr.setUserId(id);
        Account acc = new Account(id, WORLD.getVal());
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
        chr.getBaseStats().put(BaseStat.expR, 100L); // no EXP-rate bonus: both paths get the same amount
        medalsDone(chr);
        return chr;
    }

    /** The class's job medal quests done already, so a level up hands out no medal (the item data isn't loaded). */
    private static void medalsDone(Char chr) {
        for (DataTable.Row row : DataTable.read(MEDAL_QUESTS).rows()) {
            if (Arrays.asList(row.str("jobs").split(",")).contains(String.valueOf(HERO))) {
                int quest = Integer.parseInt(row.str("quest"));
                chr.getQuestManager().getQuests().put(quest, new Quest(quest, QuestStatus.Completed));
            }
        }
    }

    private static EventContext context(Char chr, Track track) {
        return BurningEventService.get().context(chr, track, Instant.now()).orElseThrow();
    }

    private static void enroll(Char chr, Track track) {
        assertEquals(ActionResult.APPLIED, BurningEventEnrollment.enroll(chr, context(chr, track)));
    }

    private static void at(Instant instant) {
        BurningModule.useClock(() -> instant);
    }

    private static void place(Char chr, int level, long exp) {
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setExp(exp);
    }

    /** @return {level, exp} after ordinary EXP, and the detached plan's for the same character and amount */
    private static long[][] bothPaths(Char chr, int level, long amount) {
        place(chr, level, 900);
        ArcaneExperience.Plan plan = ArcaneExperience.prepare(chr, amount);
        chr.addExpNoMsg(amount);
        long[] ordinary = {chr.getLevel(), chr.getAvatarData().getCharacterStat().getExp()};
        return new long[][]{ordinary, {plan.level(), plan.exp()}};
    }

    @Test
    public void ordinaryAndDetachedExpAgreeOnBothSidesOfTheRunsEnd() throws Exception {
        Char chr = character(250, false);
        enroll(chr, Track.HYPER_MAX);
        assertEquals("the EXP rate stays out of the comparison", 100, chr.getTotalStat(BaseStat.expR));

        at(end.minusMillis(1));
        long[][] before = bothPaths(chr, 255, 2200);
        assertArrayEquals("255 -> 260, then 261 and 262 without a bonus", new long[]{262, 100}, before[0]);
        assertArrayEquals(before[0], before[1]);

        at(end);
        long[][] atEnd = bothPaths(chr, 255, 2200);
        assertArrayEquals("no bonus once the run has ended; the EXP still counts", new long[]{258, 100}, atEnd[0]);
        assertArrayEquals(atEnd[0], atEnd[1]);
        assertEquals(BurningModule.TYPE_NONE, chr.getAvatarData().getCharacterStat().getBurningType());

        at(end.plus(Duration.ofDays(1)));
        long[][] after = bothPaths(chr, 255, 2200);
        assertArrayEquals(new long[]{258, 100}, after[0]);
        assertArrayEquals(after[0], after[1]);
    }

    @Test
    public void aRunHyperCharacterPastItsCapGetsNoBeyondRewardNorBeyondSkill() throws Exception {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of(Feature.BURNING, true, Feature.BURNING_SKILLS, true,
                Feature.BURNING_LEVEL_REWARDS, true));
        Char chr = character(220, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        place(chr, 259, 0);

        chr.addExpNoMsg(2000);

        assertEquals("259 -> 260 -> 261, no bonus past the run's cap", 261, chr.getLevel());
        assertTrue("the run's Hyper burn is done at its cap", cs.isBurningEnded());
        assertTrue(BurningModule.isRunBurn(chr));
        assertNull("no v272 Beyond on top", BurningModule.activeKind(cs));
        assertFalse(BurningModule.isBurningNow(cs));
        assertTrue(BurningRewards.due(cs, 259, 261).isEmpty());
        for (BurningRewards.Reward r : BurningRewards.all()) {
            if (r.kind() == BurningWindows.Kind.BEYOND) {
                assertFalse("Beyond step " + r.level(), BurningRewards.claimed(chr.getAccount().getId(), r));
            }
        }
        BurningWindows.Window beyond = BurningWindows.of(BurningWindows.Kind.BEYOND);
        assertFalse("no Beyond passive", chr.hasSkill(beyond.skill()));
        assertEquals(chr.getName() + " isn't burning.", BurningModule.getEndBlocker(chr));
    }

    @Test
    public void theRunBurnIsReadFromMemoryNotFromTheDatabase() throws Exception {
        Char chr = character(230, false);
        enroll(chr, Track.HYPER_MAX);
        db.sql("DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE, "DELETE FROM "
                + BurningEventStore.ENROLLMENTS_TABLE);

        assertEquals(4, BurningModule.getExtraLevels(chr, 231));
        assertEquals(230, chr.getAvatarData().getCharacterStat().getBurningStartLevel());
    }

    @Test
    public void unreadableDesignationsKeepTheRunBurnAndAreReadAgainAtTheNextLevelUp() throws Exception {
        Char chr = character(230, false);
        enroll(chr, Track.HYPER_MAX);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        int type = cs.getBurningType();
        // a new login: the designations aren't read yet
        int id = chr.getId();
        chr.setId(id + 1);
        chr.getBurningEvents();
        chr.setId(id);
        assertFalse(chr.getBurningEvents().isLoaded());

        BurningEventClaims.Faults old = BurningEventProgress.useReadFaults(point -> {
            throw new SQLException("test: the designations can't be read");
        });
        try {
            place(chr, 230, 900);
            chr.addExpNoMsg(200);
            assertEquals("the level up the run can't be confirmed for gives no extra levels", 231, chr.getLevel());
            BurningModule.syncRunBurn(chr);
            assertEquals("the run burn is kept", type, cs.getBurningType());
            assertTrue(BurningModule.isRunBurn(chr));
            assertFalse(cs.isBurningEnded());
            assertFalse(chr.getBurningEvents().isLoaded());
        } finally {
            BurningEventProgress.useReadFaults(old);
        }

        place(chr, 231, 900);
        chr.addExpNoMsg(200);
        assertEquals("read again: the run's extra levels come back", 236, chr.getLevel());
        assertTrue(chr.getBurningEvents().isLoaded());
        assertEquals(type, cs.getBurningType());
    }

    @Test
    public void aRunBurnCanNotBeEndedEarlyAndEndsWithItsRun() throws Exception {
        Char chr = character(230, false);
        enroll(chr, Track.HYPER_MAX);

        assertEquals(chr.getName() + "'s event Burning can't be ended early.", BurningModule.getEndBlocker(chr));
        assertNotNull(BurningModule.endBurning(chr));
        assertFalse(chr.getAvatarData().getCharacterStat().isBurningEnded());

        at(end);
        assertEquals(chr.getName() + " isn't burning.", BurningModule.getEndBlocker(chr));
        assertEquals(BurningModule.TYPE_NONE, chr.getAvatarData().getCharacterStat().getBurningType());
    }

    @Test
    public void aBurninatorMakesNoRunParticipantAndCanNotStackOnOne() throws Exception {
        Char chr = character(15, false);

        assertNull(BurningModule.useBurninator(chr, MEGA_BURNINATOR));

        assertEquals(BurningModule.TYPE_HYPER_MAX, chr.getAvatarData().getCharacterStat().getBurningType());
        assertFalse(BurningModule.isRunBurn(chr));
        assertEquals(0L, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE));
        assertTrue(chr.getBurningEvents().enrollments().isEmpty());

        Char designated = character(15, true);
        enroll(designated, Track.HYPER_MAX);
        assertNotNull(BurningModule.useBurninator(designated, MEGA_BURNINATOR));
        assertTrue(BurningModule.isRunBurn(designated));
        assertEquals(15, designated.getAvatarData().getCharacterStat().getBurningStartLevel());
    }
}
