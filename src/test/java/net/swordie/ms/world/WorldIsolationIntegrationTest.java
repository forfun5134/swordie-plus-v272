package net.swordie.ms.world;

import net.swordie.ms.client.alliance.Alliance;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.rankings.RankingResult;
import net.swordie.ms.enums.AuctionState;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.auction.AuctionItem;
import net.swordie.orm.dao.AuctionItemDao;
import net.swordie.orm.dao.RankingResultDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/**
 * Two worlds on one database: each loads only its own listings, guilds and alliances, and records that already cross
 * worlds are counted and left as they are.
 */
public class WorldIsolationIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final String MIGRATION = "V274_Auction_World.sql";
    private static final int FIRST_ID = 93300;
    private static final int LAST_ID = 93399;
    private static final int USER = 93301;
    private static final int ACCOUNT_1 = 93311;
    private static final int ACCOUNT_OTHER = 93312;
    private static final int CHAR_1 = 93321;
    private static final int CHAR_OTHER = 93322;
    private static final int CHAR_OTHER_IN_GUILD_1 = 93323;
    private static final int ACCOUNT_NO_WORLD = 93313;
    private static final int ACCOUNT_KRONOS = 93314;
    private static final int GUILD_NO_WORLD = 93333;
    private static final int GUILD_STOPPED_WORLD = 93334;
    private static final long LISTING_NO_WORLD = 93364;
    private static final long LISTING_KRONOS = 93365;
    private static final String NEW_GUILD = "IsoNewGuild";
    private static final int GUILD_1 = 93331;
    private static final int GUILD_OTHER = 93332;
    private static final int ALLIANCE = 93341;
    private static final long LISTING_1 = 93361;
    private static final long LISTING_OTHER = 93362;
    private static final long SALE_TO_OTHER = 93363;
    private static final int HERO = 112;

    @Before
    public void clear() throws Exception {
        db.migrate(MIGRATION);
        String range = " BETWEEN " + FIRST_ID + " AND " + LAST_ID;
        String newGuild = "(SELECT id FROM guilds WHERE name = '" + NEW_GUILD + "')";
        db.sql("DROP TRIGGER IF EXISTS iso_guild_insert",
                "DROP TABLE IF EXISTS iso_guild_inserts",
                "SET FOREIGN_KEY_CHECKS=0",
                "DELETE FROM guildmembers WHERE guildid IN " + newGuild,
                "DELETE FROM guildskill WHERE guildid IN " + newGuild,
                "DELETE FROM guilds WHERE name = '" + NEW_GUILD + "'",
                "DELETE FROM guildmembers WHERE id" + range,
                "DELETE FROM guilds WHERE id" + range,
                "DELETE FROM alliances WHERE id" + range,
                "DELETE FROM auction_items WHERE id" + range,
                "DELETE FROM characterstats WHERE id" + range,
                "DELETE FROM noncombatstatdaylimit WHERE id" + range,
                "DELETE FROM extendsp WHERE id" + range,
                "DELETE FROM characters WHERE id" + range,
                "DELETE FROM accounts WHERE id" + range,
                "DELETE FROM users WHERE id" + range,
                "SET FOREIGN_KEY_CHECKS=1");
    }

    /** One login with an account and a character in world 1 and in the other world, and a guild in each. */
    private void fixture(int otherWorld) throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO users(id) VALUES(" + USER + ")",
                "INSERT INTO accounts(id,userid,worldid) VALUES(" + ACCOUNT_1 + "," + USER + ",1),("
                        + ACCOUNT_OTHER + "," + USER + "," + otherWorld + ")",
                "INSERT INTO characters(id,userid,accid,avatardata) VALUES(" + CHAR_1 + "," + USER + "," + ACCOUNT_1
                        + "," + CHAR_1 + "),(" + CHAR_OTHER + "," + USER + "," + ACCOUNT_OTHER + "," + CHAR_OTHER
                        + "),(" + CHAR_OTHER_IN_GUILD_1 + "," + USER + "," + ACCOUNT_OTHER + ","
                        + CHAR_OTHER_IN_GUILD_1 + ")",
                "INSERT INTO alliances(id,name,maxmembernum,notice,gradenames) VALUES(" + ALLIANCE
                        + ",'IsoAlliance',3,'','Master,Junior,Veteran,Regular,New')",
                guild(GUILD_1, "IsoGuildOne", CHAR_1, "1"),
                guild(GUILD_OTHER, "IsoGuildOther", CHAR_OTHER, String.valueOf(otherWorld)),
                "INSERT INTO guildmembers(id,charid,guildid,grade,alliancegrade,name,job,level) VALUES"
                        + "(93351," + CHAR_1 + "," + GUILD_1 + ",1,1,'IsoOne',112,200),"
                        + "(93352," + CHAR_OTHER + "," + GUILD_OTHER + ",1,2,'IsoOther',112,200),"
                        + "(93353," + CHAR_OTHER_IN_GUILD_1 + "," + GUILD_1 + ",2,3,'IsoAway',112,200)",
                "SET FOREIGN_KEY_CHECKS=1");
    }

    /** @param world the guilds.worldid value as SQL: a number or NULL */
    private static String guild(int id, String name, int leader, String world) {
        return "INSERT INTO guilds(id,name,leaderid,worldid,maxmembers,notice,points,seasonpoints,allianceid,level,"
                + "`rank`,ggp,appliable,gradenames) VALUES(" + id + ",'" + name + "'," + leader + "," + world
                + ",30,'',0,0," + ALLIANCE + ",0,0,0,1,'Master,Jr. Master,Member,Member,Member')";
    }

    /** Listings written as an older server did, without a world; the migration gives them their account's. */
    private void listings(boolean otherWorldListing) throws Exception {
        String columns = "INSERT INTO auction_items(id,type,accountid,charid,state,charName,directprice,endDate,"
                + "bidworld,regdate,deposit,soldquantity,bidaccountid,buyercollected,itemid) VALUES";
        String open = AuctionState.Init.ordinal() + ",'Iso',1000,DATE_ADD(NOW(), INTERVAL 1 DAY),1,NOW(),2000,0,0,0,"
                + "2000000)";
        db.sql(columns + "(" + LISTING_1 + ",0," + ACCOUNT_1 + "," + CHAR_1 + "," + open,
                columns + "(" + SALE_TO_OTHER + ",0," + ACCOUNT_1 + "," + CHAR_1 + "," + AuctionState.Sold.ordinal()
                        + ",'Iso',1000,DATE_ADD(NOW(), INTERVAL 1 DAY),1,NOW(),0,1," + ACCOUNT_OTHER + ",0,2000000)");
        if (otherWorldListing) {
            db.sql(columns + "(" + LISTING_OTHER + ",0," + ACCOUNT_OTHER + "," + CHAR_OTHER + "," + open);
        }
        db.migrate(MIGRATION);
    }

    private static World world(WorldId id, WorldType type) {
        return new World(id, id.name(), 0, "", type);
    }

    private static Set<Long> ids(Collection<AuctionItem> listings) {
        return listings.stream().map(AuctionItem::getId).filter(id -> id >= FIRST_ID && id <= LAST_ID)
                .collect(Collectors.toSet());
    }

    private static Set<Integer> guildIds(Alliance alliance) {
        assertNotNull("the alliance is loaded in this world", alliance);
        return alliance.getGuilds().stream().map(Guild::getId).collect(Collectors.toSet());
    }

    @Test
    public void listingsStayInTheirWorld() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        listings(true);
        assertEquals("the migration gives each listing its account's world", 1L,
                db.scalar("SELECT worldid FROM auction_items WHERE id = " + LISTING_1));
        assertEquals(WorldId.LunaEU.getVal(), db.scalar("SELECT worldid FROM auction_items WHERE id = "
                + LISTING_OTHER));

        World bera = world(WorldId.Bera, WorldType.Normal);
        World luna = world(WorldId.LunaEU, WorldType.Normal);

        assertEquals(Set.of(LISTING_1, SALE_TO_OTHER), ids(bera.getAuctionHouse()));
        assertEquals(Set.of(LISTING_OTHER), ids(luna.getAuctionHouse()));
        assertNull("a listing id of another world is unknown here", luna.getAuctionById(LISTING_1));
        assertTrue(luna.getAuctionsByAccountID(ACCOUNT_1).isEmpty());
        assertEquals(1, bera.getAuctionById(LISTING_1).getWorldId());
    }

    @Test
    public void aListingIsSavedWithItsWorld() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        AuctionItemDao dao = (AuctionItemDao) SworDaoFactory.getByClass(AuctionItem.class);
        AuctionItem ai = new AuctionItem(false);
        ai.setInit(true);
        ai.setId(LISTING_OTHER);
        ai.setAccountID(ACCOUNT_OTHER);
        ai.setWorldId(WorldId.LunaEU.getVal());
        ai.setCharID(CHAR_OTHER);
        ai.setCharName("Iso");
        ai.setState(AuctionState.Init);
        ai.setDirectPrice(1000);
        ai.setRegDate(FileTime.currentTime());
        ai.setEndDate(FileTime.fromDate(FileTime.currentTime().toLocalDateTime().plusDays(1)));
        dao.saveOrUpdate(ai);

        assertEquals(WorldId.LunaEU.getVal(), db.scalar("SELECT worldid FROM auction_items WHERE id = "
                + LISTING_OTHER));
        assertEquals(Set.of(LISTING_OTHER), ids(dao.listByWorld(WorldId.LunaEU.getVal())));
        assertEquals(Set.of(), ids(dao.listByWorld(WorldId.Bera.getVal())));
    }

    @Test
    public void migrationRunsTwice() throws Exception {
        db.migrate(MIGRATION);
        assertEquals(1L, db.scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() "
                + "AND table_name = 'auction_items' AND column_name = 'worldid'"));
    }

    @Test
    public void guildsAndAlliancesStayInTheirWorld() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        long memberRowsBefore = db.scalar("SELECT COUNT(*) FROM guildmembers");
        World bera = world(WorldId.Bera, WorldType.Normal);
        World luna = world(WorldId.LunaEU, WorldType.Normal);

        assertNotNull(bera.getGuildByID(GUILD_1));
        assertNull(bera.getGuildByID(GUILD_OTHER));
        assertNotNull(luna.getGuildByID(GUILD_OTHER));
        assertNull(luna.getGuildByID(GUILD_1));
        assertNull(luna.getGuildByName("IsoGuildOne"));
        assertEquals("a guild keeps every member row", 2, bera.getGuildByID(GUILD_1).getMembers().size());

        assertEquals(Set.of(GUILD_1), guildIds(bera.getAlliances().get(ALLIANCE)));
        assertEquals(Set.of(GUILD_OTHER), guildIds(luna.getAlliances().get(ALLIANCE)));
        assertSame(bera.getGuildByID(GUILD_1), bera.getAlliances().get(ALLIANCE).getGuildByID(GUILD_1));
        assertSame(bera.getAlliances().get(ALLIANCE), bera.getGuildByID(GUILD_1).getAlliance());
        assertNotSame(bera.getAlliances().get(ALLIANCE), luna.getAlliances().get(ALLIANCE));

        assertEquals(memberRowsBefore, db.scalar("SELECT COUNT(*) FROM guildmembers"));
        assertEquals(1L, db.scalar("SELECT COUNT(*) FROM guildmembers WHERE id = 93353 AND guildid = " + GUILD_1));
    }

    @Test
    public void aCharacterWhoseGuildIsInAnotherWorldPlaysWithoutIt() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        World luna = world(WorldId.LunaEU, WorldType.Normal);
        Char away = WorldTestUtil.player(luna);
        away.setId(CHAR_OTHER_IN_GUILD_1);
        away.setGuildId(GUILD_1);

        assertNull(away.getGuild());
        assertEquals("its guild is kept", GUILD_1, away.getGuildId());
    }

    @Test
    public void aLoginKeepsTheStoredIdOfAGuildInAnotherWorld() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        World luna = world(WorldId.LunaEU, WorldType.Normal);
        Char away = WorldTestUtil.player(luna);
        away.setId(CHAR_OTHER_IN_GUILD_1);
        away.setGuildId(GUILD_1);

        away.initGuild();

        assertNull(away.getGuild());
        assertEquals("the guild id a save writes", GUILD_1, away.getGuildId());
    }

    @Test
    public void anAllianceLeavesOutAGuildOfAnotherWorld() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        World bera = world(WorldId.Bera, WorldType.Normal);
        World luna = world(WorldId.LunaEU, WorldType.Normal);
        Alliance mixed = new Alliance(true);
        mixed.setId(ALLIANCE + 1);
        mixed.getGuilds().add(bera.getGuildByID(GUILD_1));
        mixed.getGuilds().add(luna.getGuildByID(GUILD_OTHER));

        luna.addAlliance(mixed);

        assertEquals(Set.of(GUILD_OTHER), guildIds(mixed));
        assertSame(mixed, luna.getGuildByID(GUILD_OTHER).getAlliance());
        assertNotSame(mixed, bera.getGuildByID(GUILD_1).getAlliance());
    }

    @Test
    public void anAllianceOfAnotherWorldIsNotFoundByIdOrName() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        db.sql("UPDATE guilds SET allianceid = 0 WHERE id = " + GUILD_OTHER);
        World luna = world(WorldId.LunaEU, WorldType.Normal);
        assertNull(luna.getAlliance(ALLIANCE));
        assertNull(luna.getAlliance("IsoAlliance"));
        assertFalse(luna.getAlliances().containsKey(ALLIANCE));
    }

    @Test
    public void crossWorldRecordsAreReportedAndLeft() throws Exception {
        World bera = world(WorldId.Bera, WorldType.Normal);
        World luna = world(WorldId.LunaEU, WorldType.Normal);
        Map<String, Integer> beraBefore = bera.crossWorldRecords();
        Map<String, Integer> lunaBefore = luna.crossWorldRecords();
        fixture(WorldId.LunaEU.getVal());
        listings(false);
        long memberRowsBefore = db.scalar("SELECT COUNT(*) FROM guildmembers");
        long guildRowsBefore = db.scalar("SELECT COUNT(*) FROM guilds WHERE allianceid = " + ALLIANCE);
        Map<String, Integer> beraAfter = bera.crossWorldRecords();
        Map<String, Integer> lunaAfter = luna.crossWorldRecords();

        assertEquals(1, added(beraAfter, beraBefore, World.MEMBERS_IN_ANOTHER_WORLD));
        assertEquals(0, added(lunaAfter, lunaBefore, World.MEMBERS_IN_ANOTHER_WORLD));
        assertEquals(1, added(beraAfter, beraBefore, World.ALLIANCE_GUILDS_IN_ANOTHER_WORLD));
        assertEquals(1, added(lunaAfter, lunaBefore, World.ALLIANCE_GUILDS_IN_ANOTHER_WORLD));
        assertEquals(1, added(beraAfter, beraBefore, World.PURCHASES_FOR_ANOTHER_WORLD));
        assertEquals(0, added(lunaAfter, lunaBefore, World.PURCHASES_FOR_ANOTHER_WORLD));

        assertEquals(memberRowsBefore, db.scalar("SELECT COUNT(*) FROM guildmembers"));
        assertEquals(guildRowsBefore, db.scalar("SELECT COUNT(*) FROM guilds WHERE allianceid = " + ALLIANCE));
        assertEquals(ACCOUNT_OTHER, db.scalar("SELECT bidaccountid FROM auction_items WHERE id = " + SALE_TO_OTHER));
    }

    @Test
    public void interactiveAndHeroicStayApart() throws Exception {
        Map<String, Integer> beraBefore = world(WorldId.Bera, WorldType.Normal).crossWorldRecords();
        fixture(WorldId.Kronos.getVal());
        listings(false);
        World bera = world(WorldId.Bera, WorldType.Normal);
        World kronos = world(WorldId.Kronos, WorldType.Reboot);

        assertEquals(Set.of(), ids(kronos.getAuctionHouse()));
        assertNull(kronos.getGuildByID(GUILD_1));
        assertNotNull(kronos.getGuildByID(GUILD_OTHER));
        assertNull(bera.getGuildByID(GUILD_OTHER));
        assertEquals(Set.of(GUILD_1), guildIds(bera.getAlliances().get(ALLIANCE)));
        assertEquals(Set.of(GUILD_OTHER), guildIds(kronos.getAlliances().get(ALLIANCE)));
        assertEquals(1, added(bera.crossWorldRecords(), beraBefore, World.MEMBERS_IN_ANOTHER_WORLD));
    }

    /** What the fixture added to a count, so rows other tests left in the shared schema don't matter. */
    private static int added(Map<String, Integer> after, Map<String, Integer> before, String kind) {
        return after.get(kind) - before.get(kind);
    }

    @Test
    public void recordsOfNoRunningWorldAreReportedAndLeft() throws Exception {
        List<Integer> running = List.of(WorldId.Bera.getVal(), WorldId.LunaEU.getVal());
        Map<String, Integer> before = World.recordsInNoRunningWorld(running);
        fixture(WorldId.LunaEU.getVal());
        String columns = "INSERT INTO auction_items(id,type,accountid,charid,state,charName,directprice,endDate,"
                + "regdate,deposit,soldquantity,itemid) VALUES";
        String open = AuctionState.Init.ordinal() + ",'Iso',1000,DATE_ADD(NOW(), INTERVAL 1 DAY),NOW(),2000,0,2000000)";
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO accounts(id,userid,worldid) VALUES(" + ACCOUNT_NO_WORLD + "," + USER + ",NULL),("
                        + ACCOUNT_KRONOS + "," + USER + "," + WorldId.Kronos.getVal() + ")",
                columns + "(" + LISTING_NO_WORLD + ",0," + ACCOUNT_NO_WORLD + "," + CHAR_1 + "," + open,
                columns + "(" + LISTING_KRONOS + ",0," + ACCOUNT_KRONOS + "," + CHAR_1 + "," + open,
                guild(GUILD_NO_WORLD, "IsoGuildNoWorld", CHAR_1, "NULL"),
                guild(GUILD_STOPPED_WORLD, "IsoGuildStopped", CHAR_1, String.valueOf(WorldId.Kronos.getVal())),
                "SET FOREIGN_KEY_CHECKS=1");
        db.migrate(MIGRATION);

        Map<String, Integer> after = World.recordsInNoRunningWorld(running);
        assertEquals(2, added(after, before, World.LISTINGS_IN_NO_RUNNING_WORLD));
        assertEquals(2, added(after, before, World.GUILDS_IN_NO_RUNNING_WORLD));
        assertEquals("left as it is", 1L, db.scalar("SELECT COUNT(*) FROM auction_items WHERE id = "
                + LISTING_NO_WORLD + " AND worldid IS NULL"));
        assertEquals(1L, db.scalar("SELECT COUNT(*) FROM guilds WHERE id = " + GUILD_NO_WORLD + " AND worldid IS NULL"));
    }

    @Test
    public void aNewGuildIsSavedWithItsWorldFromTheFirstWrite() throws Exception {
        db.sql("CREATE TABLE iso_guild_inserts (name VARCHAR(255), worldid INT)",
                "CREATE TRIGGER iso_guild_insert AFTER INSERT ON guilds FOR EACH ROW "
                        + "INSERT INTO iso_guild_inserts VALUES (NEW.name, NEW.worldid)");
        try {
            World luna = world(WorldId.LunaEU, WorldType.Normal);
            Char founder = WorldTestUtil.player(luna);
            founder.setId(CHAR_OTHER);
            founder.getAvatarData().getCharacterStat().setName("IsoFounder");

            Guild guild = GuildModule.createGuild(founder, NEW_GUILD);

            assertEquals(WorldId.LunaEU.getVal(), guild.getWorldID());
            String inserts = " FROM iso_guild_inserts WHERE name = '" + NEW_GUILD + "'";
            assertEquals(1L, db.scalar("SELECT COUNT(*)" + inserts));
            assertEquals("the first insert carries the guild's world", WorldId.LunaEU.getVal(),
                    db.scalar("SELECT IFNULL(MIN(worldid), -1)" + inserts));
        } finally {
            db.sql("DROP TRIGGER IF EXISTS iso_guild_insert", "DROP TABLE IF EXISTS iso_guild_inserts");
        }
    }

    @Test
    public void rankingsListOnlyTheirWorldsCharacters() throws Exception {
        fixture(WorldId.LunaEU.getVal());
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO noncombatstatdaylimit(id) VALUES(" + CHAR_1 + "),(" + CHAR_OTHER + ")",
                "INSERT INTO extendsp(id) VALUES(" + CHAR_1 + "),(" + CHAR_OTHER + ")",
                "INSERT INTO characterstats(id,characterid,name,job,level,exp,pop,noncombatstatdaylimit,extendsp) VALUES"
                        + "(" + CHAR_1 + "," + CHAR_1 + ",'IsoRankOne'," + HERO + ",275,0,2000000000," + CHAR_1 + ","
                        + CHAR_1 + "),(" + CHAR_OTHER + "," + CHAR_OTHER + ",'IsoRankOther'," + HERO
                        + ",275,0,2000000000," + CHAR_OTHER + "," + CHAR_OTHER + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        RankingResultDao dao = (RankingResultDao) SworDaoFactory.getByClass(RankingResult.class);

        Set<String> beraFame = names(dao.byFameRankings(WorldId.Bera.getVal(), 100));
        Set<String> lunaFame = names(dao.byFameRankings(WorldId.LunaEU.getVal(), 100));
        assertTrue(beraFame.contains("IsoRankOne"));
        assertFalse(beraFame.contains("IsoRankOther"));
        assertTrue(lunaFame.contains("IsoRankOther"));
        assertFalse(lunaFame.contains("IsoRankOne"));

        Set<String> beraHeroes = names(dao.byClassRankings(HERO, WorldId.Bera.getVal(), 100));
        Set<String> lunaHeroes = names(dao.byClassRankings(HERO, WorldId.LunaEU.getVal(), 100));
        assertTrue(beraHeroes.contains("IsoRankOne"));
        assertFalse(beraHeroes.contains("IsoRankOther"));
        assertTrue(lunaHeroes.contains("IsoRankOther"));
        assertFalse(lunaHeroes.contains("IsoRankOne"));
    }

    private static Set<String> names(Collection<CharacterStat> stats) {
        return stats.stream().map(CharacterStat::getName).collect(Collectors.toSet());
    }
}
