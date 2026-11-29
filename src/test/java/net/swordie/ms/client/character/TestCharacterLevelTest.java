package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.enums.WorldId;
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

/**
 * !allclasses at a level: a new character (Lv. 1 beginner, as the creation screen makes it) gets its levels along its
 * class's job path at its first login, keeps the Dual Blade / Cannoneer sub job it was made with, gets no starter kit,
 * and keeps its SP and AP to spend.
 */
public class TestCharacterLevelTest {
    private static final int TAB_SLOTS = 96;
    private static final int ITEM_TYPE_DIVISOR = 10000;
    /** Item.wz Equip 114xxxx: medals (the Dual Blade's job medals 1142107-1142110 come with its advancements) */
    private static final int MEDAL_TYPE = 114;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char made(JobConstants.LoginJob loginJob) {
        GameDataAssume.dats();
        GameDataAssume.wz();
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
        cs.setJob(loginJob.getBeginJob().getJobId());
        cs.setSubJob(loginJob.getCreationSubJob());
        cs.setLevel(1);
        cs.setHp(100);
        cs.setMaxHp(100);
        chr.setJobHandler(JobManager.getJobById((short) cs.getJob(), chr));
        TestCharacterKit.keepPointsToSpend(chr);
        return chr;
    }

    @Test public void aDualBladeGetsItsLevelAndKeepsItsSubJob() {
        Char chr = made(JobConstants.LoginJob.DUAL_BLADE);
        TestCharacterKit.toLevel(chr, JobEnum.BLADE_MASTER.getJobId(), 100);
        assertEquals(100, chr.getLevel());
        assertEquals(JobEnum.BLADE_MASTER.getJobId(), chr.getJob());
        assertEquals(JobConstants.LoginJob.DUAL_BLADE_SUB_JOB, chr.getSubJob());
        assertTrue("AP to spend", chr.getStat(Stat.ap) > 0);
        var equips = chr.getInventoryByType(InvType.EQUIP).getItems().stream().map(Item::getItemId).toList();
        assertTrue("no starter kit, only the job medals: " + equips,
                equips.stream().allMatch(id -> id / ITEM_TYPE_DIVISOR == MEDAL_TYPE));
    }

    @Test public void aCannoneerGetsItsLevelAndKeepsItsSubJob() {
        Char chr = made(JobConstants.LoginJob.CANNONER);
        TestCharacterKit.toLevel(chr, JobEnum.CANNON_MASTER.getJobId(), 140);
        assertEquals(140, chr.getLevel());
        assertEquals(JobEnum.CANNON_MASTER.getJobId(), chr.getJob());
        assertEquals(JobConstants.LoginJob.CANNONEER_SUB_JOB, chr.getSubJob());
        assertTrue("AP to spend", chr.getStat(Stat.ap) > 0);
    }

    @Test public void aRankBHeroIsLevel60AsACrusader() {
        Char chr = made(JobConstants.LoginJob.EXPLORER);
        TestCharacterKit.toLevel(chr, JobEnum.HERO.getJobId(),
                TestCharacterKit.parseLevel("B").levelFor(JobEnum.HERO.getJobId()));
        assertEquals(60, chr.getLevel());
        assertEquals(JobEnum.CRUSADER.getJobId(), chr.getJob());
        assertEquals(0, chr.getSubJob());
    }
}
