package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Enrollment;
import net.swordie.ms.client.character.events.TeraBlinkMissions.Mission;
import net.swordie.ms.client.character.events.TeraBlinkRun.MissionReward;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static net.swordie.ms.world.events.BurningEventTestProfile.FIRST_MISSION_QUEST;
import static net.swordie.ms.world.events.BurningEventTestProfile.TERA_MISSIONS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Tera Blink under a run without a database: the run's gate into the hat, its mission table and what a mission pays
 * under the run's EXP rule.
 */
public class TeraBlinkProgressTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant DURING = START.plus(Duration.ofDays(1));
    private static final int CHARACTER = 7;
    private static final int USER = 11;
    private static final int WORLD = 1;
    private static final int STAR_POWER_QUEST = 102442;
    private static final int ELITE_BOSS_QUEST = 102447;
    private static final int ELITE_BOSS_MISSION = 19;

    private BurningEventData profile;

    @BeforeClass
    public static void needsGameData() {
        if (!Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "quests.dat"))) {
            Assume.assumeTrue("No game data in " + ServerConstants.DAT_DIR, false);
        }
    }

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.writeForTera(folder.getRoot().toPath());
    }

    private static BurningEventRun run(Set<Track> tracks) {
        return new BurningEventRun(1, new RunDraft("Tera", Set.of(WORLD), tracks, START, END, END, END,
                BurningEventData.PROFILE_ID), null, null, RunPhase.SCHEDULED, 0, "admin", START);
    }

    private EventContext context(BurningEventRun run, Instant at) {
        return new EventContext(run, profile, Track.TERA_BLINK, USER, CHARACTER, WORLD, at);
    }

    private static Enrollment hyper(int character, Enrollment.State state) {
        return new Enrollment(1, USER, Track.HYPER_MAX, 1, character, WORLD, 10, DURING, CreationEvidence.NEW, DURING,
                state);
    }

    private static final Enrollment HYPER = hyper(CHARACTER, Enrollment.State.ENROLLED);

    @Test
    public void entryNeedsRunHyperCharacter() {
        EventContext ctx = context(run(Set.of(Track.HYPER_MAX, Track.TERA_BLINK)), DURING);
        assertNotNull("no Hyper Burning MAX designation: refused", TeraBlinkRun.entryBlocker(ctx, null, CHARACTER));
        assertNull("the run's Hyper Burning MAX character enters", TeraBlinkRun.entryBlocker(ctx, HYPER, CHARACTER));
        assertNotNull("released after deletion", TeraBlinkRun.entryBlocker(ctx,
                hyper(CHARACTER, Enrollment.State.RELEASED), CHARACTER));
        assertNotNull("another character's designation", TeraBlinkRun.entryBlocker(ctx,
                hyper(CHARACTER + 1, Enrollment.State.ENROLLED), CHARACTER));
    }

    @Test
    public void theRunMustHoldHyperBurningMaxAndBeActive() {
        assertNotNull("no Hyper Burning MAX in the run", TeraBlinkRun.entryBlocker(
                context(run(Set.of(Track.TERA_BLINK)), DURING), HYPER, CHARACTER));
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.TERA_BLINK));
        assertNotNull("before the start", TeraBlinkRun.entryBlocker(context(run, START.minusSeconds(1)), HYPER,
                CHARACTER));
        assertNotNull("after the end", TeraBlinkRun.entryBlocker(context(run, END), HYPER, CHARACTER));
        assertNotNull("ended early", TeraBlinkRun.entryBlocker(context(run.endedEarly(DURING),
                DURING.plusSeconds(1)), HYPER, CHARACTER));
    }

    @Test
    public void noRunKeepsV272() {
        assertEquals("no run: v272's target levels", MissionReward.TARGET_LEVEL,
                TeraBlinkRun.missionReward(Optional.empty()));
    }

    @Test
    public void aRunPaysMissionExp() {
        EventContext ctx = context(run(Set.of(Track.HYPER_MAX, Track.TERA_BLINK)), DURING);
        assertEquals(MissionReward.EXP, TeraBlinkRun.missionReward(Optional.of(ctx)));
    }

    @Test
    public void aLevelRunPaysV272sTargetLevelsUntilItsOwnEngineComes() {
        BurningEventRun run = run(Set.of(Track.HYPER_MAX, Track.TERA_BLINK));
        BurningEventData shipped = BurningEventData.load();
        assertEquals("the shipped rule is LEVEL: v272's target levels for the designee", MissionReward.TARGET_LEVEL,
                TeraBlinkRun.missionReward(Optional.of(new EventContext(run, shipped, Track.TERA_BLINK, USER,
                        CHARACTER, WORLD, DURING))));
        BurningEventData exp = shipped.with(RunOverrides.of(Map.of(EventSettings.MISSION_RULE, "EXP"), Map.of(),
                null));
        assertEquals("the EXP rule keeps the run's mission EXP", MissionReward.EXP,
                TeraBlinkRun.missionReward(Optional.of(new EventContext(run, exp, Track.TERA_BLINK, USER, CHARACTER,
                        WORLD, DURING))));
    }

    @Test
    public void missionExpFollowsTheRate() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals(1000, TeraBlinkRun.missionExp(shipped, 1000));
        assertEquals(2500, TeraBlinkRun.missionExp(viewWithRate(shipped, "2.5"), 1000));
        assertEquals(0, TeraBlinkRun.missionExp(viewWithRate(shipped, "2.5"), 0));
    }

    private static BurningEventData viewWithRate(BurningEventData shipped, String rate) {
        return shipped.with(RunOverrides.of(Map.of("tera.mission_exp_rate", rate), Map.of(), null));
    }

    @Test
    public void cadenaArkAndIlliumEarnNoMissionExpBeforeTheirFirstJob() {
        for (JobEnum job : List.of(JobEnum.CADENA, JobEnum.ARK, JobEnum.ILLIUM)) {
            assertTrue("tutorial " + job, TeraBlinkRun.tutorialBlocksExp(job.getJobId()));
        }
        for (JobEnum job : List.of(JobEnum.CADENA_1, JobEnum.ARK_1, JobEnum.ILLIUM_1, JobEnum.HERO, JobEnum.ZERO,
                JobEnum.BEGINNER)) {
            assertFalse("job " + job, TeraBlinkRun.tutorialBlocksExp(job.getJobId()));
        }
    }

    @Test
    public void everyMissionQuestFindsItsRowWhateverTheChain() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals(ELITE_BOSS_MISSION, TeraBlinkRun.missionOf(shipped, ELITE_BOSS_QUEST));
        assertEquals("a quest the 272.3 chain skips keeps its row", 14,
                TeraBlinkRun.missionOf(shipped, STAR_POWER_QUEST));
        assertEquals("not a mission", -1, TeraBlinkRun.missionOf(shipped, FIRST_MISSION_QUEST - 1));
    }

    @Test
    public void theRunsVisitAndExitsComeFromItsView() {
        BurningEventData shipped = BurningEventData.load();
        BurningEventData view = shipped.with(RunOverrides.of(Map.of("tera.entry_minutes", "15",
                "tera.exit_field", "100000000"), Map.of(), null));
        assertEquals(15 * 60, TeraBlinkRun.entrySeconds(view));
        assertEquals(40 * 60, TeraBlinkRun.entrySeconds(shipped));
        int henesys = FieldData.getFieldInfoById(100000000) != null ? 100000000 : 1;
        assertEquals(henesys, TeraBlinkRun.field(view, TeraBlinkRun.EXIT_FIELD_RULE, 1));
        assertEquals("a map that isn't there falls back", 1, TeraBlinkRun.field(shipped.with(RunOverrides.of(
                Map.of("tera.exit_field", "999999999"), Map.of(), null)), TeraBlinkRun.EXIT_FIELD_RULE, 1));
    }

    @Test
    public void theShippedTableHasTheWelcomeQuestAndExactlyTwentyOrderedMissions() {
        DataTable table = DataTable.read(BurningEventData.DIR.resolve(BurningEventData.PROFILE_ID + "-tera.tsv"),
                "tera");
        List<DataTable.Row> rows = table.rows();
        assertEquals("welcome quest + 20 missions", 1 + TERA_MISSIONS, rows.size());
        for (int i = 0; i < rows.size(); i++) {
            assertEquals(i, rows.get(i).i("mission"));
            assertEquals(FIRST_MISSION_QUEST + i, rows.get(i).i("quest"));
        }
        List<Mission> missions = TeraBlinkMissions.missions(BurningEventData.load());
        assertEquals(1 + TERA_MISSIONS, missions.size());
    }

    @Test
    public void aMalformedTableClosesTeraBlink() throws Exception {
        Path tera = folder.getRoot().toPath().resolve(BurningEventData.PROFILE_ID + "-tera.tsv");
        String good = Files.readString(tera);
        Files.writeString(tera, good.replace("2\t102430\t", "3\t102430\t"), StandardCharsets.UTF_8);
        BurningEventData gap = BurningEventData.read(folder.getRoot().toPath(), BurningEventData.PROFILE_ID);
        assertThrows("a gap in the numbering", IllegalStateException.class, () -> TeraBlinkMissions.missions(gap));
        assertEquals("a closed table has no missions", -1, TeraBlinkRun.missionOf(gap, ELITE_BOSS_QUEST));
        Files.writeString(tera, good.replace("2\t102430\t", "2\t102429\t"), StandardCharsets.UTF_8);
        BurningEventData twice = BurningEventData.read(folder.getRoot().toPath(), BurningEventData.PROFILE_ID);
        assertThrows("a quest twice", IllegalStateException.class, () -> TeraBlinkMissions.missions(twice));
        Files.writeString(tera, good.replace("2\t102430\t7\t", "2\t102430\tmany\t"), StandardCharsets.UTF_8);
        BurningEventData text = BurningEventData.read(folder.getRoot().toPath(), BurningEventData.PROFILE_ID);
        assertThrows("EXP that isn't a number", IllegalStateException.class, () -> TeraBlinkMissions.missions(text));
    }
}
