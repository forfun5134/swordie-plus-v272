package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicAttendanceCouponsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private final List<int[]> previousGifts=new ArrayList<>();private ItemInfo previous;private boolean captured;
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        db.migrate("V174_Daily_Gift_Edit.sql","V254_Heroic_Economic_Transactions.sql","V270_Heroic_Attendance_Coupons.sql");
        db.sql("DELETE FROM heroic_attendance_coupons","DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'attendance:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'attendance:%'");
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT day,itemid,quantity,expire_days FROM daily_gifts ORDER BY day")){while(r.next())previousGifts.add(new int[]{r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4)});}
        captured=true;
        db.sql("DELETE FROM daily_gifts","INSERT INTO daily_gifts(day,itemid,quantity,expire_days) VALUES(1,2432299,1,7)");DailyGiftModule.reload();
        var info=new ItemInfo();info.setItemId(2432299);info.setInvType(InvType.CONSUME);info.setSlotMax(1);previous=ItemData.items.put(2432299,info);Item.setIdAssigner(new IdAssigner<>(Item.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
    }
    @After public void restore()throws Exception {FeatureOverrides.clear();
        if(!captured)return;
        db.sql("DELETE FROM daily_gifts");for(var row:previousGifts)db.sql("INSERT INTO daily_gifts(day,itemid,quantity,expire_days) VALUES("+row[0]+","+row[1]+","+row[2]+","+row[3]+")");DailyGiftModule.reload();
        if(previous==null)ItemData.items.remove(2432299);else ItemData.items.put(2432299,previous);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());
    }
    private Char player()throws Exception {
        int id=92401;var chr=db.player(id,id,id,WorldType.Reboot);chr.getQuestManager().setId(id);
        db.sql("DELETE FROM items WHERE inventoryid=92401","REPLACE INTO inventories(id,type,slots) VALUES(92401,2,24)","DELETE FROM quests WHERE questmanager_id=92401","REPLACE INTO questmanagers(id) VALUES(92401)","UPDATE characters SET consumeinventory=92401,questmanager=92401 WHERE id=92401");
        chr.getConsumeInventory().setId(id);chr.getConsumeInventory().setSlots(24);DailyGiftModule.resetForProbe(chr);return chr;
    }
    @Test public void nativeDailyGiftGrantsPermanentCouponAndDurableClaimOnce()throws Exception {
        GameDataAssume.wz();
        var chr=player();var p=new OutPacket();p.encodeInt(2432299);
        UserHandler.handleDailyGiftRequest(chr,new InPacket(p.getData()));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2432299));assertTrue(chr.getConsumeInventory().getItemByItemID(2432299).getDateExpire().isMaxTime());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_attendance_coupons"));
        // Simulate an old calendar projection surviving a reconnect/save: the durable source must win.
        DailyGiftModule.resetForProbe(chr);DailyGiftModule.setDayForProbe(chr,0);DailyGiftModule.claim(chr,2432299);
        assertEquals(1,chr.getConsumeInventory().getQuantity(2432299));assertTrue(DailyGiftModule.claimedToday(chr));
    }
    @Test public void fullInventoryAndStaleHuntingDateCannotConsumeTheCalendarDay()throws Exception {
        GameDataAssume.wz();
        var chr=player();chr.getConsumeInventory().setSlots(0);DailyGiftModule.claim(chr,2432299);
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_attendance_coupons"));assertFalse(DailyGiftModule.claimedToday(chr));chr.getConsumeInventory().setSlots(24);
        var hunt=chr.getQuestManager().getQuestById(DailyGiftModule.MONSTER_COUNT_QR);hunt.setProperty("date","20261104");DailyGiftModule.claim(chr,2432299);
        assertEquals(0,chr.getConsumeInventory().getQuantity(2432299));DailyGiftModule.resetForProbe(chr);DailyGiftModule.claim(chr,2432299);assertEquals(1,chr.getConsumeInventory().getQuantity(2432299));
    }
    private EconomicTransaction fault(boolean commit){return new EconomicTransaction(()->{
        var real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!commit && m.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("rollback");
            try{var v=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("lost acknowledgement");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void couponAndCalendarStateRollbackOrCommitTogether()throws Exception {
        GameDataAssume.wz();
        var chr=player();assertEquals(HeroicAttendanceCoupons.Result.RETRY,HeroicAttendanceCoupons.claim(chr,0,2432299,1,fault(false)));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2432299));assertFalse(DailyGiftModule.claimedToday(chr));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_attendance_coupons"));
        assertEquals(HeroicAttendanceCoupons.Result.GRANTED,HeroicAttendanceCoupons.claim(chr,0,2432299,1,fault(true)));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2432299));assertTrue(DailyGiftModule.claimedToday(chr));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_attendance_coupons"));
    }
    private static List<String> chats(Queue<OutPacket> sent){
        List<String> result=new ArrayList<>();OutPacket packet;
        while((packet=sent.poll())!=null){var in=new InPacket(packet.getData());if(in.decodeShort()!=OutHeader.CHAT_MSG.getValue())continue;in.decodeShort();result.add(in.decodeString());}
        return result;
    }
    private static EmbeddedChannel listen(Char chr,Queue<OutPacket> sent){
        var channel=new EmbeddedChannel(new ChannelOutboundHandlerAdapter(){
            @Override public void write(ChannelHandlerContext context,Object message,ChannelPromise promise){sent.add((OutPacket)message);promise.setSuccess();}
        });
        var client=new Client(channel,new byte[4],new byte[4]);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);
        return channel;
    }
    private static String receipt(int item,int quantity){
        return "You've gained items: "+Objects.toString(StringData.getItemStringById(item),"Item "+item)+". ("+quantity+")";
    }
    @Test public void aClaimedCouponShowsOneChatReceipt()throws Exception {
        GameDataAssume.wz();
        var chr=player();Queue<OutPacket> sent=new LinkedList<>();var channel=listen(chr,sent);
        try{
            DailyGiftModule.claim(chr,2432299);
            assertEquals(List.of(receipt(2432299,1)),chats(sent));
            DailyGiftModule.claim(chr,2432299);
            var again=chats(sent);assertEquals(1,again.size());assertFalse(again.get(0).startsWith("You've gained items"));
        }finally{channel.finishAndReleaseAll();}
    }
    private static List<String> nxRecords(Queue<OutPacket> sent,int key){
        List<String> result=new ArrayList<>();OutPacket packet;
        while((packet=sent.poll())!=null){
            var in=new InPacket(packet.getData());
            if(in.decodeShort()!=OutHeader.MESSAGE.getValue() || in.decodeByte()!=MessageType.NX_RECORD_MESSAGE.getVal() || in.decodeInt()!=key)continue;
            result.add(in.decodeString());
        }
        return result;
    }
    @Test public void aClaimSendsTheNewRecord()throws Exception {
        GameDataAssume.wz();
        var chr=player();Queue<OutPacket> sent=new LinkedList<>();var channel=listen(chr,sent);
        try{
            DailyGiftModule.claim(chr,2432299);
            assertEquals(List.of("date=20261105;day=1;count=1"),nxRecords(sent,15));
        }finally{channel.finishAndReleaseAll();}
    }
    @Test public void theCharacterDataCarriesTodaysClaim()throws Exception {
        GameDataAssume.wz();
        var chr=player();Queue<OutPacket> sent=new LinkedList<>();var channel=listen(chr,sent);
        try{
            DailyGiftModule.claim(chr,2432299);
            var record=new OutPacket();record.encodeInt(1);record.encodeInt(15);record.encodeString("date=20261105;day=1;count=1");
            var data=new OutPacket();CharEncoder.encodeV271Minimal(chr,data);
            assertTrue(Collections.indexOfSubList(bytes(data.getData()),bytes(record.getData()))>0);
        }finally{channel.finishAndReleaseAll();}
    }
    private static List<Byte> bytes(byte[] data){List<Byte> list=new ArrayList<>();for(byte b:data)list.add(b);return list;}
    @Test public void anOrdinaryGiftShowsItsChatReceipt()throws Exception {
        GameDataAssume.wz();
        db.sql("DELETE FROM daily_gifts","INSERT INTO daily_gifts(day,itemid,quantity,expire_days) VALUES(1,2000005,3,0)");DailyGiftModule.reload();
        var info=new ItemInfo();info.setItemId(2000005);info.setInvType(InvType.CONSUME);info.setSlotMax(100);var before=ItemData.items.put(2000005,info);
        var chr=player();Queue<OutPacket> sent=new LinkedList<>();var channel=listen(chr,sent);
        try{
            DailyGiftModule.claim(chr,2000005);
            assertEquals(3,chr.getConsumeInventory().getQuantity(2000005));assertEquals(List.of(receipt(2000005,3)),chats(sent));
        }finally{channel.finishAndReleaseAll();if(before==null)ItemData.items.remove(2000005);else ItemData.items.put(2000005,before);}
    }
    @Test public void heroicCalendarPreviewDoesNotAdvertiseAnExpirationForPermanentRpCoupons()throws Exception {
        GameDataAssume.wz();
        var chr=player();var method=Arrays.stream(DailyGiftModule.class.getDeclaredMethods()).filter(m->m.getName().equals("init")).findFirst().orElseThrow();method.setAccessible(true);
        var out=(net.swordie.ms.connection.OutPacket)(method.getParameterCount()==2?method.invoke(null,0,0):method.invoke(null,chr,0,0));
        var p=new InPacket(out.getData());p.decodeShort();p.decodeByte();p.decodeByte();p.decodeFT();p.decodeFT();
        for(int n=0;n<4;n++)p.decodeInt();p.decodeString();assertEquals(1,p.decodeInt());p.decodeInt();assertEquals(2432299,p.decodeInt());p.decodeInt();p.decodeByte();assertEquals(0,p.decodeInt());
    }
}
