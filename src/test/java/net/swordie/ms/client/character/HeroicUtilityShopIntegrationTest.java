package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.connection.packet.ContentPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.HeroicUtilityShop.Result.*;

public class HeroicUtilityShopIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private ItemInfo previous;
    private String previousName;
    private final byte[] wireSeed=new byte[4];
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),FeatureOverrides.worldScope(ServerFeatures.Preset.HEROIC.getValues()));
        db.migrate("V254_Heroic_Economic_Transactions.sql","V257_Heroic_Crystal_Sales.sql","V261_Heroic_Utility_Purchases.sql");
        db.sql("DELETE FROM heroic_utility_purchases","DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'utility:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'utility:%'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
        var info=new ItemInfo();info.setItemId(5252030);info.setCash(true);info.setInvType(InvType.CASH);info.setSlotMax(1);
        previous=ItemData.items.put(5252030,info);
        previousName=StringData.getItemStrings().put(5252030,"Monster Park Additional Entry Ticket");
    }
    @After public void restore()throws Exception {FeatureOverrides.clear();if(previous==null)ItemData.items.remove(5252030);else ItemData.items.put(5252030,previous);if(previousName==null)StringData.getItemStrings().remove(5252030);else StringData.getItemStrings().put(5252030,previousName);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player(int id,WorldType type)throws Exception {
        var chr=db.player(id,90701,90007,type);int inv=id*10+5;
        db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",5,24)",
                "UPDATE characters SET cashinventory="+inv+" WHERE id="+id,"UPDATE characterstats SET money=30000000 WHERE id="+id);
        chr.getCashInventory().setId(inv);chr.getCashInventory().setSlots(24);chr.getAvatarData().getCharacterStat().setMoney(30_000_000);
        chr.getAccount().setNxCredit(123);chr.getAccount().setNxPrepaid(456);return chr;
    }
    @Test public void mesoOfferNeverChargesNxOrAddsClearsAndSurvivesReload()throws Exception {
        var chr=player(90701,WorldType.Reboot);int clears=MonsterPark.getClearsToday(chr);
        assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        assertEquals(23_000_000,chr.getMoney());assertEquals(23_000_000,db.scalar("SELECT money FROM characterstats WHERE id=90701"));
        assertEquals(123,chr.getAccount().getNxCredit());assertEquals(456,chr.getAccount().getNxPrepaid());
        assertEquals(clears,MonsterPark.getClearsToday(chr));assertEquals(1,chr.getCashInventory().getQuantity(5252030));
        var item=chr.getCashInventory().getItemByItemID(5252030);assertEquals(NOW+1_209_600_000L,item.getDateExpire().toMillis());
        assertTrue(item.getCashItemSerialNumber()>0);assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        assertEquals(1,db.scalar("SELECT quantity FROM items WHERE inventoryid=907015"));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        assertEquals(1,MonsterPark.getTicketClearsLeft(chr));
        for(int gate=1;gate<=3;gate++)assertFalse(MonsterPark.getDungeons(gate).isEmpty());
    }
    @Test public void nativeMonsterParkWindowReceivesLimitsNotRemainingTickets()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        var channel=connectGatedClient(chr);
        try {
            chr.write(ContentPacket.monsterParkWindow(chr,1));
            assertMonsterParkWindow(nextPacket(channel),1,2,14,7);
            assertNull(channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void nativeMonsterParkPortalsProjectDistinctCountersWithoutChangingSavedCharacterRecord()throws Exception {
        GameDataAssume.wz();
        var chr=player(90701,WorldType.Reboot);
        var saved=new Quest(18805,QuestStatus.Started);
        chr.getQuestManager().addCustomQuest(saved);
        var channel=connectGatedClient(chr);
        try {
            // World remaining, character clears, world count, free used; includes two-character and cap states.
            for(int[] row:new int[][]{{14,0,0,0},{12,0,2,2},{8,3,6,2},{5,7,9,2},{0,1,14,2}}) {
                chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,row[0]);
                saved.setQrValue("date=26/11/05;count="+row[1]+";");
                String before=saved.getQRValue();
                for(int gate=1;gate<=3;gate++) {
                    runMonsterParkPortal(chr,gate);
                    assertMonsterParkRecord(nextPacket(channel),18805,row[2],row[3]);
                    assertMonsterParkRecord(nextPacket(channel),11189,row[1],null);
                    assertMonsterParkWindow(nextPacket(channel),gate,2,14,7);
                    assertNull(channel.readOutbound());
                    assertEquals("Display must not overwrite the legacy character authority",before,saved.getQRValue());
                    assertEquals(row[1],MonsterPark.getClearsToday(chr));
                    assertNull(chr.getQuestManager().getQuestById(11189));
                }
            }
            saved.setQrValue("date=26/11/04;count=7;");
            chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,14);
            runMonsterParkPortal(chr,1);
            assertMonsterParkRecord(nextPacket(channel),18805,0,0);
            assertMonsterParkRecord(nextPacket(channel),11189,0,null);
            assertMonsterParkWindow(nextPacket(channel),1,2,14,7);
            var unverified=new OutPacket(OutHeader.MESSAGE);
            unverified.encodeByte(127);chr.write(unverified);
            assertNull("Unverified message types remain blocked",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void nativeMonsterParkUnlimitedOverrideDoesNotAdvertiseExhaustedLimits()throws Exception {
        GameDataAssume.wz();
        var overrides=new java.util.EnumMap<>(ServerFeatures.Preset.HEROIC.getValues());
        overrides.put(ServerFeatures.Feature.MONSTER_PARK_UNLIMITED,true);FeatureOverrides.setWorld(WorldId.Bera.getVal(),FeatureOverrides.worldScope(overrides));
        var chr=player(90701,WorldType.Reboot);
        var saved=new Quest(18805,QuestStatus.Started);
        saved.setQrValue("date=26/11/05;count=21;");chr.getQuestManager().addCustomQuest(saved);
        var channel=connectGatedClient(chr);
        try {
            runMonsterParkPortal(chr,1);
            assertMonsterParkRecord(nextPacket(channel),18805,0,0);
            assertMonsterParkRecord(nextPacket(channel),11189,21,null);
            assertMonsterParkWindow(nextPacket(channel),1,Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE);
            assertNull(channel.readOutbound());
            assertEquals(21,MonsterPark.getClearsToday(chr));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void nativeMonsterParkCountersExistInInitialCharacterDataBeforeAnyPortalRequest()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        var channel=connectGatedClient(chr);
        try {
            var packet=new OutPacket(OutHeader.SET_FIELD);
            var encode=CharEncoder.class.getDeclaredMethod("encodeQuestsV271",Char.class,OutPacket.class,boolean.class,FeatureValues.class);
            encode.setAccessible(true);encode.invoke(null,chr,packet,false,ServerFeatures.forCharacter(chr));chr.write(packet);
            var data=nextPacket(channel);data.decodeShort();
            assertEquals(1,data.decodeByte());int started=data.decodeShort();
            for(int i=0;i<started;i++){data.decodeInt();data.decodeString();}
            assertEquals(0,data.decodeShort());assertEquals(0,data.decodeShort());
            assertEquals(1,data.decodeByte());int completed=data.decodeShort();
            for(int i=0;i<completed;i++){data.decodeInt();data.decodeLong();}
            int count=data.decodeShort();var records=new java.util.HashMap<Integer,String>();
            for(int i=0;i<count;i++)assertNull("No duplicate projected record",records.put(data.decodeInt(),data.decodeString()));
            assertEquals(0,data.getUnreadAmount());
            assertEquals("Initial world snapshot avoids queued MESSAGE:13 timing", "count=2;freeCount=2;",records.get(18805));
            assertEquals("count=0;",records.get(11189));
            assertNull("Encoding must not persist projected records",chr.getQuestManager().getQuestById(18805));
            assertNull(chr.getQuestManager().getQuestById(11189));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void paidClearPublishesWorldAndCharacterCountersBeforeTheNextSelector()throws Exception {
        GameDataAssume.wz();
        var chr=player(90701,WorldType.Reboot);assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        var channel=connectGatedClient(chr);
        try {
            assertNull(MonsterPark.recordClear(chr));
            var records=new java.util.HashMap<Integer,String>();
            while(!channel.outboundMessages().isEmpty()) {
                var data=nextPacket(channel);int header=data.decodeShort();
                if(header==OutHeader.MESSAGE.getValue() && data.decodeByte()==13)
                    records.put(data.decodeInt(),data.decodeString());
            }
            assertEquals("count=3;freeCount=2;",records.get(18805));
            assertEquals("count=1;",records.get(11189));
            assertEquals("Saved character count remains independent",1,MonsterPark.getClearsToday(chr));
            assertEquals(0,chr.getCashInventory().getQuantity(5252030));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void onlineDailyResetPublishesFreshMonsterParkCountersWithoutOpeningTheSelector()throws Exception {
        GameDataAssume.wz();
        var chr=player(90701,WorldType.Reboot);
        db.sql("DELETE FROM quests WHERE questmanager_id=90701","REPLACE INTO questmanagers(id) VALUES(90701)",
                "UPDATE characters SET questmanager=90701 WHERE id=90701");
        chr.getQuestManager().setId(90701);
        chr.setUser(new User());chr.getAccount().setCompletedAccountQuests(new java.util.HashSet<>());
        var saved=new Quest(18805,QuestStatus.Started);
        saved.setQrValue("date=26/11/05;count=7;");chr.getQuestManager().addCustomQuest(saved);
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,0);
        assertEquals(0,MonsterPark.getWorldClearsLeft(chr));assertEquals(7,MonsterPark.getClearsToday(chr));
        // Server resets the durable account allowance before invoking each online character's hook.
        db.sql("UPDATE accountdailyentries SET monsterparkentries=-1 WHERE accid=90701");
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+86_400_000L),ZoneOffset.UTC));
        var channel=connectGatedClient(chr);
        try {
            chr.onNewDay();
            var records=new java.util.HashMap<Integer,String>();
            while(!channel.outboundMessages().isEmpty()) {
                var data=nextPacket(channel);int header=data.decodeShort();
                assertNotEquals("Daily refresh must not open the selector",OutHeader.MONSTER_PARK_RESULT.getValue(),header);
                if(header==OutHeader.MESSAGE.getValue() && data.decodeByte()==13)
                    records.put(data.decodeInt(),data.decodeString());
            }
            assertEquals("Refresh the world counter before any later portal request","count=0;freeCount=0;",records.get(18805));
            assertEquals("count=0;",records.get(11189));
            assertEquals(14,MonsterPark.getWorldClearsLeft(chr));assertEquals(0,MonsterPark.getClearsToday(chr));
            assertEquals("Keep the historical saved character record","date=26/11/05;count=7;",saved.getQRValue());
            assertNull(chr.getQuestManager().getQuestById(11189));
            var unverified=new OutPacket(OutHeader.MESSAGE);
            unverified.encodeByte(127);chr.write(unverified);
            assertNull("Daily refresh must preserve the QA gate",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    private void runMonsterParkPortal(Char chr,int gate) {
        try(var py=new org.python.util.PythonInterpreter()) {
            py.exec("class PortalUi:\n    def dispose(self): pass\nsm = PortalUi()\n");
            py.set("chr",chr);py.execfile("scripts/portal/mPark_in0"+(gate-1)+".py");
        }
    }
    private void assertMonsterParkRecord(net.swordie.ms.connection.InPacket packet,int questId,int count,Integer freeUsed) {
        assertEquals("Counters must arrive before the selector",OutHeader.MESSAGE.getValue(),packet.decodeShort());
        assertEquals(13,packet.decodeByte());assertEquals(questId,packet.decodeInt());
        var record=new Quest();record.setQrValue(packet.decodeString());
        assertEquals(String.valueOf(count),record.getProperty("count"));
        if(freeUsed!=null)assertEquals(String.valueOf(freeUsed),record.getProperty("freeCount"));
        assertEquals(0,packet.getUnreadAmount());
    }
    private void assertMonsterParkWindow(net.swordie.ms.connection.InPacket packet,int gate,int freeLimit,int worldLimit,int characterLimit) {
        // v271 reader 0x1426CF440, labels 0x1426CFA90, availability 0x1426D0010.
        assertEquals(OutHeader.MONSTER_PARK_RESULT.getValue(),packet.decodeShort());
        assertEquals(1,packet.decodeInt());assertEquals(1,packet.decodeInt());assertEquals(gate,packet.decodeInt());
        assertEquals("Free allowance is a limit, not remaining free clears",freeLimit,packet.decodeInt());
        assertEquals("World maximum must not be derived from ticket inventory",worldLimit,packet.decodeInt());
        assertEquals("Character maximum must not be the old unknown zero",characterLimit,packet.decodeInt());
        assertEquals(4001949,packet.decodeInt());assertEquals(5252030,packet.decodeInt());assertEquals(0,packet.decodeInt());
        int count=packet.decodeInt();assertTrue(count>0);
        for(int i=0;i<count;i++) {
            assertEquals(gate,packet.decodeInt());assertEquals(i,packet.decodeInt());
            assertFalse(packet.decodeString().isBlank());packet.decodeString();
            assertTrue(packet.decodeInt()>=105);packet.decodeInt();packet.decodeInt();
        }
        assertEquals(0,packet.getUnreadAmount());
    }
    @Test public void fullInventoryNoDebitButIdenticalExpiryStackIsAllowed()throws Exception {
        // The real ticket has slotMax1. Exercise the generic stacking branch with a stackable fixture too.
        ItemData.items.get(5252030).setSlotMax(2);
        var chr=player(90701,WorldType.Reboot);chr.getCashInventory().setSlots(0);
        assertEquals(NO_SPACE,HeroicUtilityShop.buy(chr,87000122,1));assertEquals(30_000_000,chr.getMoney());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        chr.getCashInventory().setSlots(1);assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));assertEquals(1,chr.getCashInventory().getItems().size());assertEquals(2,chr.getCashInventory().getQuantity(5252030));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+1000),ZoneOffset.UTC));
        assertEquals(NO_SPACE,HeroicUtilityShop.buy(chr,87000122,1));assertEquals(16_000_000,chr.getMoney());
    }
    @Test public void negativeOverflowUnknownWrongWorldAndInsufficientFundsRejected()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        for(int n:new int[]{0,-1,Integer.MAX_VALUE})assertEquals(INVALID_OFFER,HeroicUtilityShop.buy(chr,87000122,n));
        assertEquals(INVALID_OFFER,HeroicUtilityShop.buy(chr,87000046,1));
        assertEquals(INSUFFICIENT_FUNDS,HeroicUtilityShop.buy(chr,87000122,5));
        assertEquals(INVALID_OFFER,HeroicUtilityShop.buy(player(90702,WorldType.Normal),87000122,1));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
    }
    @Test public void simultaneousPurchasesRespectWalletAndHaveNoInventedStockLimit()throws Exception {
        var chr=player(90701,WorldType.Reboot);var other=player(90702,WorldType.Reboot);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{go.await();return HeroicUtilityShop.buy(chr,87000122,3);});
            var b=pool.submit(()->{go.await();return HeroicUtilityShop.buy(chr,87000122,3);});go.countDown();
            var results=java.util.List.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));
            assertTrue(results.contains(PURCHASED));assertTrue(results.contains(INSUFFICIENT_FUNDS));
            assertEquals(PURCHASED,HeroicUtilityShop.buy(other,87000122,4));assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        }finally{pool.shutdownNow();}
    }
    private EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO heroic_utility_purchases"))throw new SQLException("Failure after ticket and money writes");
            try{var result=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("Lost commit acknowledgment");return result;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackAndLostAcknowledgmentPreserveExactlyOnePurchase()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        var channel=connectGatedClient(chr);
        try {
        assertEquals(RETRY,HeroicUtilityShop.buy(chr,87000122,1,fault(false)));assertEquals(30_000_000,chr.getMoney());
        assertNull("Rolled-back purchase must not announce success",channel.readOutbound());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=907015"));assertEquals(30_000_000,db.scalar("SELECT money FROM characterstats WHERE id=90701"));
        assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1,fault(true)));assertEquals(1,chr.getCashInventory().getQuantity(5252030));
        assertEquals(23_000_000,chr.getMoney());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        assertPurchasePackets(channel,1,7_000_000,1);
        assertNull("Reconciled purchase must announce exactly once",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void expiredTicketCannotAuthorizeEntry()throws Exception {
        var chr=player(90701,WorldType.Reboot);assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+1_209_600_000L),ZoneOffset.UTC));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        assertEquals(0,MonsterPark.getTicketClearsLeft(chr));
    }
    @Test public void nativeCashShopReceiptWaitsForFieldOnTheNewConnectionAndDoesNotRepeat()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        var channel=connectGatedClient(chr);var client=chr.getClient();
        chr.setInCashShop(true);
        io.netty.channel.embedded.EmbeddedChannel fieldChannel=null;
        try {
        // Captured from the v271 meso checkout, rather than inferred from the older request38 sender.
        byte[] request={0x40,0x3A,(byte)0x84,0x2F,0x05};
        CashShopHandler.handleCashShopCashItemRequest(client,new InPacket(request));
        assertEquals(23_000_000,chr.getMoney());assertEquals(1,chr.getCashInventory().getQuantity(5252030));
        assertEquals(OutHeader.INVENTORY_OPERATION.getValue(),nextPacket(channel).decodeShort());
        assertEquals(OutHeader.STAT_CHANGED.getValue(),nextPacket(channel).decodeShort());
        var done=nextPacket(channel);
        assertEquals("Field chat must wait until the client leaves Cash Shop",
                OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue(),done.decodeShort());
        assertEquals(84,done.decodeByte());assertEquals(0,done.decodeInt());assertEquals(0,done.getUnreadAmount());
        CashShopHandler.handleCashShopCashItemRequest(client,new InPacket(new byte[0]));
        assertEquals(OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue(),nextPacket(channel).decodeShort());
        assertNull(channel.readOutbound());
        for(byte[] bytes:new byte[][]{new byte[]{64},new byte[]{64,1,2,3},new byte[]{64,1,2,3,4,5}}) {
            CashShopHandler.handleCashShopCashItemRequest(client,new InPacket(bytes));
            var failed=nextPacket(channel);
            assertEquals(OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue(),failed.decodeShort());
            assertEquals(85,failed.decodeByte());assertNull("Rejected request must not announce success",channel.readOutbound());
        }
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        var unverified=new OutPacket(OutHeader.MESSAGE);unverified.encodeByte(127);client.write(unverified);
        assertNull("Unverified-for-QA traffic must remain blocked",channel.readOutbound());

        // Cash Shop return reuses the Char, but migrates to a new Client and channel cipher.
        chr.setInCashShop(false);chr.setChangingChannel(true);
        assertNull("Clearing the Cash Shop flag is too early for field chat",channel.readOutbound());
        channel.finishAndReleaseAll();
        fieldChannel=connectGatedClient(chr);chr.getClient().beginFieldInitialization();
        chr.setChangingChannel(false);
        assertNull("Attaching the character precedes CharacterData",fieldChannel.readOutbound());
        var field=new OutPacket(OutHeader.SET_FIELD);field.encodeByte(0);
        chr.write(field);
        assertEquals(OutHeader.SET_FIELD.getValue(),nextPacket(fieldChannel).decodeShort());
        assertPurchaseReceipt(fieldChannel,7_000_000,1);
        assertNull("The committed purchase must announce exactly once",fieldChannel.readOutbound());
        chr.write(field);
        assertEquals(OutHeader.SET_FIELD.getValue(),nextPacket(fieldChannel).decodeShort());
        assertNull("Later field entries must not replay the purchase",fieldChannel.readOutbound());
        var stillUnverified=new OutPacket(OutHeader.MESSAGE);stillUnverified.encodeByte(127);chr.write(stillUnverified);
        assertNull("Migration must preserve the QA gate",fieldChannel.readOutbound());
        } finally {channel.finishAndReleaseAll();if(fieldChannel!=null)fieldChannel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void mesoCatalogCannotBeForgedAsAnNxPurchase()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        var client=new Client(null,new byte[4],new byte[4]){@Override public void write(net.swordie.ms.connection.Packet data){} @Override public net.swordie.ms.world.World getWorld(){return chr.getWorld();}};
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());
        var commodity=new CommodityItem();commodity.setSn(87000122);commodity.setItemId(5252030);commodity.setPrice(7_000_000);commodity.setOnSale(true);
        var method=CashShopHandler.class.getDeclaredMethod("validCommodity",Client.class,commodity.getClass(),java.util.function.IntPredicate.class);method.setAccessible(true);
        assertEquals(false,method.invoke(null,client,commodity,(java.util.function.IntPredicate)id->true));
        assertEquals(123,chr.getAccount().getNxCredit());assertEquals(456,chr.getAccount().getNxPrepaid());
    }
    @Test public void purchasedTicketIsConsumedOnlyAtClearAndNotResurrectedByNextPurchase()throws Exception {
        GameDataAssume.wz();
        var chr=player(90701,WorldType.Reboot);assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,12);
        assertNull(MonsterPark.recordClear(chr));assertEquals(1,MonsterPark.getClearsToday(chr));
        assertEquals(0,chr.getCashInventory().getQuantity(5252030));assertEquals(11,MonsterPark.getWorldClearsLeft(chr));
        assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=907015"));assertEquals(1,MonsterPark.getClearsToday(chr));
    }
    @Test public void concurrentCharactersCanEachBuyUnlimitedCatalogStock()throws Exception {
        var one=player(90701,WorldType.Reboot);var two=player(90702,WorldType.Reboot);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try {
            var a=pool.submit(()->{go.await();return HeroicUtilityShop.buy(one,87000122,4);});
            var b=pool.submit(()->{go.await();return HeroicUtilityShop.buy(two,87000122,4);});go.countDown();
            assertEquals(PURCHASED,a.get(10,TimeUnit.SECONDS));assertEquals(PURCHASED,b.get(10,TimeUnit.SECONDS));
            assertEquals(8,db.scalar("SELECT SUM(packs) FROM heroic_utility_purchases"));
        }finally{pool.shutdownNow();}
    }
    @Test public void interactiveNxCatalogRemainsAccepted()throws Exception {
        var chr=player(90701,WorldType.Normal);
        var client=new Client(null,new byte[4],new byte[4]){@Override public void write(net.swordie.ms.connection.Packet data){} @Override public net.swordie.ms.world.World getWorld(){return chr.getWorld();}};
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());
        var commodity=new CommodityItem();commodity.setSn(130000105);commodity.setItemId(5252030);commodity.setPrice(600);commodity.setOnSale(true);
        var method=CashShopHandler.class.getDeclaredMethod("validCommodity",Client.class,commodity.getClass(),java.util.function.IntPredicate.class);method.setAccessible(true);
        assertEquals(true,method.invoke(null,client,commodity,(java.util.function.IntPredicate)id->true));
    }
    @Test public void unresolvedCommitQuarantinesInsteadOfPublishingOrRetrying()throws Exception {
        var chr=player(90701,WorldType.Reboot);var attempts=new java.util.concurrent.atomic.AtomicInteger();
        var channel=connectGatedClient(chr);
        try {
        var uncertain=new EconomicTransaction(()->{
            if(attempts.incrementAndGet()>1)throw new SQLException("Reconciliation unavailable");
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                try{var value=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("Commit response lost");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(RETRY,HeroicUtilityShop.buy(chr,87000122,1,uncertain));assertTrue(CharacterMutation.isQuarantined(chr));
        assertEquals(30_000_000,chr.getMoney());assertEquals(23_000_000,db.scalar("SELECT money FROM characterstats WHERE id=90701"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_utility_purchases"));
        assertNull("Unresolved commit must not announce success",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void ticketNpcRequiresConfirmationAndAnnouncesCommittedPurchase()throws Exception {
        var chr=player(90701,WorldType.Reboot);var channel=connectGatedClient(chr);
        try(var py=new org.python.util.PythonInterpreter()) {
            py.exec("class TicketUi:\n"
                    +"    accept = False\n"
                    +"    def sendAskYesNo(self, text): return self.accept\n"
                    +"    def sendSayOkay(self, text): self.reply = text\n"
                    +"sm = TicketUi()\n");
            py.set("chr",chr);py.execfile("scripts/npc/mPark_Ticket.py");
            assertEquals(30_000_000,chr.getMoney());assertEquals(0,chr.getCashInventory().getQuantity(5252030));
            assertNull("Canceled confirmation must not announce a purchase",channel.readOutbound());
            py.exec("sm.accept = True");py.execfile("scripts/npc/mPark_Ticket.py");
            assertTrue(py.eval("sm.reply").asString().contains("14 days"));
            assertEquals(23_000_000,chr.getMoney());assertEquals(1,chr.getCashInventory().getQuantity(5252030));
            assertEquals(NOW+1_209_600_000L,chr.getCashInventory().getItemByItemID(5252030).getDateExpire().toMillis());
            assertPurchasePackets(channel,1,7_000_000,1);assertNull(channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void receiptsReportPurchasedDeltaAndRejectedPurchasesStaySilent()throws Exception {
        var chr=player(90701,WorldType.Reboot);
        ItemData.items.get(5252030).setSlotMax(10);
        assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        var channel=connectGatedClient(chr);
        try {
            assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,2));
            assertEquals(3,chr.getCashInventory().getQuantity(5252030));assertEquals(9_000_000,chr.getMoney());
            assertPurchasePackets(channel,1,14_000_000,2);assertNull(channel.readOutbound());
            assertEquals(INSUFFICIENT_FUNDS,HeroicUtilityShop.buy(chr,87000122,2));
            assertEquals(INVALID_OFFER,HeroicUtilityShop.buy(chr,87000046,1));
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+1000),ZoneOffset.UTC));
            chr.getCashInventory().setSlots(1);
            assertEquals(NO_SPACE,HeroicUtilityShop.buy(chr,87000122,1));
            assertNull("Rejected purchases must not announce success",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    private io.netty.channel.embedded.EmbeddedChannel connectGatedClient(Char chr) {
        var channel=new io.netty.channel.embedded.EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,wireSeed.clone(),new byte[4]) {
            @Override public net.swordie.ms.world.World getWorld(){return chr.getWorld();}
        };
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);return channel;
    }
    private net.swordie.ms.connection.InPacket nextPacket(io.netty.channel.embedded.EmbeddedChannel channel) {
        io.netty.buffer.ByteBuf frame=channel.readOutbound();assertNotNull("Committed purchase feedback must reach the client",frame);
        try {
            frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
            MapleCrypto.encInit(wireSeed[0],body,true);
            MapleCrypto.getNewIv(wireSeed);
            return new InPacket(body);
        } finally {frame.release();}
    }
    private void assertPurchasePackets(io.netty.channel.embedded.EmbeddedChannel channel,int inventoryUpdates,long cost,int quantity) {
        for(int i=0;i<inventoryUpdates;i++)assertEquals(OutHeader.INVENTORY_OPERATION.getValue(),nextPacket(channel).decodeShort());
        assertEquals(OutHeader.STAT_CHANGED.getValue(),nextPacket(channel).decodeShort());
        assertPurchaseReceipt(channel,cost,quantity);
    }
    private void assertPurchaseReceipt(io.netty.channel.embedded.EmbeddedChannel channel,long cost,int quantity) {
        for(String message:new String[]{String.format(java.util.Locale.ROOT,"You've spent mesos: %,d.",cost),
                "You've gained items: Monster Park Additional Entry Ticket. ("+quantity+")"}) {
            var packet=nextPacket(channel);
            assertEquals(OutHeader.CHAT_MSG.getValue(),packet.decodeShort());
            assertEquals(ChatType.GameDesc.getVal(),packet.decodeShort());assertEquals(message,packet.decodeString());assertEquals(0,packet.getUnreadAmount());
        }
    }
    @Test public void savedUnlimitedOverrideStillConsumesNoTicket()throws Exception {
        GameDataAssume.wz();
        var overrides=new java.util.EnumMap<>(ServerFeatures.Preset.HEROIC.getValues());
        overrides.put(ServerFeatures.Feature.MONSTER_PARK_UNLIMITED,true);FeatureOverrides.setWorld(WorldId.Bera.getVal(),FeatureOverrides.worldScope(overrides));
        var chr=player(90701,WorldType.Reboot);assertEquals(PURCHASED,HeroicUtilityShop.buy(chr,87000122,1));
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark,0);
        assertNull(MonsterPark.recordClear(chr));assertEquals(1,chr.getCashInventory().getQuantity(5252030));
    }
}
