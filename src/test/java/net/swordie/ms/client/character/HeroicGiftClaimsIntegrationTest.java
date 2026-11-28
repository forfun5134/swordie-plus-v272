package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.handlers.script.ScriptHandler;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.loaders.EventListData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.HeroicGiftTransaction.*;

/** Explicit opt-in; never reads the server's database.properties. */
public class HeroicGiftClaimsIntegrationTest {
    private String url;private Properties credentials;
    private Connection connect() throws SQLException { return DriverManager.getConnection(url,credentials); }
    @Before public void disposableDatabase() throws Exception {
        url=System.getProperty("heroic.it.jdbcUrl",System.getenv("HEROIC_TEST_JDBC_URL"));
        Assume.assumeTrue("Set HEROIC_TEST_JDBC_URL for a disposable MySQL schema",url!=null && !url.isBlank());
        if(!url.matches("jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/swordie_heroic_test_[a-zA-Z0-9_]+(?:\\?.*)?"))
            throw new IllegalArgumentException("Only a local swordie_heroic_test_ schema is allowed");
        credentials=new Properties();
        credentials.setProperty("user",Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_USER")));
        credentials.setProperty("password",Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_PASSWORD")));
        credentials.setProperty("allowPublicKeyRetrieval","true");credentials.setProperty("useSSL","false");
        try(var c=connect();var s=c.createStatement()) {
            for(String sql:Files.readString(Path.of("sql/migration/V253_Heroic_Gift_Claims.sql")).split(";"))if(!sql.isBlank())s.execute(sql);
            for(String sql:Files.readString(Path.of("sql/migration/V257_Heroic_Crystal_Sales.sql")).split(";"))if(!sql.isBlank())s.execute(sql);
            s.execute("CREATE TABLE IF NOT EXISTS heroic_gift_it_rewards (char_id INT PRIMARY KEY, money BIGINT NOT NULL, box_count INT NOT NULL, item_count INT NOT NULL, quest_done INT NOT NULL) ENGINE=InnoDB");
            s.executeUpdate("DELETE FROM heroic_gift_claims");s.executeUpdate("DELETE FROM heroic_gift_progress");s.executeUpdate("DELETE FROM heroic_gift_it_rewards");
            s.executeUpdate("INSERT INTO heroic_gift_it_rewards VALUES(101,10,1,0,0)");
        }
    }
    private Key key(int user,int world,int character) {return new Key(user,world,1,true,character,2434258);}
    private void bundle(Connection c) throws SQLException {
        update(c,"UPDATE heroic_gift_it_rewards SET box_count=box_count-1 WHERE char_id=101");
        update(c,"UPDATE heroic_gift_it_rewards SET item_count=item_count+500 WHERE char_id=101");
        update(c,"UPDATE heroic_gift_it_rewards SET money=money+50000000 WHERE char_id=101");
        update(c,"UPDATE heroic_gift_it_rewards SET quest_done=1 WHERE char_id=101");
    }
    private long scalar(String sql) throws SQLException {try(var c=connect();var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private void assertEmpty() throws Exception {
        assertEquals(0,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
        assertEquals(10,scalar("SELECT money FROM heroic_gift_it_rewards WHERE char_id=101"));
        assertEquals(1,scalar("SELECT box_count FROM heroic_gift_it_rewards WHERE char_id=101"));
        assertEquals(0,scalar("SELECT item_count+quest_done FROM heroic_gift_it_rewards WHERE char_id=101"));
    }
    @Test public void failuresAtEveryLedgerBoundaryRollbackTheWholeBundle() throws Exception {
        for(String point:List.of("progress-created","rewards-written","claim-written","progress-written","before-commit")) {
            var tx=new HeroicGiftTransaction(this::connect,p->{if(p.equals(point))throw new SQLException("Injected");});
            assertEquals(Outcome.ROLLED_BACK,tx.execute(key(1,1,101),UUID.randomUUID().toString(),this::bundle));assertEmpty();
        }
        assertEquals(Outcome.COMMITTED,new HeroicGiftTransaction(this::connect).execute(key(1,1,101),UUID.randomUUID().toString(),this::bundle));
        assertEquals(50_000_010L,scalar("SELECT money FROM heroic_gift_it_rewards WHERE char_id=101"));
    }
    @Test public void failuresAfterEachRewardWriteLeaveNoPartialRewards() throws Exception {
        for(int stop=1;stop<=4;stop++) {
            final int n=stop;
            var tx=new HeroicGiftTransaction(this::connect);
            assertEquals(Outcome.ROLLED_BACK,tx.execute(key(1,1,101),UUID.randomUUID().toString(),c->{
                int i=0;
                for(String column:List.of("box_count","item_count","money","quest_done")) {
                    update(c,"UPDATE heroic_gift_it_rewards SET "+column+"="+column+"+1 WHERE char_id=101");
                    if(++i==n)throw new SQLException("Injected");
                }
            }));assertEmpty();
        }
    }
    @Test public void afterCommitDisconnectReconcilesAndCannotDuplicate() throws Exception {
        var tx=new HeroicGiftTransaction(this::connect,p->{if(p.equals("after-commit"))throw new SQLException("Lost response");});
        String attempt=UUID.randomUUID().toString();
        assertEquals(Outcome.COMMITTED,tx.execute(key(1,1,101),attempt,this::bundle));
        assertEquals(Outcome.ALREADY_CLAIMED,tx.execute(key(1,1,102),UUID.randomUUID().toString(),this::bundle));
        assertEquals(1,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
        assertEquals(500,scalar("SELECT item_count FROM heroic_gift_it_rewards WHERE char_id=101"));
    }
    @Test public void concurrentCharactersCanClaimOnlyOnce() throws Exception {
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            List<Future<Outcome>> outcomes=new ArrayList<>();
            for(int character:List.of(101,102))outcomes.add(pool.submit(()->{start.await();return new HeroicGiftTransaction(this::connect).execute(key(1,1,character),UUID.randomUUID().toString(),this::bundle);}));
            start.countDown();Set<Outcome> results=new HashSet<>();for(var f:outcomes)results.add(f.get(10,TimeUnit.SECONDS));
            assertEquals(Set.of(Outcome.COMMITTED,Outcome.ALREADY_CLAIMED),results);
            assertEquals(500,scalar("SELECT item_count FROM heroic_gift_it_rewards WHERE char_id=101"));
        } finally {pool.shutdownNow();}
    }
    @Test public void stagesAndAcquisitionsAreSeparateAndDeletionCannotResetClaims() throws Exception {
        var tx=new HeroicGiftTransaction(this::connect);
        assertEquals(Outcome.OUT_OF_ORDER,tx.execute(new Key(1,1,2,false,101,2434259),UUID.randomUUID().toString(),this::bundle));
        assertEquals(Outcome.COMMITTED,tx.execute(key(1,1,101),UUID.randomUUID().toString(),c->{}));
        try(var c=connect()){update(c,"DELETE FROM heroic_gift_it_rewards WHERE char_id=101");}
        assertEquals(Outcome.ALREADY_CLAIMED,new HeroicGiftTransaction(this::connect).execute(key(1,1,103),UUID.randomUUID().toString(),c->fail("Recreated character repeated acquisition")));
        assertEquals(Outcome.COMMITTED,tx.execute(new Key(1,1,1,false,103,2434258),UUID.randomUUID().toString(),c->{}));
        assertEquals(Outcome.COMMITTED,tx.execute(key(1,2,104),UUID.randomUUID().toString(),c->{}));
        assertEquals(Outcome.COMMITTED,tx.execute(key(2,1,105),UUID.randomUUID().toString(),c->{}));
        assertEquals(4,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
    }
    @Test public void capacityAndMesoRejectionsAllowRetry() throws Exception {
        var tx=new HeroicGiftTransaction(this::connect);
        for(var reason:List.of(HeroicGiftClaims.ClaimResult.NO_SPACE,HeroicGiftClaims.ClaimResult.MESO_CAP)) {
            try {tx.execute(key(1,1,101),UUID.randomUUID().toString(),c->{throw new Rejected(reason);});fail();}
            catch(Rejected e){assertEquals(reason,e.reason);}assertEmpty();
        }
        assertEquals(Outcome.COMMITTED,tx.execute(key(1,1,101),UUID.randomUUID().toString(),this::bundle));
    }
    @Test public void unavailableReconciliationReturnsUnknownRatherThanRetryingMutation() throws Exception {
        var count=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new HeroicGiftTransaction(()->{if(count.incrementAndGet()>1)throw new SQLException("offline");return connect();},p->{if(p.equals("after-commit"))throw new SQLException("lost response");});
        assertEquals(Outcome.UNKNOWN,tx.execute(key(1,1,101),UUID.randomUUID().toString(),this::bundle));
        assertEquals(1,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
    }

    private Char player() throws Exception {
        try(var c=connect();var s=c.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS=0");
            s.executeUpdate("DELETE FROM items WHERE inventoryid IN(90101,90102)");
            s.executeUpdate("DELETE FROM quests WHERE questmanager_id=90101");
            s.executeUpdate("REPLACE INTO inventories(id,type,slots) VALUES(90101,2,24),(90102,5,24)");
            s.executeUpdate("REPLACE INTO questmanagers(id) VALUES(90101)");
            s.executeUpdate("REPLACE INTO characterstats(id,money,level) VALUES(90101,10,30)");
            s.executeUpdate("REPLACE INTO avatardata(id,characterstat) VALUES(90101,90101)");
            s.executeUpdate("REPLACE INTO accounts(id,userid,worldid) VALUES(90101,90001,1)");
            s.executeUpdate("REPLACE INTO characters(id,userid,accid,avatardata,consumeinventory,cashinventory,questmanager) VALUES(90101,90001,90101,90101,90101,90102,90101)");
            s.execute("SET FOREIGN_KEY_CHECKS=1");
        }
        var chr=WorldTestUtil.player(WorldType.Reboot);
        chr.setId(90101);chr.setUserId(90001);chr.getAccount().setId(90101);
        chr.getAvatarData().getCharacterStat().setId(90101);chr.getAvatarData().getCharacterStat().setLevel(30);chr.getAvatarData().getCharacterStat().setMoney(10);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME,24));
        chr.setCashInventory(new Inventory(InvType.CASH,24));
        chr.getConsumeInventory().setId(90101);chr.getCashInventory().setId(90102);
        chr.getConsumeInventory().setSlots(24);chr.getCashInventory().setSlots(24);
        chr.setQuestManager(new QuestManager(chr){@Override public boolean canStartQuestQuietly(int id){return true;}});
        chr.getQuestManager().setId(90101);
        Item.setIdAssigner(new net.swordie.ms.connection.db.IdAssigner<>(Item.class));
        return chr;
    }
    private void withRealPool(CheckedTest body) throws Exception {
        var field=net.swordie.orm.connection.HikariCPDataSource.class.getDeclaredField("ds");field.setAccessible(true);Object previous=field.get(null);
        var cfg=new com.zaxxer.hikari.HikariConfig();cfg.setJdbcUrl(url);cfg.setUsername(credentials.getProperty("user"));cfg.setPassword(credentials.getProperty("password"));
        cfg.addDataSourceProperty("allowPublicKeyRetrieval","true");cfg.addDataSourceProperty("useSSL","false");cfg.setAutoCommit(false);cfg.setMaximumPoolSize(4);
        try(var pool=new com.zaxxer.hikari.HikariDataSource(cfg)){field.set(null,pool);body.run();}finally{field.set(null,previous);}
    }
    private interface CheckedTest {void run() throws Exception;}
    private byte[] requestedEvents(Char chr) {
        var packets = new ArrayList<net.swordie.ms.connection.OutPacket>();
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(net.swordie.ms.connection.Packet packet) { packets.add((net.swordie.ms.connection.OutPacket)packet); }
        };
        client.setChr(chr);
        UserHandler.handleEventListRequest(client, null);
        assertEquals(1, packets.size());
        byte[] data = packets.getFirst().getData();
        assertEquals(383, java.nio.ByteBuffer.wrap(data).order(java.nio.ByteOrder.LITTLE_ENDIAN).getShort());
        return data;
    }
    private int eventCount(Char chr) {
        return java.nio.ByteBuffer.wrap(requestedEvents(chr)).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(2);
    }
    /** GMS v272's Event List groups (resources/data/event-list-groups-272.tsv), the Heroic Gift Box's among them. */
    private static final int GMS_EVENT_GROUPS=21;
    private static int occurrences(byte[] data,String text) {
        byte[] needle=text.getBytes(StandardCharsets.US_ASCII);int count=0;
        outer:for(int i=0;i+needle.length<=data.length;i++){for(int j=0;j<needle.length;j++)if(data[i+j]!=needle[j])continue outer;count++;}
        return count;
    }
    // Since bf44aab26 UserHandler.handleEventListRequest writes EventListPacket.list(season, active events) without the
    // character: the gift box is GMS's own entry 36 (event-list-272.tsv: worlds 45, 46 and 70, shown while quest 501044
    // is not started), which the client filters. So the list is the same for every character; the world, quest, level
    // and account checks are the acquisition's (below).
    @Test public void theEventListIsGmsListForEveryCharacterAndOnlyReads() throws Exception {
        withRealPool(()->{
            var chr=player();
            byte[] list=requestedEvents(chr);
            assertEquals(GMS_EVENT_GROUPS+EventListData.getActiveEvents().size(),eventCount(chr));
            assertEquals("the gift box shows once",1,occurrences(list,"Heroic Gift Box Giveaway!"));
            for(int action=0;action<=8;action++) {
                try(var c=connect()) { update(c,"INSERT INTO heroic_gift_progress VALUES(90001,1,?) ON DUPLICATE KEY UPDATE next_action=?",action,action); }
                assertArrayEquals("action "+action,list,requestedEvents(chr));
            }
            chr.getAvatarData().getCharacterStat().setLevel(1);
            assertArrayEquals(list,requestedEvents(chr));
            chr.setQuestManager(new QuestManager(chr){@Override public boolean canStartQuestQuietly(int id){return false;}});
            assertArrayEquals(list,requestedEvents(chr));
            var normal=WorldTestUtil.player(WorldType.Normal);normal.setUserId(90001);normal.getAvatarData().getCharacterStat().setLevel(200);
            assertArrayEquals(list,requestedEvents(normal));
            assertEquals(1,scalar("SELECT COUNT(*) FROM heroic_gift_progress"));
            assertEquals(0,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
        });
    }
    @Test public void giftAcquisitionRefusesANormalWorldAQuestItCannotStartAndALowLevel() throws Exception {
        withRealPool(()->{
            var normal=WorldTestUtil.player(WorldType.Normal);normal.setUserId(90001);normal.getAvatarData().getCharacterStat().setLevel(200);
            assertEquals(HeroicGiftClaims.ClaimResult.INELIGIBLE,HeroicGiftClaims.acquire(normal));
            var chr=player();var quests=chr.getQuestManager();
            chr.setQuestManager(new QuestManager(chr){@Override public boolean canStartQuestQuietly(int id){return false;}});
            assertEquals(HeroicGiftClaims.ClaimResult.INELIGIBLE,HeroicGiftClaims.acquire(chr));
            chr.setQuestManager(quests);
            chr.getAvatarData().getCharacterStat().setLevel(HeroicGiftRewards.stages().getFirst().minimumLevel()-1);
            assertEquals(HeroicGiftClaims.ClaimResult.INELIGIBLE,HeroicGiftClaims.acquire(chr));
            assertEquals(0,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
        });
    }
    /** Another character of the login, in the same world's account, that collected and used the first stages. */
    private static final int EARLIER_CLAIMER=90103;
    private void claimedByAnother(int stages) throws Exception {
        try(var c=connect();var s=c.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS=0");
            s.executeUpdate("REPLACE INTO characterstats(id,level,name) VALUES("+EARLIER_CLAIMER+",155,'Arixal')");
            s.executeUpdate("REPLACE INTO avatardata(id,characterstat) VALUES("+EARLIER_CLAIMER+","+EARLIER_CLAIMER+")");
            s.executeUpdate("REPLACE INTO characters(id,userid,accid,avatardata) VALUES("+EARLIER_CLAIMER+",90001,90101,"+EARLIER_CLAIMER+")");
            s.execute("SET FOREIGN_KEY_CHECKS=1");
            update(c,"INSERT INTO heroic_gift_progress VALUES(90001,1,?)",stages*2);
            for(var stage:HeroicGiftRewards.stages().subList(0,stages))for(boolean acquisition:List.of(true,false))
                update(c,"INSERT INTO heroic_gift_claims(user_id,world_id,stage,acquisition,recipient_character_id,box_id,attempt_id) VALUES(90001,1,?,?,?,?,?)",
                        stage.number(),acquisition,EARLIER_CLAIMER,stage.boxId(),UUID.randomUUID().toString());
        }
    }
    @Test public void aLaterCharacterIsToldWhoClaimedTheEarlierBoxesAndWhichLevelOpensTheNext() throws Exception {
        withRealPool(()->{
            var chr=player();
            claimedByAnother(3);
            int next=HeroicGiftRewards.stages().get(3).minimumLevel();
            var result=HeroicGiftClaims.acquire(chr);
            assertEquals(HeroicGiftClaims.ClaimResult.INELIGIBLE,result);
            assertEquals("This world's earlier Heroic boxes were claimed by Arixal. The next box opens at Lv. "+next+".",
                    HeroicGiftClaims.acquireMessage(chr,result));
            assertEquals(6,scalar("SELECT COUNT(*) FROM heroic_gift_claims"));
        });
    }
    @Test public void aCharacterThatCantTakeTheAccountsNextBoxIsNotOfferedTheEventAtLogin() throws Exception {
        withRealPool(()->{
            var chr=player();
            claimedByAnother(3);
            HeroicGiftClaims.prepareOffer(chr);
            assertEquals(QuestStatus.Completed,
                    chr.getQuestManager().getQuestById(HeroicGiftRewards.acquisitionQuestId()).getStatus());
            chr.getAvatarData().getCharacterStat().setLevel(HeroicGiftRewards.stages().get(3).minimumLevel());
            HeroicGiftClaims.onLevelUp(chr,HeroicGiftRewards.stages().get(3).minimumLevel()-1,chr.getLevel());
            assertNull(chr.getQuestManager().getQuestById(HeroicGiftRewards.acquisitionQuestId()));
        });
    }
    @Test public void anotherAccountsOrWorldsGiftsLeaveThisAccountsFirstStageOpen() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();
            try(var c=connect()) { update(c,"INSERT INTO heroic_gift_progress VALUES(90002,1,8),(90001,2,8)"); }
            assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
            assertEquals(1,scalar("SELECT COUNT(*) FROM items WHERE inventoryid=90101 AND itemid=2434258"));
        });
    }
    @Test public void giftMilestonesRefreshAnAlreadyOpenedEventListIncludingBurningSkips() throws Exception {
        withRealPool(()->{
            var chr=player();
            var packets=new ArrayList<net.swordie.ms.connection.Packet>();
            var client=new Client(null,new byte[4],new byte[4]) {
                @Override public void write(net.swordie.ms.connection.Packet packet) { packets.add(packet); }
            };
            client.setChr(chr);chr.setClient(client);
            for(int[] levels:new int[][]{{29,30},{98,101},{149,150},{199,200}}) {
                packets.clear();HeroicGiftClaims.onLevelUp(chr,levels[0],levels[1]);
                assertEquals(1,packets.size());assertEquals(2,packets.getFirst().getData().length);
                assertEquals(385,java.nio.ByteBuffer.wrap(packets.getFirst().getData()).order(java.nio.ByteOrder.LITTLE_ENDIAN).getShort());
            }
            packets.clear();HeroicGiftClaims.onLevelUp(chr,30,31);assertTrue(packets.isEmpty());
        });
    }
    @Test public void productionAcquisitionAndRedemptionPersistActualItemsAndMoney() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();var stage=HeroicGiftRewards.stages().getFirst();
            assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
            assertEquals(1,scalar("SELECT COUNT(*) FROM items WHERE inventoryid=90101 AND itemid=2434258"));
            assertEquals(HeroicGiftClaims.ClaimResult.INELIGIBLE,HeroicGiftClaims.acquire(chr));
            assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.claim(chr,stage.boxId()));
            assertEquals(50_000_010L,chr.getMoney());
            assertEquals(chr.getMoney(),scalar("SELECT money FROM characterstats WHERE id=90101"));
            assertEquals(500,scalar("SELECT quantity FROM items WHERE inventoryid=90101 AND itemid=2000019"));
            assertEquals(1,scalar("SELECT COUNT(*) FROM items WHERE inventoryid=90102 AND itemid=5040015"));
            assertEquals(0,scalar("SELECT COUNT(*) FROM items WHERE inventoryid=90101 AND itemid BETWEEN 2434258 AND 2434261"));
            assertEquals(HeroicGiftClaims.ClaimResult.ALREADY_CLAIMED,HeroicGiftClaims.claim(chr,stage.boxId()));
            assertEquals(2,scalar("SELECT COUNT(*) FROM heroic_gift_claims WHERE user_id=90001"));
        });
    }
    @Test public void productionRollbackDoesNotPublishMemoryAndCapacityCanBeRetried() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();var stage=HeroicGiftRewards.stages().getFirst();
            assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
            CharacterMutation.LOCK.lock();
            try {
                var tx=new HeroicGiftTransaction(this::connect,p->{if(p.equals("rewards-written"))throw new SQLException("Injected after actual reward rows");});
                assertEquals(HeroicGiftClaims.ClaimResult.RETRY,HeroicGiftClaims.run(chr,stage,false,tx));
                assertEquals(10,chr.getMoney());assertNotNull(chr.getConsumeInventory().getItemByItemID(stage.boxId()));
                assertEquals(10,scalar("SELECT money FROM characterstats WHERE id=90101"));
                assertEquals(0,scalar("SELECT COUNT(*) FROM items WHERE inventoryid=90102"));
                chr.getCashInventory().setSlots(0);
                assertEquals(HeroicGiftClaims.ClaimResult.NO_SPACE,HeroicGiftClaims.claim(chr,stage.boxId()));
                chr.getCashInventory().setSlots(24);
                chr.getAvatarData().getCharacterStat().setMoney(GameConstants.MAX_MONEY);
                assertEquals(HeroicGiftClaims.ClaimResult.MESO_CAP,HeroicGiftClaims.claim(chr,stage.boxId()));
                chr.getAvatarData().getCharacterStat().setMoney(10);
                assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.claim(chr,stage.boxId()));
            } finally {CharacterMutation.LOCK.unlock();}
        });
    }
    @Test public void acquisitionPreservesBothAutoBuffSlotsOfAnExistingDirtyPet() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();var pet=new PetItem();
            pet.setItemId(5000000);pet.setName("GiftTestPet");pet.setType(Item.Type.PET);
            pet.setInvType(InvType.CASH);pet.setCash(true);pet.setQuantity(1);
            pet.setDateDead(FileTime.MAX_TIME());pet.setAutoBuffSkill(1001003);pet.setAutoBuffSkill2(2001002);
            chr.getCashInventory().addItem(pet);
            assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
            assertEquals(1001003,scalar("SELECT autobuffskill FROM items WHERE id="+pet.getId()));
            assertEquals(2001002,scalar("SELECT autobuffskill2 FROM items WHERE id="+pet.getId()));
            assertEquals(2001002,pet.getAutoBuffSkill2());
        });
    }

    @Test public void rewardNoticesPassTheQaFilterOnlyForCommittedGrants() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();var stage=HeroicGiftRewards.stages().getFirst();
            // A pre-existing stack must not inflate the reported reward quantity.
            var elixir=ItemData.getItemDeepCopy(2000019);
            elixir.setQuantity(50);chr.getConsumeInventory().addItem(elixir);
            try(var capture=new GiftFeedbackCapture(chr)) {
                assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
                assertEquals(List.of("item:2434258:1"),capture.pickups());
                CharacterMutation.LOCK.lock();
                try {
                    var tx=new HeroicGiftTransaction(this::connect,p->{if(p.equals("rewards-written"))throw new SQLException("Injected before feedback commit");});
                    assertEquals(HeroicGiftClaims.ClaimResult.RETRY,HeroicGiftClaims.run(chr,stage,false,tx));
                    assertTrue("Rollback must not announce rewards",capture.pickups().isEmpty());
                } finally {CharacterMutation.LOCK.unlock();}
                chr.getCashInventory().setSlots(0);
                assertEquals(HeroicGiftClaims.ClaimResult.NO_SPACE,HeroicGiftClaims.claim(chr,stage.boxId()));
                assertTrue(capture.pickups().isEmpty());chr.getCashInventory().setSlots(24);
                assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.claim(chr,stage.boxId()));
                var notices=capture.pickups();assertEquals(3,notices.size());
                assertEquals(Set.of("mesos:50000000","item:5040015:1","item:2000019:500"),new HashSet<>(notices));
                assertEquals(550,chr.getConsumeInventory().getQuantity(2000019));
                assertEquals(HeroicGiftClaims.ClaimResult.ALREADY_CLAIMED,HeroicGiftClaims.claim(chr,stage.boxId()));
                assertTrue("Replay must not announce another grant",capture.pickups().isEmpty());
            }
        });
    }

    @Test public void stageTwoGrantWritesNamedChatReceiptsWithoutAnnouncingRollbacksOrReplays() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        var names=StringData.getItemStrings();
        Map<Integer,String> expectedNames=Map.of(2434259,"Heroic Gift Box <Stage 2>",2350000,"Character Slot Expansion Coupon",
                2000019,"Power Elixir",2049702,"Epic Potential Scroll 100%");
        Map<Integer,String> previous=new HashMap<>();expectedNames.keySet().forEach(id->previous.put(id,names.get(id)));
        names.putAll(expectedNames);
        try {
            withRealPool(()->{
                var chr=player();
                assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
                assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.claim(chr,2434258));
                chr.getAvatarData().getCharacterStat().setLevel(100);
                try(var capture=new GiftFeedbackCapture(chr)) {
                    assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.acquire(chr));
                    assertEquals(List.of("You've gained items: Heroic Gift Box <Stage 2>. (1)"),capture.chats());
                    CharacterMutation.LOCK.lock();
                    try {
                        var tx=new HeroicGiftTransaction(this::connect,p->{if(p.equals("before-commit"))throw new SQLException("No success chat before commit");});
                        assertEquals(HeroicGiftClaims.ClaimResult.RETRY,HeroicGiftClaims.run(chr,HeroicGiftRewards.forBox(2434259),false,tx));
                        assertTrue(capture.chats().isEmpty());
                    } finally {CharacterMutation.LOCK.unlock();}
                    assertEquals(HeroicGiftClaims.ClaimResult.GRANTED,HeroicGiftClaims.claim(chr,2434259));
                    var messages=capture.chats();assertEquals(4,messages.size());
                    assertEquals(Set.of("You've gained mesos: 50,000,000.",
                            "You've gained items: Character Slot Expansion Coupon. (1)",
                            "You've gained items: Power Elixir. (500)",
                            "You've gained items: Epic Potential Scroll 100%. (3)"),new HashSet<>(messages));
                    assertEquals(1000,chr.getConsumeInventory().getQuantity(2000019));
                    assertEquals(HeroicGiftClaims.ClaimResult.ALREADY_CLAIMED,HeroicGiftClaims.claim(chr,2434259));
                    assertTrue(capture.chats().isEmpty());
                }
            });
        } finally {
            previous.forEach((id,name)->{if(name==null)names.remove(id);else names.put(id,name);});
        }
    }

    @Test public void eventQuestRunsMailboxReceiptAndAcknowledgementThroughTheRealScript() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        withRealPool(()->{
            var chr=player();
            try(var capture=new GiftFeedbackCapture(chr)) {
                for(int type:new int[]{4,1}) {
                    var request=java.nio.ByteBuffer.allocate(9).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                    request.put((byte)type).putInt(501044).putInt(9010000);
                    QuestHandler.handleUserQuestRequest(chr.getClient(),new InPacket(request.array()));
                    var dialog=capture.awaitDialog();
                    dialog.decodeInt();assertEquals(4,dialog.decodeByte());assertEquals(9010000,dialog.decodeInt());
                    assertEquals(0,dialog.decodeByte());assertEquals(0,dialog.decodeByte());
                    dialog.decodeShort();dialog.decodeByte();dialog.decodeInt();
                    String text=dialog.decodeString();
                    assertEquals("Only the committed acquisition gets a success receipt",type==4,text.contains("Your Heroic Gift Box"));
                    assertEquals(1,scalar("SELECT COUNT(*) FROM heroic_gift_claims WHERE user_id=90001"));
                    var answer=java.nio.ByteBuffer.allocate(12).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                    answer.putInt(0).put((byte)0).putInt(0).putShort((short)0).put((byte)1);
                    ScriptHandler.handleUserScriptMessageAnswer(chr.getClient(),new InPacket(answer.array()));
                    long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
                    while(chr.getScriptManager().isActive(ScriptType.Quest) && System.nanoTime()<deadline)Thread.sleep(10);
                    assertFalse("OK must close the mailbox script",chr.getScriptManager().isActive(ScriptType.Quest));
                }
            } finally {chr.getScriptManager().stop(ScriptType.Quest);}
        });
    }

    private static final class GiftFeedbackCapture implements AutoCloseable {
        final BlockingQueue<net.swordie.ms.connection.OutPacket> packets=new LinkedBlockingQueue<>();
        final io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel(new io.netty.channel.ChannelOutboundHandlerAdapter(){
            @Override public void write(io.netty.channel.ChannelHandlerContext context,Object message,io.netty.channel.ChannelPromise promise) {
                packets.add((net.swordie.ms.connection.OutPacket)message);promise.setSuccess();
            }
        });
        GiftFeedbackCapture(Char chr) {
            var client=new Client(channel,new byte[4],new byte[4]);
            client.setChr(chr);chr.setClient(client);client.setFieldTestGate(true);
        }
        List<String> pickups() {
            List<String> result=new ArrayList<>();net.swordie.ms.connection.OutPacket packet;
            while((packet=packets.poll())!=null) {
                var in=new InPacket(packet.getData());
                if(in.decodeShort()!=OutHeader.MESSAGE.getValue() || in.decodeByte()!=0)continue;
                in.decodeInt();in.decodeByte();int type=in.decodeByte();
                if(type==0)result.add("item:"+in.decodeInt()+":"+in.decodeInt());
                else if(type==1){in.decodeByte();result.add("mesos:"+in.decodeInt());}
            }
            return result;
        }
        List<String> chats() {
            List<String> result=new ArrayList<>();net.swordie.ms.connection.OutPacket packet;
            while((packet=packets.poll())!=null) {
                var in=new InPacket(packet.getData());
                if(in.decodeShort()!=OutHeader.CHAT_MSG.getValue())continue;
                assertEquals(ChatType.GameDesc.getVal(),in.decodeShort());
                result.add(in.decodeString());assertEquals(0,in.getUnreadAmount());
            }
            return result;
        }
        net.swordie.ms.connection.InPacket awaitDialog() throws Exception {
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            while(System.nanoTime()<deadline) {
                var packet=packets.poll(100,TimeUnit.MILLISECONDS);if(packet==null)continue;
                var in=new InPacket(packet.getData());
                if(in.decodeShort()==OutHeader.SCRIPT_MESSAGE.getValue())return in;
            }
            throw new AssertionError("Event click must deliver a Maple Mailbox receipt through the QA filter");
        }
        public void close(){channel.finishAndReleaseAll();}
    }
}
