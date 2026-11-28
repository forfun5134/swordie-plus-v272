package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Step gifts claimed under a run, on the disposable database with v272's item data: one Heroic and one Interactive
 * registry world in one run, characters of one login in both. Every row this test makes uses ids from 2_000_004_000 up.
 */
public class BurningEventClaimsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final WorldId HEROIC = WorldId.Euboot;
    private static final WorldId INTERACTIVE = WorldId.ArcaneKR;
    private static final int FIRST_ID = 2_000_004_000;
    private static final int USER = FIRST_ID;
    private static final int OTHER_USER = FIRST_ID + 1;
    private static final int FIRST_INVENTORY = 2_000_005_000;
    private static final int RANGE = 999;
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int SLOTS = 24;
    private static final int FRAGMENT = 4009548;
    private static final int TRAIT_POTION = 2439429;
    private static final int TITLE_EQUIP = 1143407;
    private static final String LEVEL_200_FRAGMENT = "hyper:200:" + FRAGMENT;
    private static final String LEVEL_200_POTION = "hyper:200:" + TRAIT_POTION;
    private static final String LEVEL_260_TITLE = "hyper:260:" + TITLE_EQUIP;
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant AT = START.plus(Duration.ofHours(6));
    private static final String SCOPES = "burning-event:%";

    private BurningEventService service;
    private int nextId = FIRST_ID + 100;
    private int nextInventory = FIRST_INVENTORY;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.dats();
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        BurningEventData profile = BurningEventTestProfile.writeWithItem(folder.getRoot().toPath());
        clear();
        for (WorldId world : List.of(HEROIC, INTERACTIVE)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', '"
                    + (world == HEROIC ? "heroic" : "interactive") + "', 1, TRUE)");
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, true));
        }
        service = new BurningEventService(profile);
        service.schedule(new RunDraft("Burning", Set.of(HEROIC.getVal(), INTERACTIVE.getVal()),
                Set.of(Track.HYPER_MAX, Track.BEYOND), START, END, END, END, BurningEventData.PROFILE_ID), NOW,
                "admin");
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clear();
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + HEROIC.getVal() + ", "
                + INTERACTIVE.getVal() + ")");
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, FIRST_ID + RANGE, FIRST_INVENTORY, FIRST_INVENTORY + RANGE);
    }

    private static final List<InvType> INVENTORIES = List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME,
            InvType.ETC, InvType.INSTALL);
    private static final Map<InvType, String> COLUMNS = Map.of(InvType.EQUIPPED, "equippedinventory", InvType.EQUIP,
            "equipinventory", InvType.CONSUME, "consumeinventory", InvType.ETC, "etcinventory", InvType.INSTALL,
            "installinventory");

    /** A stored character of the login in that world, with empty stored inventories, and the server's object for it. */
    private Char character(int user, WorldId world) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + ",250," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + user + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata) VALUES(" + id + "," + user + "," + id + "," + id
                        + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        int first = nextInventory;
        nextInventory += INVENTORIES.size();
        for (int i = 0; i < INVENTORIES.size(); i++) {
            db.sql("REPLACE INTO inventories(id,type,slots) VALUES(" + (first + i) + "," + INVENTORIES.get(i).ordinal()
                    + "," + SLOTS + ")", "UPDATE characters SET " + COLUMNS.get(INVENTORIES.get(i)) + "=" + (first + i)
                    + " WHERE id=" + id);
        }
        WorldType type = world == HEROIC ? WorldType.Reboot : WorldType.Normal;
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, type));
        chr.setId(id);
        chr.setUserId(user);
        chr.setAccount(new Account(id, world.getVal()));
        chr.getAvatarData().getCharacterStat().setId(id);
        chr.getAvatarData().getCharacterStat().setLevel(250);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        chr.getAvatarData().getCharacterStat().setName("Gift" + id);
        for (int i = 0; i < INVENTORIES.size(); i++) {
            Inventory inv = chr.getInventoryByType(INVENTORIES.get(i));
            inv.setId(first + i);
            inv.setSlots(SLOTS);
        }
        return chr;
    }

    private static Connection open() throws SQLException {
        return HikariCPDataSource.getConnection();
    }

    private EventContext context(Char chr) {
        return service.context(chr, Track.HYPER_MAX, AT).orElseThrow();
    }

    private static BurningEventClaims claims() {
        return new BurningEventClaims(BurningEventClaimsIntegrationTest::open, BurningEventClaims.NO_FAULTS, () -> AT);
    }

    private static Item gift(int itemId, int quantity) {
        Item item = ItemData.getItemDeepCopy(itemId);
        item.setQuantity(quantity);
        return item;
    }

    private ActionResult claim(Char chr, String key, Item... items) {
        return claims().apply(chr, context(chr), List.of(key), List.of(items));
    }

    private long claimRows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE);
    }

    private long receipts() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES
                + "' AND operation_key LIKE 'gift:%'");
    }

    /** @return the stored rows of the character's inventory, as itemId and quantity, by slot */
    private List<List<Object>> stored(Char chr, InvType type) throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT itemId, quantity FROM items WHERE inventoryid = "
                    + chr.getInventoryByType(type).getId() + " ORDER BY bagIndex");
        }
    }

    @Test
    public void stepClaimedOncePerRun() throws Exception {
        Char chr = character(USER, HEROIC);
        assertEquals(ActionResult.APPLIED, claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(ActionResult.ALREADY_APPLIED, claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(1, claimRows());
        assertEquals(1, stored(chr, InvType.ETC).size());
        assertEquals(20, chr.getInventoryByType(InvType.ETC).getItems().get(0).getQuantity());
        assertEquals(Set.of(LEVEL_200_FRAGMENT), BurningEventClaims.claimedGifts(context(chr)).orElseThrow());
    }

    @Test
    public void aLoginsOtherWorldSharesTheRunsClaimsAndAnotherLoginDoesNot() throws Exception {
        Char heroic = character(USER, HEROIC);
        Char interactive = character(USER, INTERACTIVE);
        Char stranger = character(OTHER_USER, HEROIC);
        assertEquals(ActionResult.APPLIED, claim(heroic, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(ActionResult.ALREADY_APPLIED, claim(interactive, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(ActionResult.APPLIED, claim(stranger, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(2, claimRows());
        assertTrue(stored(interactive, InvType.ETC).isEmpty());
    }

    @Test
    public void twoSimultaneousClaimsGiveOne() throws Exception {
        Char first = character(USER, HEROIC);
        Char second = character(USER, INTERACTIVE);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<ActionResult>> results = new ArrayList<>();
            for (Char chr : List.of(first, second)) {
                results.add(pool.submit(() -> {
                    go.await();
                    return claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20));
                }));
            }
            go.countDown();
            List<ActionResult> got = new ArrayList<>();
            for (Future<ActionResult> f : results) {
                got.add(f.get(60, TimeUnit.SECONDS));
            }
            assertTrue(got.toString(), got.contains(ActionResult.APPLIED) && got.contains(ActionResult.ALREADY_APPLIED));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, claimRows());
        assertEquals(1, stored(first, InvType.ETC).size() + stored(second, InvType.ETC).size());
        assertEquals(1, receipts());
    }

    @Test
    public void fullInventoryRecordsNothing() throws Exception {
        Char chr = character(USER, HEROIC);
        chr.getInventoryByType(InvType.ETC).setSlots(0);
        assertEquals(ActionResult.FULL_INVENTORY, claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(0, claimRows());
        assertEquals(0, receipts());
        assertTrue(stored(chr, InvType.ETC).isEmpty());
        chr.getInventoryByType(InvType.ETC).setSlots(SLOTS);
        assertEquals("a refused claim can be made again", ActionResult.APPLIED,
                claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
        assertEquals(1, claimRows());
    }

    @Test
    public void allReceiveIsOneClaimForEveryOpenStep() throws Exception {
        Char chr = character(USER, HEROIC);
        List<String> keys = List.of(LEVEL_200_FRAGMENT, LEVEL_200_POTION, LEVEL_260_TITLE);
        List<Item> items = List.of(gift(FRAGMENT, 20), gift(TRAIT_POTION, 1), gift(TITLE_EQUIP, 1));
        chr.getInventoryByType(InvType.EQUIP).setSlots(0);
        assertEquals("room is checked for the whole set", ActionResult.FULL_INVENTORY,
                claims().apply(chr, context(chr), keys, items));
        assertEquals(0, claimRows());
        assertTrue(stored(chr, InvType.ETC).isEmpty());
        chr.getInventoryByType(InvType.EQUIP).setSlots(SLOTS);
        assertEquals(ActionResult.APPLIED, claims().apply(chr, context(chr), keys, items));
        assertEquals(3, claimRows());
        assertEquals(1, receipts());
        assertEquals(1, stored(chr, InvType.ETC).size());
        assertEquals(1, stored(chr, InvType.CONSUME).size());
        assertEquals(1, stored(chr, InvType.EQUIP).size());
        assertEquals(Set.copyOf(keys), BurningEventClaims.claimedGifts(context(chr)).orElseThrow());
        assertEquals(ActionResult.ALREADY_APPLIED, claim(chr, LEVEL_260_TITLE, gift(TITLE_EQUIP, 1)));
        assertEquals(1, stored(chr, InvType.EQUIP).size());
    }

    @Test
    public void aFailureBeforeTheCommitWritesNothing() throws Exception {
        Char chr = character(USER, HEROIC);
        BurningEventClaims faulty = new BurningEventClaims(BurningEventClaimsIntegrationTest::open, point -> {
            if (BurningEventClaims.FAULT_WRITTEN.equals(point)) {
                throw new SQLException("the write failed");
            }
        }, () -> AT);
        assertEquals(ActionResult.RETRY, faulty.apply(chr, context(chr), List.of(LEVEL_200_FRAGMENT),
                List.of(gift(FRAGMENT, 20))));
        assertEquals(0, claimRows());
        assertTrue(stored(chr, InvType.ETC).isEmpty());
        assertTrue(chr.getInventoryByType(InvType.ETC).getItems().isEmpty());
        assertEquals(ActionResult.APPLIED, claim(chr, LEVEL_200_FRAGMENT, gift(FRAGMENT, 20)));
    }

    @Test
    public void aClaimOutsideTheRunsWorldsOrAClosedRunIsRefused() throws Exception {
        Char chr = character(USER, HEROIC);
        EventContext ctx = context(chr);
        BurningEventClaims late = new BurningEventClaims(BurningEventClaimsIntegrationTest::open,
                BurningEventClaims.NO_FAULTS, () -> END.plus(Duration.ofDays(30)));
        assertEquals(ActionResult.INELIGIBLE, late.apply(chr, ctx, List.of(LEVEL_200_FRAGMENT),
                List.of(gift(FRAGMENT, 20))));
        assertEquals(0, claimRows());
        Char other = character(USER, WorldId.Bera);
        assertEquals(ActionResult.INELIGIBLE, claims().apply(other, ctx, List.of(LEVEL_200_FRAGMENT),
                List.of(gift(FRAGMENT, 20))));
        assertEquals(0, claimRows());
    }
}
