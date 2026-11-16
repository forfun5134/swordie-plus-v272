package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.common.SpecialNodeSkillHandler;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.jwzlib.*;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.skills.vmatrix.V271MatrixTransactions.Result.*;

public class V271SpecialNodesIntegrationTest {
    private final V271MatrixTransactionsIntegrationTest fixture=new V271MatrixTransactionsIntegrationTest();
    @Rule public final HeroicTestDatabase db=fixture.db;
    private final Map<Integer,SkillInfo> oldSkills=new HashMap<>();
    private final long now=1_800_000_000_000L;
    @Before public void setup()throws Exception{
        fixture.setup();db.migrate("V260_V271_Special_Node_Ownership.sql");db.sql("DELETE FROM heroic_matrix_special_nodes");
        ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.ofEpochMilli(now),ZoneOffset.UTC));
        var data=new WzFile("src/test/resources/heroic-v271/matrix/Skill.wz").getChild("SpecialSkillStats.img");
        for(Object obj:data){
            var node=(WzObject<?,?>)obj;int id=Integer.parseInt(node.getName());
            var info=new SkillInfo();info.setSkillId(id);info.setRootId(id/10000);info.setMaxLevel(1);
            for(Object value:node.getChild("common")){
                var stat=(WzObject<?,?>)value;if(stat.getName().equals("maxLevel"))continue;info.addSkillStatInfo(SkillStat.valueOf(stat.getName()),stat.toString());
            }
            oldSkills.put(id,SkillData.getSkillInfos().put(id,info));
        }
    }
    @After public void restore(){
        fixture.restore();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());
        oldSkills.forEach((id,old)->{if(old==null)SkillData.getSkillInfos().remove(id);else SkillData.getSkillInfos().put(id,old);});
    }
    @Test public void registrationAndReplacementRetainOwnershipButOnlyOneActive()throws Exception{
        GameDataAssume.wz();
        var chr=fixture.player(100);
        V271Matrix.handleRequest(chr,fixture.packet(2,30000000,1));
        assertEquals(86,V271Matrix.getPoints(chr));
        assertEquals(now+7*86_400_000L,V271SpecialNodes.owned(chr).get(30000000).expiresAt());
        V271Matrix.handleRequest(chr,fixture.packet(4,30000000));
        assertEquals(30000000,chr.getActiveSpecialNode().getIconID());
        V271Matrix.handleRequest(chr,fixture.packet(2,30000001,1));
        V271Matrix.handleRequest(chr,fixture.packet(4,30000001));
        assertEquals(72,V271Matrix.getPoints(chr));assertEquals(2,V271SpecialNodes.owned(chr).size());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_matrix_special_nodes WHERE active=1"));
        assertEquals(30000001,chr.getActiveSpecialNode().getIconID());
        V271Matrix.handleRequest(chr,fixture.packet(5,30000001));assertNull(chr.getActiveSpecialNode());
        assertEquals(2,V271SpecialNodes.owned(chr).size());
    }
    @Test public void extensionUsesNativePriceAndDoesNotAddThirtyDaysToOldExpiry()throws Exception{
        var chr=fixture.player(100);assertEquals(APPLIED,V271MatrixTransactions.registerSpecial(chr,30000000));
        V271Matrix.handleRequest(chr,fixture.packet(3,30000000));
        assertEquals(49,V271Matrix.getPoints(chr));assertEquals(now+30*86_400_000L,V271SpecialNodes.owned(chr).get(30000000).expiresAt());
        assertEquals(INELIGIBLE,V271MatrixTransactions.extendSpecial(chr,30000000));assertEquals(49,V271Matrix.getPoints(chr));
    }
    @Test public void unknownEventWrongJobAndUnaffordableRequestsDoNothing()throws Exception{
        var chr=fixture.player(13);
        assertEquals(INSUFFICIENT_POINTS,V271MatrixTransactions.registerSpecial(chr,30000000));
        for(int id:new int[]{-1,10000000,30000025,30000033,39999999})assertEquals(INELIGIBLE,V271MatrixTransactions.registerSpecial(chr,id));
        chr.getAvatarData().getCharacterStat().setJob((short)0);
        assertEquals(INELIGIBLE,V271MatrixTransactions.registerSpecial(chr,30000000));
        assertEquals(13,V271Matrix.getPoints(chr));assertTrue(V271SpecialNodes.owned(chr).isEmpty());
    }
    @Test public void expiredNodeCannotStayActiveAfterRelogButCanBeExtended()throws Exception{
        GameDataAssume.wz();
        var chr=fixture.player(100);assertEquals(APPLIED,V271MatrixTransactions.registerSpecial(chr,30000000));
        assertEquals(APPLIED,V271MatrixTransactions.equipSpecial(chr,30000000,true));
        ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.ofEpochMilli(now+8*86_400_000L),ZoneOffset.UTC));
        V271MatrixTransactions.expireSpecial(chr,ResetClock.millis());assertNull(chr.getActiveSpecialNode());
        V271SpecialNodes.reload(chr);assertNull(chr.getActiveSpecialNode());
        assertEquals(0,db.scalar("SELECT active FROM heroic_matrix_special_nodes WHERE core_id=30000000"));
        assertEquals(APPLIED,V271MatrixTransactions.extendSpecial(chr,30000000));assertEquals(38,V271Matrix.getPoints(chr));
        assertNull(chr.getActiveSpecialNode());
    }
    @Test public void rollbackAndInternalCommitReconciliationDoNotDoubleCharge()throws Exception{
        var chr=fixture.player(100);
        assertEquals(RETRY,V271MatrixTransactions.registerSpecial(chr,30000000,fixture.fault(false)));
        assertEquals(100,V271Matrix.getPoints(chr));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_matrix_special_nodes"));
        assertEquals(APPLIED,V271MatrixTransactions.registerSpecial(chr,30000000,fixture.fault(true)));
        assertEquals(86,V271Matrix.getPoints(chr));assertEquals(INELIGIBLE,V271MatrixTransactions.registerSpecial(chr,30000000));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_matrix_special_nodes"));
    }
    @Test public void malformedAndInteractiveActionsNeverBuySpecialNodes()throws Exception{
        var chr=fixture.player(100);
        for(int[] fields:new int[][]{{2,30000000},{3},{4},{5},{3,30000000,30},{2,30000000,2},{99,30000000}})
            V271Matrix.handleRequest(chr,fixture.packet(fields));
        assertEquals(100,V271Matrix.getPoints(chr));assertTrue(V271SpecialNodes.owned(chr).isEmpty());
        chr=fixture.player(100,WorldType.Normal);
        assertEquals(INELIGIBLE,V271MatrixTransactions.registerSpecial(chr,30000000));
    }
    @Test public void newlySupportedBuffWorksOnlyFromItsTriggerAndExpiresCleanly()throws Exception{
        GameDataAssume.wz();
        var chr=fixture.player(100);
        chr.getAccount().setUnion(new Union());
        var handler=new SpecialNodeSkillHandler(chr);
        chr.getQuestManager().getQuests().put(QuestConstants.VOYAGE_PRE_QUEST,
                new Quest(QuestConstants.VOYAGE_PRE_QUEST,QuestStatus.Completed));
        chr.setJobHandler(new Job(chr){
            public boolean isHandlerOfJob(short id){return true;}
            @Override public void handleSkill(Char player,TemporaryStatManager tsm,int skill,int level,InPacket packet,SkillUseInfo info){handler.handleSkill(player,tsm,skill,level,packet,info);}
        });
        chr.setField(new Field(100000000));
        assertEquals(APPLIED,V271MatrixTransactions.registerSpecial(chr,30000009));
        assertEquals(APPLIED,V271MatrixTransactions.equipSpecial(chr,30000009,true));
        var tsm=chr.getTemporaryStatManager();
        handler.handleSkill(chr,tsm,400007014,1,null,new SkillUseInfo());
        assertFalse(tsm.hasStatBySkillId(400007014));
        chr.getSpecialNode().onSkillUse(chr);
        assertTrue(tsm.hasStatBySkillId(400007014));assertEquals(50,tsm.getOption(CharacterTemporaryStat.IndieBDR).nOption);
        assertTrue(chr.hasSkillOnCooldown(400007014));
        V271MatrixTransactions.expireSpecial(chr,now+8*86_400_000L);
        assertFalse(tsm.hasStatBySkillId(400007014));assertEquals(0,chr.getSkillLevel(400007014));
    }
    @Test public void concurrentPurchasesAndEquipmentKeepOneActiveAndExactBalance()throws Exception{
        GameDataAssume.wz();
        var chr=fixture.player(28);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try{
            var a=pool.submit(()->V271MatrixTransactions.registerSpecial(chr,30000000));
            var b=pool.submit(()->V271MatrixTransactions.registerSpecial(chr,30000001));
            assertEquals(APPLIED,a.get());assertEquals(APPLIED,b.get());assertEquals(0,V271Matrix.getPoints(chr));
            a=pool.submit(()->V271MatrixTransactions.equipSpecial(chr,30000000,true));
            b=pool.submit(()->V271MatrixTransactions.equipSpecial(chr,30000001,true));
            assertEquals(APPLIED,a.get());assertEquals(APPLIED,b.get());
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_matrix_special_nodes WHERE active=1"));
            assertEquals(2,V271SpecialNodes.owned(chr).size());
        }finally{pool.shutdownNow();}
    }
}
