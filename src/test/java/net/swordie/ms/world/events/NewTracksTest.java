package net.swordie.ms.world.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.BurningTestClock;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.challenger.ItemBurningPlusFaults;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.File;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.Assert.*;

/**
 * The events a run holds that v272 brought: Tera Burning (Challenger worlds, new characters, +2 a level to 200) and
 * v272's 11-stage Item Burning Plus, whose dates and worlds come from the run that holds it and whose account ledger
 * counts as claimed. On the disposable database with v272's game data; every row uses ids from 2_000_016_000 up.
 */
public class NewTracksTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final WorldId CHALLENGER = WorldId.Challenger;
    private static final WorldId PLAIN = WorldId.Bera;
    private static final int FIRST_ID = 2_000_016_000;
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int FIRST_INVENTORY = 2_000_017_000;
    private static final int LAST_INVENTORY = FIRST_INVENTORY + 999;
    private static final int HERO = 112;
    private static final int BOWMASTER = 312;
    private static final int A_GREATER_POWER = 1466;
    private static final int SLOTS = 24;
    private static final String SCOPES = "burning-event:%";
    private static final String LEDGER_KIND = "item_burning_plus";
    private static final String LEDGER_KEY = "start";
    private static final String P2715 = "271.5";
    /** inside the Event List's own Item Burning Plus period, as are the run's dates below */
    private static final Instant BOOKED = Instant.parse("2026-11-25T00:00:00Z");
    private static final Instant RUN_START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant RUN_END = Instant.parse("2027-01-01T00:00:00Z");
    private static final Instant IN_RUN = Instant.parse("2026-12-15T00:00:00Z");
    private static final Instant AFTER_RUN = Instant.parse("2027-01-05T00:00:00Z");
    /** a run after the Event List's period, to tell the run's dates from the list's */
    private static final Instant LATE_START = Instant.parse("2027-02-15T00:00:00Z");
    private static final Instant LATE_END = Instant.parse("2027-03-15T00:00:00Z");
    private static final Instant IN_LATE_RUN = Instant.parse("2027-02-20T00:00:00Z");
    /** how long after its end a run takes claims and its event equipment lasts */
    private static final Duration CLAIMS = Duration.ofDays(30);

    private int nextId = FIRST_ID + 100;
    private int nextInventory = FIRST_INVENTORY;
    private Supplier<Instant> realClock;
    private Runnable realAllowance;

    @Before
    public void setUp() throws Exception {
        GameDataAssume.dats();
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
        if (StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings(); // the Challenger weapon is found by its set's names
        }
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        realClock = BurningTestClock.use(Instant::now);
        realAllowance = BurningTestClock.memoryAllowance();
        clear();
        for (WorldId world : List.of(CHALLENGER, PLAIN)) {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', 'interactive', 1, TRUE)");
        }
        FeatureOverrides.setWorld(CHALLENGER.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true,
                Feature.BURNING, true, Feature.TERA_BURNING, false));
        FeatureOverrides.setWorld(PLAIN.getVal(), Map.<Feature, Object>of(Feature.BURNING, true));
        BurningEventService.get().reconcile(Instant.now());
    }

    @After
    public void tearDown() throws Exception {
        try {
            realAllowance.run();
            BurningTestClock.use(realClock);
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
            FeatureOverrides.clear();
            clear();
        } finally {
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + CHALLENGER.getVal() + ", "
                    + PLAIN.getVal() + ")");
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
                "DELETE FROM " + SwordieCoinRewards.TABLE + " WHERE accid BETWEEN " + FIRST_ID + " AND " + LAST_ID,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'");
        db.clearCharacters(FIRST_ID, LAST_ID, FIRST_INVENTORY, LAST_INVENTORY);
    }

    private static BurningEventService booking() {
        return new BurningEventService(BurningEventService.get().profile(), RunWorlds.REGISTERED);
    }

    private static RunDraft draft(Set<WorldId> worlds, Set<Track> tracks, Instant start, Instant end) {
        return new RunDraft("New tracks", Set.copyOf(worlds.stream().map(WorldId::getVal).toList()), tracks, start,
                end, end.plus(CLAIMS), end.plus(CLAIMS), BurningEventData.PROFILE_ID);
    }

    private static BurningEventRun schedule(RunDraft draft, Instant booked, String preset) throws Exception {
        BurningEventRun run = booking().scheduleFrom(draft, booked, "admin", null, preset).run();
        BurningEventService.get().reconcile(Instant.now());
        return run;
    }

    private static BurningEventRefusal refusal(RunDraft draft, Instant booked, String preset) throws Exception {
        try {
            booking().scheduleFrom(draft, booked, "admin", null, preset);
        } catch (BurningEventRefusal e) {
            return e;
        }
        fail("refused");
        return null;
    }

    private static final List<InvType> INVENTORIES = List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME,
            InvType.ETC, InvType.INSTALL);
    private static final Map<InvType, String> COLUMNS = Map.of(InvType.EQUIPPED, "equippedinventory", InvType.EQUIP,
            "equipinventory", InvType.CONSUME, "consumeinventory", InvType.ETC, "etcinventory", InvType.INSTALL,
            "installinventory");

    /** A stored character with stored empty inventories on that account and login, and the server's object for it. */
    private Char character(Account account, WorldId world, int level, int job, Instant created) throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + job + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + account.getId() + "," + account.getId() + ","
                        + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + ","
                        + account.getId() + "," + account.getId() + "," + id + "," + created.toEpochMilli() + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        int first = nextInventory;
        nextInventory += INVENTORIES.size();
        for (int i = 0; i < INVENTORIES.size(); i++) {
            db.sql("REPLACE INTO inventories(id,type,slots) VALUES(" + (first + i) + "," + INVENTORIES.get(i).ordinal()
                    + "," + SLOTS + ")", "UPDATE characters SET " + COLUMNS.get(INVENTORIES.get(i)) + "=" + (first + i)
                    + " WHERE id=" + id);
        }
        Char chr = WorldTestUtil.player(new World(world, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal));
        chr.setId(id);
        chr.setUserId(account.getId());
        chr.setAccount(account);
        account.getCharacters().add(chr);
        chr.setQuestManager(new QuestManager(chr));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setId(id);
        cs.setLevel(level);
        cs.setJob(job);
        cs.setName("New" + id);
        for (int i = 0; i < INVENTORIES.size(); i++) {
            Inventory inv = chr.getInventoryByType(INVENTORIES.get(i));
            inv.setId(first + i);
            inv.setSlots(SLOTS);
        }
        return chr;
    }

    private Account account(WorldId world) {
        Account acc = new Account(nextId++, world.getVal());
        acc.setUnion(new Union());
        return acc;
    }

    /** A Lv. 200 character that has done A Greater Power: Item Burning Plus's own requirements met. */
    private Char itemCharacter(WorldId world) throws Exception {
        Char chr = character(account(world), world, 200, BOWMASTER, BOOKED);
        chr.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        return chr;
    }

    private static void clientAt(Instant instant) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(instant, ZoneOffset.UTC));
        BurningTestClock.use(() -> instant);
    }

    private long ledgerRows(Char chr) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + SwordieCoinRewards.TABLE + " WHERE accid = "
                + chr.getAccount().getId() + " AND kind = '" + LEDGER_KIND + "'");
    }

    private long storedEquips(Char chr) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getEquipInventory().getId());
    }

    /** Tera Burning in the Challenger world, open now: enrollment reads the server's own clock. */
    private static BurningEventRun teraRun() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        BurningEventRun run = schedule(draft(Set.of(CHALLENGER), Set.of(Track.TERA_BURNING),
                now.minus(Duration.ofHours(1)), now.plus(Duration.ofDays(14))), now.minus(Duration.ofHours(2)), null);
        clientAt(now);
        return run;
    }

    @Test
    public void teraBurningNeedsChallengerWorld() throws Exception {
        BurningEventRefusal refused = refusal(draft(Set.of(PLAIN), Set.of(Track.TERA_BURNING), RUN_START, RUN_END),
                BOOKED, null);
        assertEquals(Reason.NEEDS_CHALLENGER_WORLD, refused.reason());
        assertEquals(RunDraft.Field.WORLDS, refused.field());
        assertEquals(Track.TERA_BURNING, refused.track());

        BurningEventRun run = schedule(draft(Set.of(PLAIN, CHALLENGER), Set.of(Track.TERA_BURNING), RUN_START,
                RUN_END), BOOKED, null);
        assertTrue(run.offers(Track.TERA_BURNING));
        assertEquals("a launcher before presets never sees it", 2, Track.TERA_BURNING.sinceContract());
        assertTrue(Track.TERA_BURNING.requiresChallengerWorld());
    }

    @Test
    public void elevenStageNeedsChallengerWorldUnlessItsWorldsAreAny() throws Exception {
        RunDraft plain = draft(Set.of(PLAIN), Set.of(Track.ITEM_BURNING_PLUS), RUN_START, RUN_END);
        BurningEventRefusal refused = refusal(plain, BOOKED, null);
        assertEquals("the shipped 11 stages hold Challenger worlds only", Reason.NEEDS_CHALLENGER_WORLD,
                refused.reason());
        assertEquals(RunDraft.Field.WORLDS, refused.field());
        assertTrue("the 271.5 preset's 8 stages hold any world",
                schedule(plain, BOOKED, P2715).offers(Track.ITEM_BURNING_PLUS));
    }

    @Test
    public void teraBurningPlusTwoTo200() throws Exception {
        BurningEventRun run = teraRun();
        Char chr = character(account(CHALLENGER), CHALLENGER, 10, HERO, Instant.now());

        assertNull("the run governs: the world's tera_burning switch is off",
                BurningModule.startBurning(chr, BurningModule.TYPE_TERA));

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(BurningModule.TYPE_TERA, cs.getBurningType());
        assertTrue(BurningModule.isRunBurn(chr));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE + " WHERE run_id = "
                + run.id() + " AND track = '" + Track.TERA_BURNING.name() + "'"));
        assertEquals("+2 a level from level 10", 2, BurningModule.getExtraLevels(chr, 11));
        cs.setLevel(198);
        assertEquals("up to level 200", 1, BurningModule.getExtraLevels(chr, 199));
        cs.setLevel(200);
        assertEquals("none past it", 0, BurningModule.getExtraLevels(chr, 201));

        Char old = character(account(CHALLENGER), CHALLENGER, 120, HERO, Instant.now());
        assertNotNull("new characters only", BurningModule.startBurning(old, BurningModule.TYPE_TERA));
    }

    @Test
    public void teraBurningThree() throws Exception {
        teraRun();
        Account acc = account(CHALLENGER);
        for (int i = 0; i < 3; i++) {
            Char chr = character(acc, CHALLENGER, 10, HERO, Instant.now());
            assertNull("Tera Burning character " + (i + 1), BurningModule.startBurning(chr, BurningModule.TYPE_TERA));
        }
        Char fourth = character(acc, CHALLENGER, 10, HERO, Instant.now());
        String refused = BurningModule.startBurning(fourth, BurningModule.TYPE_TERA);
        assertNotNull("v272's max_chars: 3 Tera Burning characters per account", refused);
        assertTrue(refused, refused.contains("3"));
        assertEquals(BurningModule.TYPE_NONE, fourth.getAvatarData().getCharacterStat().getBurningType());
        assertEquals(3, db.scalar("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE + " WHERE track = '"
                + Track.TERA_BURNING.name() + "'"));
    }

    @Test
    public void elevenStageUsesRunDates() throws Exception {
        schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), RUN_START, RUN_END), BOOKED, null);
        Char chr = itemCharacter(CHALLENGER);

        clientAt(IN_RUN);
        assertNull(ItemBurningPlus.refusal(chr));
        clientAt(AFTER_RUN);
        assertEquals("the run ended and takes claims still, though the Event List's entry runs on",
                ItemBurningPlus.Refusal.PERIOD, ItemBurningPlus.refusal(chr));
    }

    private BurningEventRun lateElevenStageRun() throws Exception {
        BurningEventRun run = schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), LATE_START,
                LATE_END), BOOKED, null);
        clientAt(IN_LATE_RUN);
        return run;
    }

    /** The same stored character as its next login loads it, without anything the stale object never saved. */
    private static Char relogin(Char chr) {
        Char login = WorldTestUtil.player(new World(CHALLENGER, "test", 0, "", 100, 100, 0, 0, false,
                WorldType.Normal));
        login.setId(chr.getId());
        login.setUserId(chr.getUserId());
        Account acc = new Account(chr.getAccount().getId(), chr.getAccount().getWorldId());
        acc.setUnion(new Union());
        login.setAccount(acc);
        acc.getCharacters().add(login);
        login.setQuestManager(new QuestManager(login));
        login.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        CharacterStat cs = login.getAvatarData().getCharacterStat();
        cs.setId(chr.getId());
        cs.setLevel(chr.getLevel());
        cs.setJob(chr.getJob());
        cs.setName(chr.getName());
        for (InvType type : INVENTORIES) {
            Inventory inv = login.getInventoryByType(type);
            inv.setId(chr.getInventoryByType(type).getId());
            inv.setSlots(SLOTS);
        }
        return login;
    }

    @Test
    public void aGiveThatFailsAfterTheCommitRestoresTheRecordsOnceAtTheNextLogin() throws Exception {
        lateElevenStageRun();
        Char chr = itemCharacter(CHALLENGER);
        Runnable restore = ItemBurningPlusFaults.failGive();
        try {
            assertEquals(ItemBurningPlus.Refusal.NOT_ISSUED, ItemBurningPlus.start(chr));
        } finally {
            restore.run();
        }
        assertTrue("the stale object is never saved", CharacterMutation.isQuarantined(chr));
        assertEquals("the start and the gear are committed", 1, ledgerRows(chr));
        assertEquals(ItemBurningPlus.gearSlots(), storedEquips(chr));

        Char login = relogin(chr);
        assertFalse(ItemBurningPlus.participating(login));
        assertEquals("the records come back at the login", 1, ItemBurningPlus.restoreAtLogin(login));
        assertTrue(ItemBurningPlus.participating(login));
        assertEquals("once", 0, ItemBurningPlus.restoreAtLogin(login));
        assertEquals("no second gear", ItemBurningPlus.gearSlots(), storedEquips(chr));
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.start(login));
        assertEquals(ItemBurningPlus.gearSlots(), storedEquips(chr));
    }

    @Test
    public void anElevenStageStartIsARunParticipant() throws Exception {
        BurningEventRun run = lateElevenStageRun();
        assertNull(ItemBurningPlus.start(itemCharacter(CHALLENGER)));
        assertEquals(Integer.valueOf(1), BurningEventService.get().participants().getOrDefault(run.id(), Map.of())
                .get(Track.ITEM_BURNING_PLUS));
    }

    @Test
    public void anExpiryExtensionReachesTheElevenStageGear() throws Exception {
        BurningEventRun run = lateElevenStageRun();
        Char chr = itemCharacter(CHALLENGER);
        assertNull(ItemBurningPlus.start(chr));
        Instant later = LATE_END.plus(CLAIMS).plus(Duration.ofDays(10));
        RunDraft longer = new RunDraft(run.config().name(), run.config().worlds(), run.config().tracks(),
                run.config().start(), run.config().end(), later, later, run.config().profileId());
        BurningEventService.get().edit(run.id(), BurningEventService.get().run(run.id()).orElseThrow().revision(),
                longer, IN_LATE_RUN, "admin");
        assertEquals("every piece moved", ItemBurningPlus.gearSlots(), db.scalar("SELECT COUNT(*) FROM items WHERE "
                + "inventoryid = " + chr.getEquipInventory().getId() + " AND dateexpire > '"
                + Timestamp.from(LATE_END.plus(CLAIMS).plus(Duration.ofDays(1))) + "'"));
    }

    @Test
    public void ledgerCountsAsClaimed() throws Exception {
        schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), LATE_START, LATE_END), BOOKED, null);
        clientAt(IN_LATE_RUN);
        Char chr = itemCharacter(CHALLENGER);
        SwordieCoinRewards.store(chr.getAccount().getId(), LEDGER_KIND, LEDGER_KEY, SwordieCoinRewards.EVER, 1);

        assertEquals("the account took the gear by v272's own Item Burning Plus", ItemBurningPlus.Refusal.ACCOUNT,
                ItemBurningPlus.refusal(chr));
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.start(chr));
        assertEquals("no gear again", 0, storedEquips(chr));
    }

    @Test
    public void elevenStageStartRecordsTheAccountBeforeTheGearAndOnce() throws Exception {
        schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), LATE_START, LATE_END), BOOKED, null);
        clientAt(IN_LATE_RUN);
        Char chr = itemCharacter(CHALLENGER);

        assertNull(ItemBurningPlus.start(chr));

        assertEquals("the account's start is committed", 1, ledgerRows(chr));
        assertEquals("with the pieces", ItemBurningPlus.gearSlots(), storedEquips(chr));
        assertEquals(ItemBurningPlus.gearSlots(), chr.getEquipInventory().getItems().size());
        assertTrue(ItemBurningPlus.participating(chr));
        Instant expiry = chr.getEquipInventory().getItems().get(0).getDateExpire().toInstant();
        assertEquals("the run's equipment expiry", LATE_END.plus(CLAIMS), expiry);

        Char sibling = character(chr.getAccount(), CHALLENGER, 200, BOWMASTER, BOOKED);
        sibling.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        assertEquals("once per account", ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.start(sibling));
        assertEquals(0, storedEquips(sibling));
    }

    @Test
    public void aRunWorldOffersOnlyItsOwnStages() throws Exception {
        schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), RUN_START, RUN_END), BOOKED, P2715);
        clientAt(IN_RUN);
        Char chr = itemCharacter(CHALLENGER);
        assertEquals("an 8-stage run: v272's 11 stages aren't offered there", ItemBurningPlus.Refusal.PERIOD,
                ItemBurningPlus.refusal(chr));
        assertTrue("the 8-stage join is", BurningEventService.get().active(chr, Track.ITEM_BURNING_PLUS, IN_RUN)
                .isPresent());
    }

    @Test
    public void anElevenStageRunWorldHasNoEightStageJoin() throws Exception {
        schedule(draft(Set.of(CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), RUN_START, RUN_END), BOOKED, null);
        clientAt(IN_RUN);
        Char chr = itemCharacter(CHALLENGER);
        assertTrue(BurningEventService.get().active(chr, Track.ITEM_BURNING_PLUS, IN_RUN).isEmpty());
        assertTrue("the run holds the world's 11 stages", BurningEventService.get()
                .itemRunIn(CHALLENGER.getVal(), IN_RUN).isPresent());
    }

    @Test
    public void aChallengerScopeLeavesAnEightStageRunsPlainWorldsOut() throws Exception {
        BurningEventRun run = schedule(draft(Set.of(PLAIN, CHALLENGER), Set.of(Track.ITEM_BURNING_PLUS), RUN_START,
                RUN_END), BOOKED, P2715);
        BurningEventService.get().saveSettings(run.id(), BurningEventService.get().run(run.id()).orElseThrow()
                .revision(), Track.ITEM_BURNING_PLUS, List.of(new SettingChange(RunOverrideStore.Scope.RULE,
                EventSettings.WORLD_SCOPE, EventSettings.WorldScope.CHALLENGER.name(), false)), BOOKED, "admin");
        clientAt(IN_RUN);
        Char plain = itemCharacter(PLAIN);
        EventContext ctx = BurningEventService.get().active(plain, Track.ITEM_BURNING_PLUS, IN_RUN).orElseThrow();
        String blocker = BurningEventEnrollment.blocker(plain, ctx);
        assertNotNull("the 8-stage join is for its Challenger worlds", blocker);
        assertTrue(blocker, blocker.contains("Challenger World"));
        Char challenger = itemCharacter(CHALLENGER);
        EventContext there = BurningEventService.get().active(challenger, Track.ITEM_BURNING_PLUS, IN_RUN)
                .orElseThrow();
        String other = BurningEventEnrollment.blocker(challenger, there);
        assertTrue("a Challenger World character meets the world rule: " + other,
                other == null || !other.contains("Challenger World"));
    }
}
