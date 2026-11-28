package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunWorlds;
import net.swordie.ms.world.events.SettingChange;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.CharDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tera Blink under a run on the disposable database: v272's World Inside the Hat is the engine, the run's Hyper
 * Burning MAX character is the only one let in, and each mission it completes pays the run's mission EXP once, its row
 * committed before the EXP. Where no run holds Tera Blink, the hat is v272's. Every row this test makes uses ids from
 * 2_000_008_000 up.
 */
public class TeraBlinkIntegrationTest {
    private static final String EXP_PRESET = "271.5";

    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId RUN_WORLD = WorldId.Euboot;
    private static final WorldId OTHER_WORLD = WorldId.ArcaneKR;
    private static final int FIRST_ID = 2_000_008_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int HERO = 112;
    private static final int SECOND_JOB_QUEST = 102433;
    private static final int SECOND_JOB_MISSION = 5;
    private static final int SECOND_JOB_TARGET_LEVEL = 50;
    private static final int ELITE_BOSS_QUEST = 102447;
    private static final int ELITE_BOSS_MISSION = 19;
    private static final int ELITE_BOSS_TARGET_LEVEL = 200;
    private static final int FOURTH_JOB_QUEST = 102439;
    private static final int FOURTH_JOB_TARGET_LEVEL = 120;
    private static final int LOOK_QUEST = 102440;
    private static final int NECKLACE_QUEST = 102441;
    private static final int NECKLACE_TARGET_LEVEL = 160;
    /** where a character starts the fourth job mission */
    private static final int LEVEL_MISSIONS_START = 100;
    private static final int THREADS = 4;
    private static final int HAIR = 30000;
    private static final String MISSIONS_AWAY = TeraBlinkRun.MISSIONS_TABLE + "_away";
    private static final String SCOPES = "burning-event:%";
    private static final String MEDAL_QUESTS = "job-medal-quests";
    /** the record GMS keeps of a rewarded mission (exp=1) */
    private static final String REWARDED_KEY = "exp";
    private static final String REWARDED = "1";

    private BurningEventRun run;
    private int nextId = FIRST_ID + 100;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.dats();
        clear();
        for (WorldId world : List.of(RUN_WORLD, OTHER_WORLD)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', 'interactive', 1, TRUE)");
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant end = now.plus(Duration.ofDays(14));
        // the 271.5 preset: the EXP rule these tests check
        run = new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED).scheduleFrom(
                new RunDraft("Tera", Set.of(RUN_WORLD.getVal()), Set.of(Track.HYPER_MAX, Track.TERA_BLINK),
                        now.minus(Duration.ofHours(1)), end, end.plus(Duration.ofDays(7)),
                        end.plus(Duration.ofDays(8)), BurningEventData.PROFILE_ID),
                now.minus(Duration.ofHours(2)), "", null, EXP_PRESET).run();
        BurningEventService.get().reconcile(now);
    }

    @After
    public void tearDown() throws Exception {
        try {
            clear();
        } finally {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + RUN_WORLD.getVal() + ", "
                    + OTHER_WORLD.getVal() + ")");
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + TeraBlinkRun.MISSIONS_TABLE,
                "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, LAST_ID);
        db.sql("DELETE FROM beauty_albums WHERE charid BETWEEN " + FIRST_ID + " AND " + LAST_ID);
    }

    /** A stored character of its own login at that level, and the server's object for it. */
    private Char character(WorldId world, int level) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + id + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + id + ","
                        + id + "," + id + "," + Instant.now().toEpochMilli() + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        return loaded(id, world, level);
    }

    private static Char loaded(int id, WorldId world, int level) {
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal));
        chr.setId(id);
        chr.setUserId(id);
        Account acc = new Account(id, world.getVal());
        acc.setUnion(new Union());
        chr.setAccount(acc);
        acc.getCharacters().add(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setId(id);
        cs.setLevel(level);
        cs.setJob(HERO);
        cs.setName("Hat" + id);
        chr.setField(new Field(HyperBlink.FIELD));
        chr.getBaseStats().put(BaseStat.expR, 100L);
        medalsDone(chr);
        return chr;
    }

    /** The class's job medal quests done already, so a level up hands out no medal (the item data isn't loaded). */
    private static void medalsDone(Char chr) {
        for (DataTable.Row row : DataTable.read(MEDAL_QUESTS).rows()) {
            if (Arrays.asList(row.str("jobs").split(",")).contains(String.valueOf(HERO))) {
                completed(chr, Integer.parseInt(row.str("quest")));
            }
        }
    }

    /** The run's committed Hyper Burning MAX designation of the character. */
    private Char enrolled(Char chr) throws Exception {
        return enrolledAt(chr, Instant.now());
    }

    private Char enrolledAt(Char chr, Instant enrolledAt) throws Exception {
        long at = enrolledAt.toEpochMilli();
        db.sql("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE + " (run_id, user_id, track, character_id, "
                + "world_id, enrolled_level, enrolled_at_ms, creation_evidence, character_created_at_ms, state, "
                + "state_changed_at_ms) VALUES (" + run.id() + ", " + chr.getUserId() + ", '" + Track.HYPER_MAX.name()
                + "', " + chr.getId() + ", " + RUN_WORLD.getVal() + ", 10, " + at + ", 'NEW', " + at + ", 'ENROLLED', "
                + at + ")");
        return chr;
    }

    private static void completed(Char chr, int questId) {
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, QuestStatus.Completed));
    }

    private static void started(Char chr, int questId) {
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, QuestStatus.Started));
    }

    private EventContext context(Char chr) {
        return TeraBlinkRun.context(chr).orElseThrow();
    }

    /** Saves through the server's save path; parts these test characters don't hold fail on their own. */
    private static String save(Char chr) {
        try {
            new CharDao().saveOrUpdate(chr.getAccount(), chr);
            return "";
        } catch (DatabaseException e) {
            return e.getMessage();
        }
    }

    /** The character as the next login reads it: its stored level and EXP. */
    private Char stored(Char chr) throws Exception {
        int level = (int) db.scalar("SELECT level FROM characterstats WHERE id = " + chr.getId());
        Char login = loaded(chr.getId(), RUN_WORLD, level);
        login.getAvatarData().getCharacterStat().setExp(db.scalar("SELECT exp FROM characterstats WHERE id = "
                + chr.getId()));
        return login;
    }

    /** The character, with an EXP path that fails after the EXP is added. */
    private static Char failingExp(Char like) {
        World world = like.getWorld();
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void addQuestExp(long amount) {
                super.addQuestExp(amount);
                throw new IllegalStateException("the EXP message can't be sent");
            }
        };
        chr.setAvatarData(like.getAvatarData());
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(like.getId());
        chr.setUserId(like.getUserId());
        chr.setAccount(like.getAccount());
        chr.getAccount().getCharacters().remove(like);
        chr.getAccount().getCharacters().add(chr);
        chr.setField(like.getField());
        chr.getBaseStats().put(BaseStat.expR, 100L);
        medalsDone(chr);
        return chr;
    }

    private long state(Char chr, String state) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId() + " AND state = '" + state + "'");
    }

    private long rows(Char chr) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId());
    }

    /** The level and EXP the same character reaches by the ordinary EXP path alone. */
    private static long[] byOrdinaryExp(int id, int level, long exp) {
        Char twin = loaded(id, OTHER_WORLD, level);
        twin.addQuestExp(exp);
        CharacterStat cs = twin.getAvatarData().getCharacterStat();
        return new long[]{cs.getLevel(), cs.getExp()};
    }

    private static long[] levelAndExp(Char chr) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        return new long[]{cs.getLevel(), cs.getExp()};
    }

    private static long shippedExp(int mission) {
        return TeraBlinkMissions.missions(BurningEventService.get().profile()).get(mission).exp();
    }

    @Test
    public void entryNeedsRunHyperCharacter() throws Exception {
        Char outsider = character(RUN_WORLD, 10);
        EventContext ctx = context(outsider);
        assertNotNull("not the run's Hyper Burning MAX character: refused", TeraBlinkRun.refusal(outsider, ctx));
        assertNotNull("nor one v272's hat lets in", TeraBlinkRun.rule(outsider).refusal());
        assertFalse("so the way in is shut to it", HyperBlink.enter(outsider));
        assertNull("no warp", outsider.getInstance());

        Char hyper = enrolled(character(RUN_WORLD, 10));
        assertNull("the run's Hyper Burning MAX character enters", TeraBlinkRun.refusal(hyper, context(hyper)));
        assertTrue(TeraBlinkRun.rule(hyper).governs());
        assertNull(TeraBlinkRun.rule(hyper).refusal());
        assertEquals(TeraBlinkRun.entrySeconds(context(hyper).profile()) / 60, TeraBlinkRun.rule(hyper)
                .entryMinutes());
    }

    @Test
    public void noRunKeepsV272() throws Exception {
        Char chr = character(OTHER_WORLD, 30);
        assertTrue("no run holds Tera Blink here", TeraBlinkRun.context(chr).isEmpty());
        assertFalse(TeraBlinkRun.rule(chr).governs());
        completed(chr, SECOND_JOB_QUEST);
        HyperBlink.reward(chr, SECOND_JOB_QUEST);
        assertEquals("v272's target level", SECOND_JOB_TARGET_LEVEL, chr.getLevel());
        assertEquals("no run row", 0, rows(chr));
    }

    @Test
    public void missionPaysExpOncePerRun() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long exp = TeraBlinkRun.missionExp(context(chr).profile(), shippedExp(SECOND_JOB_MISSION));
        long[] expected = byOrdinaryExp(chr.getId(), 30, exp);

        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals(ActionResult.ALREADY_APPLIED, TeraBlinkRun.completeMission(chr, context(chr),
                SECOND_JOB_MISSION));

        assertEquals("one row", 1, rows(chr));
        assertEquals("the EXP once, by the ordinary path", expected[0], levelAndExp(chr)[0]);
        assertEquals(expected[1], levelAndExp(chr)[1]);
        assertEquals(exp, db.scalar("SELECT exp FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId()));
        assertEquals("given, not yet saved", 1, state(chr, "UNPUBLISHED"));
        save(chr);
        assertArrayEquals("the save stores the gain", levelAndExp(chr), levelAndExp(stored(chr)));
        assertEquals("with its row", 1, state(chr, "PUBLISHED"));
        assertTrue(chr.getTeraBlinkGains().given().isEmpty());
        assertEquals("so the next login pays nothing again", 0, TeraBlinkRun.replayUnpublished(stored(chr)));
    }

    @Test
    public void aGiveThatFailsAfterTheCommitIsPaidOnceAtTheNextLogin() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long exp = TeraBlinkRun.missionExp(context(chr).profile(), shippedExp(SECOND_JOB_MISSION));
        long[] before = levelAndExp(chr);
        TeraBlinkRun failing = new TeraBlinkRun(HikariCPDataSource::getConnection, at -> {
            if (at.equals(TeraBlinkRun.FAULT_PUBLISH)) {
                throw new IllegalStateException("the EXP can't reach the character");
            }
        }, Instant::now);

        assertEquals("recorded: the next login pays it", ActionResult.APPLIED,
                failing.complete(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals(before[1], levelAndExp(chr)[1]);
        assertTrue("the stale character is never saved", CharacterMutation.isQuarantined(chr));
        assertEquals("the quarantined object reconnects first", ActionResult.RETRY,
                TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals(1, state(chr, "UNPUBLISHED"));

        Char login = loaded(chr.getId(), RUN_WORLD, 30);
        long[] expected = byOrdinaryExp(chr.getId(), 30, exp);
        assertEquals(1, TeraBlinkRun.replayUnpublished(login));
        assertEquals("paid once", expected[0], levelAndExp(login)[0]);
        assertEquals(expected[1], levelAndExp(login)[1]);
        assertEquals("not twice on one object", 0, TeraBlinkRun.replayUnpublished(login));
        save(chr);
        assertArrayEquals("the quarantined object was not saved", before, levelAndExp(stored(chr)));
        save(login);
        assertEquals(1, state(chr, "PUBLISHED"));
        Char next = stored(chr);
        assertArrayEquals(expected, levelAndExp(next));
        assertEquals("a login after the save replays nothing", 0, TeraBlinkRun.replayUnpublished(next));
    }

    @Test
    public void aGiveThatFailsAfterChangingTheStatsIsNeverSavedAndPaidOnceAtTheNextLogin() throws Exception {
        Char chr = enrolled(failingExp(character(RUN_WORLD, 30)));
        completed(chr, SECOND_JOB_QUEST);
        long exp = TeraBlinkRun.missionExp(context(chr).profile(), shippedExp(SECOND_JOB_MISSION));
        long[] before = levelAndExp(chr);
        long[] expected = byOrdinaryExp(chr.getId(), 30, exp);

        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        assertArrayEquals("the EXP reached the object before the failure", expected, levelAndExp(chr));
        assertTrue(CharacterMutation.isQuarantined(chr));
        save(chr);
        assertArrayEquals("the logout save stores nothing of it", before, levelAndExp(stored(chr)));

        Char login = stored(chr);
        assertEquals(1, TeraBlinkRun.replayUnpublished(login));
        assertArrayEquals("paid once", expected, levelAndExp(login));
        save(login);
        assertEquals(0, TeraBlinkRun.replayUnpublished(stored(chr)));
        assertArrayEquals(expected, levelAndExp(stored(chr)));
    }

    @Test
    public void aMarkThatFailsFailsTheStatsWithItAndTheNextLoginPaysOnce() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long[] before = levelAndExp(chr);
        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        long[] given = levelAndExp(chr);
        db.sql("RENAME TABLE " + TeraBlinkRun.MISSIONS_TABLE + " TO " + MISSIONS_AWAY);
        String failure;
        try {
            failure = save(chr);
        } finally {
            db.sql("RENAME TABLE " + MISSIONS_AWAY + " TO " + TeraBlinkRun.MISSIONS_TABLE);
        }
        assertTrue(failure, failure.contains("avatarData"));
        assertArrayEquals("the stats did not commit without their mark", before, levelAndExp(stored(chr)));
        assertEquals(1, state(chr, "UNPUBLISHED"));

        Char login = stored(chr);
        assertEquals(1, TeraBlinkRun.replayUnpublished(login));
        assertArrayEquals("paid once", given, levelAndExp(login));
    }

    @Test
    public void inTheSavesOwnUnitOfWorkTheMarkCommitsOrRollsBackWithTheStats() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        FeatureOverrides.set(Map.of(Feature.ATOMIC_CHAR_SAVE, true));
        try {
            save(chr);
        } finally {
            FeatureOverrides.clear();
        }
        boolean statsStored = Arrays.equals(levelAndExp(chr), levelAndExp(stored(chr)));
        assertEquals("the mark is where the stats are", statsStored ? 1 : 0, state(chr, "PUBLISHED"));
        assertEquals(statsStored, chr.getTeraBlinkGains().given().isEmpty());
        Char login = stored(chr);
        TeraBlinkRun.replayUnpublished(login);
        assertArrayEquals("paid exactly once either way", levelAndExp(chr), levelAndExp(login));
    }

    @Test
    public void expRuleDoesNotSetTargetLevel() throws Exception {
        int level = 160;
        Char chr = enrolled(character(RUN_WORLD, level));
        started(chr, ELITE_BOSS_QUEST);
        Char twin = loaded(chr.getId(), OTHER_WORLD, level);
        started(twin, ELITE_BOSS_QUEST);
        twin.getQuestManager().completeQuest(ELITE_BOSS_QUEST);
        twin.addQuestExp(TeraBlinkRun.missionExp(context(chr).profile(), shippedExp(ELITE_BOSS_MISSION)));

        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        HyperBlink.reward(chr, ELITE_BOSS_QUEST);

        assertNotEquals("not v272's target level", ELITE_BOSS_TARGET_LEVEL, chr.getLevel());
        assertEquals("where the mission's EXP takes it", twin.getLevel(), chr.getLevel());
        assertEquals(twin.getAvatarData().getCharacterStat().getExp(), chr.getAvatarData().getCharacterStat().getExp());
        assertEquals(1, rows(chr));
    }

    @Test
    public void aMissionNotCompletedPaysNothing() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        started(chr, SECOND_JOB_QUEST);
        long[] before = levelAndExp(chr);
        assertEquals(ActionResult.INELIGIBLE, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals(0, rows(chr));
        assertEquals(before[1], levelAndExp(chr)[1]);
    }

    /** The run's target-level rule: the run's LEVEL setting, as v272's preset ships it. */
    private void levelRule() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE + " WHERE run_id = " + run.id() + " AND item_key = '"
                + EventSettings.MISSION_RULE + "'");
        BurningEventService.get().reconcile(Instant.now());
    }

    private long levelTo(Char chr) throws Exception {
        return db.scalar("SELECT level_to FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId());
    }

    @Test
    public void levelRuleSetsTargetLevel() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        assertTrue("the run governs its character's hat", TeraBlinkRun.rule(chr).governs());
        assertEquals(TeraBlinkRun.MissionReward.TARGET_LEVEL, TeraBlinkRun.missionReward(chr));
        started(chr, ELITE_BOSS_QUEST);

        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        HyperBlink.reward(chr, ELITE_BOSS_QUEST);

        assertTrue("the mission's level: " + chr.getLevel(), chr.getLevel() >= ELITE_BOSS_TARGET_LEVEL);
        assertEquals("the run's row, committed before the level", 1, rows(chr));
        assertEquals(ELITE_BOSS_TARGET_LEVEL, levelTo(chr));
        assertEquals("no mission EXP", 0, db.scalar("SELECT exp FROM " + TeraBlinkRun.MISSIONS_TABLE
                + " WHERE character_id = " + chr.getId()));
        int reached = chr.getLevel();
        HyperBlink.reward(chr, ELITE_BOSS_QUEST);
        assertEquals("once per run", reached, chr.getLevel());
        assertEquals(1, rows(chr));
    }

    private static String rewarded(Char chr, int questId) {
        return chr.getScriptManager().getQRValue(questId, REWARDED_KEY);
    }

    @Test
    public void aLevelMissionThatCantCommitStaysUnrewardedAndPaysOnTheNextTry() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        started(chr, ELITE_BOSS_QUEST);
        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        TeraBlinkRun real = TeraBlinkRun.useServer(new TeraBlinkRun(HikariCPDataSource::getConnection, at -> {
            if (at.equals(TeraBlinkRun.FAULT_WRITTEN)) {
                throw new SQLException("fault at " + at);
            }
        }, Instant::now));
        try {
            HyperBlink.reward(chr, ELITE_BOSS_QUEST);
        } finally {
            TeraBlinkRun.useServer(real);
        }
        assertEquals("no level", 160, chr.getLevel());
        assertNotEquals("not marked rewarded, so it can pay again", REWARDED, rewarded(chr, ELITE_BOSS_QUEST));
        assertEquals(0, rows(chr));

        assertEquals("the next login pays it", 1, HyperBlink.rewardUnsettled(chr));
        assertTrue(chr.getLevel() >= ELITE_BOSS_TARGET_LEVEL);
        assertEquals(REWARDED, rewarded(chr, ELITE_BOSS_QUEST));
        assertEquals(1, rows(chr));
        assertEquals("once", 0, HyperBlink.rewardUnsettled(chr));
    }

    private void endRun() throws Exception {
        BurningEventService.get().end(run.id(), BurningEventService.get().run(run.id()).orElseThrow().revision(),
                Instant.now(), "admin");
        BurningEventService.get().reconcile(Instant.now());
    }

    private static TeraBlinkRun failingAt(String point) {
        return new TeraBlinkRun(HikariCPDataSource::getConnection, at -> {
            if (at.equals(point)) {
                throw new SQLException("fault at " + at);
            }
        }, Instant::now);
    }

    @Test
    public void aLevelMissionWhoseRunEndedBeforeTheNextLoginGetsV272sLevel() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        started(chr, ELITE_BOSS_QUEST);
        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        TeraBlinkRun real = TeraBlinkRun.useServer(failingAt(TeraBlinkRun.FAULT_WRITTEN));
        try {
            HyperBlink.reward(chr, ELITE_BOSS_QUEST);
        } finally {
            TeraBlinkRun.useServer(real);
        }
        assertEquals(160, chr.getLevel());
        endRun();
        assertFalse("nothing governs now", TeraBlinkRun.rule(chr).governs());

        assertEquals("the next login settles it", 1, HyperBlink.rewardUnsettled(chr));
        assertTrue("v272's level: " + chr.getLevel(), chr.getLevel() >= ELITE_BOSS_TARGET_LEVEL);
        assertEquals(REWARDED, rewarded(chr, ELITE_BOSS_QUEST));
        assertEquals("no run row", 0, rows(chr));
        assertEquals("once", 0, HyperBlink.rewardUnsettled(chr));
    }

    @Test
    public void aMissionAlreadyPassedIsMarkedRewardedWithoutChangingTheLevel() throws Exception {
        Char chr = character(OTHER_WORLD, 160);
        completed(chr, SECOND_JOB_QUEST);
        long[] before = levelAndExp(chr);

        assertEquals(1, HyperBlink.rewardUnsettled(chr));
        assertEquals(REWARDED, rewarded(chr, SECOND_JOB_QUEST));
        assertArrayEquals("no level, no EXP", before, levelAndExp(chr));
        assertEquals(0, HyperBlink.rewardUnsettled(chr));
    }

    @Test
    public void anExpMissionWhoseHandInRolledBackIsPaidOnceAtTheNextLogin() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        started(chr, SECOND_JOB_QUEST);
        long[] expected = byOrdinaryExp(chr.getId(), 30, TeraBlinkRun.missionExp(context(chr).profile(),
                shippedExp(SECOND_JOB_MISSION)));
        TeraBlinkRun real = TeraBlinkRun.useServer(failingAt(TeraBlinkRun.FAULT_WRITTEN));
        try {
            assertTrue(chr.getQuestManager().completeQuest(SECOND_JOB_QUEST));
            HyperBlink.reward(chr, SECOND_JOB_QUEST);
        } finally {
            TeraBlinkRun.useServer(real);
        }
        assertEquals("the hand-in rolled back", 0, rows(chr));
        assertEquals(30, chr.getLevel());

        assertEquals("the next login pays it", 1, HyperBlink.rewardUnsettled(chr));
        assertEquals(1, rows(chr));
        assertArrayEquals("through the committed row, by the ordinary path", expected, levelAndExp(chr));
        assertEquals("never twice", 0, HyperBlink.rewardUnsettled(chr));
        assertEquals(1, rows(chr));
        assertArrayEquals(expected, levelAndExp(chr));
    }

    @Test
    public void anExpMissionCompletedBeforeTheRunIsNotPaidAtLogin() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        chr.getQuestManager().getQuestById(SECOND_JOB_QUEST).setCompletedTime(
                FileTime.fromEpochMillis(run.config().start().minus(Duration.ofDays(1)).toEpochMilli()));
        long[] before = levelAndExp(chr);

        HyperBlink.rewardUnsettled(chr);
        assertEquals(0, rows(chr));
        assertArrayEquals(before, levelAndExp(chr));
    }

    private void completedAt(Char chr, int questId, Instant at) {
        completed(chr, questId);
        chr.getQuestManager().getQuestById(questId).setCompletedTime(FileTime.fromEpochMillis(at.toEpochMilli()));
    }

    @Test
    public void anExpMissionCompletedBeforeTheCharacterWasDesignatedIsNotPaidAtLogin() throws Exception {
        Instant designated = Instant.now().plus(Duration.ofHours(1));
        Char chr = enrolledAt(character(RUN_WORLD, 30), designated);
        completedAt(chr, SECOND_JOB_QUEST, designated.minus(Duration.ofMinutes(5)));
        long[] before = levelAndExp(chr);

        HyperBlink.rewardUnsettled(chr);
        assertEquals(0, rows(chr));
        assertArrayEquals("v272's reward stands, no run EXP on top", before, levelAndExp(chr));
    }

    @Test
    public void anExpMissionCompletedAfterDesignationWithNoRowIsSettledOnce() throws Exception {
        Instant designated = Instant.now().minus(Duration.ofMinutes(10));
        Char chr = enrolledAt(character(RUN_WORLD, 30), designated);
        completedAt(chr, SECOND_JOB_QUEST, designated.plus(Duration.ofMinutes(5)));

        HyperBlink.rewardUnsettled(chr);
        assertEquals(1, rows(chr));
        long[] once = levelAndExp(chr);
        HyperBlink.rewardUnsettled(chr);
        assertEquals(1, rows(chr));
        assertArrayEquals(once, levelAndExp(chr));
    }

    @Test
    public void anExpMissionWhoseRunEndedBeforeTheNextLoginPaysNothing() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        started(chr, SECOND_JOB_QUEST);
        TeraBlinkRun real = TeraBlinkRun.useServer(failingAt(TeraBlinkRun.FAULT_WRITTEN));
        try {
            assertTrue(chr.getQuestManager().completeQuest(SECOND_JOB_QUEST));
            HyperBlink.reward(chr, SECOND_JOB_QUEST);
        } finally {
            TeraBlinkRun.useServer(real);
        }
        long[] before = levelAndExp(chr);
        endRun();

        assertEquals("the EXP rule is the run's only", 0, HyperBlink.rewardUnsettled(chr));
        assertArrayEquals(before, levelAndExp(chr));
        assertEquals(0, rows(chr));
    }

    @Test
    public void aRunThatClosesDuringTheHandInLeavesTheLevelToV272() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        started(chr, ELITE_BOSS_QUEST);
        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        TeraBlinkRun real = TeraBlinkRun.useServer(new TeraBlinkRun(HikariCPDataSource::getConnection,
                TeraBlinkRun.NO_FAULTS, () -> {
                    try {
                        BurningEventService.get().end(run.id(), BurningEventService.get().run(run.id())
                                .orElseThrow().revision(), Instant.now(), "admin");
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                    return Instant.now();
                }));
        try {
            HyperBlink.reward(chr, ELITE_BOSS_QUEST);
        } finally {
            TeraBlinkRun.useServer(real);
        }
        assertTrue("v272's level once the run no longer governs: " + chr.getLevel(),
                chr.getLevel() >= ELITE_BOSS_TARGET_LEVEL);
        assertEquals(REWARDED, rewarded(chr, ELITE_BOSS_QUEST));
        assertEquals("no run row", 0, rows(chr));
    }

    /** The run's mission rule switched through the launcher's save while the run is on. */
    private void switchRule(EventSettings.MissionRule rule) throws Exception {
        BurningEventService events = BurningEventService.get();
        long revision = events.run(run.id()).orElseThrow().revision();
        events.saveSettings(run.id(), revision, Track.TERA_BLINK, List.of(new SettingChange(RunOverrideStore.Scope.RULE,
                EventSettings.MISSION_RULE, rule.name(), false)), Instant.now(), "admin");
        assertEquals("the save raised the run's revision", revision + 1,
                events.run(run.id()).orElseThrow().revision());
    }

    /** Each mission's quest completed and handed in, as Spiegelmann does it. */
    private static void handedIn(Char chr, int... quests) {
        for (int quest : quests) {
            started(chr, quest);
            assertTrue(chr.getQuestManager().completeQuest(quest));
            HyperBlink.reward(chr, quest);
        }
    }

    private long paidExp(Char chr) throws Exception {
        return db.scalar("SELECT COALESCE(SUM(exp), 0) FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId());
    }

    private long catchUpLevel(Char chr) throws Exception {
        return db.scalar("SELECT level_to FROM " + TeraBlinkRun.MISSIONS_TABLE + " WHERE character_id = "
                + chr.getId() + " AND mission < 0");
    }

    @Test
    public void aSwitchToLevelRaisesTheCharacterOnceToTheHighestLevelOfItsPaidMissions() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, LEVEL_MISSIONS_START));
        handedIn(chr, FOURTH_JOB_QUEST, LOOK_QUEST, NECKLACE_QUEST);
        assertEquals("three EXP rows", 3, rows(chr));
        long exp = paidExp(chr);
        assertTrue("the EXP rule set no level: " + chr.getLevel(), chr.getLevel() < FOURTH_JOB_TARGET_LEVEL);

        switchRule(EventSettings.MissionRule.LEVEL);
        assertEquals(TeraBlinkRun.MissionReward.TARGET_LEVEL, TeraBlinkRun.missionReward(chr));
        assertEquals("the next login raises it", 1, HyperBlink.rewardUnsettled(chr));

        assertEquals("the highest mission's level", NECKLACE_TARGET_LEVEL, chr.getLevel());
        assertEquals("one row of its own", 4, rows(chr));
        assertEquals(NECKLACE_TARGET_LEVEL, catchUpLevel(chr));
        assertEquals("the EXP paid stays", exp, paidExp(chr));
        assertEquals("once", 0, HyperBlink.rewardUnsettled(chr));
        assertEquals(4, rows(chr));

        switchRule(EventSettings.MissionRule.EXP);
        long[] reached = levelAndExp(chr);
        HyperBlink.rewardUnsettled(chr);
        assertArrayEquals("back on EXP: no level taken, no EXP again", reached, levelAndExp(chr));
        assertEquals(4, rows(chr));
        assertEquals(exp, paidExp(chr));
    }

    @Test
    public void aCatchUpLostBeforeTheSaveIsGivenOnceAtTheNextLogin() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, LEVEL_MISSIONS_START));
        handedIn(chr, NECKLACE_QUEST);
        save(chr);
        switchRule(EventSettings.MissionRule.LEVEL);
        assertEquals(1, HyperBlink.rewardUnsettled(chr));
        assertEquals("given, not yet saved", 1, state(chr, "UNPUBLISHED"));

        Char login = loaded(chr.getId(), RUN_WORLD, LEVEL_MISSIONS_START);
        completed(login, NECKLACE_QUEST);
        assertEquals("the row gives it again", 1, TeraBlinkRun.replayUnpublished(login));
        assertTrue("the level again: " + login.getLevel(), login.getLevel() >= NECKLACE_TARGET_LEVEL);
        long[] reached = levelAndExp(login);
        HyperBlink.rewardUnsettled(login);
        assertEquals("never a second row", 2, rows(chr));
        assertArrayEquals(reached, levelAndExp(login));
    }

    @Test
    public void anOnlineCharacterIsRaisedWhenTheRuleSwitches() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, LEVEL_MISSIONS_START));
        Char outsider = character(OTHER_WORLD, LEVEL_MISSIONS_START);
        handedIn(chr, NECKLACE_QUEST);
        switchRule(EventSettings.MissionRule.LEVEL);

        HyperBlink.missionRuleChanged(Set.of(RUN_WORLD.getVal()), List.of(chr, outsider));

        assertEquals(NECKLACE_TARGET_LEVEL, chr.getLevel());
        assertEquals("another world's character is left alone", LEVEL_MISSIONS_START, outsider.getLevel());
        HyperBlink.missionRuleChanged(Set.of(RUN_WORLD.getVal()), List.of(chr));
        assertEquals("once", 2, rows(chr));
    }

    @Test
    public void aMissionPaidItsExpJustBeforeTheSwitchGivesItsLevelAtTheHandIn() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, LEVEL_MISSIONS_START));
        started(chr, NECKLACE_QUEST);
        assertTrue("the EXP rule pays as the quest completes", chr.getQuestManager().completeQuest(NECKLACE_QUEST));
        switchRule(EventSettings.MissionRule.LEVEL);

        HyperBlink.reward(chr, NECKLACE_QUEST);

        assertEquals(NECKLACE_TARGET_LEVEL, chr.getLevel());
        assertEquals(REWARDED, rewarded(chr, NECKLACE_QUEST));
        assertEquals("the EXP row and the level row", 2, rows(chr));
    }

    @Test
    public void aSwitchToExpKeepsTheLevelsAndPaysNoExpForMissionsTheLevelPaid() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        handedIn(chr, ELITE_BOSS_QUEST);
        long[] reached = levelAndExp(chr);
        assertTrue(chr.getLevel() >= ELITE_BOSS_TARGET_LEVEL);

        switchRule(EventSettings.MissionRule.EXP);
        assertEquals(TeraBlinkRun.MissionReward.EXP, TeraBlinkRun.missionReward(chr));
        HyperBlink.rewardUnsettled(chr);

        assertArrayEquals("the level stays, no EXP", reached, levelAndExp(chr));
        assertEquals(1, rows(chr));
        assertEquals(0, paidExp(chr));
    }

    @Test
    public void aLevelGiveLostBeforeTheSaveIsGivenAtTheNextLogin() throws Exception {
        levelRule();
        Char chr = enrolled(character(RUN_WORLD, 160));
        started(chr, ELITE_BOSS_QUEST);
        assertTrue(chr.getQuestManager().completeQuest(ELITE_BOSS_QUEST));
        HyperBlink.reward(chr, ELITE_BOSS_QUEST);
        assertEquals("given, not yet saved", 1, state(chr, "UNPUBLISHED"));

        Char login = loaded(chr.getId(), RUN_WORLD, 160);
        assertEquals(1, TeraBlinkRun.replayUnpublished(login));
        assertTrue("the mission's level again: " + login.getLevel(), login.getLevel() >= ELITE_BOSS_TARGET_LEVEL);
        save(chr);
        assertEquals(1, state(chr, "PUBLISHED"));
        assertEquals("a login after the save gives nothing again", 0, TeraBlinkRun.replayUnpublished(stored(chr)));
    }

    @Test
    public void aWorldSwitchHyperCharacterKeepsV272sTargetLevel() throws Exception {
        Char chr = character(RUN_WORLD, 30);
        chr.getAvatarData().getCharacterStat().setBurningType(BurningModule.TYPE_HYPER_MAX);
        assertFalse("the run's rules are its designee's", TeraBlinkRun.rule(chr).governs());
        assertNull("v272's hat lets a Hyper character in", TeraBlinkRun.rule(chr).refusal());
        assertEquals(TeraBlinkRun.MissionReward.TARGET_LEVEL, TeraBlinkRun.missionReward(chr));
        started(chr, SECOND_JOB_QUEST);
        assertTrue(chr.getQuestManager().completeQuest(SECOND_JOB_QUEST));
        HyperBlink.reward(chr, SECOND_JOB_QUEST);
        assertTrue("v272's target level", chr.getLevel() >= SECOND_JOB_TARGET_LEVEL);
        assertEquals("no run row", 0, rows(chr));
        assertEquals(ActionResult.INELIGIBLE, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
    }

    @Test
    public void aBeautyAlbumSaveMeetsTheLookMissionOnlyForTheRunsCharacter() throws Exception {
        Char noRun = lookSaver(character(OTHER_WORLD, 100));
        BeautyModule.saveLook(noRun, BeautyAlbum.HAIR, 0, true);
        assertNotEquals("no run: v272 meets it only from the mannequins", "1",
                noRun.getScriptManager().getQRValue(HyperBlink.LOOK_QUEST, HyperBlink.LOOK_KEY));

        Char hyper = lookSaver(enrolled(character(RUN_WORLD, 100)));
        BeautyModule.saveLook(hyper, BeautyAlbum.HAIR, 0, true);
        assertEquals("1", hyper.getScriptManager().getQRValue(HyperBlink.LOOK_QUEST, HyperBlink.LOOK_KEY));
    }

    private static Char lookSaver(Char chr) {
        AvatarLook look = new AvatarLook(true);
        look.setHair(HAIR);
        chr.getAvatarData().setAvatarLook(look);
        started(chr, HyperBlink.LOOK_QUEST);
        return chr;
    }

    @Test
    public void simultaneousCompletionsPayOnce() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long[] expected = byOrdinaryExp(chr.getId(), 30, TeraBlinkRun.missionExp(context(chr).profile(),
                shippedExp(SECOND_JOB_MISSION)));
        EventContext ctx = context(chr);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<ActionResult>> results = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Callable<ActionResult> complete = () -> {
                    go.await();
                    return TeraBlinkRun.completeMission(chr, ctx, SECOND_JOB_MISSION);
                };
                results.add(pool.submit(complete));
            }
            go.countDown();
            int applied = 0;
            for (Future<ActionResult> f : results) {
                applied += f.get(30, TimeUnit.SECONDS) == ActionResult.APPLIED ? 1 : 0;
            }
            assertEquals(1, applied);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, rows(chr));
        assertEquals(expected[1], levelAndExp(chr)[1]);
    }

    @Test
    public void aFailedWriteLeavesNothingAndTheMissionCanBeHandedInAgain() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long[] before = levelAndExp(chr);
        for (String point : List.of(TeraBlinkRun.FAULT_CHECKED, TeraBlinkRun.FAULT_WRITTEN)) {
            TeraBlinkRun failing = new TeraBlinkRun(HikariCPDataSource::getConnection, at -> {
                if (at.equals(point)) {
                    throw new SQLException("fault at " + at);
                }
            }, Instant::now);
            assertEquals(point, ActionResult.RETRY, failing.complete(chr, context(chr), SECOND_JOB_MISSION));
            assertEquals(point, 0, rows(chr));
            assertEquals(point, before[1], levelAndExp(chr)[1]);
        }
        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals(1, rows(chr));
    }

    @Test
    public void theRowIsCommittedBeforeTheExpIsGiven() throws Exception {
        Char chr = enrolled(character(RUN_WORLD, 30));
        completed(chr, SECOND_JOB_QUEST);
        long[] before = levelAndExp(chr);
        long[] seen = new long[2];
        TeraBlinkRun watching = new TeraBlinkRun(HikariCPDataSource::getConnection, at -> {
            if (at.equals(TeraBlinkRun.FAULT_PUBLISH)) {
                try {
                    seen[0] = db.scalar("SELECT COUNT(*) FROM " + TeraBlinkRun.MISSIONS_TABLE
                            + " WHERE state = 'UNPUBLISHED' AND character_id = " + chr.getId());
                } catch (SQLException e) {
                    throw new IllegalStateException(e);
                }
                seen[1] = levelAndExp(chr)[1];
            }
        }, Instant::now);
        assertEquals(ActionResult.APPLIED, watching.complete(chr, context(chr), SECOND_JOB_MISSION));
        assertEquals("the row is in the database before the EXP", 1, seen[0]);
        assertEquals("and the character has none of it yet", before[1], seen[1]);
    }

    @Test
    public void eachDesigneeEarnsItsOwnMissionExp() throws Exception {
        Char first = enrolled(character(RUN_WORLD, 30));
        completed(first, SECOND_JOB_QUEST);
        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(first, context(first), SECOND_JOB_MISSION));
        Char other = enrolled(character(RUN_WORLD, 30));
        completed(other, SECOND_JOB_QUEST);
        assertEquals(ActionResult.APPLIED, TeraBlinkRun.completeMission(other, context(other), SECOND_JOB_MISSION));
        assertEquals(1, rows(first));
        assertEquals(1, rows(other));
    }
}
