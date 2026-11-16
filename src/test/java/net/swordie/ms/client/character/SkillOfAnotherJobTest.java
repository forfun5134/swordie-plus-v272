package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Every skill a GMS client sent with a grenade or a prepare start (271.5 and 272 logs) is of the sender's job. */
public class SkillOfAnotherJobTest {

    private static final short SIXTH_JOB_CHARACTER_LEVEL = 270;
    private static final short FIFTH_JOB_CHARACTER_LEVEL = 230;

    private static final Map<JobEnum, List<Integer>> GMS_SKILLS_BY_JOB = Map.ofEntries(
            Map.entry(JobEnum.EVAN_4, List.of(22140024, 22140015, 22171083)),
            Map.entry(JobEnum.EVAN_3, List.of(22140015)),
            Map.entry(JobEnum.NIGHT_WALKER_4, List.of(14101028, 14121003, 14121012, 14121004)),
            Map.entry(JobEnum.BLAZE_WIZARD_4, List.of(12121001, 12120006)),
            Map.entry(JobEnum.DAWN_WARRIOR_4, List.of(11101029)),
            Map.entry(JobEnum.KAISER_4, List.of(61111100)),
            Map.entry(JobEnum.REN_4, List.of(161141000, 161121000, 161001003, 400011153, 80003370)),
            Map.entry(JobEnum.MERCEDES_4, List.of(23121000, 400031024, 80003370)),
            Map.entry(JobEnum.WILD_HUNTER_4, List.of(33121000, 400031072, 80003370)),
            Map.entry(JobEnum.HAYATO_4, List.of(41101002, 41111002, 41121006, 400011159)),
            Map.entry(JobEnum.LYNN_4, List.of(172121004, 172111001, 400021134)),
            Map.entry(JobEnum.MECHANIC_4, List.of(35110017)),
            Map.entry(JobEnum.LUMINOUS_4, List.of(27111100, 27101202)),
            Map.entry(JobEnum.ANGELIC_BUSTER_4, List.of(65121003, 400051046)),
            Map.entry(JobEnum.BOWMASTER, List.of(3111013, 3101008)),
            Map.entry(JobEnum.ADELE_4, List.of(151121004)),
            Map.entry(JobEnum.ARAN_4, List.of(21121029)),
            Map.entry(JobEnum.BLADE_MASTER, List.of(4341002)),
            Map.entry(JobEnum.SHADE_4, List.of(25121030, 80002685)));

    private static Char of(JobEnum job, short level) {
        Char chr = mock(Char.class);
        when(chr.getJob()).thenReturn((short) job.getJobId());
        when(chr.getLevel()).thenReturn(level);
        when(chr.isSkillOfAnotherJob(anyInt())).thenCallRealMethod();
        return chr;
    }

    @Test
    public void gmsSkillsAreOfTheSendersJob() {
        GMS_SKILLS_BY_JOB.forEach((job, skills) -> {
            Char chr = of(job, SIXTH_JOB_CHARACTER_LEVEL);
            for (int skillId : skills) {
                assertFalse(job + " " + skillId, chr.isSkillOfAnotherJob(skillId));
            }
        });
    }

    @Test
    public void skillsOfOtherClassesAreNot() {
        assertTrue(of(JobEnum.NIGHT_LORD, SIXTH_JOB_CHARACTER_LEVEL).isSkillOfAnotherJob(22140024));
        assertTrue(of(JobEnum.REN_4, SIXTH_JOB_CHARACTER_LEVEL).isSkillOfAnotherJob(22171083));
        assertTrue(of(JobEnum.EVAN_3, SIXTH_JOB_CHARACTER_LEVEL).isSkillOfAnotherJob(22171083));
        assertTrue(of(JobEnum.REN_4, FIFTH_JOB_CHARACTER_LEVEL).isSkillOfAnotherJob(161141000));
    }
}
