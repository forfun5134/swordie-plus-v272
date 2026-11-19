package net.swordie.ms.client.character.familiar;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.MessageType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.life.modules.FamiliarHandlerModule;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.loaders.FamiliarData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.familiarcodex.BadgeInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.dao.FamiliarDao;
import org.junit.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.familiar.FamiliarProgression.Result.*;

public class FamiliarProgressionIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    @Before public void setup()throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql","V267_Heroic_Familiar_Progression.sql");
        db.sql("DELETE FROM heroic_familiar_progression WHERE character_id=92001",
                "DELETE FROM familiars WHERE charid=92001",
                "DELETE FROM heroic_economic_receipts WHERE scope_key='familiar:92001'",
                "DELETE FROM heroic_economic_locks WHERE scope_key='familiar:92001'");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE,true));
    }
    @After public void restore(){FeatureOverrides.clear();}
    private Char player()throws Exception {
        var chr=db.player(92001,92001,92001,WorldType.Reboot);
        db.sql("DELETE FROM quests WHERE questmanager_id=92001","REPLACE INTO questmanagers(id) VALUES(92001)","UPDATE characters SET questmanager=92001 WHERE id=92001");
        chr.getQuestManager().setId(92001);chr.getFamiliarCodexManager().setFamiliars(new HashSet<>());return chr;
    }
    private Familiar familiar(Char chr,int id,int grade,int points)throws Exception {
        var f=new Familiar(100100,"test",chr,grade);f.setId(id);f.setLevel(5);f.setGradeExp(points);f.setOptions(new int[]{0,0});
        chr.addFamiliar(f);
        db.sql("INSERT INTO familiars(id,charid,familiarid,name,locked,level,levelcap,lvexp,grade,gradeexp,attack,defense,options) VALUES("+id+",92001,100100,'test',0,5,5,0,"+grade+","+points+",0,0,'0,0')");
        f.setInit(false);f.setLastSavedHash();return f;
    }
    private EconomicTransaction tx(){return new EconomicTransaction(db::open);}
    @Test public void rankChanceBoundariesConsumePointsWithoutApplyingLuckBoost()throws Exception {
        GameDataAssume.wz();
        var chr=player();var common=familiar(chr,920011,0,50);
        common.setAttack(8);common.setDefense(9);
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,common.getId(),()->99,tx()));assertEquals(1,common.getGrade());assertEquals(1,common.getLevel());
        assertEquals(0,common.getAttack());assertEquals(0,common.getDefense());
        var rare=familiar(chr,920012,1,100);
        assertEquals(FAILED,FamiliarProgression.rank(chr,rare.getId(),()->80,tx()));assertEquals(1,rare.getGrade());assertEquals(5,rare.getLevel());assertEquals(50,rare.getGradeExp());
        var other=familiar(chr,920013,1,100);
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,other.getId(),()->79,tx()));assertEquals(2,other.getGrade());assertEquals(0,other.getGradeExp());
        var epic=familiar(chr,920014,2,150);
        assertEquals(FAILED,FamiliarProgression.rank(chr,epic.getId(),()->40,tx()));assertEquals(75,epic.getGradeExp());
        var winner=familiar(chr,920015,2,150);
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,winner.getId(),()->39,tx()));assertEquals(3,winner.getGrade());
    }
    @Test public void fauxmiliarGradesGiveNativeFifteenAndThirtyAndOverflowIsDiscarded()throws Exception {
        var chr=player();var target=familiar(chr,920011,1,80);
        var suspicious=familiar(chr,920012,100,0);suspicious.setFamiliarID(9963000);
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,target.getId(),new long[]{suspicious.getId()},tx()));assertEquals(95,target.getGradeExp());
        var faux=familiar(chr,920013,101,0);faux.setFamiliarID(9963001);
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,target.getId(),new long[]{faux.getId()},tx()));assertEquals(100,target.getGradeExp());
        var empty=familiar(chr,920014,1,0);var another=familiar(chr,920015,101,0);another.setFamiliarID(9963001);
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,empty.getId(),new long[]{another.getId()},tx()));assertEquals(30,empty.getGradeExp());
    }
    @Test public void guaranteeIsSharedAcrossCardsButSeparateByGradeAndSurvivesReload()throws Exception {
        GameDataAssume.wz();
        var chr=player();
        for(int i=0;i<5;i++)assertEquals(FAILED,FamiliarProgression.rank(chr,familiar(chr,920020+i,1,100).getId(),()->99,tx()));
        assertEquals(5,db.scalar("SELECT rare_failures FROM heroic_familiar_progression WHERE character_id=92001"));
        assertEquals("5",chr.getQuestManager().getQuestById(61658).getProperty("Rare"));
        chr.getQuestManager().getQuests().remove(61658);
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,familiar(chr,920025,1,100).getId(),()->99,tx()));
        assertEquals(0,db.scalar("SELECT rare_failures FROM heroic_familiar_progression WHERE character_id=92001"));
        for(int i=0;i<14;i++)assertEquals(FAILED,FamiliarProgression.rank(chr,familiar(chr,920030+i,2,150).getId(),()->99,tx()));
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,familiar(chr,920044,2,150).getId(),()->99,tx()));
        assertEquals(0,db.scalar("SELECT epic_failures FROM heroic_familiar_progression WHERE character_id=92001"));
    }
    @Test public void malformedFusionAndIneligibleRankLeaveEveryFamiliarIntact()throws Exception {
        var chr=player();var target=familiar(chr,920011,1,98);var donor=familiar(chr,920012,0,0);
        assertEquals(INELIGIBLE,FamiliarProgression.rank(chr,target.getId(),()->0,tx()));
        assertEquals(INELIGIBLE,FamiliarProgression.fuse(chr,target.getId(),new long[]{donor.getId(),donor.getId()},tx()));
        assertEquals(INELIGIBLE,FamiliarProgression.fuse(chr,target.getId(),new long[]{target.getId()},tx()));
        donor.setLocked(true);assertEquals(INELIGIBLE,FamiliarProgression.fuse(chr,target.getId(),new long[]{donor.getId()},tx()));donor.setLocked(false);
        donor.setFamiliarID(200200);assertEquals(INELIGIBLE,FamiliarProgression.fuse(chr,target.getId(),new long[]{donor.getId()},tx()));donor.setFamiliarID(100100);
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM familiars WHERE charid=92001"));assertEquals(98,target.getGradeExp());
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,target.getId(),new long[]{donor.getId()},tx()));
        assertEquals(99,target.getGradeExp());assertNull(chr.getFamiliarByID(920012));assertEquals(0,db.scalar("SELECT COUNT(*) FROM familiars WHERE id=920012"));
    }
    private EconomicTransaction fault(boolean lostAck,boolean unavailable){
        var calls=new AtomicInteger();
        return new EconomicTransaction(()->{
            if(unavailable && calls.incrementAndGet()>1)throw new SQLException("Reconciliation offline");
            Connection real=db.open();
            return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
                if(!lostAck && m.getName().equals("prepareStatement") && ((String)a[0]).startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("Before receipt");
                try{Object value=m.invoke(real,a);if(lostAck && m.getName().equals("commit"))throw new SQLException("Lost acknowledgement");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
    }
    @Test public void rollbackAndLostAcknowledgementKeepRankPointsAndPityTogether()throws Exception {
        GameDataAssume.wz();
        var chr=player();var f=familiar(chr,920011,1,100);
        assertEquals(RETRY,FamiliarProgression.rank(chr,f.getId(),()->99,fault(false,false)));
        assertEquals(100,f.getGradeExp());assertEquals(100,db.scalar("SELECT gradeexp FROM familiars WHERE id=920011"));
        assertEquals(FAILED,FamiliarProgression.rank(chr,f.getId(),()->99,fault(true,false)));
        assertEquals(50,f.getGradeExp());assertEquals(1,db.scalar("SELECT rare_failures FROM heroic_familiar_progression WHERE character_id=92001"));
        assertEquals(INELIGIBLE,FamiliarProgression.rank(chr,f.getId(),()->0,tx()));
    }
    @Test public void staleSaveCannotUndoCommittedRankOrResurrectConsumedDonor()throws Exception {
        GameDataAssume.wz();
        var chr=player();var f=familiar(chr,920011,1,100);var stale=FamiliarProgression.copy(f);stale.setGradeExp(99);
        assertEquals(SUCCESS,FamiliarProgression.rank(chr,f.getId(),()->0,tx()));
        var offline=new Char();offline.setId(chr.getId());offline.setAccount(chr.getAccount());
        var holder=new FamiliarDao().createQueryHolder(offline,stale);
        try(var c=db.open()){assertEquals(0,EconomicTransaction.update(c,holder.getQuery(),holder.getArgs()));}
        assertEquals(2,db.scalar("SELECT grade FROM familiars WHERE id=920011"));assertEquals(1,db.scalar("SELECT level FROM familiars WHERE id=920011"));
        var donor=familiar(chr,920012,0,0);var staleDonor=FamiliarProgression.copy(donor);staleDonor.setName("changed");
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,f.getId(),new long[]{donor.getId()},tx()));
        holder=new FamiliarDao().createQueryHolder(chr,staleDonor);
        try(var c=db.open()){assertEquals(0,EconomicTransaction.update(c,holder.getQuery(),holder.getArgs()));}
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM familiars WHERE id=920012"));
    }
    @Test public void unknownCommitQuarantinesWithoutPublishingAndReloadKeepsEarnedLevelSeven()throws Exception {
        var chr=player();var f=familiar(chr,920011,2,150);
        assertEquals(RETRY,FamiliarProgression.rank(chr,f.getId(),()->0,fault(true,true)));
        assertTrue(CharacterMutation.isQuarantined(chr));assertEquals(2,f.getGrade());assertEquals(3,db.scalar("SELECT grade FROM familiars WHERE id=920011"));
        db.sql("UPDATE familiars SET levelcap=7,level=7 WHERE id=920011");
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT * FROM familiars fam WHERE id=920011")){
            r.next();var loaded=new FamiliarDao().fromResultSet(r,"fam");assertEquals(7,loaded.getLevel());assertEquals(7,loaded.getCapLevel());
        }
    }
    @Test public void nativeFusionRejectsDuplicateDonorsAndRankUsesDurableGuarantee()throws Exception {
        var chr=player();var target=familiar(chr,920011,1,99);var donor=familiar(chr,920012,0,0);
        var packet=new OutPacket();packet.encodeByte(2);packet.encodeInt(920012);packet.encodeInt(920012);
        FamiliarHandlerModule.handleFamiliarFuse(chr,920011,new InPacket(packet.getData()));
        assertEquals(99,target.getGradeExp());assertNotNull(chr.getFamiliarByID(920012));
        assertEquals(SUCCESS,FamiliarProgression.fuse(chr,target.getId(),new long[]{donor.getId()},tx()));
        db.sql("UPDATE heroic_familiar_progression SET rare_failures=5 WHERE character_id=92001");
        FamiliarHandlerModule.handleFamiliarUpgrade(chr,920011,new InPacket(new byte[0]));
        assertEquals(2,db.scalar("SELECT grade FROM familiars WHERE id=920011"));assertEquals(0,db.scalar("SELECT rare_failures FROM heroic_familiar_progression WHERE character_id=92001"));
    }
    @Test public void registrationConsumesOnlyTheOwnedSlotAndRollsBackOrReconcilesAtomically()throws Exception {
        GameDataAssume.wz();
        var chr=player();db.sql("DELETE FROM items WHERE inventoryid=920012","REPLACE INTO inventories(id,type,slots) VALUES(920012,2,24)","UPDATE characters SET consumeinventory=920012 WHERE id=92001");
        chr.getConsumeInventory().setId(920012);chr.getConsumeInventory().setSlots(24);
        var info=new ItemInfo();info.setItemId(2870000);info.setFamiliarId(100100);info.setGrade(0);info.setInvType(InvType.CONSUME);info.setSlotMax(9999);
        var previous=ItemData.items.put(2870000,info);
        var assigner=Familiar.class.getDeclaredField("idAssigner");assigner.setAccessible(true);Object oldAssigner=assigner.get(null);
        try {
            Familiar.setIdAssigner(new net.swordie.ms.connection.db.IdAssigner<>(Familiar.class));
            var item=new Item(2870000,1,0,FileTime.MAX_TIME(),InvType.CONSUME,false,Item.Type.ITEM);
            item.setId(92001999);item.setQuantity(2);item.setInventory(chr.getConsumeInventory());item.setInit(true);chr.getConsumeInventory().getItems().add(item);
            var q=new net.swordie.orm.dao.ItemDao().snapshotForTransaction(item);try(var c=db.open()){EconomicTransaction.update(c,q.getQuery(),q.getArgs());}item.setInit(false);item.setLastSavedHash();
            assertEquals(INELIGIBLE,FamiliarProgression.register(chr,1,2870000,-1,1,tx()));
            assertEquals(INELIGIBLE,FamiliarProgression.register(chr,2,2870000,1,1,tx()));
            assertEquals(INELIGIBLE,FamiliarProgression.register(chr,1,2870000,3,1,tx()));
            assertEquals(RETRY,FamiliarProgression.register(chr,1,2870000,1,1,fault(false,false)));
            assertEquals(2,item.getQuantity());assertEquals(0,db.scalar("SELECT COUNT(*) FROM familiars WHERE charid=92001"));
            assertEquals(SUCCESS,FamiliarProgression.register(chr,1,2870000,1,2,fault(true,false)));
            assertEquals(1,item.getQuantity());assertEquals(1,db.scalar("SELECT COUNT(*) FROM familiars WHERE charid=92001"));
            assertEquals(1,chr.getFamiliarCodexManager().getFamiliars().iterator().next().getLevel());
            assertEquals(INELIGIBLE,FamiliarProgression.register(chr,1,2870000,1,2,tx()));assertEquals(1,item.getQuantity());
            assertEquals(SUCCESS,FamiliarProgression.register(chr,1,2870000,1,3,tx()));assertNull(chr.getConsumeInventory().getItemBySlot(1));
            assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE id=92001999"));
        } finally {
            if(previous==null)ItemData.items.remove(2870000);else ItemData.items.put(2870000,previous);
            assigner.set(null,oldAssigner);
        }
    }
    @Test public void slotQuestsRequireIntroAndOneThenTenRealBadgesAndPersistEarnedSlots()throws Exception {
        GameDataAssume.wz();
        var chr=player();var badgesField=FamiliarData.class.getDeclaredField("badgeInfos");badgesField.setAccessible(true);
        @SuppressWarnings("unchecked") var badges=(Map<Integer,net.swordie.ms.loaders.containerclasses.familiarcodex.BadgeInfo>)badgesField.get(null);
        var saved=new HashMap<>(badges);
        try {
            badges.clear();
            for(int i=1;i<=10;i++){var b=new BadgeInfo();b.setBadgeId(i);b.addFamiliar(700000+i);badges.put(i,b);}
            assertFalse(chr.getQuestManager().completeQuestSilently(65456));
            assertEquals(SUCCESS,FamiliarProgression.claimSlot(chr,64997,tx()));
            assertFalse(chr.getQuestManager().completeQuestSilently(65456));
            chr.getFamiliarCodexManager().getCollectedFamiliars().add(700001);
            assertEquals(RETRY,FamiliarProgression.claimSlot(chr,65456,fault(false,false)));
            assertEquals(1,FamiliarPolicy.summonSlots(chr));
            assertTrue(chr.getQuestManager().completeQuestSilently(65456));assertEquals(2,FamiliarPolicy.summonSlots(chr));
            for(int i=2;i<=9;i++)chr.getFamiliarCodexManager().getCollectedFamiliars().add(700000+i);
            assertFalse(chr.getQuestManager().completeQuest(64996));
            chr.getFamiliarCodexManager().getCollectedFamiliars().add(700010);assertTrue(chr.getQuestManager().completeQuest(64996));
            assertEquals(3,FamiliarPolicy.summonSlots(chr));assertEquals(3,db.scalar("SELECT unlocked_slots FROM heroic_familiar_progression WHERE character_id=92001"));
            chr.getQuestManager().getQuests().clear();FamiliarProgression.onLogin(chr);assertEquals(3,FamiliarPolicy.summonSlots(chr));
            assertEquals("1",chr.getQuestManager().getQuestById(506004).getProperty("slot3"));
        }finally{badges.clear();badges.putAll(saved);}
    }
    @Test public void firstUpdateOpensTheSecondSlotWithoutARelog()throws Exception {
        GameDataAssume.wz();
        var chr=player();var badgesField=FamiliarData.class.getDeclaredField("badgeInfos");badgesField.setAccessible(true);
        @SuppressWarnings("unchecked") var badges=(Map<Integer,BadgeInfo>)badgesField.get(null);
        var saved=new HashMap<>(badges);
        var channel=new EmbeddedChannel(new PacketEncoder());
        try {
            badges.clear();
            var b=new BadgeInfo();b.setBadgeId(1);b.addFamiliar(700001);badges.put(1,b);
            assertEquals(SUCCESS,FamiliarProgression.claimSlot(chr,64997,tx()));
            chr.getFamiliarCodexManager().getCollectedFamiliars().add(700001);
            var client=new Client(channel,new byte[4],new byte[4]);
            channel.attr(NettyClient.CLIENT_KEY).set(client);
            channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
            client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);
            assertEquals(SUCCESS,FamiliarProgression.claimSlot(chr,65456,tx()));
            // no ';' after the last pair since 33fe85b73, as GMS sends records
            assertTrue("the client reads the second slot from 65456's famimax record, which login sends as a quest-ex record",
                    exRecords(channel).contains("65456=famimax=1"));
        }finally{channel.finishAndReleaseAll();chr.setClient(null);badges.clear();badges.putAll(saved);}
    }
    /** The quest-ex records (key=value) the client got. */
    private List<String> exRecords(EmbeddedChannel channel){
        var records=new ArrayList<String>();byte[] seed=new byte[4];
        for(ByteBuf frame=channel.readOutbound();frame!=null;frame=channel.readOutbound()){
            try{
                frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
                MapleCrypto.encInit(seed[0],body,true);
                MapleCrypto.getNewIv(seed);
                var packet=new InPacket(body);
                if(packet.decodeShort()==OutHeader.MESSAGE.getValue()
                        && packet.decodeByte()==MessageType.QUEST_RECORD_EX_MESSAGE.getVal())records.add(packet.decodeInt()+"="+packet.decodeString());
            }finally{frame.release();}
        }
        return records;
    }
}
