package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** High Rise (invisible in Skill.wz 15100.img, so no SP buys it) comes at level 1 with Adele's 1st job. */
public class AdeleHighRiseTest {

    @Rule public StandInDatabase db = new StandInDatabase();

    private SkillInfo savedSkill;
    private Field offsets;
    private Object savedOffsets;

    @Before
    @SuppressWarnings("unchecked")
    public void seed() throws Exception {
        savedSkill = SkillData.getSkillInfos().get(Adele.LEVITATION);
        SkillInfo si = new SkillInfo();
        si.setSkillId(Adele.LEVITATION);
        si.setRootId(JobEnum.ADELE_1.getJobId());
        si.setMaxLevel(1);
        si.setInvisible(true);
        SkillData.getSkillInfos().put(Adele.LEVITATION, si);
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        testOffsets.put(Adele.LEVITATION, 0);
        offsets.set(null, testOffsets);
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        if (savedSkill == null) {
            SkillData.getSkillInfos().remove(Adele.LEVITATION);
        } else {
            SkillData.getSkillInfos().put(Adele.LEVITATION, savedSkill);
        }
    }

    private static Char adele(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test
    public void theFirstJobLearnsHighRiseAtLevelOne() {
        Char chr = adele(JobEnum.ADELE_1.getJobId());
        chr.addSkill(Adele.LEVITATION, 0, 1);

        Adele.giveHighRise(chr);

        Skill highRise = chr.getSkill(Adele.LEVITATION);
        assertEquals(1, highRise.getCurrentLevel());
        assertEquals(1, highRise.getMasterLevel());
    }

    @Test
    public void anAdeleWithoutTheRecordGetsItAtLogin() {
        Char chr = adele(JobEnum.ADELE_3.getJobId());

        Adele.giveHighRise(chr);

        assertEquals(1, chr.getSkill(Adele.LEVITATION).getCurrentLevel());
    }

    @Test
    public void theBeginnerKeepsHighRiseUnlearned() {
        Char chr = adele(JobEnum.ADELE.getJobId());

        Adele.giveHighRise(chr);

        assertNull(chr.getSkill(Adele.LEVITATION));
    }
}
