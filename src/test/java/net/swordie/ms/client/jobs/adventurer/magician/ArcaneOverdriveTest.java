package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStats;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieMADR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePMdR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Infinity;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

/**
 * Arcane Overdrive (40000.img 400001021) and its HEXA forms (50000.img 500001021-23) as v272 Skill.wz gives them, and
 * the HEXA cast on the cooldown of Arcane Overdrive, the id the client keeps it on.
 */
public class ArcaneOverdriveTest {

    private static final int SLV = 30;
    private static final int BASE_TIME_SEC = 30;
    private static final int BASE_STAGES = 3;
    private static final int BASE_STAGE_SEC = 10;
    private static final int BASE_STAGE_FD = 7;
    private static final int HEXA_FIRST_SEC = 15;
    private static final int HEXA_FIRST_FD = 21;
    private static final int HEXA_LATER_FD = 7;
    private static final int COOLTIME_SEC = 120;
    private static final int HEXA_FREUD_COOLTIME_SEC = 360;
    private static final int FREUD_COOLTIME_SEC = 25;

    private final List<Runnable> scheduled = new ArrayList<>();
    private final List<Long> delays = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private MockedStatic<EventManager> events;
    private Char chr;
    private SkillInfo hexa;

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
    }

    @Before
    public void anIceLightningArchMage() {
        skillData = mockStatic(SkillData.class);
        events = mockStatic(EventManager.class);
        events.when(() -> EventManager.addEvent(any(Runnable.class), anyLong())).thenAnswer(inv -> {
            scheduled.add(inv.getArgument(0));
            delays.add(inv.getArgument(1));
            return null;
        });
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        data(info(Magician.UNRELIABLE_MEMORY, "time", "15+d(x/2)", "x", "3", "y", "10", "z", "2+d(x/6)",
                "cooltime", "120"));
        for (int id : new int[]{Magician.HEXA_ARCANE_OVERDRIVE, Magician.HEXA_ARCANE_OVERDRIVE_2,
                Magician.HEXA_ARCANE_OVERDRIVE_3}) {
            hexa = info(id, "time", "31+x+log10(x)+log20(x)*3+log30(x)*5", "x", "2", "y", "15", "z", "21",
                    "indieMadR", "4+log10(x)+log20(x)*2+log30(x)*2", "u", "7", "u2", "2+log10(x)+log20(x)+log30(x)",
                    "cooltime", "120");
            data(hexa);
        }
        data(info(Job.FREUDS_WISDOM, "cooltime", "25"));
        data(info(Job.HEXA_FREUDS_WISDOM_1, "time", "90", "cooltime", "360"));

        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return stat == BaseStat.buffTimeR ? 100 : 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setJobHandler(new IceLightning(chr));
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.IL_ARCHMAGE.getJobId());
        learn(Magician.UNRELIABLE_MEMORY);
        learn(Magician.HEXA_ARCANE_OVERDRIVE_2);
        learn(Job.FREUDS_WISDOM);
        learn(Job.HEXA_FREUDS_WISDOM_1);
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

    private void cast(int skillId) {
        chr.getJobHandler().handleSkill(chr, tsm(), skillId, SLV, new InPacket(new byte[0]), new SkillUseInfo());
    }

    private boolean cooldownCheck(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    private Option option(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat cts, int skillId) {
        Option o = tsm().getOptByCTSAndSkill(cts, skillId);
        assertNotNull(cts + " of " + skillId, o);
        return o;
    }

    @Test
    public void arcaneOverdriveLosesOneStageEveryStepAndKeepsItsTimer() {
        cast(Magician.UNRELIABLE_MEMORY);
        Option fd = option(IndiePMdR, Magician.UNRELIABLE_MEMORY);
        assertEquals(BASE_STAGES * BASE_STAGE_FD, fd.nOption);
        assertEquals(BASE_TIME_SEC * 1000, fd.tOption);
        assertEquals(BASE_STAGES - 1, scheduled.size());
        assertEquals(List.of(BASE_STAGE_SEC * 1000L, 2L * BASE_STAGE_SEC * 1000L), delays);
        int start = fd.tStart;
        long startLong = fd.tStartLong;

        scheduled.get(0).run();
        Option second = option(IndiePMdR, Magician.UNRELIABLE_MEMORY);
        assertEquals((BASE_STAGES - 1) * BASE_STAGE_FD, second.nOption);
        assertEquals(BASE_TIME_SEC * 1000, second.tOption);
        assertEquals(start, second.tStart);
        assertEquals(startLong, second.tStartLong);

        scheduled.get(1).run();
        assertEquals(BASE_STAGE_FD, option(IndiePMdR, Magician.UNRELIABLE_MEMORY).nOption);
        assertEquals(1, tsm().getOptions(IndiePMdR).size());
    }

    @Test
    public void hexaArcaneOverdriveGivesItsFirstValuesThenTheLaterOnesForItsWholeTime() {
        cast(Magician.HEXA_ARCANE_OVERDRIVE_2);
        Option fd = option(IndiePMdR, Magician.HEXA_ARCANE_OVERDRIVE_2);
        Option mad = option(IndieMADR, Magician.HEXA_ARCANE_OVERDRIVE_2);
        int timeMs = hexa.getValue(SkillStat.time, SLV) * 1000;
        assertTrue(timeMs > HEXA_FIRST_SEC * 1000);
        assertEquals(HEXA_FIRST_FD, fd.nOption);
        assertEquals(hexa.getValue(SkillStat.indieMadR, SLV), mad.nOption);
        assertEquals(timeMs, fd.tOption);
        assertEquals(timeMs, mad.tOption);
        assertEquals(List.of(HEXA_FIRST_SEC * 1000L), delays);
        long startLong = fd.tStartLong;

        scheduled.get(0).run();
        Option laterFd = option(IndiePMdR, Magician.HEXA_ARCANE_OVERDRIVE_2);
        assertEquals(HEXA_LATER_FD, laterFd.nOption);
        assertEquals(hexa.getValue(SkillStat.u2, SLV), option(IndieMADR, Magician.HEXA_ARCANE_OVERDRIVE_2).nOption);
        assertEquals(timeMs, laterFd.tOption);
        assertEquals(startLong, laterFd.tStartLong);
    }

    /** The client draws Infinity's n on the Arcane Overdrive icons (272 0x144696db0); inferred, no GMS log. */
    @Test
    public void arcaneOverdriveIconCountsItsStagesDown() {
        cast(Magician.UNRELIABLE_MEMORY);
        Option stacks = option(Infinity, Magician.UNRELIABLE_MEMORY);
        assertEquals(BASE_STAGES, stacks.nOption);
        assertEquals(BASE_TIME_SEC * 1000, stacks.tOption);
        scheduled.get(0).run();
        assertEquals(BASE_STAGES - 1, option(Infinity, Magician.UNRELIABLE_MEMORY).nOption);
        scheduled.get(1).run();
        assertEquals(1, option(Infinity, Magician.UNRELIABLE_MEMORY).nOption);
    }

    @Test
    public void hexaArcaneOverdriveIconGoesFromTwoToOne() {
        cast(Magician.HEXA_ARCANE_OVERDRIVE_2);
        assertEquals(2, option(Infinity, Magician.HEXA_ARCANE_OVERDRIVE_2).nOption);
        scheduled.get(0).run();
        assertEquals(1, option(Infinity, Magician.HEXA_ARCANE_OVERDRIVE_2).nOption);
    }

    @Test
    public void infinityIsSentAtItsClientPlace() {
        assertTrue(V271LocalStats.isSent(Infinity));
        assertEquals(340, V271LocalStats.getIndex(Infinity));
    }

    @Test
    public void aStageOfAnEarlierCastLeavesTheNewCastAlone() {
        cast(Magician.HEXA_ARCANE_OVERDRIVE_2);
        Runnable earlier = scheduled.get(0);
        tsm().removeStatsBySkill(Magician.HEXA_ARCANE_OVERDRIVE_2);
        Option recast = new Option(HEXA_FIRST_FD, Magician.HEXA_ARCANE_OVERDRIVE_2, hexa.getValue(SkillStat.time, SLV));
        recast.tStartLong = System.currentTimeMillis() + 1;
        tsm().putCharacterStatValue(IndiePMdR, recast);

        earlier.run();
        assertEquals(HEXA_FIRST_FD, option(IndiePMdR, Magician.HEXA_ARCANE_OVERDRIVE_2).nOption);
    }

    @Test
    public void theHexaCastGoesOnArcaneOverdrivesCooldown() {
        assertTrue(cooldownCheck(Magician.HEXA_ARCANE_OVERDRIVE_2));
        long left = chr.getRemainingCoolTime(Magician.UNRELIABLE_MEMORY);
        assertTrue(left > (COOLTIME_SEC - 1) * 1000L && left <= COOLTIME_SEC * 1000L);
        assertEquals(0, chr.getRemainingCoolTime(Magician.HEXA_ARCANE_OVERDRIVE_2));
        assertFalse(cooldownCheck(Magician.HEXA_ARCANE_OVERDRIVE_2));
    }

    @Test
    public void aHexaBranchCooldownTakesTheHexaSkillsOwnCooltime() {
        assertTrue(cooldownCheck(Job.HEXA_FREUDS_WISDOM_1));
        long left = chr.getRemainingCoolTime(Job.FREUDS_WISDOM);
        assertTrue(left > FREUD_COOLTIME_SEC * 1000L);
        assertTrue(left > (HEXA_FREUD_COOLTIME_SEC - 1) * 1000L && left <= HEXA_FREUD_COOLTIME_SEC * 1000L);
    }
}
