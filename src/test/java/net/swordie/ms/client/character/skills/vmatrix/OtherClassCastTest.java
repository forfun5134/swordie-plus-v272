package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.client.jobs.adventurer.pirate.Jett;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Answers;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A rebirth keeps every skill record, and @job can make the character another class: the skill-use and attack
 * requests then refuse the old class's 1st-4th job, Hyper, V and HEXA skills, as for any skill of another job.
 * Driver 11-19d (console-20261119-045440 L201682): an Arch Mage I/L reborn as a Bowmaster cast Epic Adventure 2221053.
 */
public class OtherClassCastTest {

    private static final int ARCH_MAGE_IL = 222;
    private static final int MAGICIAN = 200;
    private static final int ARCHER = 300;
    private static final int BOWMASTER = 312;
    private static final String MAGE_PATH = "200,220,221,222";
    private static final int EPIC_ADVENTURE_IL = IceLightning.EPIC_ADVENTURE_IL;
    private static final int EPIC_ADVENTURE_BOW = BowMaster.EPIC_ADVENTURE_BOW;
    /** heroic-v271 VCore.img: core 10020002 of group 222 */
    private static final int IL_V_SKILL = 400021002;
    /** core 10020000, common to the magician groups only */
    private static final int MANA_OVERLOAD = 400021000;
    /** core 10030001 of group 312 */
    private static final int STORM_OF_ARROWS = 400031002;
    /** core 10000002, common to every group */
    private static final int DECENT_SHARP_EYES = 400001002;
    /** core 10000025, common to the Explorer groups (and others), not every class */
    private static final int MAPLE_GODDESS_BLESSING = 400001042;
    private static final int BEGINNER_THREE_SNAILS = 1000;
    /** core 10050017 (job "pirate"), common to the pirate groups */
    private static final int OVERDRIVE = Job.OVERDRIVE;
    /** v272 core 10020062 of group 19212; the test data (v271) has no Lethe group and no Lethe cores */
    private static final int DOMINUS_DREAD_ONSLAUGHT = Lethe.DOMINUS_DREAD_ONSLAUGHT;
    /** core 10050008, job 572: Jett has no group */
    private static final int GRAVITY_CRUSH = Jett.GRAVITY_CRUSH;
    /** core 10040006 of group 2412 */
    private static final int LUCK_OF_THE_DRAW = Phantom.LUCK_OF_THE_DRAW;
    /** an I/L 4th job skill, which a Phantom can steal */
    private static final int CHAIN_LIGHTNING = IceLightning.CHAIN_LIGHTNING;
    private static final int PLENTY_OF_MP = 100_000;
    private static final int LEVEL_10 = 10;
    private static final int LEVEL_200 = 200;
    /** GMS v272 "gms-1115-v272-bowmaster/2026-11-15 1355 Channel 1.txt": the client's Epic Adventure 3121053 cast */
    private static final String BOW_EPIC_ADVENTURE_CAST = "F8 AA 4C 09 FF FF FF FF 9D 9F 2F 00 01 00 00 00 14 4B 55 FB"
            + " 0C 13 6B 8F 53 E6 35 E7 00 00 00 01 09 00 00 00 00 00 00 77 15 00 00 00 EE F6 C7 00 15 00 55 73 65 72 20"
            + " 53 74 61 74 20 43 68 61 6E 67 65 20 50 65 74 20 00 00 00 00 1B 00 02 00 80 00 00 01 FF FF FF FF";
    private static final int CAST_SKILL_OFFSET = 8;

    @Before
    public void heroicV271Matrix() {
        V271Matrix.getOtherJobsSkills(0); // the first use reads the WZ (none in tests); then the test data replaces it
        V271Matrix.loadFrom(new WzFile("src/test/resources/heroic-v271/matrix/Etc.wz").getChild("VCore.img"));
    }

    private static Char reborn(int job, int level, int... skills) {
        Char chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public void setStatAndSendPacket(Stat charStat, int value) {
                setStat(charStat, value);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.getAvatarData().getCharacterStat().setLevel((short) level);
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        QuestManager quests = mock(QuestManager.class);
        when(quests.getHiddenRecord(GameConstants.REBIRTH_QR)).thenReturn("count=1;path=" + MAGE_PATH);
        chr.setQuestManager(quests);
        Job handler = mock(Job.class);
        when(handler.acceptsAttack(anyInt())).thenReturn(true);
        when(handler.canBypassCooldownCheck(anyInt(), any(), any(), any())).thenReturn(BypassCooldownCheckType.Check);
        chr.setJobHandler(handler);
        chr.setStat(Stat.mp, PLENTY_OF_MP);
        for (int id : skills) {
            Skill skill = new Skill();
            skill.setSkillId(id);
            skill.setRootId(id / 10000);
            skill.setMaxLevel(1);
            skill.setMasterLevel(1);
            skill.setCurrentLevel(1);
            chr.getSkills().add(skill);
        }
        return chr;
    }

    private static Char ilRebornAsBowmaster(int job, int level) {
        return reborn(job, level, EPIC_ADVENTURE_IL, IL_V_SKILL, MANA_OVERLOAD, EPIC_ADVENTURE_BOW,
                STORM_OF_ARROWS, DECENT_SHARP_EYES, MAPLE_GODDESS_BLESSING);
    }

    private static boolean cast(Char chr, int skillId) {
        return chr.payForSkill(skillId, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    private static boolean attack(Char chr, int skillId) {
        return chr.payForSkill(skillId, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.AttackUseRequest);
    }

    @Test
    public void theOldClassesSkillsAreRefusedAndStartNoCooldown() {
        Char chr = ilRebornAsBowmaster(BOWMASTER, LEVEL_200);
        for (int skillId : new int[]{EPIC_ADVENTURE_IL, IL_V_SKILL, MANA_OVERLOAD}) {
            assertFalse(String.valueOf(skillId), cast(chr, skillId));
            assertFalse(String.valueOf(skillId), attack(chr, skillId));
            assertEquals(0, chr.getRemainingCoolTime(skillId));
            assertEquals(0, chr.getSkillLevel(skillId));
        }
        assertEquals(PLENTY_OF_MP, chr.getStat(Stat.mp));
        assertTrue("the records stay for a rebirth back", chr.getSkills().stream().anyMatch(s -> s.getSkillId() == EPIC_ADVENTURE_IL));
    }

    @Test
    public void theNewClassesSkillsCast() {
        Char chr = ilRebornAsBowmaster(BOWMASTER, LEVEL_200);
        assertTrue(cast(chr, EPIC_ADVENTURE_BOW));
        assertTrue(cast(chr, STORM_OF_ARROWS));
    }

    @Test
    public void commonSkillsCast() {
        Char bowmaster = ilRebornAsBowmaster(BOWMASTER, LEVEL_200);
        assertTrue(cast(bowmaster, DECENT_SHARP_EYES));
        assertTrue(cast(bowmaster, MAPLE_GODDESS_BLESSING));
        assertTrue(cast(bowmaster, BEGINNER_THREE_SNAILS));
        Char archer = ilRebornAsBowmaster(ARCHER, LEVEL_10);
        assertTrue("every class's V node", cast(archer, DECENT_SHARP_EYES));
        assertFalse("a 4th job's group node waits for the 4th job", cast(archer, MAPLE_GODDESS_BLESSING));
    }

    @Test
    public void aRebirthIntoTheSameClassStillCasts() {
        Char il = reborn(ARCH_MAGE_IL, LEVEL_200, EPIC_ADVENTURE_IL, IL_V_SKILL, MANA_OVERLOAD);
        assertTrue(cast(il, EPIC_ADVENTURE_IL));
        assertTrue(cast(il, IL_V_SKILL));
        assertTrue(cast(il, MANA_OVERLOAD));
        assertEquals(1, il.getSkillLevel(EPIC_ADVENTURE_IL));
        Char magician = reborn(MAGICIAN, LEVEL_10, EPIC_ADVENTURE_IL);
        assertFalse("the 4th job's skills wait for the 4th job, as the rebirth lock has them", cast(magician, EPIC_ADVENTURE_IL));
    }

    @Test
    public void aRebornBowmasterCannotCastEpicAdventureIL() {
        Char bowmaster = ilRebornAsBowmaster(BOWMASTER, LEVEL_200);
        assertFalse(cast(bowmaster, EPIC_ADVENTURE_IL));
        assertFalse(attack(bowmaster, EPIC_ADVENTURE_IL));
    }

    @Test
    public void aJobWithNoCoreGroupCastsItsOwnAndItsBranchesVSkills() {
        Char lethe = reborn(JobEnum.LETHE_4.getJobId(), LEVEL_200, DOMINUS_DREAD_ONSLAUGHT, MANA_OVERLOAD,
                DECENT_SHARP_EYES, STORM_OF_ARROWS, OVERDRIVE);
        assertTrue(cast(lethe, DOMINUS_DREAD_ONSLAUGHT));
        assertTrue("the magician cores", cast(lethe, MANA_OVERLOAD));
        assertTrue(cast(lethe, DECENT_SHARP_EYES));
        assertFalse(cast(lethe, STORM_OF_ARROWS));
        assertFalse("a pirate core", cast(lethe, OVERDRIVE));
        Char jett = reborn(JobEnum.JETT_4.getJobId(), LEVEL_200, GRAVITY_CRUSH, OVERDRIVE, MANA_OVERLOAD);
        assertTrue("its own cores name job 572", cast(jett, GRAVITY_CRUSH));
        assertTrue("the pirate cores", cast(jett, OVERDRIVE));
        assertFalse(cast(jett, MANA_OVERLOAD));
    }

    @Test
    public void aGmCastsEveryClassesSkills() {
        for (JobEnum gm : new JobEnum[]{JobEnum.GM, JobEnum.SUPER_GM}) {
            Char chr = reborn(gm.getJobId(), LEVEL_200, IL_V_SKILL, MANA_OVERLOAD, EPIC_ADVENTURE_IL, STORM_OF_ARROWS);
            for (int skillId : new int[]{IL_V_SKILL, MANA_OVERLOAD, EPIC_ADVENTURE_IL, STORM_OF_ARROWS}) {
                assertTrue(gm + " " + skillId, cast(chr, skillId));
            }
        }
    }

    @Test
    public void aPhantomCastsItsStolenSkillsAndItsOwnVSkills() {
        Char phantom = reborn(JobEnum.PHANTOM_4.getJobId(), LEVEL_200, CHAIN_LIGHTNING, LUCK_OF_THE_DRAW, IL_V_SKILL);
        assertTrue(cast(phantom, CHAIN_LIGHTNING));
        assertTrue(attack(phantom, CHAIN_LIGHTNING));
        assertTrue(cast(phantom, LUCK_OF_THE_DRAW));
        assertFalse("V skills can't be stolen", cast(phantom, IL_V_SKILL));
    }

    @Test
    public void theSkillUseRequestOfAnotherClassIsRefusedAndTheClientReleased() {
        Char chr = mock(Char.class);
        when(chr.getJob()).thenReturn((short) BOWMASTER);
        when(chr.isSkillOfAnotherJob(anyInt())).thenCallRealMethod();
        when(chr.payForSkill(anyInt(), anyInt(), any(), any(), any())).thenCallRealMethod();
        Field field = mock(Field.class, Answers.RETURNS_DEEP_STUBS);
        when(chr.getField()).thenReturn(field);
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        byte[] request = Util.getByteArrayByString(BOW_EPIC_ADVENTURE_CAST);
        ByteBuffer.wrap(request).order(ByteOrder.LITTLE_ENDIAN).putInt(CAST_SKILL_OFFSET, EPIC_ADVENTURE_IL);

        SkillHandler.handleUserSkillUseRequest(c, new InPacket(request));

        verify(chr, never()).checkAndSetSkillCooltime(anyInt(), any(), any(), any());
        verify(field, never()).broadcastPacket(any(), any());
        verify(chr).dispose();
    }
}
