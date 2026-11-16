package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.orm.dao.WorldMapTravelDao;
import org.junit.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class WorldMapTravelIntegrationTest {
    private String url;private Properties credentials;
    private final WorldMapTravelDao dao=new WorldMapTravelDao();
    private Connection open() throws SQLException{return DriverManager.getConnection(url,credentials);}
    @Before public void database() throws Exception {
        url=System.getenv("HEROIC_TEST_JDBC_URL");Assume.assumeTrue("Isolated JDBC required",url!=null);
        assertTrue(url.matches("jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):[0-9]+/swordie_heroic_test_[a-zA-Z0-9_]+(?:\\?.*)?"));
        credentials=new Properties();credentials.setProperty("user",System.getenv("HEROIC_TEST_JDBC_USER"));
        credentials.setProperty("password",System.getenv("HEROIC_TEST_JDBC_PASSWORD"));
        credentials.setProperty("allowPublicKeyRetrieval","true");credentials.setProperty("useSSL","false");
        try(var c=open();var s=c.createStatement()){
            for(String file:List.of("V254_Heroic_Economic_Transactions.sql","V255_World_Map_Travel.sql"))
                for(String sql:Files.readString(Path.of("sql/migration",file)).split(";"))if(!sql.isBlank())s.execute(sql);
            s.execute("CREATE TABLE IF NOT EXISTS travel_it_wallet(id INT PRIMARY KEY,money BIGINT NOT NULL) ENGINE=InnoDB");
            s.executeUpdate("DELETE FROM heroic_world_map_travel");
            s.executeUpdate("DELETE FROM heroic_economic_receipts");s.executeUpdate("DELETE FROM heroic_economic_locks");
            s.executeUpdate("DELETE FROM travel_it_wallet");s.executeUpdate("INSERT INTO travel_it_wallet VALUES(1,5200000)");
        }
    }
    private long money() throws SQLException{
        try(var c=open();var s=c.createStatement();var r=s.executeQuery("SELECT money FROM travel_it_wallet WHERE id=1")){r.next();return r.getLong(1);}
    }
    @Test public void rentalAndDebitRollbackTogether() throws Exception{
        var tx=new EconomicTransaction(this::open);
        assertEquals(EconomicTransaction.Outcome.ROLLED_BACK,tx.execute("travel:1","buy:1",c->{
            dao.save(c,1,new WorldMapTravelDao.State(86_400_000,0,0,0,0));
            EconomicTransaction.update(c,"UPDATE travel_it_wallet SET money=0 WHERE id=1");
            throw new SQLException("Injected after debit");
        }));
        assertEquals(5_200_000,money());
        try(var c=open()){assertEquals(0,dao.read(c,1).rentalUntil());}
    }
    @Test public void rentalPersistsAcrossNewConnections() throws Exception{
        assertEquals(EconomicTransaction.Outcome.COMMITTED,new EconomicTransaction(this::open).execute("travel:1","buy:1",c->{
            dao.save(c,1,new WorldMapTravelDao.State(86_400_000,300_000,0,0,0));
            EconomicTransaction.update(c,"UPDATE travel_it_wallet SET money=0 WHERE id=1");
        }));
        assertEquals(0,money());
        try(var c=open()){assertEquals(86_400_000,dao.read(c,1).rentalUntil());assertEquals(300_000,dao.read(c,1).nextFreeAt());}
    }
    @Test public void rejectedDestinationRestoresFreeCooldown() {
        var pending=new WorldMapTravelDao.State(0,123,100,200,400_000);
        assertEquals(123,WorldMapTravel.reconcile(pending,100).nextFreeAt());
        assertEquals(400_000,WorldMapTravel.reconcile(pending,200).nextFreeAt());
        assertEquals(0,WorldMapTravel.reconcile(pending,200).pendingFreeAt());
    }
    @Test public void concurrentRentalsCannotOverspend() throws Exception{
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            List<Future<EconomicTransaction.Outcome>> fs=new ArrayList<>();
            for(int i=0;i<2;i++){int attempt=i;fs.add(pool.submit(()->{start.await();return new EconomicTransaction(this::open).execute("travel:1","buy:"+attempt,c->{
                try(var s=c.createStatement();var r=s.executeQuery("SELECT money FROM travel_it_wallet WHERE id=1 FOR UPDATE")){
                    r.next();if(r.getLong(1)<5_200_000)throw new SQLException("Insufficient mesos");
                }
                dao.save(c,1,new WorldMapTravelDao.State(86_400_000,0,0,0,0));
                EconomicTransaction.update(c,"UPDATE travel_it_wallet SET money=money-5200000 WHERE id=1");
            });}));}
            start.countDown();Set<EconomicTransaction.Outcome> results=new HashSet<>();for(var f:fs)results.add(f.get(10,TimeUnit.SECONDS));
            assertEquals(Set.of(EconomicTransaction.Outcome.COMMITTED,EconomicTransaction.Outcome.ROLLED_BACK),results);assertEquals(0,money());
        }finally{pool.shutdownNow();}
    }

    private static final int PLAYER=90201, SOURCE=100000000, TARGET=100000001;
    private static final long NOW=1_800_000_000_000L;
    private void at(long time) {ResetClock.useForTest(java.time.ZoneId.of("America/Los_Angeles"),java.time.Clock.fixed(java.time.Instant.ofEpochMilli(time),java.time.ZoneOffset.UTC));}
    @After public void restoreClock(){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,java.time.Clock.systemUTC());}
    private long scalar(String sql)throws SQLException{try(var c=open();var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private net.swordie.ms.world.field.Field map(int id){
        var info=new FieldInfo(id);info.setTown(true);
        var field=new Field(id){@Override public net.swordie.ms.loaders.containerclasses.FieldInfo getInfo(){return info;}};
        field.setChannelField(true);return field;
    }
    private Char player(boolean failWarp,boolean delayedWarp)throws Exception {
        try(var c=open();var s=c.createStatement()){
            s.execute("SET FOREIGN_KEY_CHECKS=0");
            s.executeUpdate("REPLACE INTO characterstats(id,money,level,posMap) VALUES(90201,5200000,200,100000000)");
            s.executeUpdate("REPLACE INTO avatardata(id,characterstat) VALUES(90201,90201)");
            s.executeUpdate("REPLACE INTO accounts(id,userid,worldid) VALUES(90201,90002,1)");
            s.executeUpdate("REPLACE INTO characters(id,userid,accid,avatardata) VALUES(90201,90002,90201,90201)");
            s.execute("SET FOREIGN_KEY_CHECKS=1");
        }
        var template=WorldTestUtil.player(WorldType.Reboot);
        var destination=map(TARGET);
        Char chr=new Char(){
            @Override public net.swordie.ms.world.World getWorld(){return template.getWorld();}
            @Override public net.swordie.ms.world.field.Field getOrCreateFieldByCurrentInstanceType(int id){return id==TARGET?destination:map(SOURCE);}
            @Override public void warp(net.swordie.ms.world.field.Field field){
                assertFalse("No economic lock across map transition",CharacterMutation.LOCK.isHeldByCurrentThread());
                if(failWarp)throw new IllegalStateException("Injected map transition failure");
                if(delayedWarp)at(NOW+2_000);
                setField(field);
            }
        };
        chr.setAvatarData(template.getAvatarData());chr.setAccount(template.getAccount());chr.setId(PLAYER);chr.setUserId(90002);
        chr.getAccount().setId(PLAYER);
        chr.getAvatarData().getCharacterStat().setId(PLAYER);chr.getAvatarData().getCharacterStat().setMoney(5_200_000);
        chr.getAvatarData().getCharacterStat().setLevel(200);chr.getAvatarData().getCharacterStat().setHp(100);
        chr.setQuestManager(new QuestManager(chr));chr.setField(map(SOURCE));return chr;
    }
    private interface Body{void run()throws Exception;}
    private boolean rejectDebit;
    private void withPool(Body body)throws Exception{
        var field=net.swordie.orm.connection.HikariCPDataSource.class.getDeclaredField("ds");field.setAccessible(true);Object previous=field.get(null);
        var cfg=new com.zaxxer.hikari.HikariConfig();cfg.setJdbcUrl(url);cfg.setUsername(credentials.getProperty("user"));cfg.setPassword(credentials.getProperty("password"));
        cfg.addDataSourceProperty("allowPublicKeyRetrieval","true");cfg.addDataSourceProperty("useSSL","false");cfg.setAutoCommit(false);cfg.setMaximumPoolSize(4);
        var fields=FieldData.getWorldMapFields();boolean added=!fields.contains(TARGET);if(added)fields.add(TARGET);at(NOW);
        try(var pool=new com.zaxxer.hikari.HikariDataSource(cfg){
            @Override public Connection getConnection()throws SQLException{
                Connection real=super.getConnection();
                return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                    if(rejectDebit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE characterstats SET money"))throw new SQLException("Injected debit rejection after entitlement write");
                    try{return m.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
                });
            }
        }){field.set(null,pool);body.run();}
        finally{field.set(null,previous);if(added)fields.remove(Integer.valueOf(TARGET));}
    }
    @Test public void productionRentalPersistsWalletAndExpiryAndRejectsOverspending()throws Exception{
        GameDataAssume.wz();
        withPool(()->{
            var chr=player(false,false);
            assertEquals(WorldMapTravel.RentalResult.PURCHASED,WorldMapTravel.purchaseRental(chr,1440));
            assertEquals(0,chr.getMoney());assertEquals(0,scalar("SELECT money FROM characterstats WHERE id=90201"));
            try(var c=open()){assertEquals(NOW+86_400_000,dao.read(c,PLAYER).rentalUntil());}
            assertEquals(WorldMapTravel.RentalResult.INSUFFICIENT_MESOS,WorldMapTravel.purchaseRental(chr,1440));
            chr.getQuestManager().getQuests().clear();WorldMapTravel.sync(chr);
            assertNotNull(chr.getQuestManager().getQuestById(1953));
        });
    }
    @Test public void productionRentalRollbackDoesNotPublishMoneyOrEntitlement()throws Exception{
        withPool(()->{
            var chr=player(false,false);
            try(var c=open()){
                rejectDebit=true;
                try{
                    assertEquals(WorldMapTravel.RentalResult.RETRY,WorldMapTravel.purchaseRental(chr,1440));
                    assertEquals(5_200_000,chr.getMoney());assertEquals(5_200_000,scalar("SELECT money FROM characterstats WHERE id=90201"));
                    assertEquals(0,dao.read(c,PLAYER).rentalUntil());
                }finally{rejectDebit=false;}
            }
        });
    }
    @Test public void productionRentalChecksOwnerAndConcurrentRequests()throws Exception{
        GameDataAssume.wz();
        withPool(()->{
            var chr=player(false,false);chr.setUserId(123);
            assertEquals(WorldMapTravel.RentalResult.RETRY,WorldMapTravel.purchaseRental(chr,1440));assertEquals(5_200_000,chr.getMoney());chr.setUserId(90002);
            var executor=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
            try{
                var a=executor.submit(()->{start.await();return WorldMapTravel.purchaseRental(chr,1440);});
                var b=executor.submit(()->{start.await();return WorldMapTravel.purchaseRental(chr,1440);});start.countDown();
                assertEquals(Set.of(WorldMapTravel.RentalResult.PURCHASED,WorldMapTravel.RentalResult.INSUFFICIENT_MESOS),Set.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)));
                assertEquals(0,scalar("SELECT money FROM characterstats WHERE id=90201"));
            }finally{executor.shutdownNow();}
        });
    }
    @Test public void productionTravelPersistsSuccessfulTimeAndRelogCannotResetIt()throws Exception{
        GameDataAssume.wz();
        withPool(()->{
            var chr=player(false,true);assertEquals(WorldMapTravel.TravelResult.MOVED,WorldMapTravel.travel(chr,TARGET));
            try(var c=open()){assertEquals(NOW+302_000,dao.read(c,PLAYER).nextFreeAt());assertEquals(0,dao.read(c,PLAYER).pendingFreeAt());}
            assertEquals(TARGET,scalar("SELECT posMap FROM characterstats WHERE id=90201"));
            chr.setField(map(SOURCE));WorldMapTravel.sync(chr);
            assertEquals(WorldMapTravel.TravelResult.COOLDOWN,WorldMapTravel.travel(chr,TARGET));
            at(NOW+302_000);assertEquals(WorldMapTravel.TravelResult.MOVED,WorldMapTravel.travel(chr,TARGET));
        });
    }
    @Test public void productionFailedWarpRestoresEntitlementAndBlockedMapsNeverReserve()throws Exception{
        withPool(()->{
            var chr=player(true,false);
            chr.getOrCreateFieldByCurrentInstanceType(TARGET).getInfo().setQrLimit(37620);
            assertEquals(WorldMapTravel.TravelResult.INVALID_DESTINATION,WorldMapTravel.travel(chr,TARGET));
            try(var c=open()){assertEquals(0,dao.read(c,PLAYER).nextFreeAt());assertEquals(0,dao.read(c,PLAYER).pendingFreeAt());}
            chr.getOrCreateFieldByCurrentInstanceType(TARGET).getInfo().setQrLimit(0);
            try{WorldMapTravel.travel(chr,TARGET);fail("Expected map failure");}catch(IllegalStateException expected){}
            try(var c=open()){assertEquals(0,dao.read(c,PLAYER).nextFreeAt());assertEquals(0,dao.read(c,PLAYER).pendingFreeAt());}
            assertEquals(SOURCE,scalar("SELECT posMap FROM characterstats WHERE id=90201"));
        });
    }
    @Test public void productionStageOneRockDoesNotConsumeRockOrFreeCooldown()throws Exception{
        GameDataAssume.wz();
        withPool(()->{
            var chr=player(false,false);
            try(var c=open()){dao.save(c,PLAYER,new WorldMapTravelDao.State(0,NOW+300_000,0,0,0));}
            assertEquals(WorldMapTravel.TravelResult.COOLDOWN,WorldMapTravel.travel(chr,TARGET));
            var rock=new Item(5040015,1,-1,FileTime.fromEpochMillis(NOW+1),InvType.CASH,true,Item.Type.ITEM);
            rock.setQuantity(1);chr.getCashInventory().setItems(new ArrayList<>(List.of(rock)));
            assertEquals(WorldMapTravel.TravelResult.MOVED,WorldMapTravel.travel(chr,TARGET));assertEquals(1,rock.getQuantity());
            try(var c=open()){assertEquals(NOW+300_000,dao.read(c,PLAYER).nextFreeAt());}
            chr.setField(map(SOURCE));at(NOW+1);
            assertEquals(WorldMapTravel.TravelResult.COOLDOWN,WorldMapTravel.travel(chr,TARGET));
            assertEquals(WorldMapTravel.RentalResult.PURCHASED,WorldMapTravel.purchaseRental(chr,1440));
            assertEquals(WorldMapTravel.TravelResult.MOVED,WorldMapTravel.travel(chr,TARGET));
            try(var c=open()){assertEquals(NOW+300_000,dao.read(c,PLAYER).nextFreeAt());}
        });
    }
}
