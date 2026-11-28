package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.erdalink.ErdaLinkModule;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.VCoreData;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * @job at level 200 and up gives every class the 5th job (quests 1460-1466 and 1478, the job's first V cores) and at
 * 260 and up the 6th job (quest 1488, the Origin node or Erda Link Origin stone) right away, as the level up after it
 * would: a beginner picking a class, a character with a job adopting its path, and one already on a path typing @job.
 */
public class JobPathFifthSixthJobTest {
    private static final int TAB_SLOTS = 96;
    private static final int[] LEVELS = {200, 230, 265};
    private static final int[] FIFTH_JOB_QUESTS = {1460, 1461, 1462, 1463, 1464, QuestConstants.FIFTH_JOB_QUEST,
            1466, 1478};
    private static final int KANNA = 4212;
    private static final int LYNN = 17212;
    private static final int EREL_LIGHT = 18112;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static void gameData() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        if (VCoreData.getJobSkills().isEmpty()) {
            VCoreData.loadVCoreData();
        }
    }

    private static Char beginner(int level) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.getInventories().forEach(inv -> inv.setSlots(TAB_SLOTS));
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(0);
        cs.setLevel(level);
        cs.setHp(100);
        cs.setMaxHp(100);
        chr.setJobHandler(JobManager.getJobById((short) 0, chr));
        return chr;
    }

    /** A character of the class's path at the job of the given index (no path chosen). */
    private static Char atJob(int finalJob, int index, int level) {
        Char chr = beginner(level);
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        if (JobPathModule.isDualBladePath(path)) {
            chr.getAvatarData().getCharacterStat().setSubJob(1);
        }
        for (int i = 0; i <= index; i++) {
            chr.advanceJob(path.get(i));
        }
        return chr;
    }

    private static int lastIndex(int finalJob) {
        return JobPathModule.getJobPath(finalJob).size() - 1;
    }

    /** @return what the character lacks of the 5th and 6th job its level gives, empty when nothing */
    private static List<String> missing(Char chr, int finalJob) {
        List<String> res = new ArrayList<>();
        var qm = chr.getQuestManager();
        int job = chr.getJob();
        if (job != finalJob) {
            res.add("job " + job);
        }
        for (int q : FIFTH_JOB_QUESTS) {
            if (!qm.hasQuestCompleted(q)) {
                res.add("quest " + q);
            }
        }
        Set<Integer> cores = chr.getMatrixRecords().stream().map(MatrixRecord::getSkillID1).collect(Collectors.toSet());
        Set<Integer> jobCores = VCoreData.getJobSkills().getOrDefault(job, List.of()).stream()
                .map(VCoreInfo::getSkillID).collect(Collectors.toSet());
        List<Integer> start = JobConstants.GetVSkillsToGiveUponReachingV(job);
        start = start == null ? List.of() : start.stream().filter(jobCores::contains).toList();
        if (start.isEmpty() || !cores.containsAll(start)) {
            res.add("V cores " + start + " (has " + cores + ")");
        }
        if (chr.getLevel() >= HexaConstants.SIXTH_JOB_LEVEL) {
            if (!HexaModule.hasSixthJob(chr)) {
                res.add("quest " + HexaConstants.SIXTH_JOB_QUEST);
            }
            boolean origin = ErdaLinkModule.usesErdaLink(job) ? !ErdaLinkModule.getActiveStones(chr).isEmpty()
                    : chr.getHexaSkills().stream().anyMatch(hs -> HexaCoreData.isJobCore(job, hs.getCoreId()));
            if (!origin) {
                res.add("Origin");
            }
        } else if (HexaModule.hasSixthJob(chr)) {
            res.add("6th job before " + HexaConstants.SIXTH_JOB_LEVEL);
        }
        return res;
    }

    private interface Case {
        Char run(int finalJob, int level);
    }

    private static void everyClass(String what, Case c) {
        gameData();
        List<String> failed = new ArrayList<>();
        for (var choice : JobPathModule.getAllChoices()) {
            for (int level : LEVELS) {
                Char chr = c.run(choice.getFinalJob(), level);
                List<String> lacks = missing(chr, choice.getFinalJob());
                if (!lacks.isEmpty()) {
                    failed.add(choice.getName() + " at " + level + ": " + lacks);
                }
            }
        }
        assertTrue(what + "\n" + String.join("\n", failed), failed.isEmpty());
    }

    @Test public void aBeginnerPickingAClassPast200GetsTheJobsOfItsLevel() {
        everyClass("beginner picks the class", (finalJob, level) -> {
            Char chr = beginner(level);
            JobPathModule.choosePath(chr, finalJob);
            return chr;
        });
    }

    @Test public void aFourthJobTakingItsPathPast200GetsTheJobsOfItsLevel() {
        everyClass("4th job takes its path", (finalJob, level) -> {
            Char chr = atJob(finalJob, lastIndex(finalJob), level);
            JobPathModule.choosePath(chr, finalJob);
            return chr;
        });
    }

    @Test public void aSecondJobTakingItsPathPast200AdvancesAndGetsTheJobsOfItsLevel() {
        everyClass("2nd job takes its path", (finalJob, level) -> {
            Char chr = atJob(finalJob, 1, level);
            JobPathModule.choosePath(chr, finalJob);
            return chr;
        });
    }

    @Test public void jobOnAPathGivesWhatALevelUpMissed() {
        everyClass("@job on a path", (finalJob, level) -> {
            Char chr = atJob(finalJob, lastIndex(finalJob), level);
            JobPathModule.setActivePath(chr, JobPathModule.getJobPath(finalJob));
            JobPathModule.handleCommand(chr);
            return chr;
        });
    }

    @Test public void aKannaWhoDidHerFifthJobAtHerSecondJobGetsHerFourthJobVCoresAndSixthJob() {
        gameData();
        Char chr = atJob(KANNA, 1, 265);
        for (int q = 1460; q <= QuestConstants.FIFTH_JOB_QUEST; q++) {
            chr.getQuestManager().completeQuestSilently(q);
        }
        JobPathModule.choosePath(chr, KANNA);
        List<String> lacks = missing(chr, KANNA);
        lacks.removeIf(m -> m.startsWith("quest 146") || m.startsWith("quest 147"));
        assertEquals(List.of(), lacks);
    }

    @Test public void aLynnPickedAt230GetsTheFifthJobButNotTheSixth() {
        gameData();
        Char chr = beginner(230);
        JobPathModule.choosePath(chr, LYNN);
        assertEquals(List.of(), missing(chr, LYNN));
        assertTrue(chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST));
    }

    @Test public void anErelPickedAt265GetsTheErdaLinkOriginStone() {
        gameData();
        Char chr = beginner(265);
        JobPathModule.choosePath(chr, EREL_LIGHT);
        assertEquals(List.of(), missing(chr, EREL_LIGHT));
        assertTrue(HexaModule.hasSixthJob(chr));
    }
}
