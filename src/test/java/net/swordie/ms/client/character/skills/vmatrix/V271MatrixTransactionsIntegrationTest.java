package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.*;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.jwzlib.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.dao.ItemDao;
import org.junit.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.skills.vmatrix.V271MatrixTransactions.Result.*;

public class V271MatrixTransactionsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private final Map<Integer,ItemInfo> oldItems=new HashMap<>();
    private final Map<Integer,SkillInfo> oldSkills=new HashMap<>();
    @Before public void setup()throws Exception{
        db.migrate("V254_Heroic_Economic_Transactions.sql","V257_Heroic_Crystal_Sales.sql","V259_V271_Matrix_Transactions.sql","V260_V271_Special_Node_Ownership.sql");
        db.sql("DELETE FROM heroic_matrix_special_nodes","DELETE FROM heroic_matrix_requests","DELETE FROM heroic_matrix_special",
            "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'matrix:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'matrix:%'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        V271Matrix.loadFrom(new WzFile("src/test/resources/heroic-v271/matrix/Etc.wz").getChild("VCore.img"));
        for(int id:new int[]{2435719,2435902,2439869,2438411,2632972,2830630,2638846}){
            var info=new ItemInfo();info.setItemId(id);info.setInvType(InvType.CONSUME);info.setSlotMax(9999);
            oldItems.put(id,ItemData.items.put(id,info));
        }
        for(int id:new int[]{400001039,400001059,400001000}){
            var info=new SkillInfo();info.setSkillId(id);info.setRootId(id/10000);info.setMaxLevel(30);oldSkills.put(id,SkillData.getSkillInfos().put(id,info));
        }
    }
    @After public void restore(){
        oldItems.forEach((id,old)->{if(old==null)ItemData.items.remove(id);else ItemData.items.put(id,old);});
        oldSkills.forEach((id,old)->{if(old==null)SkillData.getSkillInfos().remove(id);else SkillData.getSkillInfos().put(id,old);});
    }
    Char player(int points)throws Exception{
        return player(points,WorldType.Reboot);
    }
    Char player(int points,WorldType world)throws Exception{
        var chr=db.player(90601,90601,90006,world);chr.getAvatarData().getCharacterStat().setJob((short)112);
        db.sql("DELETE FROM items WHERE inventoryid=906012","DELETE FROM quests WHERE questmanager_id=90601","DELETE FROM skills WHERE charid=90601",
            "REPLACE INTO inventories(id,type,slots) VALUES(906012,2,24)","REPLACE INTO questmanagers(id) VALUES(90601)",
            "UPDATE characters SET consumeinventory=906012,questmanager=90601 WHERE id=90601");
        chr.getConsumeInventory().setId(906012);chr.getConsumeInventory().setSlots(24);chr.getQuestManager().setId(90601);
        var q=new Quest(1477,QuestStatus.Started);q.setQrValue("vPoint="+points+";vMig=1");chr.getQuestManager().getQuests().put(1477,q);
        for(int id:new int[]{QuestConstants.FIFTH_JOB_QUEST,37871,39921})chr.getQuestManager().getQuests().put(id,new Quest(id,QuestStatus.Completed));
        return chr;
    }
    private Item stones(Char chr,int id,int count)throws Exception{
        var item=ItemData.getItemDeepCopy(id);item.setQuantity(count);item.assignId();chr.getConsumeInventory().addItem(item);
        var q=new ItemDao().snapshotForTransaction(item);
        try(var c=db.open();var s=c.prepareStatement(q.getQuery())){int n=0;for(var arg:q.getArgs())s.setObject(++n,arg);assertEquals(1,s.executeUpdate());}
        item.setInit(false);item.setLastSavedHash();return item;
    }
    @Test public void exactCapAndOverflowLeaveAllRequestedStonesIntact()throws Exception{
        var chr=player(9998);var item=stones(chr,2435902,2);
        assertEquals(POINT_CAP,V271MatrixTransactions.useGemstones(chr,2435902,2));assertEquals(2,item.getQuantity());
        assertEquals(APPLIED,V271MatrixTransactions.useGemstones(chr,2435902,1));assertEquals(9999,V271Matrix.getPoints(chr));assertEquals(1,item.getQuantity());
        assertEquals(POINT_CAP,V271MatrixTransactions.useGemstones(chr,2435902,1));assertEquals(1,db.scalar("SELECT quantity FROM items WHERE id="+item.getId()));
    }
    @Test public void invalidCountsAndInsufficientStockNeverClampToSmallerBundle()throws Exception{
        var chr=player(0);var item=stones(chr,2830630,2);
        for(int n:new int[]{-1,0,3,Integer.MAX_VALUE})assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2830630,n));
        assertEquals(2,item.getQuantity());assertEquals(0,V271Matrix.getPoints(chr));
        stones(chr,2638846,1);assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2638846,1));
    }
    @Test public void firstUnlockCostsOneStoneButNoPointsAtCap()throws Exception{
        GameDataAssume.dats();
        GameDataAssume.wz();
        var chr=player(9999);var mirror=stones(chr,2438411,2);
        assertEquals(POINT_CAP,V271MatrixTransactions.useGemstones(chr,2438411,2));assertEquals(0,V271Matrix.coreLevel(chr,10000024));
        assertEquals(APPLIED,V271MatrixTransactions.useGemstones(chr,2438411,1));
        assertEquals(1,V271Matrix.coreLevel(chr,10000024));assertEquals(9999,V271Matrix.getPoints(chr));assertEquals(1,mirror.getQuantity());
        assertEquals(1,db.scalar("SELECT currentlevel FROM skills WHERE charid=90601 AND skillid=400001039"));
        assertEquals(POINT_CAP,V271MatrixTransactions.useGemstones(chr,2438411,1));
    }
    @Test public void conversionCostsTwoAndFullInventoryPreservesPoints()throws Exception{
        var chr=player(3);chr.getConsumeInventory().setSlots(0);
        assertEquals(NO_SPACE,V271MatrixTransactions.convert(chr,1));assertEquals(3,V271Matrix.getPoints(chr));
        chr.getConsumeInventory().setSlots(24);long before=ResetClock.millis();
        assertEquals(APPLIED,V271MatrixTransactions.convert(chr,1));assertEquals(1,V271Matrix.getPoints(chr));
        var item=chr.getConsumeInventory().getItemByItemID(2439869);assertNotNull(item);assertEquals(1,item.getQuantity());
        assertTrue(item.getDateExpire().toMillis()>=before+7*86_400_000L);
        assertTrue(item.getDateExpire().toMillis()<=ResetClock.millis()+7*86_400_000L);
        assertEquals(INSUFFICIENT_POINTS,V271MatrixTransactions.convert(chr,1));
    }
    @Test public void jobQuestAndActualStockRequired()throws Exception{
        var chr=player(20);stones(chr,2438411,1);chr.getQuestManager().getQuests().remove(37871);
        assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2438411,1));
        chr.getQuestManager().getQuests().remove(QuestConstants.FIFTH_JOB_QUEST);
        assertEquals(INELIGIBLE,V271MatrixTransactions.convert(chr,1));
        assertEquals(20,V271Matrix.getPoints(chr));
    }
    EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO heroic_matrix_requests"))throw new SQLException("Failure after all reward writes");
            try{var result=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("Lost commit acknowledgment");return result;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackAndLostCommitAcknowledgmentKeepItemsAndPointsTogether()throws Exception{
        var chr=player(0);var item=stones(chr,2435902,2);
        assertEquals(RETRY,V271MatrixTransactions.useGemstones(chr,2435902,1,fault(false)));
        assertEquals(0,V271Matrix.getPoints(chr));assertEquals(2,item.getQuantity());assertEquals(2,db.scalar("SELECT quantity FROM items WHERE id="+item.getId()));
        assertEquals(APPLIED,V271MatrixTransactions.useGemstones(chr,2435902,1,fault(true)));
        assertEquals(1,V271Matrix.getPoints(chr));assertEquals(1,item.getQuantity());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void concurrentConversionAndUseCannotLosePoints()throws Exception{
        var chr=player(2);stones(chr,2435902,1);var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{go.await();return V271MatrixTransactions.useGemstones(chr,2435902,1);});
            var b=pool.submit(()->{go.await();return V271MatrixTransactions.convert(chr,1);});go.countDown();
            assertEquals(APPLIED,a.get(10,TimeUnit.SECONDS));assertEquals(APPLIED,b.get(10,TimeUnit.SECONDS));
            assertEquals(1,V271Matrix.getPoints(chr));assertEquals(1,chr.getConsumeInventory().getItemByItemID(2439869).getQuantity());
        }finally{pool.shutdownNow();}
    }
    @Test public void freshQuestLoadSeesCommittedPointBalance()throws Exception{
        var chr=player(3);assertEquals(APPLIED,V271MatrixTransactions.convert(chr,1));
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT qrValue FROM quests WHERE questmanager_id=90601 AND QRKey=1477")){
            assertTrue(r.next());var q=new Quest(1477,QuestStatus.Started);q.setQrValue(r.getString(1));chr.getQuestManager().getQuests().put(1477,q);
        }
        assertEquals(1,V271Matrix.getPoints(chr));
    }
    InPacket packet(int... fields){
        var bytes=java.nio.ByteBuffer.allocate(fields.length*4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        for(int field:fields)bytes.putInt(field);return new InPacket(bytes.array());
    }
    @Test public void itemAndMatrixUiUseSameAtomicAuthority()throws Exception{
        var chr=player(9999);var item=stones(chr,2435902,2);
        V271Matrix.useGemstonesFromItem(chr,2435902,1);
        assertEquals(2,item.getQuantity());
        V271Matrix.handleRequest(chr,packet(1,2435902,1));assertEquals(2,item.getQuantity());
        V271Matrix.handleRequest(chr,packet(0,1));assertEquals(9997,V271Matrix.getPoints(chr));
        V271Matrix.handleRequest(chr,packet(1,2435902,2));assertEquals(9999,V271Matrix.getPoints(chr));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void matrixBulkUseConsumesEquivalentStacksTogether() throws Exception {
        var chr = player(11);
        var tradable = stones(chr, 2435719, 7);
        var untradable = stones(chr, 2435902, 3);
        var otherGem = stones(chr, 2830630, 2);

        V271Matrix.useGemstonesFromItem(chr, 2435719, 10);
        assertEquals(11, V271Matrix.getPoints(chr));
        V271Matrix.handleRequest(chr, packet(V271Matrix.REQ_GEMSTONE, 2435719, 11));
        assertEquals(11, V271Matrix.getPoints(chr));
        assertEquals(7, tradable.getQuantity());
        assertEquals(3, untradable.getQuantity());

        V271Matrix.handleRequest(chr, packet(V271Matrix.REQ_GEMSTONE, 2435719, 10));
        assertEquals(21, V271Matrix.getPoints(chr));
        assertNull(chr.getConsumeInventory().getItemByItemID(2435719));
        assertNull(chr.getConsumeInventory().getItemByItemID(2435902));
        assertEquals(2, otherGem.getQuantity());
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM items WHERE id IN (" + tradable.getId() + "," + untradable.getId() + ")"));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }

    @Test public void truncatedPacketNoMutation()throws Exception{
        var chr=player(5);var item=stones(chr,2435902,1);
        for(int[] fields:new int[][]{{},{0},{1},{1,2435902},{2},{2,10000000},{4},{5}})
            V271Matrix.handleRequest(chr,packet(fields));
        assertEquals(5,V271Matrix.getPoints(chr));assertEquals(1,item.getQuantity());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void interactiveKeepsLegacyUseRoute()throws Exception{
        var chr=player(0,WorldType.Normal);var item=stones(chr,2435902,2);
        V271Matrix.useGemstonesFromItem(chr,2435902,1);
        assertEquals(1,V271Matrix.getPoints(chr));assertEquals(1,item.getQuantity());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void raiseAndResetShareAtomicPointsSkillsAndWallet()throws Exception{
        GameDataAssume.dats();
        GameDataAssume.wz();
        var chr=player(20);chr.getAvatarData().getCharacterStat().setMoney(20_000_000L);
        V271Matrix.handleRequest(chr,packet(2,10000000,2));
        assertEquals(9,V271Matrix.getPoints(chr));assertEquals(2,V271Matrix.coreLevel(chr,10000000));
        assertEquals(2,db.scalar("SELECT currentlevel FROM skills WHERE charid=90601 AND skillid=400001000"));
        V271Matrix.handleRequest(chr,packet(6));
        assertEquals(13,V271Matrix.getPoints(chr));assertEquals(1,V271Matrix.coreLevel(chr,10000000));
        assertEquals(10_000_000L,chr.getMoney());
        assertEquals(10_000_000L,db.scalar("SELECT money FROM characterstats WHERE id="+chr.getAvatarData().getCharacterStat().getId()));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void resetOverflowKeepsWalletAndCore()throws Exception{
        GameDataAssume.dats();
        GameDataAssume.wz();
        var chr=player(9999);chr.getAvatarData().getCharacterStat().setMoney(20_000_000L);
        var skill=SkillData.getSkillDeepCopyById(400001000);skill.setCurrentLevel(2);chr.addSkill(skill,true);
        V271Matrix.handleRequest(chr,packet(6));
        assertEquals(9999,V271Matrix.getPoints(chr));assertEquals(2,V271Matrix.coreLevel(chr,10000000));
        assertEquals(20_000_000L,chr.getMoney());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_matrix_requests"));
    }
    @Test public void foreignExpiredAndWrongJobItemsCannotFundPoints()throws Exception{
        var chr=player(0);var item=stones(chr,2435902,2);
        item.setDateExpire(FileTime.fromEpochMillis(ResetClock.millis()-1000));
        assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2435902,1));
        item.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        db.sql("REPLACE INTO inventories(id,type,slots) VALUES(906099,2,24)","UPDATE items SET inventoryid=906099 WHERE id="+item.getId());
        assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2435902,1));
        chr.getAvatarData().getCharacterStat().setJob((short)0);
        assertEquals(INELIGIBLE,V271MatrixTransactions.useGemstones(chr,2435902,1));
        assertEquals(0,V271Matrix.getPoints(chr));assertEquals(2,item.getQuantity());
    }
    @Test public void conversionWireUsesNativeTypeCodeAndStoneCount(){
        // MATRIX_RESULT is 505 (F9 01) on v272, as GMS sends it; the test moved to the v272 number in 934a8847a
        assertArrayEquals(new byte[]{(byte)0xf9,1,0,0,0,0,0,0,0,0,3,0,0,0},V271Matrix.result(0,0,3).getData());
    }
}
