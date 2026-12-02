package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.SkillData;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.HashSet;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.FreudBlessing;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

/**
 * Freud's Wisdom (40000.img 400001024: cooltime 25, y 240) on an Evan: String.wz "Cooldown increased to #y sec. when
 * buff expires, or max stack count is reached"; a death with the blessing on starts the long cooldown too.
 */
public class FreudsWisdomCooldownTest {

    private static final int SLV = 30;
    private static final long CAST_COOLTIME_MS = 25_000L;
    private static final long LONG_COOLTIME_MS = 240_000L;
    private static final int TIER_TIME_SEC = 30;
    private static final int PART_ELAPSED_MS = 100_000;

    private MockedStatic<SkillData> skillData;
    private MockedStatic<EventManager> events;
    private Char chr;

    private static SkillInfo info(int skillId, String... statValues) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(skillId);
        for (int i = 0; i < statValues.length; i += 2) {
            si.addSkillStatInfo(SkillStat.valueOf(statValues[i]), statValues[i + 1]);
        }
        return si;
    }

    private void data(SkillInfo si) {
        skillData.when(() -> SkillData.getSkillInfoById(si.getSkillId())).thenReturn(si);
        skillData.when(() -> SkillData.getSkillInfoOrLog(eq(si.getSkillId()), anyString())).thenReturn(si);
        Skill skill = new Skill();
        skill.setSkillId(si.getSkillId());
        skillData.when(() -> SkillData.getSkillDeepCopyById(si.getSkillId())).thenReturn(skill);
    }

    @Before
    public void anEvanWithFreudsWisdom() {
        skillData = mockStatic(SkillData.class);
        events = mockStatic(EventManager.class);
        events.when(() -> EventManager.addEvent(any(Runnable.class), anyLong())).thenReturn(null);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        data(info(Job.FREUDS_WISDOM, "cooltime", "25", "y", "240", "x", "6"));
        for (int id = Job.FREUDS_WISDOM_1; id <= Job.FREUDS_WISDOM_6; id++) {
            data(info(id, "time", String.valueOf(TIER_TIME_SEC), "indieCooltimeReduce", "10"));
        }
        data(info(Job.HEXA_FREUDS_WISDOM_4, "time", "90", "cooltime", "360", "indiePad", "40"));

        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.EVAN_4.getJobId());
        chr.setJobHandler(new Evan(chr));
        learn(Job.FREUDS_WISDOM);
        for (int id = Job.FREUDS_WISDOM_1; id <= Job.FREUDS_WISDOM_6; id++) {
            learn(id);
        }
        learn(Job.HEXA_FREUDS_WISDOM_4);
    }

    @After
    public void releaseStatics() {
        events.close();
        skillData.close();
    }

    private void learn(int skillId) {
        Skill skill = new Skill();
        skill.setSkillId(skillId);
        skill.setCurrentLevel(SLV);
        skill.setMasterLevel(SLV);
        chr.getSkills().add(skill);
    }

    private TemporaryStatManager tsm() {
        return chr.getTemporaryStatManager();
    }

    private void castUpTo(int lastTier) {
        for (int id = Job.FREUDS_WISDOM_1; id <= lastTier; id++) {
            chr.getJobHandler().handleSkill(chr, tsm(), id, SLV, new InPacket(new byte[0]), new SkillUseInfo());
        }
    }

    private long left() {
        return chr.getRemainingCoolTime(Job.FREUDS_WISDOM);
    }

    private static boolean near(long expectedMs, long leftMs) {
        return leftMs > expectedMs - 1000L && leftMs <= expectedMs;
    }

    @Test
    public void aCastUnderTheLastStackTakesTheShortCooldown() {
        castUpTo(Job.FREUDS_WISDOM_3);
        assertEquals(3, tsm().getOption(FreudBlessing).nOption);
        assertTrue(near(CAST_COOLTIME_MS, left()));
    }

    @Test
    public void theBlessingRunningOutShortOfTheLastStackStartsTheLongCooldown() {
        castUpTo(Job.FREUDS_WISDOM_3);
        chr.addSkillCoolTime(Job.FREUDS_WISDOM, 0);
        tsm().removeStat(FreudBlessing);
        assertTrue(near(LONG_COOLTIME_MS, left()));
    }

    @Test
    public void theLastStackStartsTheLongCooldownOnceAndItsEndDoesNotRestartIt() {
        castUpTo(Job.FREUDS_WISDOM_6);
        assertTrue(near(LONG_COOLTIME_MS, left()));
        chr.addSkillCoolTime(Job.FREUDS_WISDOM, (int) LONG_COOLTIME_MS - PART_ELAPSED_MS);
        tsm().removeStat(FreudBlessing);
        assertTrue(near(LONG_COOLTIME_MS - PART_ELAPSED_MS, left()));
    }

    @Test
    public void aDeathWithTheBlessingOnStartsTheLongCooldownAndItsEndDoesNotRestartIt() {
        castUpTo(Job.FREUDS_WISDOM_2);
        chr.getJobHandler().handleDeath();
        assertTrue(near(LONG_COOLTIME_MS, left()));
        chr.addSkillCoolTime(Job.FREUDS_WISDOM, (int) LONG_COOLTIME_MS - PART_ELAPSED_MS);
        tsm().removeStat(FreudBlessing);
        assertTrue(near(LONG_COOLTIME_MS - PART_ELAPSED_MS, left()));
    }

    @Test
    public void aDeathWithoutTheBlessingLeavesTheCooldownAlone() {
        chr.getJobHandler().handleDeath();
        assertEquals(0, left());
    }

    @Test
    public void theHexaBlessingRunningOutStartsNoLongCooldown() {
        chr.getJobHandler().handleSkill(chr, tsm(), Job.HEXA_FREUDS_WISDOM_4, SLV, new InPacket(new byte[0]),
                new SkillUseInfo());
        Option blessing = tsm().getOption(FreudBlessing);
        assertEquals(Job.HEXA_FREUDS_WISDOM_4, blessing.rOption);
        tsm().removeStat(FreudBlessing);
        assertEquals(0, left());
    }
}
