package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.client.jobs.legend.Luminous;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.Stat;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A beginner (a reborn one too) that picks Luminous with @job gets what the tutorial's Light or Dark choice gives. */
public class LuminousJobPathTest {
    private static final int LUMINOUS_FINAL_JOB = 2712;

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
        var look = new AvatarLook(true); // the starter kit puts on the items it gives
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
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

    @Test public void choosingLuminousGivesTheLightPathsAttack() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        String result = JobPathModule.choosePath(chr, LUMINOUS_FINAL_JOB);
        assertEquals(result, 2700, chr.getJob());
        assertEquals("Flash Shower", 1, level(chr, Luminous.FLASH_SHOWER));
        assertEquals("Light Affinity", 1, level(chr, Luminous.LIGHT_AFFINITY));
        assertEquals("Sunfire", 1, level(chr, Luminous.SUNFIRE));
        assertEquals("Eclipse", 1, level(chr, Luminous.ECLIPSE));
        assertEquals("Abyssal Drop not given", -1, level(chr, Luminous.ABYSSAL_DROP));
        assertTrue("the Light route is recorded", Luminous.hasRoute(chr) && !Luminous.isDarkRoute(chr));
    }

    @Test public void aDarkRouteRecordGivesTheDarkPathsAttack() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        Luminous.setRoute(chr, true);
        JobPathModule.choosePath(chr, LUMINOUS_FINAL_JOB);
        assertEquals("Abyssal Drop", 1, level(chr, Luminous.ABYSSAL_DROP));
        assertEquals("Dark Affinity", 1, level(chr, Luminous.DARK_AFFINITY));
        assertEquals("Flash Shower not given", -1, level(chr, Luminous.FLASH_SHOWER));
    }

    @Test public void aLuminousLeftWithoutHerAttackGetsItOnLogin() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        chr.setJob(2700);
        Luminous.setRoute(chr, true);
        assertEquals(-1, level(chr, Luminous.ABYSSAL_DROP));
        ClassQuestSetupModule.onLogin(chr);
        assertEquals("Abyssal Drop", 1, level(chr, Luminous.ABYSSAL_DROP));
        assertEquals("Flash Shower not given", -1, level(chr, Luminous.FLASH_SHOWER));
    }

    @Test public void aRebornLuminousKeepsTheLevelsItHad() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = beginner(GameConstants.JOB_PATH_MIN_LEVEL + 1);
        chr.addSkill(Luminous.FLASH_SHOWER, 20, 20);
        JobPathModule.choosePath(chr, LUMINOUS_FINAL_JOB);
        assertEquals(20, level(chr, Luminous.FLASH_SHOWER));
        assertTrue(chr.getStat(Stat.ap) >= 0);
    }
}
