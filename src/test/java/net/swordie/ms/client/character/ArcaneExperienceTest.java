package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class ArcaneExperienceTest {
    @Rule public StandInDatabase db=new StandInDatabase();
    private long[] previous;
    @Before public void curve(){previous=GameConstants.charExp.clone();Arrays.fill(GameConstants.charExp,1000L);}
    @After public void restore(){System.arraycopy(previous,0,GameConstants.charExp,0,previous.length);}
    private Char player(int job,int level){
        var chr=WorldTestUtil.player(WorldType.Reboot);chr.setSkills(new HashSet<>());
        var cs=chr.getAvatarData().getCharacterStat();cs.setJob(job);cs.setLevel(level);cs.setExp(900);
        cs.setAp(3);cs.setStr(4);cs.setDex(4);cs.setInt(4);cs.setLuk(4);cs.setMaxHp(10000);cs.setMaxMp(5000);
        return chr;
    }
    @Test public void fixedExpPlansMultipleLevelsWithoutMutatingLiveCharacter(){
        var chr=player(112,200);var plan=ArcaneExperience.prepare(chr,2200);
        assertEquals(203,plan.level());assertEquals(100,plan.exp());assertEquals(18,plan.ap());
        assertEquals(200,chr.getLevel());assertEquals(900,chr.getAvatarData().getCharacterStat().getExp());
        assertEquals(3,chr.getAvatarData().getCharacterStat().getAp());
    }
    @Test public void burningPreservesLeftoverExpAndCountsEveryBonusLevel(){
        var chr=player(112,200);var cs=chr.getAvatarData().getCharacterStat();
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);cs.setBurningStartLevel(200);
        var plan=ArcaneExperience.prepare(chr,200);
        assertEquals(205,plan.level());assertEquals(100,plan.exp());assertEquals(28,plan.ap());
        cs.setLevel(259);plan=ArcaneExperience.prepare(chr,1200);
        assertEquals(262,plan.level());assertEquals(100,plan.exp());assertEquals(18,plan.ap());
        assertFalse(cs.isBurningEnded());
    }
    @Test public void zeroReceivesBothSpPoolsAndItsOwnHpGrowth(){
        var chr=player(10112,202);var cs=chr.getAvatarData().getCharacterStat();
        cs.getExtendSP().setSpToJobLevel(1,10);cs.getExtendSP().setSpToJobLevel(2,20);
        var plan=ArcaneExperience.prepare(chr,200);
        assertEquals(203,plan.level());assertEquals(16,(int)plan.extendedSp().get(1));assertEquals(26,(int)plan.extendedSp().get(2));
        assertEquals(10500,plan.maxHp());assertEquals(5000,plan.maxMp());
        assertEquals(10,cs.getExtendSP().getSpByJobLevel((byte)1));
    }
    @Test public void autoAssignUsesTheNewApAndKeepsTheLiveStatsUntouched(){
        GameDataAssume.wz();
        var chr=player(212,200);chr.getQuestManager().setHiddenRecord(AutoAbilityModule.QUEST_ID,"instantap=1");
        var plan=ArcaneExperience.prepare(chr,200);
        assertEquals(0,plan.ap());assertEquals(12,plan.inte());assertEquals(4,chr.getAvatarData().getCharacterStat().getInt());
    }
    @Test public void maxLevelDiscardsExpAndRejectsUnsupportedOrOverflowingInputs(){
        var chr=player(112,299);var plan=ArcaneExperience.prepare(chr,2200);
        assertEquals(300,plan.level());assertEquals(0,plan.exp());assertEquals(8,plan.ap());
        chr.getAvatarData().getCharacterStat().setLevel(199);
        assertThrows(IllegalArgumentException.class,()->ArcaneExperience.prepare(chr,100));
        chr.getAvatarData().getCharacterStat().setLevel(200);
        assertThrows(IllegalArgumentException.class,()->ArcaneExperience.prepare(chr,-1));
        assertThrows(ArithmeticException.class,()->ArcaneExperience.prepare(chr,Long.MAX_VALUE));
    }
}
