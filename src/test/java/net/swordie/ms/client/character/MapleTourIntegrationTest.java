package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class MapleTourIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private ItemInfo previous;private double previousRate;
    private static final long NOW=Instant.parse("2026-11-01T06:30:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql","V268_Heroic_Maple_Tour.sql");
        db.sql("DELETE FROM heroic_tour_runs","DELETE FROM heroic_tour_accounts","DELETE FROM heroic_tour_payouts",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'tour:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'tour:%'");
        previousRate=ServerRates.get(ServerRates.Rate.MESO);ServerRates.putActive(ServerRates.Rate.MESO,2);time(NOW);
        Item.setIdAssigner(new IdAssigner<>(Item.class));var info=new ItemInfo();info.setItemId(4310286);info.setInvType(InvType.ETC);info.setSlotMax(9999);previous=ItemData.items.put(4310286,info);
    }
    @After public void restore(){FeatureOverrides.clear();ServerRates.putActive(ServerRates.Rate.MESO,previousRate);if(previous==null)ItemData.items.remove(4310286);else ItemData.items.put(4310286,previous);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private void time(long now){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(now),ZoneOffset.UTC));}
    private Char player(int id)throws Exception {
        var chr=db.player(id,id,92200,WorldType.Reboot);chr.getQuestManager().setId(id);chr.setStat(Stat.level,206);
        db.sql("DELETE FROM items WHERE inventoryid="+id,"REPLACE INTO inventories(id,type,slots) VALUES("+id+",4,24)","REPLACE INTO questmanagers(id) VALUES("+id+")",
                "UPDATE characters SET etcinventory="+id+",questmanager="+id+" WHERE id="+id);
        chr.getEtcInventory().setId(id);chr.getEtcInventory().setSlots(24);return chr;
    }
    private UUID ready(Char chr){var run=UUID.randomUUID();assertEquals(MapleTour.EntryResult.ENTERED,MapleTour.admit(chr,run));for(int stage=1;stage<=6;stage++)assertTrue(MapleTour.progress(chr,run,stage));return run;}
    private org.python.util.PythonInterpreter wageMenu(Char chr) {
        var py=new org.python.util.PythonInterpreter();
        py.exec("class WageUi:\n"
                +"    accept = False\n"
                +"    prompt = ''\n"
                +"    reply = ''\n"
                +"    def setSpeakerID(self, value): pass\n"
                +"    def sendNext(self, text): return 1\n"
                +"    def sendAskYesNo(self, text): self.prompt = text; return self.accept\n"
                +"    def sendSayOkay(self, text): self.reply = text\n"
                +"sm = WageUi()\n");
        py.set("chr",chr);return py;
    }
    @Test public void nativeWageMenuShowsEarlyPaydayAndOnlyPaysAfterConfirmation() throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        var channel=connectGatedClient(chr);
        try(var py=wageMenu(chr)) {
            py.execfile("scripts/heroic/npc/npc_9401143.py");
            String prompt=py.eval("sm.prompt").toString();
            assertTrue(prompt,prompt.contains("19,717,470 mesos"));
            assertTrue(prompt,prompt.contains("half your accumulated wages"));
            assertTrue(prompt,prompt.contains("2026-11-07 00:00 America/Los_Angeles"));
            assertEquals(5_200_000,chr.getMoney());
            assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_tour_payouts"));
            assertNull("Checking or canceling must not announce payment",channel.readOutbound());
            py.exec("sm.accept = True");py.execfile("scripts/heroic/npc/npc_9401143.py");
            assertEquals("Your wages have been paid.",py.eval("sm.reply").toString());
            assertEquals(24_917_470,chr.getMoney());
            assertPaymentPackets(channel,new byte[4],"19,717,470");
            py.execfile("scripts/heroic/npc/npc_9401143.py");
            assertTrue(py.eval("sm.reply").toString().contains("no wages ready"));
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_payouts"));
            assertNull("Already paid wages must not be announced again",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void nativeWageMenuPaysFullMaturedWagesWithoutAnAdvanceWarning() throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        time(MapleTour.quotePayout(chr,NOW).maturesAt());
        var channel=connectGatedClient(chr);
        try(var py=wageMenu(chr)) {
            py.exec("sm.accept = True");py.execfile("scripts/heroic/npc/npc_9401143.py");
            String prompt=py.eval("sm.prompt").toString();
            assertTrue(prompt,prompt.contains("39,434,940 mesos"));
            assertFalse(prompt,prompt.contains("advance"));
            assertEquals(44_634_940,chr.getMoney());
            assertEquals(0,db.scalar("SELECT SUM(forfeited) FROM heroic_tour_payouts"));
            assertPaymentPackets(channel,new byte[4],"39,434,940");
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    private io.netty.channel.embedded.EmbeddedChannel connectGatedClient(Char chr) {
        var channel=new io.netty.channel.embedded.EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);return channel;
    }
    private net.swordie.ms.connection.InPacket nextPacket(io.netty.channel.embedded.EmbeddedChannel channel,byte[] seed) {
        io.netty.buffer.ByteBuf frame=channel.readOutbound();assertNotNull("Committed wage receipt must reach the QA client",frame);
        try {
            frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
            MapleCrypto.encInit(seed[0],body,true);
            MapleCrypto.getNewIv(seed);
            return new InPacket(body);
        } finally {frame.release();}
    }
    private void assertPaymentPackets(io.netty.channel.embedded.EmbeddedChannel channel,byte[] seed,String amount) {
        assertEquals(OutHeader.STAT_CHANGED.getValue(),nextPacket(channel,seed).decodeShort());
        assertEquals(OutHeader.MESSAGE.getValue(),nextPacket(channel,seed).decodeShort());
        var chat=nextPacket(channel,seed);
        assertEquals(OutHeader.CHAT_MSG.getValue(),chat.decodeShort());
        assertEquals(ChatType.GameDesc.getVal(),chat.decodeShort());
        assertEquals("You've gained mesos: "+amount+".",chat.decodeString());
        assertEquals(0,chat.getUnreadAmount());assertNull("Exactly one wage receipt",channel.readOutbound());
    }
    @Test public void failedPayoutsStaySilentAndRecoveredCommitAnnouncesOnlyItsPaidAmount() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        var channel=connectGatedClient(chr);
        try {
            assertEquals(MapleTour.PayoutResult.NOT_MATURE,MapleTour.claimPayout(chr,false));
            assertNull(channel.readOutbound());
            assertEquals(MapleTour.PayoutResult.RETRY,MapleTour.claimPayout(chr,true,fault(false)));
            assertNull("Rolled back payment must not announce success",channel.readOutbound());
            chr.getAvatarData().getCharacterStat().setMoney(GameConstants.MAX_MONEY);chr.getEtcInventory().setSlots(0);
            assertEquals(MapleTour.PayoutResult.MESO_CAP,MapleTour.claimPayout(chr,true));assertNull(channel.readOutbound());
            chr.getAvatarData().getCharacterStat().setMoney(5_200_000);chr.getEtcInventory().setSlots(24);
            assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(chr,true,fault(true)));
            assertPaymentPackets(channel,new byte[4],"19,717,470");
            assertEquals(MapleTour.PayoutResult.NO_EARNINGS,MapleTour.claimPayout(chr,true));assertNull(channel.readOutbound());
            var unverified=new OutPacket(OutHeader.MESSAGE);
            unverified.encodeByte(127);chr.getClient().write(unverified);
            assertNull("Unverified messages remain blocked",channel.readOutbound());
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void unresolvedPayoutCommitDoesNotAnnounceSuccessOrAllowAnotherClaim() throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        var opened=new java.util.concurrent.atomic.AtomicInteger();
        var unknown=new EconomicTransaction(()->{
            if(opened.incrementAndGet()>1)throw new SQLException("reconciliation unavailable");
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                try {var value=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("lost ack");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        var channel=connectGatedClient(chr);
        try {
            assertEquals(MapleTour.PayoutResult.RETRY,MapleTour.claimPayout(chr,true,unknown));
            assertTrue(CharacterMutation.isQuarantined(chr));
            assertNull("Unconfirmed payment must not announce success",channel.readOutbound());
            assertEquals(MapleTour.PayoutResult.RETRY,MapleTour.claimPayout(chr,true));assertNull(channel.readOutbound());
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_payouts"));
        } finally {channel.finishAndReleaseAll();chr.setClient(null);}
    }
    @Test public void sixStagesCoinAndWagesCommitOnceAndRateFreezesAtClear()throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);var run=UUID.randomUUID();assertEquals(MapleTour.EntryResult.ENTERED,MapleTour.admit(chr,run));
        assertFalse(MapleTour.progress(chr,run,2));assertFalse(MapleTour.complete(chr,run));
        for(int stage=1;stage<=6;stage++)assertTrue(MapleTour.progress(chr,run,stage));
        ServerRates.putActive(ServerRates.Rate.MESO,9);chr.setStat(Stat.level,250);
        assertTrue(MapleTour.complete(chr,run));assertTrue(MapleTour.complete(chr,run));
        assertEquals(1,chr.getEtcInventory().getQuantity(4310286));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_runs WHERE status='COMPLETE'"));
        assertEquals(39_434_940L,db.scalar("SELECT amount FROM heroic_tour_runs"));assertEquals(5_200_000,chr.getMoney());
        assertEquals(19_717_470L,MapleTour.quotePayout(chr,NOW).availableMesos());
    }
    @Test public void expressDeliveryQuestIsProjectedFromUnpaidWagesAndClearedAfterPayment()throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        var quest=chr.getQuestManager().getQuestById(65406);assertNotNull("Express Delivery must become available",quest);
        assertEquals("1",quest.getProperty("start"));
        assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(chr,true));
        assertEquals("0",quest.getProperty("start"));
    }
    @Test public void concurrentWithdrawalsPayOnceAndKeepLaterRunsSeparate()throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{go.await();return MapleTour.claimPayout(chr,true);});var b=pool.submit(()->{go.await();return MapleTour.claimPayout(chr,true);});go.countDown();
            var result=List.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));assertTrue(result.contains(MapleTour.PayoutResult.PAID));assertTrue(result.contains(MapleTour.PayoutResult.NO_EARNINGS));
        }finally{pool.shutdownNow();}
        assertEquals(24_917_470,chr.getMoney());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_payouts"));
        assertTrue(MapleTour.complete(chr,ready(chr)));assertEquals(19_717_470L,MapleTour.quotePayout(chr,NOW).availableMesos());
    }
    @Test public void abandonedAndExpiredRunsDoNotClearOrMintMoney()throws Exception {
        var chr=player(92201);var run=UUID.randomUUID();assertEquals(MapleTour.EntryResult.ENTERED,MapleTour.admit(chr,run));
        MapleTour.progress(chr,run,1);MapleTour.abandon(chr,run);assertFalse(MapleTour.progress(chr,run,2));assertFalse(MapleTour.complete(chr,run));
        var second=UUID.randomUUID();assertEquals(MapleTour.EntryResult.ENTERED,MapleTour.admit(chr,second));time(NOW+600000);
        assertFalse(MapleTour.progress(chr,second,1));assertFalse(MapleTour.complete(chr,second));assertEquals(0,MapleTour.quotePayout(chr,NOW+600000).availableMesos());
        assertEquals(MapleTour.EntryResult.ENTERED,MapleTour.admit(chr,UUID.randomUUID()));
    }
    @Test public void freeClearsAndCharacterLockAreSharedAcrossWorldAccounts()throws Exception {
        GameDataAssume.wz();
        var a=player(92201);var b=player(92202);var first=ready(a);assertTrue(MapleTour.complete(a,first));
        assertEquals(MapleTour.EntryResult.CHARACTER_LOCKED,MapleTour.admit(b,UUID.randomUUID()));
        assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(a,true));
        var second=ready(b);assertTrue(MapleTour.complete(b,second));assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(b,true));
        assertEquals(MapleTour.EntryResult.PAYMENT_REQUIRED,MapleTour.admit(a,UUID.randomUUID()));
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_tour_runs WHERE status='COMPLETE'"));
    }
    @Test public void fullInventoryRetainsCompletedProofAndOriginalLevelRateAndMaturity()throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);chr.getEtcInventory().setSlots(0);var run=ready(chr);assertFalse(MapleTour.complete(chr,run));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_runs WHERE status='READY'"));
        time(NOW+86400000);ServerRates.putActive(ServerRates.Rate.MESO,10);chr.setStat(Stat.level,300);chr.getEtcInventory().setSlots(24);
        assertEquals(1,MapleTour.claimPendingCompletions(chr));assertEquals(1,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(39_434_940L,db.scalar("SELECT amount FROM heroic_tour_runs"));
        assertEquals(Instant.parse("2026-11-07T08:00:00Z").toEpochMilli(),MapleTour.quotePayout(chr,NOW).maturesAt());
    }
    @Test public void maturityUsesCalendarDaysAcrossDstAndEarlyWithdrawalForfeitsTheRest()throws Exception {
        GameDataAssume.wz();
        var chr=player(92201);assertTrue(MapleTour.complete(chr,ready(chr)));long due=MapleTour.quotePayout(chr,NOW).maturesAt();
        time(due-1);assertEquals(MapleTour.PayoutResult.NOT_MATURE,MapleTour.claimPayout(chr,false));
        assertEquals(19_717_470L,MapleTour.quotePayout(chr,due-1).availableMesos());assertEquals(39_434_940L,MapleTour.quotePayout(chr,due).availableMesos());
        time(due);assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(chr,false));assertEquals(44_634_940L,chr.getMoney());
        assertEquals(MapleTour.PayoutResult.NO_EARNINGS,MapleTour.claimPayout(chr,true));
        assertTrue(MapleTour.complete(chr,ready(chr)));assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(chr,true));
        assertEquals(64_352_410L,chr.getMoney());assertEquals(19_717_470L,db.scalar("SELECT SUM(forfeited) FROM heroic_tour_payouts"));
    }
    @Test public void forgedOwnerUnsupportedLevelsAndInteractiveCannotUseTour()throws Exception {
        var a=player(92201);var b=player(92202);var run=ready(a);
        assertFalse(MapleTour.complete(b,run));assertFalse(MapleTour.progress(b,run,6));assertEquals(0,MapleTour.quotePayout(b,NOW).availableMesos());
        a.setUserId(1);assertFalse(MapleTour.complete(a,run));a.setUserId(92200);a.setStat(Stat.level,199);
        assertEquals(MapleTour.EntryResult.INELIGIBLE,MapleTour.admit(a,UUID.randomUUID()));
        var interactive=db.player(92203,92203,92203,WorldType.Normal);assertEquals(MapleTour.EntryResult.INELIGIBLE,MapleTour.admit(interactive,UUID.randomUUID()));
        assertFalse(MapleTour.recordStage(a,run,6)); // no live instance proof
    }
    private EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("rollback");
            try{var v=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("lost ack");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackLostAcknowledgementAndCapacityNeverLoseOrDoublePay()throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        var chr=player(92201);var run=ready(chr);
        assertFalse(MapleTour.complete(chr,run,fault(false)));assertEquals(0,chr.getEtcInventory().getQuantity(4310286));
        assertTrue(MapleTour.complete(chr,run,fault(true)));assertEquals(1,chr.getEtcInventory().getQuantity(4310286));
        assertEquals(MapleTour.PayoutResult.RETRY,MapleTour.claimPayout(chr,true,fault(false)));assertEquals(5_200_000,chr.getMoney());
        chr.getAvatarData().getCharacterStat().setMoney(GameConstants.MAX_MONEY);chr.getEtcInventory().setSlots(0);
        assertEquals(MapleTour.PayoutResult.MESO_CAP,MapleTour.claimPayout(chr,true));
        chr.getAvatarData().getCharacterStat().setMoney(5_200_000);chr.getEtcInventory().setSlots(24);
        assertEquals(MapleTour.PayoutResult.PAID,MapleTour.claimPayout(chr,true,fault(true)));assertEquals(24_917_470,chr.getMoney());
        assertEquals(MapleTour.PayoutResult.NO_EARNINGS,MapleTour.claimPayout(chr,true));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_tour_payouts"));
    }
}
