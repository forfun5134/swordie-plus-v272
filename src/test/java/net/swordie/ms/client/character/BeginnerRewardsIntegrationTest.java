package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.life.pet.PetSkill;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.BeginnerRewards.Result.*;

public class BeginnerRewardsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private PetInfo oldPet;private EquipItemInfo oldBadge,oldShoulder,oldRing;
    private Set<ItemOption> oldOptions;
    private Map optionCache,oldOptionCache;
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql","V257_Heroic_Crystal_Sales.sql","V258_Beginner_Reward_Claims.sql");
        db.sql("DELETE FROM heroic_beginner_claims","DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'beginner:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'beginner:%'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
        // Independent fixture from v271 Pet5002099 and Character/Accessory01182286 XML.
        var pet=new PetInfo();pet.setItemID(5002099);pet.setInvType(InvType.CASH);pet.setLife(3);pet.setCash(true);
        pet.setNoRevive(true);pet.setNoMoveToLocker(true);pet.setNoScroll(true);pet.setPickupItem(true);pet.setConsumeHP(true);pet.setConsumeMP(true);
        oldPet=ItemData.pets.put(5002099,pet);
        var badge=new EquipItemInfo();badge.setItemId(1182286);badge.setrLevel((short)30);
        badge.setiStr((short)2);badge.setiDex((short)2);badge.setiInt((short)2);badge.setiLuk((short)2);badge.setiPad((short)1);badge.setiMad((short)1);
        badge.setTradeBlock(true);badge.setNotSale(true);badge.setOptions(new ArrayList<>(Collections.nCopies(7,0)));badge.setSockets(new ArrayList<>(Collections.nCopies(3,0)));
        oldBadge=ItemData.equips.put(1182286,badge);
        var shoulder=new EquipItemInfo();shoulder.setItemId(1152207);shoulder.setrLevel((short)30);shoulder.setTuc((short)2);
        shoulder.setiStr((short)1);shoulder.setiDex((short)1);shoulder.setiInt((short)1);shoulder.setiLuk((short)1);
        shoulder.setiPDD((short)30);shoulder.setTradeBlock(true);shoulder.setNotSale(true);
        shoulder.setOptions(new ArrayList<>(Collections.nCopies(7,0)));shoulder.setSockets(new ArrayList<>(Collections.nCopies(3,0)));
        oldShoulder=ItemData.equips.put(1152207,shoulder);
        var ring=new EquipItemInfo();ring.setItemId(1113304);ring.setrLevel((short)60);
        ring.setiStr((short)2);ring.setiDex((short)2);ring.setiInt((short)2);ring.setiLuk((short)2);ring.setiPad((short)3);ring.setiMad((short)3);
        ring.setTradeBlock(true);ring.setNotSale(true);ring.setOptions(new ArrayList<>(Collections.nCopies(7,0)));ring.setSockets(new ArrayList<>(Collections.nCopies(3,0)));
        oldRing=ItemData.equips.put(1113304,ring);
        // A small real option pool exercises the production roller without requiring local WZ files.
        oldOptions=ItemData.equipCubeItemOptions;
        Set<ItemOption> options=new HashSet<>();
        for(int id:new int[]{10001,10002}){
            var option=new ItemOption();option.setId(id);option.setWeight(1);option.setOptionType(0);
            option.setString(id==10001?"STR +#incSTR":"DEX +#incDEX");
            option.addStatValue(3,id==10001?BaseStat.str:BaseStat.dex,2);options.add(option);
        }
        ItemData.equipCubeItemOptions=options;
        var cache=ItemConstants.class.getDeclaredField("weightedItemOptionsCache");cache.setAccessible(true);
        optionCache=(Map)cache.get(null);oldOptionCache=new HashMap(optionCache);optionCache.clear();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());
    }
    @After public void restore(){
        if(oldPet==null)ItemData.pets.remove(5002099);else ItemData.pets.put(5002099,oldPet);
        if(oldBadge==null)ItemData.equips.remove(1182286);else ItemData.equips.put(1182286,oldBadge);
        if(oldShoulder==null)ItemData.equips.remove(1152207);else ItemData.equips.put(1152207,oldShoulder);
        if(oldRing==null)ItemData.equips.remove(1113304);else ItemData.equips.put(1113304,oldRing);
        ItemData.equipCubeItemOptions=oldOptions;
        optionCache.clear();optionCache.putAll(oldOptionCache);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());
        FeatureOverrides.clear();
    }
    private Char player(WorldType type)throws Exception {
        var chr=db.player(90501,90501,90005,type);
        db.sql("DELETE FROM items WHERE inventoryid IN(905011,905015)","DELETE FROM quests WHERE questmanager_id=90501",
                "REPLACE INTO inventories(id,type,slots) VALUES(905011,1,24),(905015,5,24)","REPLACE INTO questmanagers(id) VALUES(90501)",
                "UPDATE characters SET equipinventory=905011,cashinventory=905015,questmanager=90501 WHERE id=90501");
        chr.getEquipInventory().setId(905011);chr.getEquipInventory().setSlots(24);
        chr.getCashInventory().setId(905015);chr.getCashInventory().setSlots(24);chr.getQuestManager().setId(90501);
        chr.getAvatarData().getCharacterStat().setLevel(33);return chr;
    }
    @Test public void levelAndWorldGateWithoutCompletingQuest()throws Exception {
        var chr=player(WorldType.Reboot);chr.getAvatarData().getCharacterStat().setLevel(32);
        assertEquals(INELIGIBLE,BeginnerRewards.claim(chr,61643));assertFalse(chr.getQuestManager().hasQuestCompleted(61643));
        assertEquals(INELIGIBLE,BeginnerRewards.claim(chr,61650));
        assertEquals(INELIGIBLE,BeginnerRewards.claim(player(WorldType.Normal),61643));
    }
    @Test public void petAndBadgeCommitWithQuestAndSurviveReload()throws Exception {
        var chr=player(WorldType.Reboot);assertEquals(GRANTED,BeginnerRewards.claim(chr,61643));
        assertTrue(chr.getQuestManager().hasQuestCompleted(61643));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_beginner_claims"));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
        assertEquals(2,db.scalar("SELECT status FROM quests WHERE questmanager_id=90501 AND QRKey=61643"));
        var pet=(PetItem)chr.getCashInventory().getItemByItemID(5002099);
        assertEquals(NOW+259_200_000L,pet.getDateDead().toMillis());
        assertEquals(NOW+259_200_000L,pet.getDateExpire().toMillis());
        assertEquals(PetSkill.ITEM_PICKUP.getVal()|PetSkill.AUTO_HP.getVal()|PetSkill.AUTO_MP.getVal(),pet.getPetSkill());
        var badge=(Equip)chr.getEquipInventory().getItemByItemID(1182286);
        assertEquals(2,badge.getiStr());assertEquals(1,badge.getiPad());assertTrue(badge.getDateExpire().isMaxTime());
        // New quest/inventory memory must still see the durable receipt; do not re-seed the database.
        chr.setQuestManager(new QuestManager(chr));chr.getQuestManager().setId(90501);
        assertEquals(ALREADY_CLAIMED,BeginnerRewards.claim(chr,61643));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
        assertEquals(97,db.scalar("SELECT petSkill FROM items WHERE itemid=5002099 AND inventoryid=905015"));
    }
    @Test public void eitherFullInventoryLeavesEntireBundleUnclaimed()throws Exception {
        for(var type:List.of(InvType.CASH,InvType.EQUIP)){
            var chr=player(WorldType.Reboot);chr.getInventoryByType(type).setSlots(0);
            assertEquals(NO_SPACE,BeginnerRewards.claim(chr,61643));assertFalse(chr.getQuestManager().hasQuestCompleted(61643));
            assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_beginner_claims"));
            assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
            chr.getInventoryByType(type).setSlots(24);
        }
    }
    private EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO quests"))throw new SQLException("Failure after pet and badge writes");
            try{var result=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("Lost commit acknowledgment");return result;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackThenLostAcknowledgmentCannotDuplicate()throws Exception {
        var chr=player(WorldType.Reboot);
        assertEquals(RETRY,BeginnerRewards.claim(chr,61643,fault(false)));
        assertTrue(chr.getEquipInventory().getItems().isEmpty());assertTrue(chr.getCashInventory().getItems().isEmpty());
        assertFalse(chr.getQuestManager().hasQuestCompleted(61643));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
        assertEquals(GRANTED,BeginnerRewards.claim(chr,61643,fault(true)));
        assertEquals(ALREADY_CLAIMED,BeginnerRewards.claim(chr,61643));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_beginner_claims"));
    }
    @Test public void concurrentQuestRequestsCommitOnce()throws Exception {
        var chr=player(WorldType.Reboot);var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{go.await();return BeginnerRewards.claim(chr,61643);});var b=pool.submit(()->{go.await();return BeginnerRewards.claim(chr,61643);});go.countDown();
            assertEquals(Set.of(GRANTED,ALREADY_CLAIMED),Set.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)));
            assertEquals(2,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
        }finally{pool.shutdownNow();}
    }
    @Test public void normalAndSilentQuestCompletionCannotBypassRewardTransaction()throws Exception {
        var chr=player(WorldType.Reboot);
        assertTrue(chr.getQuestManager().completeQuest(61643));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_beginner_claims"));
        assertFalse(chr.getQuestManager().completeQuestSilently(61643));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid IN(905011,905015)"));
    }
    @Test public void scriptBridgeUsesSameClaim()throws Exception {
        var chr=player(WorldType.Reboot);
        var method=ScriptManagerImpl.class.getMethod("claimBeginnerReward",int.class);
        assertEquals(GRANTED,method.invoke(chr.getScriptManager(),61643));
        assertEquals(ALREADY_CLAIMED,method.invoke(chr.getScriptManager(),61643));
    }
    @Test public void equipmentTutorialsEnforceLevelAndOrderedPrerequisite()throws Exception {
        var chr=player(WorldType.Reboot);chr.getAvatarData().getCharacterStat().setLevel(59);
        assertEquals(INELIGIBLE,BeginnerRewards.claim(chr,61649));
        chr.getAvatarData().getCharacterStat().setLevel(60);
        assertEquals(INELIGIBLE,BeginnerRewards.claim(chr,61650));
        assertTrue(chr.getQuestManager().completeQuest(61649));
        assertTrue(chr.getQuestManager().completeQuestSilently(61650));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_beginner_claims"));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id=90501 AND status=2"));
    }
    @Test public void curbrockProfilesPersistWithoutInventedFlamesOrExpiry()throws Exception {
        var chr=player(WorldType.Reboot);chr.getAvatarData().getCharacterStat().setLevel(60);
        assertEquals(GRANTED,BeginnerRewards.claim(chr,61649));
        assertEquals(GRANTED,BeginnerRewards.claim(chr,61650));
        // Historical video establishes the item/rank; v271 needs visible rolls and v267 grants three lines.
        var shoulder=(Equip)chr.getEquipInventory().getItemByItemID(1152207);
        assertEquals(ItemGrade.Rare.getVal(),shoulder.getBaseGrade());
        for(int option:shoulder.getOptionBase())assertTrue("Every line must be rolled before delivery",Set.of(10001,10002).contains(option));
        assertArrayEquals(new int[]{0,0,0},shoulder.getOptionBonus());
        assertEquals(1,shoulder.getiStr());assertEquals(30,shoulder.getiPDD());
        assertTrue(shoulder.getDateExpire().isMaxTime());
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT i.* FROM items i WHERE inventoryid=905011 ORDER BY itemid")){
            assertTrue(r.next());var ring=(Equip)new net.swordie.orm.dao.ItemDao().fromResultSet(r,"i");
            assertEquals(1113304,ring.getItemId());assertEquals(2,ring.getiStr());assertEquals(2,ring.getiDex());
            assertEquals(2,ring.getiInt());assertEquals(2,ring.getiLuk());assertEquals(3,ring.getiPad());assertEquals(3,ring.getiMad());
            assertArrayEquals(new int[]{0,0,0},ring.getOptionBase());assertArrayEquals(new int[]{0,0,0},ring.getOptionBonus());
            assertEquals(0,ring.getfSTR());assertEquals(0,ring.getfDEX());assertEquals(0,ring.getfINT());assertEquals(0,ring.getfLUK());
            assertEquals(0,ring.getfATT());assertEquals(0,ring.getfMATT());assertTrue(ring.getDateExpire().isMaxTime());
            assertTrue(r.next());var reloaded=(Equip)new net.swordie.orm.dao.ItemDao().fromResultSet(r,"i");
            assertArrayEquals(shoulder.getOptionBase(),reloaded.getOptionBase());assertFalse(r.next());
        }
        chr.setQuestManager(new QuestManager(chr));chr.getQuestManager().setId(90501);
        assertEquals(ALREADY_CLAIMED,BeginnerRewards.claim(chr,61649));
        assertEquals(ALREADY_CLAIMED,BeginnerRewards.claim(chr,61650));
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT i.* FROM items i WHERE inventoryid=905011 AND itemid=1152207")){
            assertTrue(r.next());var reloaded=(Equip)new net.swordie.orm.dao.ItemDao().fromResultSet(r,"i");
            assertArrayEquals("Replaying a claim must not reroll the item",shoulder.getOptionBase(),reloaded.getOptionBase());
        }
    }
    @Test public void equipmentCapacityAndRollbackKeepTutorialsClaimable()throws Exception {
        var chr=player(WorldType.Reboot);chr.getAvatarData().getCharacterStat().setLevel(60);
        chr.getEquipInventory().setSlots(0);
        assertEquals(NO_SPACE,BeginnerRewards.claim(chr,61649));assertFalse(chr.getQuestManager().hasQuestCompleted(61649));
        chr.getEquipInventory().setSlots(1);
        assertEquals(RETRY,BeginnerRewards.claim(chr,61649,fault(false)));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=905011"));
        assertEquals(GRANTED,BeginnerRewards.claim(chr,61649,fault(true)));
        assertEquals(NO_SPACE,BeginnerRewards.claim(chr,61650));assertFalse(chr.getQuestManager().hasQuestCompleted(61650));
        chr.getEquipInventory().setSlots(2);
        assertEquals(RETRY,BeginnerRewards.claim(chr,61650,fault(false)));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=905011"));
        assertEquals(GRANTED,BeginnerRewards.claim(chr,61650,fault(true)));
        assertEquals(ALREADY_CLAIMED,BeginnerRewards.claim(chr,61650));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=905011"));
    }
}
