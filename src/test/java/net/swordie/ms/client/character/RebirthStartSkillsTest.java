package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.LoginJob;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/** A reborn character that picks its class with @job has the beginner skills a new character of that class starts with. */
public class RebirthStartSkillsTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char player(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    private static Map<Integer, Integer> levels(Char chr) {
        Map<Integer, Integer> res = new TreeMap<>();
        for (Skill s : chr.getSkills()) {
            res.put(s.getSkillId(), s.getCurrentLevel());
        }
        return res;
    }

    private static int beginJobOf(int finalJob) {
        for (LoginJob lj : LoginJob.values()) {
            if (lj.getBeginJob() != null && CreatableClasses.isLoginJob(lj.name())
                    && JobConstants.isMatchingForBeginnerjob(finalJob, lj.getBeginJob().getJobId())) {
                return lj.getBeginJob().getJobId();
            }
        }
        return -1;
    }

    @Test public void everyCreatableClassGetsItsCreationSkillsBackAtLevelZero() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        int checked = 0;
        int withSkills = 0;
        for (var choice : JobPathModule.getAllChoices()) {
            int begin = beginJobOf(choice.getFinalJob());
            Assert.assertTrue(choice.getName() + " has a creation job", begin >= 0);
            Char created = player(begin);
            JobManager.getJobById(begin, created);
            Map<Integer, Integer> start = levels(created);
            created.setJobHandler(JobManager.getJobById(begin, created));

            Char reborn = player(0);
            JobManager.getJobById(0, reborn);
            List<Integer> path = JobPathModule.getJobPath(choice.getFinalJob());
            for (int id : start.keySet()) {
                if (reborn.hasSkill(id)) {
                    continue;
                }
                Skill zero = new Skill();
                zero.setSkillId(id);
                zero.setCurrentLevel(0);
                reborn.getSkills().add(zero);
            }
            reborn.setJob(path.get(0));
            reborn.giveStartSkills();
            Map<Integer, Integer> got = levels(reborn);
            for (var e : start.entrySet()) {
                if (e.getValue() > 0) {
                    Assert.assertEquals(choice.getName() + " skill " + e.getKey(), e.getValue(), got.get(e.getKey()));
                }
            }
            checked++;
            if (start.values().stream().anyMatch(v -> v > 0)) {
                withSkills++;
            }
        }
        Assert.assertEquals(JobPathModule.getAllChoices().size(), checked);
        Assert.assertTrue("classes with start skills: " + withSkills, withSkills > 20);
    }

    @Test public void aMissingStartSkillIsAddedAndAnotherClassesAreNotGiven() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char kaiser = player(0);
        kaiser.setJob(6100);
        Map<Integer, Integer> got = levels(kaiser);
        Assert.assertEquals(Integer.valueOf(1), got.get(60001216));
        Assert.assertEquals(Integer.valueOf(1), got.get(60001218));
        Char lynn = player(0);
        lynn.setJob(17200);
        lynn.giveStartSkills();
        Assert.assertNull(levels(lynn).get(60001216));
    }
}
