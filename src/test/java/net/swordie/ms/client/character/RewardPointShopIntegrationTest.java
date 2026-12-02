package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.*;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.*;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.RewardPointShop.Result.*;
import net.swordie.ms.ServerSettings;
import org.mockito.Mockito;

public class RewardPointShopIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    private final Map<Integer,ItemInfo> previous=new HashMap<>();
    private PetInfo previousPet;
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql","V262_Heroic_Reward_Points.sql","V263_Heroic_Reward_Point_Purchases.sql","V272_Heroic_Cash_Purchases.sql");
        db.sql("DELETE FROM heroic_rp_purchase_items","DELETE FROM heroic_rp_purchases","DELETE FROM cashiteminfos WHERE trunkid=90901","DELETE FROM heroic_rp_lots WHERE user_id=90009","DELETE FROM heroic_rp_wallets WHERE user_id=90009",
                "DELETE FROM heroic_economic_receipts WHERE scope_key='rp:90009'","DELETE FROM heroic_economic_locks WHERE scope_key='rp:90009'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));CashItemInfo.setIdAssigner(new IdAssigner<>(CashItemInfo.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
        for(int id:new int[]{5689000,5252030,5460000}){var info=new ItemInfo();info.setItemId(id);info.setCash(true);info.setInvType(InvType.CASH);info.setSlotMax(1);previous.put(id,ItemData.items.put(id,info));}
        var pet=new PetInfo();pet.setItemID(5002713);pet.setInvType(InvType.CASH);pet.setCash(true);pet.setLife(90);previousPet=ItemData.pets.put(5002713,pet);
    }
    @After public void restore(){if(previousPet==null)ItemData.pets.remove(5002713);else ItemData.pets.put(5002713,previousPet);previous.forEach((id,info)->{if(info==null)ItemData.items.remove(id);else ItemData.items.put(id,info);});ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());FeatureOverrides.clear();}
    private Char player(int id)throws Exception {
        var chr=db.player(id,90901,90009,WorldType.Reboot);
        db.sql("REPLACE INTO questmanagers(id) VALUES("+id+")","UPDATE characters SET questmanager="+id+" WHERE id="+id,
                "INSERT IGNORE INTO trunks(id,slotCount,money) VALUES(90901,24,0)","UPDATE accounts SET trunkid=90901 WHERE id=90901");
        chr.getQuestManager().setId(id);chr.setUser(new User());chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        int inv=id*10+5;db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",5,24)","UPDATE characters SET cashinventory="+inv+" WHERE id="+id);chr.getCashInventory().setId(inv);chr.getCashInventory().setSlots(24);
        var trunk=new Trunk();trunk.setId(90901);trunk.setLocker(new ArrayList<>());chr.getAccount().setTrunk(trunk);
        chr.getAccount().setNxCredit(123);chr.getAccount().setNxPrepaid(456);return chr;
    }
    private void points(int n,long expiry)throws Exception {db.sql("INSERT INTO heroic_rp_lots(request_id,user_id,remaining,expires_at) VALUES('"+UUID.randomUUID()+"',90009,"+n+","+expiry+")");}
    @Test public void rewardPointPurchaseDoesNotDebitNxAndPersistsLocker()throws Exception {
        var chr=player(90901);points(5000,NOW+86400000);long mesos=chr.getMoney();
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,1));
        assertEquals(2600,RewardPointWallet.snapshot(chr).spendable());assertEquals(123,chr.getAccount().getNxCredit());assertEquals(456,chr.getAccount().getNxPrepaid());assertEquals(mesos,chr.getMoney());
        var cii=chr.getAccount().getTrunk().getLocker().getFirst();assertEquals(5689000,cii.getItemId());assertEquals(NOW+604800000,cii.getItem().getDateExpire().toMillis());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));
    }
    private static long chats(List<byte[]> sent,String text){
        int chat=OutHeader.CHAT_MSG.getValue();
        if(text==null)return sent.stream().filter(p->p.length>=2 && ((p[0]&0xFF)|(p[1]&0xFF)<<8)==chat).count();
        byte[] expected=UserLocal.chatMsg(ChatType.GameDesc,text).getData();
        return sent.stream().filter(p->Arrays.equals(p,expected)).count();
    }
    @Test public void receiptsReportSpentPointsOnFieldReturnAndRejectedPurchasesStaySilent()throws Exception {
        var chr=player(90901);points(1000,NOW+86400000);
        String previousName=StringData.getItemStrings().put(5252030,"Monster Park Additional Entry Ticket");
        try{
            var sent=new ArrayList<byte[]>();
            chr.setClient(new Client(null,new byte[4],new byte[4]){
                @Override public void write(Packet packet){sent.add(packet.getData());}
            });
            chr.setInCashShop(true);
            assertEquals(PURCHASED,RewardPointShop.buy(chr,110300099,1));
            assertEquals(INSUFFICIENT_POINTS,RewardPointShop.buy(chr,110300099,1));
            assertEquals("Cash Shop has no field chat: the receipts wait",0,chats(sent,null));
            chr.setInCashShop(false);
            chr.write(new OutPacket(OutHeader.SET_FIELD));
            assertEquals(1,chats(sent,"You've spent Reward Points: 600."));
            assertEquals(1,chats(sent,"You've gained items: Monster Park Additional Entry Ticket. (1)"));
            assertEquals("The refused purchase announces nothing",2,chats(sent,null));
        }finally{
            chr.setClient(null);
            if(previousName==null)StringData.getItemStrings().remove(5252030);
            else StringData.getItemStrings().put(5252030,previousName);
        }
    }
    @Test public void limitsSharedAcrossCharactersAndExpireWithMonth()throws Exception {
        var a=player(90901);var b=player(90902);points(30000,NOW+90L*86400000);
        assertEquals(PURCHASED,RewardPointShop.buy(a,110300099,20));assertEquals(LIMIT_REACHED,RewardPointShop.buy(b,110300099,1));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"),ZoneOffset.UTC));assertEquals(PURCHASED,RewardPointShop.buy(b,110300099,1));
    }
    @Test public void expiredPointsAndInvalidRequestsNeverGrant()throws Exception {
        var chr=player(90901);points(5000,NOW);
        assertEquals(INSUFFICIENT_POINTS,RewardPointShop.buy(chr,110300069,1));
        for(int n:new int[]{0,-1,Integer.MAX_VALUE})assertEquals(INVALID_OFFER,RewardPointShop.buy(chr,110300069,n));
        assertEquals(INVALID_OFFER,RewardPointShop.buy(chr,87000122,1));
        assertEquals(INVALID_OFFER,RewardPointShop.buy(WorldTestUtil.player(WorldType.Normal),110300069,1));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));
    }
    private EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO heroic_rp_purchases"))throw new SQLException("Failure after points and locker writes");
            try{var value=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("Lost commit acknowledgment");return value;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackAndLostCommitAcknowledgmentNeverDuplicatePurchase()throws Exception {
        var chr=player(90901);points(5000,NOW+86400000);
        assertEquals(RETRY,RewardPointShop.buy(chr,110300069,1,fault(false)));assertEquals(5000,RewardPointWallet.snapshot(chr).spendable());assertEquals(0,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,1,fault(true)));assertEquals(2600,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,chr.getAccount().getTrunk().getLocker().size());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));
    }
    @Test public void configuredLockerCapacityAllowsPurchasesPastTheOldTwoHundredItemLimit() throws Exception {
        var chr = player(90901); points(5000, NOW + 86400000);
        for (int i = 0; i < 250; i++) chr.getAccount().getTrunk().getLocker().add(new CashItemInfo());
        try (var settings = Mockito.mockStatic(ServerSettings.class,
                Mockito.CALLS_REAL_METHODS)) {
            settings.when(() -> ServerSettings.getInt("cashShop.lockerLimit", GameConstants.MAX_LOCKER_SIZE)).thenReturn(500);
            assertEquals(PURCHASED, RewardPointShop.buy(chr, 110300069, 1));
            assertEquals(2600, RewardPointWallet.snapshot(chr).spendable());
            for (int i = 0; i < 249; i++) chr.getAccount().getTrunk().getLocker().add(new CashItemInfo());
            assertEquals(NO_SPACE, RewardPointShop.buy(chr, 110300069, 1));
            assertEquals(2600, RewardPointWallet.snapshot(chr).spendable());
        }
    }
    @Test public void fullLockerNoDebitAndConcurrentLastMonthlyPurchase()throws Exception {
        var a=player(90901);var b=player(90902);points(10000,NOW+86400000);
        for(int i=0;i<GameConstants.MAX_LOCKER_SIZE;i++)a.getAccount().getTrunk().getLocker().add(new CashItemInfo());
        assertEquals(NO_SPACE,RewardPointShop.buy(a,110300050,1));assertEquals(10000,RewardPointWallet.snapshot(a).spendable());a.getAccount().getTrunk().getLocker().clear();
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var go=new java.util.concurrent.CountDownLatch(1);
        try {var f=pool.submit(()->{go.await();return RewardPointShop.buy(a,110300050,1);});var g=pool.submit(()->{go.await();return RewardPointShop.buy(b,110300050,1);});go.countDown();
            var results=List.of(f.get(10,java.util.concurrent.TimeUnit.SECONDS),g.get(10,java.util.concurrent.TimeUnit.SECONDS));assertTrue(results.contains(PURCHASED));assertTrue(results.contains(LIMIT_REACHED));
        }finally{pool.shutdownNow();}
    }
    private net.swordie.ms.client.Client client(Char chr){var c=new Client(null,new byte[4],new byte[4]){
        @Override public void write(net.swordie.ms.connection.Packet packet){}
        @Override public net.swordie.ms.world.World getWorld(){return chr.getWorld();}
    };c.setChr(chr);return c;}
    private void nativeBuy(net.swordie.ms.client.Client c,int mode,int flag,int sn){
        var b=java.nio.ByteBuffer.allocate(16).order(java.nio.ByteOrder.LITTLE_ENDIAN).put((byte)2).put((byte)0).putInt(mode).put((byte)flag).put((byte)0).putInt(sn).putInt(1);
        CashShopHandler.handleCashShopCashItemRequest(c,new InPacket(b.array()));
    }
    private static void askLimit(Client c,int sn){
        var b=ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN).put((byte)0x34).putInt(sn).putInt(RewardPointShop.LIMIT_TYPE);
        CashShopHandler.handleCashShopCashItemRequest(c,new InPacket(b.array()));
    }
    private static Client recordingClient(Char chr,List<byte[]> sent){
        var c=new Client(null,new byte[4],new byte[4]){
            @Override public void write(Packet packet){sent.add(packet.getData());}
            @Override public World getWorld(){return chr.getWorld();}
        };c.setChr(chr);chr.setClient(c);return c;
    }
    private static List<InPacket> limits(List<byte[]> sent){
        var out=new ArrayList<InPacket>();
        for(byte[] p:sent)if(((p[0]&0xFF)|(p[1]&0xFF)<<8)==OutHeader.CASH_ITEM_LIMIT_RESULT.getValue()){var in=new InPacket(p);in.decodeShort();out.add(in);}
        return out;
    }
    @Test public void limitedOffersReportThisMonthsPurchasesForTheCanBuyCount()throws Exception {
        var chr=player(90901);points(5000,NOW+86400000);var sent=new ArrayList<byte[]>();var c=recordingClient(chr,sent);
        assertEquals("v271 dispatches 362 to the Cash Shop limit cache",366,OutHeader.CASH_ITEM_LIMIT_RESULT.getValue());
        assertTrue("the QA field gate lets the answer through",
                NettyClient.FIELD_TEST_OUT_ALLOW.contains(OutHeader.CASH_ITEM_LIMIT_RESULT.name()));
        askLimit(c,110300099);
        var first=limits(sent);assertEquals(1,first.size());var p=first.get(0);
        assertEquals(110300099,p.decodeInt());assertEquals(RewardPointShop.LIMIT_TYPE,p.decodeInt());assertEquals(0,p.decodeInt());
        assertEquals(ResetClock.nextMonthlyReset(),p.decodeFT().toMillis());assertEquals(0,p.getUnreadAmount());
        sent.clear();
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300099,2));
        var after=limits(sent);assertEquals("a purchase updates the client's count",1,after.size());
        after.get(0).decodeInt();after.get(0).decodeInt();assertEquals(2,after.get(0).decodeInt());
        sent.clear();
        askLimit(c,110300069);askLimit(c,87000122);
        assertTrue("unlimited and non-Reward-Point items get no answer",limits(sent).isEmpty());
        var interactive=db.player(90903,90903,90903,WorldType.Normal);var other=new ArrayList<byte[]>();
        askLimit(recordingClient(interactive,other),110300099);
        assertTrue("Interactive keeps upstream's silence",limits(other).isEmpty());
    }
    @Test public void liveCheckoutSendsNxWithTheRewardPointFlagAndOnlyMapleRewardsItemsTakeIt()throws Exception {
        var chr=player(90901);points(10000,NOW+86400000);var c=client(chr);
        // 271.5 client, checkout of a Maple Rewards item: payment 1 and the use-Reward-Points flag
        nativeBuy(c,1,1,110300069);
        assertEquals(7600,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));
        nativeBuy(c,1,1,87000122);nativeBuy(c,0x20,1,110300069);nativeBuy(c,1,2,110300069);
        assertEquals(7600,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));
        assertEquals(123,chr.getAccount().getNxCredit());assertEquals(456,chr.getAccount().getNxPrepaid());
    }
    @Test public void nativePaymentEightUsesRewardPointsAndUnknownModesFail()throws Exception {
        var chr=player(90901);points(10000,NOW+86400000);var c=client(chr);
        nativeBuy(c,8,0,110300069);assertEquals(7600,RewardPointWallet.snapshot(chr).spendable());
        nativeBuy(c,256,0,110300069);nativeBuy(c,8,1,110300069);nativeBuy(c,1,0,110300069);nativeBuy(c,8,0,87000122);
        assertEquals(7600,RewardPointWallet.snapshot(chr).spendable());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_purchases"));assertEquals(123,chr.getAccount().getNxCredit());
    }
    @Test public void petAndWaterOfLifeWorkAfterAtomicLockerTransfer()throws Exception {
        var chr=player(90901);points(20000,NOW+200L*86400000);
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300093,1));
        var cii=chr.getAccount().getTrunk().getLocker().getFirst();var pet=(PetItem)cii.getItem();
        assertEquals(NOW+90L*86400000,pet.getDateDead().toMillis());assertTrue(pet.getDateExpire().isMaxTime());assertTrue(pet.isCash());
        chr.getCashInventory().setSlots(0);assertEquals(RewardPointShop.TransferResult.NO_SPACE,RewardPointShop.transfer(chr,pet.getId(),true));
        chr.getCashInventory().setSlots(24);assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,pet.getId(),true));
        pet=(PetItem)chr.getCashInventory().getItemByItemID(5002713);assertEquals(909015,db.scalar("SELECT inventoryid FROM items WHERE id="+pet.getId()));assertEquals(0,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
        assertEquals(RewardPointShop.TransferResult.INVALID_ITEM,RewardPointShop.transfer(chr,pet.getId(),true));
        assertTrue(HeroicPetLife.canSummon(chr,pet));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+90L*86400000),ZoneOffset.UTC));assertFalse(HeroicPetLife.canSummon(chr,pet));
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,1));var water=chr.getAccount().getTrunk().getLocker().getFirst().getItem();
        assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,water.getId(),true));
        assertEquals(HeroicPetLife.Result.REVIVED,HeroicPetLife.revive(chr,pet.getId()));assertTrue(HeroicPetLife.canSummon(chr,pet));
        assertEquals(NOW+180L*86400000,pet.getDateDead().toMillis());assertEquals(0,chr.getCashInventory().getQuantity(5689000));
        assertEquals(HeroicPetLife.Result.NO_WATER,HeroicPetLife.revive(chr,pet.getId()));
        assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,pet.getId(),false));assertEquals(0,chr.getCashInventory().getQuantity(5002713));
        assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,pet.getId(),true));assertEquals(1,chr.getCashInventory().getQuantity(5002713));
    }
    @Test @SuppressWarnings("unchecked") public void heroicNxCheckoutSellsOnlyWhatTheClientOffersTheWorld()throws Exception {
        var chr=player(90901);var c=client(chr);int world=chr.getWorld().getWorldId().getVal();
        var field=EtcData.class.getDeclaredField("commodityItems");field.setAccessible(true);
        var commodities=(Map<Integer,CommodityItem>)field.get(null);
        int listed=99900001,otherWorlds=99900002,ended=99900003;
        Map<Integer,CommodityItem> saved=new HashMap<>();
        for(int sn:new int[]{listed,otherWorlds,ended}){
            var ci=new CommodityItem();ci.setSn(sn);ci.setItemId(5252030);ci.setPrice(100);ci.setOnSale(true);
            ci.setWorlds(sn==otherWorlds?new int[]{world+1}:new int[]{world});ci.setSaleEnd(sn==ended?NOW-1:0);
            saved.put(sn,commodities.put(sn,ci));
        }
        try{
            nativeBuy(c,1,0,otherWorlds);nativeBuy(c,1,0,ended);
            assertEquals("Offers the client hides in this world aren't sold to a direct request",579,chr.getAccount().getNxCredit()+chr.getAccount().getNxPrepaid());
            nativeBuy(c,1,0,listed);
            assertEquals(479,chr.getAccount().getNxCredit()+chr.getAccount().getNxPrepaid());
            // "RP (Partial)" ticked (payment 1, flag 1): the offer's 30% in Reward Points, the rest in NX
            commodities.get(listed).setMileageRate(30);points(10000,NOW+86400000);
            nativeBuy(c,1,1,listed);
            assertEquals(409,chr.getAccount().getNxCredit()+chr.getAccount().getNxPrepaid());
            assertEquals(9970,RewardPointWallet.snapshot(chr).spendable());
        }finally{
            saved.forEach((sn,ci)->{if(ci==null)commodities.remove(sn);else commodities.put(sn,ci);});
        }
    }
    @Test public void transparentEquipsMoveBetweenLockerAndDecorationInventory()throws Exception {
        var info=new EquipItemInfo();info.setItemId(1102039);info.setCash(true);info.setOptions(new ArrayList<>(Collections.nCopies(7,0)));info.setSockets(new ArrayList<>(Collections.nCopies(3,0)));
        var old=ItemData.equips.put(1102039,info);
        try{
            var chr=player(90901);points(5000,NOW+86400000);var decoration=chr.getInventoryByType(InvType.DEC);
            int inv=90901*10+6;db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",6,24)","UPDATE characters SET decinventory="+inv+" WHERE id=90901");decoration.setId(inv);decoration.setSlots(24);
            assertEquals(PURCHASED,RewardPointShop.buy(chr,110300084,1));
            var cape=chr.getAccount().getTrunk().getLocker().getFirst().getItem();assertEquals(InvType.DEC,cape.getInvType());assertEquals(NOW+90L*86400000,cape.getDateExpire().toMillis());
            assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,cape.getId(),true));
            assertNotNull(decoration.getItemByItemID(1102039));assertNull(chr.getEquipInventory().getItemByItemID(1102039));assertNull(chr.getCashInventory().getItemByItemID(1102039));
            assertEquals(inv,db.scalar("SELECT inventoryid FROM items WHERE id="+cape.getId()));assertEquals(0,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
            assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,cape.getId(),false));
            assertNull(decoration.getItemByItemID(1102039));assertEquals(1,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
        }finally{if(old==null)ItemData.equips.remove(1102039);else ItemData.equips.put(1102039,old);}
    }
    @Test @SuppressWarnings("unchecked") public void petiteLunaWaterOnlyRevivesPetiteLunaPets()throws Exception {
        var chr=player(90901);chr.getAccount().setNxPrepaid(1_000_000);
        var field=EtcData.class.getDeclaredField("commodityItems");field.setAccessible(true);
        var commodities=(Map<Integer,CommodityItem>)field.get(null);Map<Integer,CommodityItem> saved=new HashMap<>();
        int[][] offers={{99900010,5002815},{99900011,5689007},{99900012,5689011},{99900013,5689000}};
        for(int[] o:offers){var ci=new CommodityItem();ci.setSn(o[0]);ci.setItemId(o[1]);ci.setPrice(100);ci.setOnSale(true);saved.put(o[0],commodities.put(o[0],ci));}
        for(int id:new int[]{5689007,5689011}){var info=new ItemInfo();info.setItemId(id);info.setCash(true);info.setInvType(InvType.CASH);info.setSlotMax(1);previous.put(id,ItemData.items.put(id,info));}
        var luna=new PetInfo();luna.setItemID(5002815);luna.setInvType(InvType.CASH);luna.setCash(true);luna.setLife(90);luna.setWonderGrade((short)6);luna.setLifeWaterType(1);
        var previousLuna=ItemData.pets.put(5002815,luna);
        try{
            for(int[] o:offers)assertEquals(HeroicNxShop.Result.PURCHASED,HeroicNxShop.buy(chr,commodities.get(o[0]),false));
            var c=client(chr);for(var cii:List.copyOf(chr.getAccount().getTrunk().getLocker()))CashShopHandler.handleCashShopCashItemRequest(c,new InPacket(ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN).put((byte)CashItemType.Req_MoveLtoS.getVal()).putLong(cii.getItem().getId()).array()));assertTrue(chr.getAccount().getTrunk().getLocker().isEmpty());
            var pet=(PetItem)chr.getCashInventory().getItemByItemID(5002815);
            assertEquals(NOW+90L*86400000,pet.getDateDead().toMillis());
            assertEquals("Ordinary water",HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId(),5689000));
            assertEquals("Special Petite Luna water",HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId(),5689011));
            assertEquals(HeroicPetLife.Result.REVIVED,HeroicPetLife.revive(chr,pet.getId(),5689007));
            assertEquals(NOW+120L*86400000,((PetItem)chr.getCashInventory().getItemByItemID(5002815)).getDateDead().toMillis());
            assertEquals(0,chr.getCashInventory().getQuantity(5689007));assertEquals(1,chr.getCashInventory().getQuantity(5689000));
            assertTrue(HeroicPetLife.candidates(chr,5689000).isEmpty());
        }finally{
            saved.forEach((sn,ci)->{if(ci==null)commodities.remove(sn);else commodities.put(sn,ci);});
            if(previousLuna==null)ItemData.pets.remove(5002815);else ItemData.pets.put(5002815,previousLuna);
        }
    }
    @Test @SuppressWarnings("unchecked") public void mapleAndGiftRoutesRefuseOffersOnlyTheNxCheckoutDelivers()throws Exception {
        var chr=player(90901);chr.getUser().setMaplePoints(100_000);
        var field=EtcData.class.getDeclaredField("commodityItems");field.setAccessible(true);
        var commodities=(Map<Integer,CommodityItem>)field.get(null);
        var ci=new CommodityItem();ci.setSn(99900020);ci.setItemId(5689000);ci.setPrice(100);ci.setOnSale(true);ci.setPeriod(30);ci.setLimitMax(1);
        ci.setWorlds(new int[]{1});var saved=commodities.put(ci.getSn(),ci);
        try{
            var mapleBuy=ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).put((byte)CashItemType.Req_Buy.getVal()).put((byte)1).putInt(2).put((byte)0).put((byte)0).putInt(ci.getSn()).putInt(1);CashShopHandler.handleCashShopCashItemRequest(client(chr),new InPacket(mapleBuy.array()));
            assertTrue("Maple Points would skip the limit and the 30 days",chr.getAccount().getTrunk().getLocker().isEmpty());
            assertEquals(100_000,chr.getUser().getMaplePoints());
            assertTrue(HeroicNxShop.needsCheckout(ci));
            var plain=new CommodityItem();plain.setItemId(1002000);assertFalse(HeroicNxShop.needsCheckout(plain));
            ci.setPeriod(0);ci.setLimitMax(0);CashShopHandler.handleCashShopCashItemRequest(client(chr),new InPacket(mapleBuy.array()));
            assertEquals("the route itself still sells the rest",1,chr.getAccount().getTrunk().getLocker().size());
        }finally{if(saved==null)commodities.remove(ci.getSn());else commodities.put(ci.getSn(),saved);}
    }
    @Test @SuppressWarnings("unchecked") public void nxSetupItemsKeepTheirOwnInventoryTab()throws Exception {
        var chr=player(90901);chr.getAccount().setNxPrepaid(1_000_000);
        var field=EtcData.class.getDeclaredField("commodityItems");field.setAccessible(true);
        var commodities=(Map<Integer,CommodityItem>)field.get(null);
        var chair=new ItemInfo();chair.setItemId(3015000);chair.setCash(true);chair.setInvType(InvType.INSTALL);chair.setSlotMax(1);previous.put(3015000,ItemData.items.put(3015000,chair));
        var ci=new CommodityItem();ci.setSn(99900030);ci.setItemId(3015000);ci.setPrice(100);ci.setOnSale(true);var saved=commodities.put(ci.getSn(),ci);
        try{
            assertEquals(HeroicNxShop.Result.PURCHASED,HeroicNxShop.buy(chr,ci,false));
            var cii=chr.getAccount().getTrunk().getLocker().getFirst();
            assertEquals(RewardPointShop.TransferResult.NOT_MANAGED,RewardPointShop.transfer(chr,cii.getItem().getId(),true));
            assertEquals(0,chr.getCashInventory().getQuantity(3015000));
        }finally{if(saved==null)commodities.remove(ci.getSn());else commodities.put(ci.getSn(),saved);}
    }
    @Test public void waterExtendsLivingPetsAndRejectsBeyond365Days()throws Exception {
        var chr=player(90901);points(30000,NOW+86400000);
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300093,1));var pet=chr.getAccount().getTrunk().getLocker().getFirst().getItem();
        assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,pet.getId(),true));
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,4));
        for(var cii:List.copyOf(chr.getAccount().getTrunk().getLocker()))assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,cii.getItem().getId(),true));
        for(int i=0;i<3;i++)assertEquals(HeroicPetLife.Result.REVIVED,HeroicPetLife.revive(chr,pet.getId()));
        assertEquals(NOW+360L*86400000,((PetItem)chr.getCashInventory().getItemByItemID(5002713)).getDateDead().toMillis());
        assertEquals(HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId()));assertEquals(1,chr.getCashInventory().getQuantity(5689000));
    }
    private EconomicTransaction receiptFailure(){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("Injected receipt failure");
            try{return m.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void transferAndRevivalRollBackTogetherAndReconcileLostAcknowledgment()throws Exception {
        var chr=player(90901);points(10000,NOW+86400000);assertEquals(PURCHASED,RewardPointShop.buy(chr,110300093,1));var pet=chr.getAccount().getTrunk().getLocker().getFirst().getItem();
        assertEquals(RewardPointShop.TransferResult.RETRY,RewardPointShop.transfer(chr,pet.getId(),true,receiptFailure()));assertEquals(0,chr.getCashInventory().getQuantity(5002713));assertEquals(1,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
        assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,pet.getId(),true,fault(true)));
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,1));var water=chr.getAccount().getTrunk().getLocker().getFirst().getItem();assertEquals(RewardPointShop.TransferResult.TRANSFERRED,RewardPointShop.transfer(chr,water.getId(),true));
        pet=chr.getCashInventory().getItemByItemID(5002713);long before=((PetItem)pet).getDateDead().toMillis();
        assertEquals(HeroicPetLife.Result.RETRY,HeroicPetLife.revive(chr,pet.getId(),receiptFailure()));assertEquals(before,((PetItem)pet).getDateDead().toMillis());assertEquals(1,chr.getCashInventory().getQuantity(5689000));
        assertEquals(HeroicPetLife.Result.REVIVED,HeroicPetLife.revive(chr,pet.getId(),fault(true)));assertEquals(before+90L*86400000,((PetItem)pet).getDateDead().toMillis());assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=909015 AND itemid=5689000"));
        Item.setIdAssigner(new IdAssigner<>(Item.class));var next=new Item();next.assignId();assertTrue(next.getId()>water.getId());
    }
    @Test public void specialPetsUnownedPetsAndExpiredWaterAreRejected()throws Exception {
        var chr=player(90901);points(10000,NOW+86400000);assertEquals(PURCHASED,RewardPointShop.buy(chr,110300093,1));var cii=chr.getAccount().getTrunk().getLocker().getFirst();RewardPointShop.transfer(chr,cii.getItem().getId(),true);
        var pet=(PetItem)chr.getCashInventory().getItemByItemID(5002713);var info=ItemData.pets.get(5002713);
        info.setNoRevive(true);assertEquals(HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId()));info.setNoRevive(false);
        info.setWonderGrade((short)6);assertEquals(HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId()));info.setWonderGrade((short)0);
        assertEquals(HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId()+1000));
        assertEquals(PURCHASED,RewardPointShop.buy(chr,110300069,1));var water=chr.getAccount().getTrunk().getLocker().getFirst().getItem();RewardPointShop.transfer(chr,water.getId(),true);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+7L*86400000),ZoneOffset.UTC));assertEquals(HeroicPetLife.Result.NO_WATER,HeroicPetLife.revive(chr,pet.getId()));
        pet.setDateDead(null);assertTrue(HeroicPetLife.canSummon(chr,pet));assertEquals(HeroicPetLife.Result.INELIGIBLE,HeroicPetLife.revive(chr,pet.getId()));
    }
    @Test public void waterScriptUsesHeroicAdapterAndInteractiveKeepsFallback()throws Exception {
        var method=ScriptManagerImpl.class.getDeclaredMethod("getScriptDir",String.class,ScriptType.class);method.setAccessible(true);
        var chr=player(90901);var manager=new ScriptManagerImpl(chr);
        assertTrue(((String)method.invoke(manager,"cash_5689000",ScriptType.Item)).endsWith("/heroic_water_of_life.py"));
        assertTrue(((String)method.invoke(manager,"cash_5689007",ScriptType.Item)).endsWith("/heroic_water_of_life.py"));
        assertTrue(((String)method.invoke(manager,"cash_5689011",ScriptType.Item)).endsWith("/heroic_water_of_life.py"));
        assertTrue(((String)method.invoke(manager,"cash_5689001",ScriptType.Item)).endsWith("/undefined.py"));
        assertEquals(HeroicPetLife.Result.INELIGIBLE,manager.reviveHeroicPet(123));
        assertTrue(HeroicPetLife.usesWaterScript(chr,5689007));assertFalse(HeroicPetLife.usesWaterScript(chr,5689001));
        var interactive=WorldTestUtil.player(WorldType.Normal);
        assertFalse("Interactive keeps its message",HeroicPetLife.usesWaterScript(interactive,5689000));
        assertTrue(((String)method.invoke(new ScriptManagerImpl(interactive),"cash_5689000",ScriptType.Item)).endsWith("/undefined.py"));
        var pet=new PetItem();pet.setDateDead(FileTime.fromEpochMillis(1));assertTrue(HeroicPetLife.canSummon(interactive,pet));assertEquals(RewardPointShop.TransferResult.NOT_MANAGED,RewardPointShop.transfer(interactive,123,true));
        try(var py=new org.python.util.PythonInterpreter()){py.compile(java.nio.file.Files.readString(java.nio.file.Path.of("scripts/item/heroic_water_of_life.py")),"heroic_water_of_life.py");}
    }
    @Test public void uncertainPurchaseQuarantinesAndRetainsExactlyOneDurableGrant()throws Exception {
        var chr=player(90901);points(5000,NOW+86400000);var opens=new java.util.concurrent.atomic.AtomicInteger();
        var uncertain=new EconomicTransaction(()->{
            if(opens.incrementAndGet()>1)throw new SQLException("Reconciliation unavailable");Connection real=db.open();
            return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                try{var value=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("Commit reply lost");return value;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(RETRY,RewardPointShop.buy(chr,110300069,1,uncertain));assertTrue(CharacterMutation.isQuarantined(chr));assertEquals(0,chr.getAccount().getTrunk().getLocker().size());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));assertEquals(2600,RewardPointWallet.snapshot(chr).spendable());
    }
}
