package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.client.jobs.jianghu.MoXuan;
import net.swordie.ms.client.jobs.shine.ErelLight;
import net.swordie.ms.client.jobs.shine.SiaAstelle;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.WorldId;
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
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** A beginner (a reborn one too) that picks Mo Xuan, Sia Astelle or Erel Light with @job gets what the class's story skip gives. */
public class JianghuShineJobPathTest {
    private static final int MO_XUAN = 17512;
    private static final int SIA_ASTELLE = 18212;
    private static final int EREL_LIGHT = 18112;
    private static final int PENTES_GUARDIAN = 1143540;
    private static final int EQUIP_TAB_SLOTS = 24;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char beginner(int level) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.getEquipInventory().setSlots(EQUIP_TAB_SLOTS);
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

    private static int level(Char chr, int skillId) {
        Skill s = chr.getSkill(skillId);
        return s == null ? -1 : s.getCurrentLevel();
    }

    private static void learnedAtZero(Char chr, int... ids) {
        for (int id : ids) {
            Skill zero = new Skill();
            zero.setSkillId(id);
            zero.setCurrentLevel(0);
            chr.getSkills().add(zero);
        }
    }

    @Test public void theMenuListsAllThree() {
        List<String> groups = List.of(JobPathModule.GROUPS);
        for (int job : new int[]{MO_XUAN, SIA_ASTELLE, EREL_LIGHT}) {
            var choice = JobPathModule.getChoice(job);
            assertNotNull("job " + job, choice);
            assertTrue(choice.getName(), groups.contains(choice.getGroup()));
        }
        assertEquals(List.of(17500, 17510, 17511, 17512), JobPathModule.getJobPath(MO_XUAN));
        assertEquals(List.of(18200, 18210, 18211, 18212), JobPathModule.getJobPath(SIA_ASTELLE));
        assertEquals(List.of(18100, 18110, 18111, 18112), JobPathModule.getJobPath(EREL_LIGHT));
    }

    @Test public void moXuanGetsHisBeginnerSkillsKitAndMedal() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        String result = JobPathModule.choosePath(chr, MO_XUAN);
        assertEquals(result, 17500, chr.getJob());
        assertTrue("Xuanshan Spirit", level(chr, MoXuan.XUANSHAN_SPIRIT) > 0);
        assertEquals("Return to Xuanshan", 1, level(chr, MoXuan.RETURN_TO_XUANSHAN));
        assertTrue("Worn Martial Brace", chr.hasItem(1403000));
        assertTrue("Worn Brace Band", chr.hasItem(1352860));
        assertTrue("1st job medal", chr.hasItem(1143221));
    }

    @Test public void aRebornMoXuanGetsHisBeginnerSkillsBack() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        learnedAtZero(chr, MoXuan.XUANSHAN_SPIRIT, MoXuan.RETURN_TO_XUANSHAN);
        JobPathModule.choosePath(chr, MO_XUAN);
        assertTrue("Xuanshan Spirit", level(chr, MoXuan.XUANSHAN_SPIRIT) > 0);
        assertEquals("Return to Xuanshan", 1, level(chr, MoXuan.RETURN_TO_XUANSHAN));
        chr.getSkill(MoXuan.RETURN_TO_XUANSHAN).setCurrentLevel(0);
        chr.giveStartSkills();
        assertEquals("Return to Xuanshan is a start skill the client is sent", 1,
                level(chr, MoXuan.RETURN_TO_XUANSHAN));
    }

    @Test public void moXuanPickedWithJobHasHisTutorialQuestsDone() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        JobPathModule.choosePath(chr, MO_XUAN);
        var qm = chr.getQuestManager();
        for (int q = MoXuan.FIRST_TUTORIAL_QUEST; q <= MoXuan.LAST_TUTORIAL_QUEST; q++) {
            assertTrue("quest " + q, qm.hasQuestCompleted(q));
        }
    }

    @Test public void aMoXuanInHisTutorialKeepsPlayingIt() {
        GameDataAssume.wz();
        Char chr = beginner(1);
        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.MO_XUAN.getJobId());
        ClassQuestSetupModule.completeRequiredQuests(chr);
        assertFalse("Return to Xuanshan", chr.getQuestManager().hasQuestCompleted(MoXuan.FIRST_TUTORIAL_QUEST));

        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.MO_XUAN_1.getJobId());
        chr.getQuestManager().completeQuestSilently(MoXuan.FIRST_TUTORIAL_QUEST);
        ClassQuestSetupModule.completeRequiredQuests(chr);
        assertFalse("a later tutorial quest", chr.getQuestManager().hasQuestCompleted(MoXuan.LAST_TUTORIAL_QUEST));
    }

    @Test public void siaGetsWhatHerStorySkipGives() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        String result = JobPathModule.choosePath(chr, SIA_ASTELLE);
        assertEquals(result, 18200, chr.getJob());
        assertEquals("Ray", 1, level(chr, SiaAstelle.RAY));
        assertEquals("Stellar I - Antares", 1, level(chr, SiaAstelle.STELLAR_ANTARES));
        assertEquals("Ray's master level", 20, chr.getSkill(SiaAstelle.RAY).getMasterLevel());
        assertEquals("Return to Oort", 1, level(chr, SiaAstelle.RETURN_TO_OORT));
        assertEquals("Stellar Marking", 1, level(chr, SiaAstelle.STELLAR_MARKING));
        assertEquals("Starry Wave", 1, level(chr, SiaAstelle.STARRY_WAVE));
        assertEquals("Stellar Reset", 1, level(chr, SiaAstelle.STELLAR_RESET));
        assertTrue("Shining Celestial Light", chr.hasItem(1253000));
        assertTrue("Zodiac Compass", chr.hasItem(1352870));
        assertTrue("1st job medal", chr.hasItem(1143437));
    }

    @Test public void aRebornSiaKeepsHerLevelsAndRelearnsTheRest() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        chr.addSkill(SiaAstelle.RAY, 7, 20);
        learnedAtZero(chr, SiaAstelle.STELLAR_MARKING, SiaAstelle.RETURN_TO_OORT);
        JobPathModule.choosePath(chr, SIA_ASTELLE);
        assertEquals("Ray kept", 7, level(chr, SiaAstelle.RAY));
        assertEquals("Stellar Marking", 1, level(chr, SiaAstelle.STELLAR_MARKING));
        assertEquals("Return to Oort", 1, level(chr, SiaAstelle.RETURN_TO_OORT));
    }

    @Test public void erelGetsReturnToHeliaAndHisMedal() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        String result = JobPathModule.choosePath(chr, EREL_LIGHT);
        assertEquals(result, 18100, chr.getJob());
        assertEquals("Return to Helia", 1, level(chr, ErelLight.RETURN_TO_HELIA));
        assertTrue("Pente's Guardian", chr.hasItem(PENTES_GUARDIAN));
        assertTrue("Shining Gram", chr.hasItem(1433001));
        assertTrue("Keir", chr.hasItem(ErelLight.KEIR));
    }

    @Test public void aRebornErelGetsReturnToHeliaBack() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        learnedAtZero(chr, ErelLight.RETURN_TO_HELIA);
        JobPathModule.choosePath(chr, EREL_LIGHT);
        assertEquals("Return to Helia", 1, level(chr, ErelLight.RETURN_TO_HELIA));
    }
}
