package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.enums.InvType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.RewardPointCoupons.Result.*;

public class RewardPointCouponsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql","V262_Heroic_Reward_Points.sql");
        db.sql("DELETE FROM heroic_rp_sources","DELETE FROM heroic_rp_evidence","DELETE FROM heroic_rp_lots","DELETE FROM heroic_rp_redemptions","DELETE FROM heroic_rp_wallets",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'rp:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'rp:%'");
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
    }
    @After public void restore(){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player(int id)throws Exception {
        var chr=db.player(id,92101,92101,WorldType.Reboot);chr.getQuestManager().setId(id);
        chr.setUser(new User());chr.getAccount().setCompletedAccountQuests(new java.util.HashSet<>());
        db.sql("DELETE FROM quests WHERE questmanager_id="+id,"REPLACE INTO questmanagers(id) VALUES("+id+")","UPDATE characters SET questmanager="+id+" WHERE id="+id,
                "DELETE FROM items WHERE inventoryid="+id,"REPLACE INTO inventories(id,type,slots) VALUES("+id+",2,24)","UPDATE characters SET consumeinventory="+id+" WHERE id="+id);
        chr.getConsumeInventory().setId(id);chr.getConsumeInventory().setSlots(24);return chr;
    }
    private Item coupon(Char chr,int itemId,int quantity)throws Exception {
        var item=new Item(itemId,1,0,FileTime.MAX_TIME(),InvType.CONSUME,false,Item.Type.ITEM);
        item.setId(chr.getId()*100L+1);item.setQuantity(quantity);item.setInventory(chr.getConsumeInventory());item.setInit(true);chr.getConsumeInventory().getItems().add(item);
        var q=new net.swordie.orm.dao.ItemDao().snapshotForTransaction(item);
        try(var c=db.open()){EconomicTransaction.update(c,q.getQuery(),q.getArgs());}
        item.setInit(false);item.setLastSavedHash();return item;
    }
    private void nativeUse(Char chr,int tick,int itemId,int quantity){
        var client=chr.getClient();
        if(client==null){client=new Client(null,new byte[4],new byte[4]);client.setChr(chr);}
        var p=new OutPacket();p.encodeInt(tick);p.encodeShort(1);p.encodeInt(itemId);p.encodeInt(quantity);
        ItemHandler.handleUserScriptItemUseRequest(client,new InPacket(p.getData()));
    }
    private io.netty.channel.embedded.EmbeddedChannel connectGatedClient(Char chr) {
        var channel=new io.netty.channel.embedded.EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        chr.setClient(client);client.setChr(chr);client.setFieldTestGate(true);return channel;
    }
    private java.util.List<String> rewardReceipts(io.netty.channel.embedded.EmbeddedChannel channel,byte[] seed) {
        var messages=new java.util.ArrayList<String>();io.netty.buffer.ByteBuf frame;
        while((frame=channel.readOutbound())!=null) {
            try {
                frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
                MapleCrypto.encInit(seed[0],body,true);
                MapleCrypto.getNewIv(seed);
                var packet=new InPacket(body);
                if(packet.decodeShort()==OutHeader.CHAT_MSG.getValue()
                        && packet.decodeShort()==ChatType.GameDesc.getVal())messages.add(packet.decodeString());
            } finally {frame.release();}
        }
        return messages;
    }
    @Test public void nativeCouponReceiptReportsCommittedDeltaOnceThroughQaGate()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);coupon(chr,2432299,3);var channel=connectGatedClient(chr);var seed=new byte[4];
        try {
            nativeUse(chr,100,2432299,99);
            assertEquals(java.util.List.of("You've gained Reward Points: 500. They are ready to spend."),rewardReceipts(channel,seed));
            nativeUse(chr,100,2432299,99);assertTrue(rewardReceipts(channel,seed).isEmpty());
            nativeUse(chr,101,2432299,1);
            assertEquals(1000,RewardPointWallet.snapshot(chr).spendable());
            assertEquals(java.util.List.of("You've gained Reward Points: 500. They are ready to spend."),rewardReceipts(channel,seed));
            var unverified=new OutPacket(OutHeader.MESSAGE);unverified.encodeByte(127);
            chr.getClient().write(unverified);assertNull("Unverified messages stay blocked",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void pouchReceiptUsesItsCommittedRollWithoutRerollingOnReplay()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);coupon(chr,2434933,2);var channel=connectGatedClient(chr);var seed=new byte[4];
        try {
            nativeUse(chr,200,2434933,1);
            long credited=db.scalar("SELECT SUM(amount) FROM heroic_rp_redemptions WHERE user_id=92101");
            assertTrue(java.util.Set.of(5L,8L,10L,12L,15L).contains(credited));
            assertEquals(java.util.List.of("You've gained Reward Points: "+credited+". They are ready to spend."),rewardReceipts(channel,seed));
            nativeUse(chr,200,2434933,1);assertTrue(rewardReceipts(channel,seed).isEmpty());
            assertEquals(credited,db.scalar("SELECT SUM(amount) FROM heroic_rp_redemptions WHERE user_id=92101"));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void failedCouponCreditIsSilentAndReconciledCommitAnnouncesOnce()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);coupon(chr,2439083,2);var channel=connectGatedClient(chr);var seed=new byte[4];
        try {
            assertEquals(RETRY,RewardPointCoupons.consume(chr,1,300,fault(false,false)));assertTrue(rewardReceipts(channel,seed).isEmpty());
            assertEquals(INVALID_ITEM,RewardPointCoupons.consume(chr,2,300));assertTrue(rewardReceipts(channel,seed).isEmpty());
            assertEquals(CREDITED,RewardPointCoupons.consume(chr,1,300,fault(true,false)));
            RewardPointCoupons.tell(chr,CREDITED);
            assertEquals(java.util.List.of("You've gained Reward Points: 100. They are ready to spend."),rewardReceipts(channel,seed));
            assertEquals(ALREADY_USED,RewardPointCoupons.consume(chr,1,300));assertTrue(rewardReceipts(channel,seed).isEmpty());
            db.sql("INSERT INTO heroic_rp_redemptions VALUES('cap',92101,'2026-11-05','2026-11',4900,"+NOW+")");
            assertEquals(CAP_REACHED,RewardPointCoupons.consume(chr,1,301));assertTrue(rewardReceipts(channel,seed).isEmpty());
            db.sql("DELETE FROM heroic_rp_redemptions WHERE request_id='cap'");
            assertEquals(RETRY,RewardPointCoupons.consume(chr,1,301,fault(true,true)));assertTrue(rewardReceipts(channel,seed).isEmpty());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void nativeCouponImmediatelyCreditsSpendableOnceWithoutCashShop()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);var item=coupon(chr,2432299,3);
        nativeUse(chr,100,2432299,99);
        assertEquals(new RewardPointWallet.Balance(0,500),RewardPointWallet.snapshot(chr));assertEquals(2,item.getQuantity());
        nativeUse(chr,100,2432299,99);assertEquals(2,item.getQuantity());assertEquals(500,RewardPointWallet.snapshot(chr).spendable());
        nativeUse(chr,101,2432299,1);assertEquals(1000,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,item.getQuantity());
        nativeUse(chr,102,2432299,1);assertNull(chr.getConsumeInventory().getItemBySlot(1));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE id=9210101"));assertEquals(1500,RewardPointWallet.snapshot(chr).spendable());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_rp_sources"));assertEquals(3,db.scalar("SELECT COUNT(*) FROM heroic_rp_redemptions"));
        assertEquals(RewardPointWallet.creditExpiry(NOW),db.scalar("SELECT MIN(expires_at) FROM heroic_rp_lots"));
    }
    @Test public void capsRefuseWholeCouponAndAreSharedWithBossRedemptions()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);var item=coupon(chr,2434964,2);
        db.sql("INSERT INTO heroic_rp_redemptions VALUES('fixture',92101,'2026-11-05','2026-11',4500,"+NOW+")");
        assertEquals(CAP_REACHED,RewardPointCoupons.consume(chr,1,1));assertEquals(2,item.getQuantity());assertEquals(0,RewardPointWallet.snapshot(chr).spendable());
        db.sql("UPDATE heroic_rp_redemptions SET amount=4000 WHERE request_id='fixture'");
        assertEquals(CREDITED,RewardPointCoupons.consume(chr,1,1));assertEquals(1,item.getQuantity());
        assertEquals(CAP_REACHED,RewardPointCoupons.consume(chr,1,2));
        db.sql("UPDATE heroic_rp_redemptions SET day_key='2026-11-04',amount=49000 WHERE request_id='fixture'");
        assertEquals(CAP_REACHED,RewardPointCoupons.consume(chr,1,2));assertEquals(1,item.getQuantity());
    }
    @Test public void twoCharactersCannotExceedSharedCap()throws Exception {
        GameDataAssume.wz();
        var a=player(92101);var b=player(92102);var first=coupon(a,2432299,1);var second=coupon(b,2432299,1);
        db.sql("INSERT INTO heroic_rp_redemptions VALUES('fixture',92101,'2026-11-05','2026-11',4500,"+NOW+")");
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var f=pool.submit(()->{go.await();return RewardPointCoupons.consume(a,1,1);});var g=pool.submit(()->{go.await();return RewardPointCoupons.consume(b,1,1);});go.countDown();
            var results=java.util.List.of(f.get(10,TimeUnit.SECONDS),g.get(10,TimeUnit.SECONDS));assertTrue(results.contains(CREDITED));assertTrue(results.contains(CAP_REACHED));
        }finally{pool.shutdownNow();}
        assertEquals(500,RewardPointWallet.snapshot(a).spendable());assertEquals(1,first.getQuantity()+second.getQuantity());
    }
    @Test public void invalidExpiredForeignAndInteractiveItemsNeverGrant()throws Exception {
        var chr=player(92101);var item=coupon(chr,2439083,1);
        assertEquals(INVALID_ITEM,RewardPointCoupons.consume(chr,2,1));
        item.setDateExpire(FileTime.fromEpochMillis(NOW));assertEquals(INVALID_ITEM,RewardPointCoupons.consume(chr,1,1));item.setDateExpire(FileTime.MAX_TIME());
        chr.setUserId(123);assertEquals(INVALID_ITEM,RewardPointCoupons.consume(chr,1,1));chr.setUserId(92101);
        db.sql("UPDATE characters SET consumeinventory=NULL WHERE id=92101");assertEquals(INVALID_ITEM,RewardPointCoupons.consume(chr,1,1));
        assertEquals(1,item.getQuantity());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_rp_lots"));
        var other=db.player(92103,92103,92103,WorldType.Normal);assertFalse(RewardPointCoupons.handles(other,2439083));assertEquals(INVALID_ITEM,RewardPointCoupons.consume(other,1,1));
        assertEquals(0,RewardPointCoupons.points(2433971));assertEquals(0,RewardPointCoupons.points(2631868));
    }
    private EconomicTransaction fault(boolean commit,boolean unavailable){
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        return new EconomicTransaction(()->{
            if(calls.incrementAndGet()>1 && unavailable)throw new SQLException("reconciliation unavailable");
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                if(!commit && m.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("before commit");
                try{var result=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("lost acknowledgement");return result;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
    }
    @Test public void rollbackAndLostAcknowledgementKeepItemAndCreditTogether()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);var item=coupon(chr,2439083,2);
        assertEquals(RETRY,RewardPointCoupons.consume(chr,1,1,fault(false,false)));assertEquals(2,item.getQuantity());assertEquals(2,db.scalar("SELECT quantity FROM items WHERE id=9210101"));
        assertEquals(0,RewardPointWallet.snapshot(chr).spendable());
        assertEquals(CREDITED,RewardPointCoupons.consume(chr,1,1,fault(true,false)));assertEquals(1,item.getQuantity());
        assertEquals(ALREADY_USED,RewardPointCoupons.consume(chr,1,1));assertEquals(100,RewardPointWallet.snapshot(chr).spendable());
    }
    @Test public void unknownCommitQuarantinesWithoutPublishingOrAllowingReplay()throws Exception {
        var chr=player(92101);var item=coupon(chr,2439083,2);
        assertEquals(RETRY,RewardPointCoupons.consume(chr,1,1,fault(true,true)));assertTrue(CharacterMutation.isQuarantined(chr));assertEquals(2,item.getQuantity());
        assertEquals(100,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,db.scalar("SELECT quantity FROM items WHERE id=9210101"));
        assertEquals(RETRY,RewardPointCoupons.consume(chr,1,1));
    }
    @Test public void newCouponGrantsHaveNoDurationButExistingExpiredItemsStayExpired()throws Exception {
        var chr=player(92101);var item=coupon(chr,2432299,1);item.setDateExpire(FileTime.fromEpochMillis(NOW-1));
        RewardPointCoupons.prepareGrant(chr,item);assertFalse(item.getDateExpire().isMaxTime());
        item.setInit(true);RewardPointCoupons.prepareGrant(chr,item);assertTrue(item.getDateExpire().isMaxTime());
        assertEquals(500,RewardPointCoupons.points(2432299));assertEquals(1000,RewardPointCoupons.points(2434964));
        for(int id=2439083;id<=2439087;id++)assertEquals(100,RewardPointCoupons.points(id));
    }
    @Test public void randomPouchCreditsOneApprovedValueAndReplayNeverRerolls()throws Exception {
        var chr=player(92101);var item=coupon(chr,2434933,2);
        assertEquals(15,RewardPointCoupons.maximumPoints(2434933));
        nativeUse(chr,500,2434933,1000);int amount=RewardPointWallet.snapshot(chr).spendable();
        assertTrue(java.util.Set.of(5,8,10,12,15).contains(amount));assertEquals(0,RewardPointWallet.snapshot(chr).pending());assertEquals(1,item.getQuantity());
        nativeUse(chr,500,2434933,1);assertEquals(amount,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,item.getQuantity());
    }
    @Test public void insufficientMaximumCapacityKeepsPouchUnrolledAndUnconsumed()throws Exception {
        GameDataAssume.wz();
        var chr=player(92101);var item=coupon(chr,2434936,1);
        db.sql("INSERT INTO heroic_rp_redemptions VALUES('fixture',92101,'2026-11-05','2026-11',4801,"+NOW+")");
        assertEquals(CAP_REACHED,RewardPointCoupons.consume(chr,1,1));assertEquals(1,item.getQuantity());assertEquals(0,RewardPointWallet.snapshot(chr).spendable());
        db.sql("UPDATE heroic_rp_redemptions SET amount=4800 WHERE request_id='fixture'");
        assertEquals(CREDITED,RewardPointCoupons.consume(chr,1,1));assertTrue(RewardPointWallet.snapshot(chr).spendable()>=110);assertNull(chr.getConsumeInventory().getItemBySlot(1));
    }
}
