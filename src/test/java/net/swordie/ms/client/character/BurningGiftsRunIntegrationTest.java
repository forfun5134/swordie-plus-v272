package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.events.BurningEventClaims;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.events.RunWorlds;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The Hyper Burning MAX gift window's claims on the disposable database: under an active run a gift is the run's own
 * claim (per login, per run), with no account ledger row; with no run it is the ledger's, with no run claim. Every row
 * this test makes uses ids from 2_000_006_000 up.
 */
public class BurningGiftsRunIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId RUN_WORLD = WorldId.Euboot;
    private static final WorldId OTHER_WORLD = WorldId.ArcaneKR;
    private static final int FIRST_ID = 2_000_006_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int FIRST_INVENTORY = 2_000_007_000;
    private static final int HERO = 112;
    private static final int SLOTS = 24;
    private static final int LEVEL_200_BUTTON = 1;
    private static final int NODESTONE_SLOT = 2;
    private static final int NODESTONE = 2631527;
    private static final String SCOPES = "burning-event:%";
    private static final int POTION = 2000005;
    private static final int POTION_COUNT = 3;
    private static final int NO_SUCH_ITEM = 2_100_000_000;
    private static final int OTHER_COUNT = 9;
    private static final int BEYOND_FIRST = 261;
    private static final int BEYOND_BURN_TYPE = BurningModule.TYPE_BEYOND;
    private static final String ADMIN = "admin";

    private final Map<String, Integer> records = new HashMap<>();
    private AccountLedger oldLedger;
    private Supplier<Instant> realClock;
    private Instant end;
    private int nextId = FIRST_ID + 100;
    private int nextInventory = FIRST_INVENTORY;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.dats();
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        oldLedger = BurningRewards.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + "/" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return records.putIfAbsent(accId + "/" + key, amount) == null;
            }
        });
        realClock = BurningModule.useClock(Instant::now);
        clear();
        for (WorldId world : List.of(RUN_WORLD, OTHER_WORLD)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', 'heroic', 1, TRUE)");
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, true));
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        end = now.plus(Duration.ofDays(14));
        // no world runs in a test, so the server's open-world gate would refuse it; the singleton reads the run after
        new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED).schedule(
                new RunDraft("Burning", Set.of(RUN_WORLD.getVal()), Set.of(Track.HYPER_MAX, Track.BEYOND),
                        now.minus(Duration.ofHours(1)), end, end.plus(Duration.ofDays(7)),
                        end.plus(Duration.ofDays(8)), BurningEventData.PROFILE_ID),
                now.minus(Duration.ofHours(2)));
        BurningEventService.get().reconcile(now);
    }

    @After
    public void tearDown() throws Exception {
        try {
            if (oldLedger != null) {
                BurningRewards.useLedger(oldLedger);
            }
            if (realClock != null) {
                BurningModule.useClock(realClock);
            }
            FeatureOverrides.clear();
            clear();
        } finally {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + RUN_WORLD.getVal() + ", "
                    + OTHER_WORLD.getVal() + ")");
            BurningEventService.get().reconcile(Instant.now());
        }
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, LAST_ID, FIRST_INVENTORY, FIRST_INVENTORY + 999);
    }

    private static final List<InvType> INVENTORIES = List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME,
            InvType.ETC, InvType.INSTALL);
    private static final Map<InvType, String> COLUMNS = Map.of(InvType.EQUIPPED, "equippedinventory", InvType.EQUIP,
            "equipinventory", InvType.CONSUME, "consumeinventory", InvType.ETC, "etcinventory", InvType.INSTALL,
            "installinventory");

    /** A stored Hyper Burning MAX character at level 250 with empty inventories, and the server's object for it. */
    private Char hyper(int user, WorldId world) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + ",250," + HERO + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + user + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + user + ","
                        + id + "," + id + "," + Instant.now().minus(Duration.ofDays(90)).toEpochMilli() + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        int first = nextInventory;
        nextInventory += INVENTORIES.size();
        for (int i = 0; i < INVENTORIES.size(); i++) {
            db.sql("REPLACE INTO inventories(id,type,slots) VALUES(" + (first + i) + "," + INVENTORIES.get(i).ordinal()
                    + "," + SLOTS + ")", "UPDATE characters SET " + COLUMNS.get(INVENTORIES.get(i)) + "=" + (first + i)
                    + " WHERE id=" + id);
        }
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        chr.setId(id);
        chr.setUserId(user);
        chr.setAccount(new Account(id, world.getVal()));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setId(id);
        cs.setLevel(250);
        cs.setJob(HERO);
        cs.setName("Gifted" + id);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        chr.setField(new Field(100000000));
        chr.setCreatedAt(Instant.now().minus(Duration.ofDays(90)));
        for (int i = 0; i < INVENTORIES.size(); i++) {
            Inventory inv = chr.getInventoryByType(INVENTORIES.get(i));
            inv.setId(first + i);
            inv.setSlots(SLOTS);
        }
        Quest support = new Quest(BurningGifts.SUPPORT_QUEST, QuestStatus.Completed);
        support.setProperty("receive", "1");
        chr.getQuestManager().getQuests().put(BurningGifts.SUPPORT_QUEST, support);
        return chr;
    }

    /** Stores the run's override of one reward slot and has the server read it. */
    private void edit(String key, RewardValue value) throws Exception {
        long runId = BurningEventService.get().runs().get(0).id();
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            RunOverrideStore.put(con, runId, RunOverrideStore.Scope.REWARD, key, RunRewards.json(value), ADMIN,
                    Instant.now());
            con.commit();
        }
        BurningEventService.get().reconcile(Instant.now());
    }

    private long claimRows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE);
    }

    @Test
    public void aRewardThatCannotBeMadeIsRefusedAndRecordsNothing() throws Exception {
        Char chr = hyper(FIRST_ID + 14, RUN_WORLD);
        EventContext ctx = BurningEventService.get().context(chr, Track.HYPER_MAX, Instant.now()).orElseThrow();
        for (int item : new int[]{0, NO_SUCH_ITEM}) {
            BurningRewards.Reward unmakeable = new BurningRewards.Reward(BurningWindows.Kind.HYPER, 200, item, 1,
                    NODESTONE_SLOT, 0, 0, "x");
            assertFalse(BurningGifts.claimInRun(chr, ctx, List.of(unmakeable)));
            assertFalse(BurningGifts.fits(chr, List.of(unmakeable)));
        }
        assertEquals(0, claimRows());
        assertTrue(records.isEmpty());
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
    }

    @Test
    public void claimAfterEditGivesTheEditedItem() throws Exception {
        Char chr = hyper(FIRST_ID + 10, RUN_WORLD);
        edit("hyper:200:2", new RewardValue(POTION, POTION_COUNT, 0));
        assertTrue(BurningGifts.claimText(chr, LEVEL_200_BUTTON, NODESTONE_SLOT).contains("#i" + POTION + ":#"));
        assertTrue(BurningGifts.menu(chr, LEVEL_200_BUTTON).contains("#i" + POTION + ":#"));
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        Item given = chr.getInventoryByType(InvType.CONSUME).getItems().get(0);
        assertEquals(POTION, given.getItemId());
        assertEquals(POTION_COUNT, given.getQuantity());
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE
                + " WHERE claim_key = 'gift:hyper:200:" + POTION + "'"));
    }

    @Test
    public void changedItemIsClaimableAgain() throws Exception {
        Char chr = hyper(FIRST_ID + 11, RUN_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals("obtained", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        edit("hyper:200:2", new RewardValue(POTION, POTION_COUNT, 0));
        assertEquals("ok", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals(2, claimRows());
        assertEquals(2, chr.getInventoryByType(InvType.CONSUME).getItems().size());
    }

    @Test
    public void changedCountIsNotClaimableAgain() throws Exception {
        Char chr = hyper(FIRST_ID + 12, RUN_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        edit("hyper:200:2", new RewardValue(NODESTONE, OTHER_COUNT, 0));
        assertTrue("the edit is read", BurningGifts.menu(chr, LEVEL_200_BUTTON).contains("x" + OTHER_COUNT));
        assertEquals("obtained", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertFalse(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals(1, claimRows());
        assertEquals(1, chr.getInventoryByType(InvType.CONSUME).getItems().size());
    }

    @Test
    public void levelUpUnderRunGivesTheRunsBeyondReward() throws Exception {
        Char chr = hyper(FIRST_ID + 13, RUN_WORLD);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningType(BEYOND_BURN_TYPE);
        EventContext before = BurningEventService.get().context(chr, Track.BEYOND, Instant.now()).orElseThrow();
        assertEquals(RunRewards.of(Optional.empty(), BurningWindows.Kind.BEYOND).get(0).item(),
                BurningRewards.due(cs, BEYOND_FIRST - 1, BEYOND_FIRST, Optional.of(before)).get(0).item());
        edit("beyond:261:1", new RewardValue(POTION, POTION_COUNT, 0));
        EventContext ctx = BurningEventService.get().context(chr, Track.BEYOND, Instant.now()).orElseThrow();
        List<BurningRewards.Reward> due = BurningRewards.due(cs, BEYOND_FIRST - 1, BEYOND_FIRST,
                Optional.of(ctx));
        assertEquals(1, due.size());
        assertEquals(POTION, due.get(0).item());
        assertEquals(POTION_COUNT, due.get(0).count());
    }

    @Test
    public void noRunUsesLedger() throws Exception {
        Char chr = hyper(FIRST_ID, OTHER_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals("the account's ledger has the gift", 1, records.size());
        assertEquals("no run claim is written", 0, claimRows());
        assertEquals(NODESTONE, chr.getInventoryByType(InvType.CONSUME).getItems().get(0).getItemId());
        assertFalse("the ledger refuses it again", BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
    }

    @Test
    public void underARunTheGiftIsTheRunsClaimAndNotTheLedgers() throws Exception {
        Char chr = hyper(FIRST_ID + 1, RUN_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue("the ledger isn't consulted or written", records.isEmpty());
        assertEquals(1, claimRows());
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE
                + " WHERE claim_key = 'gift:hyper:200:" + NODESTONE + "'"));
        assertEquals(NODESTONE, chr.getInventoryByType(InvType.CONSUME).getItems().get(0).getItemId());
        assertEquals("obtained", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue(BurningGifts.menu(chr, LEVEL_200_BUTTON).contains("(Obtained)"));
        assertFalse("the run's claim refuses it again", BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals(1, chr.getInventoryByType(InvType.CONSUME).getItems().size());
    }

    @Test
    public void aSecondCharacterOfTheLoginCannotTakeTheRunsGiftAgain() throws Exception {
        Char first = hyper(FIRST_ID + 2, RUN_WORLD);
        assertTrue(BurningGifts.claim(first, LEVEL_200_BUTTON, NODESTONE_SLOT));
        Char second = hyper(FIRST_ID + 2, RUN_WORLD);
        assertFalse(BurningGifts.claim(second, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertEquals(1, claimRows());
        assertTrue(second.getInventoryByType(InvType.CONSUME).getItems().isEmpty());
    }

    @Test
    public void takeAllUnderARunIsOneClaimForEveryOpenStep() throws Exception {
        Char chr = hyper(FIRST_ID + 3, RUN_WORLD);
        int open = BurningGifts.claimable(chr).size();
        assertTrue(open > 3);
        assertTrue(BurningGifts.claimAll(chr));
        assertTrue("the ledger isn't written", records.isEmpty());
        assertEquals(open, claimRows());
        assertEquals("one receipt for the whole set", 1, db.scalar("SELECT COUNT(*) FROM heroic_economic_receipts "
                + "WHERE scope_key LIKE '" + SCOPES + "' AND operation_key LIKE 'gift:%'"));
        assertTrue(BurningGifts.claimable(chr).isEmpty());
        EventContext ctx = BurningEventService.get().context(chr, Track.HYPER_MAX, Instant.now()).orElseThrow();
        assertEquals(open, BurningEventClaims.claimedGifts(ctx).orElseThrow().size());
    }

    @Test
    public void aGiftTakenInARunIsNotGivenAgainFromTheLedgerAfterTheRun() throws Exception {
        Char chr = hyper(FIRST_ID + 4, RUN_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        BurningModule.useClock(() -> end.plus(Duration.ofDays(30)));
        assertEquals("obtained", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue(BurningGifts.menu(chr, LEVEL_200_BUTTON).contains("(Obtained)"));
        assertFalse(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue("the ledger stays empty", records.isEmpty());
        assertEquals(1, chr.getInventoryByType(InvType.CONSUME).getItems().size());
        assertFalse("take-all doesn't list it either", BurningGifts.claimable(chr).stream()
                .anyMatch(r -> r.item() == NODESTONE && r.level() == 200));
    }

    @Test
    public void unreadableRunClaimsRefuseTheMenuAndEveryClaimInsteadOfTheLedger() throws Exception {
        Char chr = hyper(FIRST_ID + 6, RUN_WORLD);
        assertTrue(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
        BurningModule.useClock(() -> end.plus(Duration.ofDays(30)));
        BurningEventClaims.Faults old = BurningEventClaims.useReadFaults(point -> {
            throw new SQLException("test: the claims can't be read");
        });
        try {
            assertEquals(BurningGifts.UNREADABLE, BurningGifts.menu(chr, LEVEL_200_BUTTON));
            assertEquals("unreadable", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
            assertEquals(BurningGifts.UNREADABLE, BurningGifts.claimAllText(chr));
            assertFalse(BurningGifts.claim(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
            assertFalse(BurningGifts.claimAll(chr));
            assertTrue("nothing to take while the claims can't be read", BurningGifts.claimable(chr).isEmpty());
        } finally {
            BurningEventClaims.useReadFaults(old);
        }
        assertTrue("the ledger is never the fallback", records.isEmpty());
        assertEquals(1, chr.getInventoryByType(InvType.CONSUME).getItems().size());
        assertEquals("obtained", BurningGifts.state(chr, LEVEL_200_BUTTON, NODESTONE_SLOT));
    }

    @Test
    public void unreadableClaimsUnderARunRefuseTakeAll() throws Exception {
        Char chr = hyper(FIRST_ID + 7, RUN_WORLD);
        BurningEventClaims.Faults old = BurningEventClaims.useReadFaults(point -> {
            throw new SQLException("test: the claims can't be read");
        });
        try {
            assertEquals(BurningGifts.UNREADABLE, BurningGifts.menu(chr, LEVEL_200_BUTTON));
            assertFalse(BurningGifts.claimAll(chr));
        } finally {
            BurningEventClaims.useReadFaults(old);
        }
        assertEquals(0, claimRows());
        assertTrue(chr.getInventoryByType(InvType.CONSUME).getItems().isEmpty());
    }

    @Test
    public void aBurnerTakesItsEarnedGiftsWhileTheRunOnlyTakesClaims() throws Exception {
        Char burner = hyper(FIRST_ID + 5, RUN_WORLD);
        burner.getAvatarData().getCharacterStat().setBurningType(0);
        EventContext ctx = BurningEventService.get().context(burner, Track.HYPER_MAX, Instant.now()).orElseThrow();
        assertEquals(ActionResult.APPLIED, BurningEventEnrollment.enroll(burner, ctx));
        BurningModule.useClock(() -> end.plus(Duration.ofDays(1)));
        assertTrue(BurningGifts.claim(burner, LEVEL_200_BUTTON, NODESTONE_SLOT));
        assertTrue("the run is the claim record, not the ledger", records.isEmpty());
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.CLAIMS_TABLE
                + " WHERE claim_key = 'gift:hyper:200:" + NODESTONE + "'"));
        assertFalse(BurningGifts.claim(burner, LEVEL_200_BUTTON, NODESTONE_SLOT));
    }
}
