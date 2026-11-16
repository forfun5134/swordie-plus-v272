package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class MapleTourShopIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private final Map<Integer,ItemInfo> previous = new HashMap<>();
    private final Map<Integer,String> previousNames = new HashMap<>();
    private final byte[] wireSeed={(byte)0xBC,0x51,0x42,(byte)0xF2};
    private Char chr;
    @Before public void setup() throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql");
        db.sql("DELETE FROM heroic_economic_receipts WHERE scope_key='tour-shop:94701'",
                "DELETE FROM heroic_economic_locks WHERE scope_key='tour-shop:94701'");
        chr = db.player(94701,94701,94700,WorldType.Reboot);
        chr.setField(new Field(867149000));
        for (var type : List.of(InvType.ETC,InvType.CONSUME)) {
            int id = type == InvType.ETC ? 947011 : 947012;
            String col = type == InvType.ETC ? "etcinventory" : "consumeinventory";
            db.sql("DELETE FROM items WHERE inventoryid="+id,
                    "REPLACE INTO inventories(id,type,slots) VALUES("+id+","+type.getVal()+",24)",
                    "UPDATE characters SET "+col+"="+id+" WHERE id=94701");
            chr.getInventoryByType(type).setId(id); chr.getInventoryByType(type).setSlots(24);
        }
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : List.of(4310286,2000019,4001832)) {
            var info = new ItemInfo(); info.setItemId(id); info.setSlotMax(9999);
            info.setInvType(id == 2000019 ? InvType.CONSUME : InvType.ETC);
            previous.put(id,ItemData.items.put(id,info));
        }
        Map.of(4310286,"Maple Tour Coin",2000019,"Power Elixir",4001832,"Spell Trace").forEach((id,name)->
                previousNames.put(id,StringData.getItemStrings().put(id,name)));
    }
    @After public void cleanup() {
        previous.forEach((id,old)->{if(old==null)ItemData.items.remove(id);else ItemData.items.put(id,old);});
        var names=StringData.getItemStrings();
        previousNames.forEach((id,old)->{if(old==null)names.remove(id);else names.put(id,old);});
    }
    private void coins(int quantity) throws Exception {
        CharacterMutation.LOCK.lock();
        try(var c=db.open()) {
            c.setAutoCommit(false);var grant=HeroicItemReward.prepare(chr,4310286,quantity);
            grant.write(c);c.commit();grant.publish();
        } finally { CharacterMutation.LOCK.unlock(); }
    }
    @Test public void oneCoinBuysOneHundredPermanentPowerElixirs() throws Exception {
        coins(2);
        assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,2000019));
        assertEquals(1,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(100,chr.getConsumeInventory().getQuantity(2000019));
        assertTrue(chr.getConsumeInventory().getItemByItemID(2000019).getDateExpire().isMaxTime());
        assertEquals(100,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947012 AND itemid=2000019"));
        assertEquals(1,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
        assertEquals(5_200_000,chr.getMoney());
    }
    @Test public void fiveCoinsBuyOneHundredTracesAndReuseFreedEtcSlot() throws Exception {
        coins(5);chr.getEtcInventory().setSlots(1);
        assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,4001832));
        assertEquals(0,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(100,chr.getEtcInventory().getQuantity(4001832));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
    }
    @Test public void fullInventoryAndInsufficientCoinsLeaveEverythingUntouched() throws Exception {
        coins(4);chr.getConsumeInventory().setSlots(0);
        assertEquals(MapleTourShop.Result.NO_SPACE,MapleTourShop.buy(chr,2000019));
        assertEquals(MapleTourShop.Result.INSUFFICIENT_COINS,MapleTourShop.buy(chr,4001832));
        assertEquals(4,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(4,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
    }
    @Test public void foreignInventoryAndExpiredCoinsCannotBeSpent() throws Exception {
        coins(2);var coin=chr.getEtcInventory().getItemByItemID(4310286);
        coin.setDateExpire(FileTime.fromEpochMillis(1));
        assertEquals(MapleTourShop.Result.INSUFFICIENT_COINS,MapleTourShop.buy(chr,2000019));
        coin.setDateExpire(FileTime.MAX_TIME());
        db.sql("UPDATE characters SET etcinventory=947012 WHERE id=94701");
        assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019));
        assertEquals(2,coin.getQuantity());assertEquals(0,chr.getConsumeInventory().getQuantity(2000019));
        assertTrue("A stale inventory owner must reconnect before saving",CharacterMutation.isQuarantined(chr));
        coin.setBagIndex(7);
        new net.swordie.orm.dao.CharDao().saveOrUpdate(chr.getAccount(),chr);
        assertEquals(947012,db.scalar("SELECT etcinventory FROM characters WHERE id=94701"));
    }
    @Test public void staleCoinQuantityCannotOverwriteAnEarlierSpend() throws Exception {
        coins(2);db.sql("UPDATE items SET quantity=1 WHERE inventoryid=947011 AND itemid=4310286");
        assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2000019));
        assertTrue("An earlier persisted spend must not be overwritten by this session",CharacterMutation.isQuarantined(chr));
        chr.getEtcInventory().getItemByItemID(4310286).setBagIndex(7);
        new net.swordie.orm.dao.CharDao().saveOrUpdate(chr.getAccount(),chr);
        assertEquals(1,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
    }
    private EconomicTransaction fault(boolean afterCommit) {
        return new EconomicTransaction(()->{
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                if(!afterCommit && m.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("rollback");
                try {var value=m.invoke(real,args);if(afterCommit && m.getName().equals("commit"))throw new SQLException("lost acknowledgment");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
    }
    @Test public void rollbackAndLostAcknowledgmentKeepCoinAndPurchaseAtomic() throws Exception {
        coins(2);
        assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019,fault(false)));
        assertEquals(2,chr.getEtcInventory().getQuantity(4310286));assertEquals(0,chr.getConsumeInventory().getQuantity(2000019));
        assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,2000019,fault(true)));
        assertEquals(1,chr.getEtcInventory().getQuantity(4310286));assertEquals(100,chr.getConsumeInventory().getQuantity(2000019));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_economic_receipts WHERE scope_key='tour-shop:94701'"));
    }
    @Test public void simultaneousPurchasesCannotSpendOneCoinTwice() throws Exception {
        coins(1);var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            var a=pool.submit(()->{start.await();return MapleTourShop.buy(chr,2000019);});
            var b=pool.submit(()->{start.await();return MapleTourShop.buy(chr,2000019);});start.countDown();
            var results=List.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));
            assertTrue(results.contains(MapleTourShop.Result.PURCHASED));assertTrue(results.contains(MapleTourShop.Result.INSUFFICIENT_COINS));
        } finally {pool.shutdownNow();}
        assertEquals(100,chr.getConsumeInventory().getQuantity(2000019));
    }
    @Test public void inventoryMergeCannotRestoreACoinSpentByAConcurrentPurchase() throws Exception {
        ItemData.items.get(4310286).setSlotMax(2);coins(4);
        ItemData.items.get(4310286).setSlotMax(99);
        var stacks=new ArrayList<>(chr.getEtcInventory().getItems());var old=stacks.get(0);
        var readBeforeWrite=new CountDownLatch(1);var purchasePublished=new CountDownLatch(1);
        var merging=new java.util.concurrent.atomic.AtomicReference<Thread>();
        Item target=new Item(4310286,old.getBagIndex(),old.getCashItemSerialNumber(),old.getDateExpire(),InvType.ETC,false,Item.Type.ITEM) {
            @Override public void setQuantity(int value) {
                if(Thread.currentThread()==merging.get()) {
                    readBeforeWrite.countDown();
                    // Pause after addQuantity computes its value, before its setter takes the lock.
                    if(!CharacterMutation.LOCK.isHeldByCurrentThread())try {
                        if(!purchasePublished.await(5,TimeUnit.SECONDS))throw new AssertionError("purchase timeout");
                    }catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
                }
                super.setQuantity(value);
            }
        };
        target.setId(old.getId());target.setQuantity(2);target.setInventory(chr.getEtcInventory());HeroicCashInventory.mark(target);
        chr.getEtcInventory().getItems().remove(old);chr.getEtcInventory().getItems().add(0,target);
        var channel=new io.netty.channel.embedded.EmbeddedChannel();
        chr.setClient(new Client(channel,new byte[4],new byte[4]));
        var pool=Executors.newSingleThreadExecutor();
        try {
            var merge=pool.submit(()->{merging.set(Thread.currentThread());
                InventoryHandler.moveSlot(chr,InvType.ETC,(short)stacks.get(1).getBagIndex(),(short)target.getBagIndex(),2);});
            assertTrue(readBeforeWrite.await(5,TimeUnit.SECONDS));
            assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,2000019));
            purchasePublished.countDown();merge.get(5,TimeUnit.SECONDS);
            assertEquals("Four starting coins minus one purchased reward",3,chr.getEtcInventory().getQuantity(4310286));
            assertEquals(100,chr.getConsumeInventory().getQuantity(2000019));
        } finally {purchasePublished.countDown();pool.shutdownNow();channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void legitimateUnsavedCoinMergeCanBeSpentWithoutRelogging() throws Exception {
        ItemData.items.get(4310286).setSlotMax(2);coins(4);ItemData.items.get(4310286).setSlotMax(99);
        var stacks=new ArrayList<>(chr.getEtcInventory().getItems());
        var channel=new io.netty.channel.embedded.EmbeddedChannel();
        chr.setClient(new Client(channel,new byte[4],new byte[4]));
        try {
            InventoryHandler.moveSlot(chr,InvType.ETC,(short)stacks.get(1).getBagIndex(),(short)stacks.get(0).getBagIndex(),2);
            assertEquals(4,chr.getEtcInventory().getQuantity(4310286));
            assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,2000019));
            assertEquals(3,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void unsupportedOfferAndWrongMapDoNotSpendCoins() throws Exception {
        coins(5);assertEquals(MapleTourShop.Result.INVALID_OFFER,MapleTourShop.buy(chr,2430000));
        chr.setField(new Field(100000000));
        assertEquals(MapleTourShop.Result.INELIGIBLE,MapleTourShop.buy(chr,2000019));
        assertEquals(5,chr.getEtcInventory().getQuantity(4310286));
    }
    @Test public void fullySpentUnsavedMergeIsDeletedWithTheRewardCommit() throws Exception {
        ItemData.items.get(4310286).setSlotMax(3);coins(5);ItemData.items.get(4310286).setSlotMax(99);
        var stacks=new ArrayList<>(chr.getEtcInventory().getItems());
        var channel=new io.netty.channel.embedded.EmbeddedChannel();
        chr.setClient(new Client(channel,new byte[4],new byte[4]));
        try {
            InventoryHandler.moveSlot(chr,InvType.ETC,(short)stacks.get(1).getBagIndex(),(short)stacks.get(0).getBagIndex(),2);
            assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,4001832));
            assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
            assertEquals(100,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4001832"));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void priceCanBePaidAcrossMultipleCoinStacks() throws Exception {
        ItemData.items.get(4310286).setSlotMax(2);coins(5);
        assertEquals(3,chr.getEtcInventory().getItems().size());
        assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,4001832));
        assertEquals(0,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(100,chr.getEtcInventory().getQuantity(4001832));
    }
    @Test public void unresolvedCommitPreventsAnotherSpendAndStaleSave() throws Exception {
        coins(2);var opened=new java.util.concurrent.atomic.AtomicInteger();
        var uncertain=new EconomicTransaction(()->{
            if(opened.incrementAndGet()>1)throw new SQLException("reconciliation unavailable");
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                try {var value=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("lost acknowledgment");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019,uncertain));
        assertTrue(CharacterMutation.isQuarantined(chr));
        assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019));
        assertEquals(100,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947012 AND itemid=2000019"));
        assertEquals(1,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=947011 AND itemid=4310286"));
    }
    @Test public void nativeScriptRequiresConfirmationAndPreservesInteractiveShop() throws Exception {
        coins(2);
        var channel=connectGatedClient();
        try(var py=new org.python.util.PythonInterpreter()) {
            py.exec("class ShopUi:\n"
                    +"    accept = False\n"
                    +"    legacy = 0\n"
                    +"    def setSpeakerID(self, value): pass\n"
                    +"    def sendNext(self, text): return 0\n"
                    +"    def sendAskYesNo(self, text): return self.accept\n"
                    +"    def sendSayOkay(self, text): self.reply = text\n"
                    +"    def openShop(self, npc): self.legacy = npc\n"
                    +"sm = ShopUi()\n");
            py.set("chr",chr);py.execfile("scripts/heroic/npc/before_9401144.py");
            assertEquals(2,chr.getEtcInventory().getQuantity(4310286));
            assertNull("Canceled confirmation must not announce a purchase",channel.readOutbound());
            py.exec("sm.accept = True");py.execfile("scripts/heroic/npc/before_9401144.py");
            assertEquals(1,chr.getEtcInventory().getQuantity(4310286));
            assertEquals(100,chr.getConsumeInventory().getQuantity(2000019));
            assertPurchasePackets(channel,"Power Elixir",1);
            py.set("chr",WorldTestUtil.player(WorldType.Normal));
            py.execfile("scripts/heroic/npc/before_9401144.py");
            assertEquals(9401144,py.eval("sm.legacy").asInt());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    private io.netty.channel.embedded.EmbeddedChannel connectGatedClient() {
        var channel=new io.netty.channel.embedded.EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,wireSeed.clone(),new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);chr.setClient(client);client.setFieldTestGate(true);
        return channel;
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
    private void assertPurchasePackets(io.netty.channel.embedded.EmbeddedChannel channel,String name,int coinsSpent) {
        for(int i=0;i<2;i++)assertEquals(OutHeader.INVENTORY_OPERATION.getValue(),nextPacket(channel).decodeShort());
        for(int i=0;i<2;i++) {
            var packet=nextPacket(channel);
            assertEquals(OutHeader.CHAT_MSG.getValue(),packet.decodeShort());
            assertEquals(ChatType.GameDesc.getVal(),packet.decodeShort());
            String message=packet.decodeString();assertEquals(0,packet.getUnreadAmount());
            assertTrue(message,message.contains(i==0?"Maple Tour Coin":name));
            assertTrue("Receipt must show the transaction delta: "+message,message.contains("("+(i==0?coinsSpent:100)+")"));
        }
        assertNull("One debit and one reward receipt per committed purchase",channel.readOutbound());
    }
    @Test public void committedInventoryUpdatesAndChatReceiptsReachTheRealQaTransportGate() throws Exception {
        coins(6);
        // The receipt must announce the new100 reward, not the resulting125 stack.
        CharacterMutation.LOCK.lock();
        try(var c=db.open()) {
            c.setAutoCommit(false);var grant=HeroicItemReward.prepare(chr,2000019,25);
            grant.write(c);c.commit();grant.publish();
        } finally {CharacterMutation.LOCK.unlock();}
        var channel=connectGatedClient();
        try {
            assertEquals(MapleTourShop.Result.RETRY,MapleTourShop.buy(chr,2000019,fault(false)));
            assertNull("Rolled-back purchase must not announce success",channel.readOutbound());
            assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,2000019,fault(true)));
            assertPurchasePackets(channel,"Power Elixir",1);
            assertEquals(125,chr.getConsumeInventory().getQuantity(2000019));
            assertEquals(MapleTourShop.Result.PURCHASED,MapleTourShop.buy(chr,4001832));
            assertPurchasePackets(channel,"Spell Trace",5);
            assertEquals(MapleTourShop.Result.INSUFFICIENT_COINS,MapleTourShop.buy(chr,2000019));
            assertNull("Rejected purchase must not announce success",channel.readOutbound());
            var unverified=new OutPacket(OutHeader.MESSAGE);
            unverified.encodeByte(127);chr.getClient().write(unverified);
            assertNull("Unverified-for-QA traffic must remain blocked",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
}
