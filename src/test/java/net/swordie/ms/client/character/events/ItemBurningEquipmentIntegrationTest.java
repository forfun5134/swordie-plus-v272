package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.AutoEnhanceModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.ExceptionalEnchantModule;
import net.swordie.ms.client.character.TransmogModule;
import net.swordie.ms.client.character.items.ItemRestrictions;
import net.swordie.ms.client.character.items.ItemRestrictions.Operation;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.handlers.item.ItemHandlerModule;
import net.swordie.ms.handlers.item.ItemUpgradeHandler;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.handlers.life.modules.NpcHandlerModule;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.handlers.user.EquipExtraction;
import net.swordie.ms.handlers.user.ZeroHandler;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Field;
import java.lang.reflect.Method;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.events.ItemBurningProgress.Binding;
import net.swordie.ms.client.character.events.ItemBurningProgress.Kind;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.items.ChallengerStarForce;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.EnchantStat;
import net.swordie.ms.enums.EquipmentEnchantType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.SetItemInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RewardChoice;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.ItemDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static net.swordie.ms.world.events.BurningEventTestProfile.*;
import static org.junit.Assert.*;

/**
 * Item Burning Plus on the disposable database with the real v271.5 item and set data and the test profile's made-up
 * equipment values: the box, the issued and bound Challenger pieces, the stage upgrades, every forbidden item
 * operation, restarts and offline expiry, and Zero's weapons. Its rows use ids 2_000_005_000-999 and inventories
 * 2_000_006_000-999.
 */
public class ItemBurningEquipmentIntegrationTest {
    /** the preset whose Item Burning Plus is the 8-stage event */
    private static final String EIGHT_STAGES = "271.5";

    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final WorldId HEROIC = WorldId.Euboot;
    private static final WorldId INTERACTIVE = WorldId.ArcaneKR;
    private static final int FIRST_ID = 2_000_005_000;
    private static final int USER = FIRST_ID;
    private static final int OTHER_USER = FIRST_ID + 1;
    private static final int FIRST_INVENTORY = 2_000_006_000;
    /** the other integration tests use the ranges above and below these */
    private static final int LAST_ID = FIRST_ID + 999;
    private static final int LAST_INVENTORY = FIRST_INVENTORY + 999;
    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int ARCHMAGE = JobEnum.FP_ARCHMAGE.getJobId();
    private static final int ZERO = JobEnum.ZERO.getJobId();
    private static final int SLOTS = 24;
    private static final int PIECES = 8;
    private static final int ZERO_PIECES = 7;
    private static final int HAT = 1;
    private static final int WEAPON = ItemBurningProfile.WEAPON_SLOT;
    private static final int LAPIS_SLOT = 10;
    private static final short ZERO_OWN_STARS = 10;
    /** a Zero weapon rank with upgrade slots, so its potential and soul can change */
    private static final int ZERO_RANK = 7;
    private static final int ZERO_OWN_BONUS_LINE = 10041;
    private static final int FILLER = 1302000;
    /** the account-sharable Item Burning Box the event never gives or opens */
    private static final int ACCOUNT_BOX = 2638967;
    private static final Instant NOW = Instant.parse("2026-11-12T00:00:00Z");
    private static final Instant START = NOW.plus(Duration.ofDays(1));
    private static final Instant END = START.plus(Duration.ofDays(14));
    private static final Instant ITEMS_EXPIRE = END.plus(Duration.ofDays(1));
    private static final Instant CLAIMS_END = END.plus(Duration.ofDays(7));
    private static final Instant AT = START.plus(Duration.ofHours(6));
    private static final Instant AFTER_EXPIRY = ITEMS_EXPIRE.plus(Duration.ofHours(1));
    private static final long MADE_DURING_THE_RUN = START.plus(Duration.ofHours(1)).toEpochMilli();
    private static final long MADE_BEFORE_THE_RUN = START.minus(Duration.ofDays(30)).toEpochMilli();
    private static final String SCOPES = "burning-event:%";

    private BurningEventData profile;
    private BurningEventService service;
    private BurningEventRun run;
    private int nextId = FIRST_ID + 100;
    private int nextInventory = FIRST_INVENTORY;

    @BeforeClass
    public static void needsGameData() {
        if (!Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "strings", "items.dat"))) {
            Assume.assumeTrue("No game data in " + ServerConstants.DAT_DIR + "", false);
        }
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
    }

    @Before
    public void setUp() throws Exception {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        schedule(BurningEventTestProfile.writeForItem(folder.getRoot().toPath()));
    }

    /** A run of Item Burning Plus in both worlds under these rules, on a clean database. */
    private void schedule(BurningEventData rules) throws Exception {
        profile = rules;
        clear();
        for (WorldId world : List.of(HEROIC, INTERACTIVE)) {
            // a row another class left behind would make the insert fail
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', '"
                    + (world == HEROIC ? "heroic" : "interactive") + "', 1, TRUE)");
            // Item Burning Plus is an equipment event: the world's burning setting doesn't gate it
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, false));
        }
        service = new BurningEventService(profile);
        // the 8-stage event is the 271.5 preset's: the shipped profile's run plays the 11 stages
        run = service.scheduleFrom(new RunDraft("Item Burning", Set.of(HEROIC.getVal(), INTERACTIVE.getVal()),
                Set.of(Track.ITEM_BURNING_PLUS), START, END, CLAIMS_END, ITEMS_EXPIRE, BurningEventData.PROFILE_ID),
                NOW, "admin", null, EIGHT_STAGES).run();
    }

    @After
    public void tearDown() throws Exception {
        FeatureOverrides.clear();
        clear();
    }

    private void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + ItemBurningProgress.BINDINGS_TABLE,
                "DELETE FROM " + ItemBurningProgress.PROGRESS_TABLE,
                "DELETE FROM " + BurningEventEnrollment.RECIPIENTS_TABLE,
                "DELETE FROM " + BurningEventStore.CLAIMS_TABLE,
                "DELETE FROM " + BurningEventStore.ENROLLMENTS_TABLE,
                "DELETE FROM " + BurningEventStore.TRACKS_TABLE,
                "DELETE FROM " + BurningEventStore.WORLDS_TABLE,
                "DELETE FROM " + BurningEventStore.RUNS_TABLE,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE '" + SCOPES + "'",
                "DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id IN (" + HEROIC.getVal() + ", "
                        + INTERACTIVE.getVal() + ")");
        db.clearCharacters(FIRST_ID, LAST_ID, FIRST_INVENTORY, LAST_INVENTORY);
    }

    private static final List<InvType> INVENTORIES = List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME,
            InvType.ETC, InvType.INSTALL);
    private static final Map<InvType, String> COLUMNS = Map.of(InvType.EQUIPPED, "equippedinventory", InvType.EQUIP,
            "equipinventory", InvType.CONSUME, "consumeinventory", InvType.ETC, "etcinventory", InvType.INSTALL,
            "installinventory");

    /** A stored level 250 character of the login in that world with the prerequisite quest done, empty inventories. */
    private Char character(int user, WorldId world, int job) throws Exception {
        return character(user, world, job, 250, true);
    }

    private Char character(int user, WorldId world, int job, int level, boolean prerequisite) throws Exception {
        return character(user, world, job, level, prerequisite, MADE_DURING_THE_RUN);
    }

    /** @param createdAtMs the server's creation record, null for none */
    private Char character(int user, WorldId world, int job, int level, boolean prerequisite, Long createdAtMs)
            throws Exception {
        int id = nextId++;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + job + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + user + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + user + ","
                        + id + "," + id + "," + (createdAtMs == null ? "NULL" : createdAtMs) + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        int first = nextInventory;
        nextInventory += INVENTORIES.size();
        for (int i = 0; i < INVENTORIES.size(); i++) {
            db.sql("REPLACE INTO inventories(id,type,slots) VALUES(" + (first + i) + "," + INVENTORIES.get(i).ordinal()
                    + "," + SLOTS + ")", "UPDATE characters SET " + COLUMNS.get(INVENTORIES.get(i)) + "=" + (first + i)
                    + " WHERE id=" + id);
        }
        WorldType type = world == HEROIC ? WorldType.Reboot : WorldType.Normal;
        World w = new World(world, "test", 0, "", 100, 100, 0, 0, false, type);
        // a character in no field: nobody around to see its look change
        Char chr = new Char() {
            @Override public World getWorld() { return w; }
            @Override public void broadcastRemoteAvatarModified() { }
            @Override public void write(OutPacket packet) {
                sent.add(packet);
            }
            @Override public void chatMessage(ChatType type, String msg) {
                said.add(msg);
            }
            @Override public void chatMessage(ChatType type, String msg, Object... args) {
                said.add(String.format(msg, args));
            }
        };
        chr.setUser(new User("Ibp" + id));
        chr.getUser().setOffenseManager(new OffenseManager(true) {
            @Override public void addOffense(String msg) {
                offenses.add(msg);
            }
        });
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(id);
        chr.setUserId(user);
        chr.setAccount(new Account(id, world.getVal()));
        chr.getAccount().setUnion(new Union());
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        var stat = chr.getAvatarData().getCharacterStat();
        stat.setId(id);
        stat.setLevel(level);
        stat.setJob(job);
        stat.setName("Ibp" + id);
        for (int i = 0; i < INVENTORIES.size(); i++) {
            Inventory inv = chr.getInventoryByType(INVENTORIES.get(i));
            inv.setId(first + i);
            inv.setSlots(SLOTS);
        }
        if (prerequisite) {
            chr.getQuestManager().getQuests().put(ITEM_PREREQUISITE_QUEST,
                    new Quest(ITEM_PREREQUISITE_QUEST, QuestStatus.Completed));
        }
        return chr;
    }

    private static Connection open() throws SQLException {
        return HikariCPDataSource.getConnection();
    }

    private ItemBurningEquipment equipment(Supplier<Instant> clock, ItemBurningEquipment.Faults faults) {
        return new ItemBurningEquipment(ItemBurningEquipmentIntegrationTest::open, faults, clock, () -> profile);
    }

    private ItemBurningEquipment equipment() {
        return equipment(() -> AT, ItemBurningEquipment.NO_FAULTS);
    }

    private ItemBurningEquipment failingAt(String point) {
        return equipment(() -> AT, at -> {
            if (at.equals(point)) {
                throw new SQLException("fault at " + point);
            }
        });
    }

    private EventContext context(Char chr) {
        return service.context(chr, Track.ITEM_BURNING_PLUS, AT).orElseThrow();
    }

    private ActionResult participate(Char chr) {
        return equipment().participateNow(chr, context(chr));
    }

    private Item box(Char chr) {
        return chr.getConsumeInventory().getItemByItemID(ITEM_BOX);
    }

    private ActionResult open(Char chr, RewardChoice choice) {
        return equipment().openBoxNow(chr, context(chr), box(chr).getId(), choice);
    }

    /** Joins and opens the box, choosing the first offered weapon. */
    private void issued(Char chr) {
        assertEquals(ActionResult.APPLIED, participate(chr));
        List<Integer> weapons = ItemBurningEquipment.choices(chr, context(chr));
        assertEquals(ActionResult.APPLIED, open(chr, weapons.isEmpty() ? RewardChoice.NONE
                : RewardChoice.of(weapons.get(0))));
    }

    private ActionResult upgrade(Char chr, int stage) {
        return equipment().upgradeNow(chr, context(chr), stage);
    }

    private long count(String sql) throws Exception {
        return db.scalar(sql);
    }

    private List<List<Object>> rows(String sql) throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, sql);
        }
    }

    private static List<Binding> storedBindings(Char chr) {
        return new ItemBurningProgress(chr.getId()).bindings();
    }

    private List<Equip> pieces(Char chr) {
        List<Equip> res = new ArrayList<>();
        for (Binding b : chr.getItemBurning().bindings(run.id())) {
            if (b.kind() == Kind.ISSUED && b.active()) {
                Item item = find(chr, b.itemSn());
                assertNotNull("bound piece " + b.itemSn(), item);
                res.add((Equip) item);
            }
        }
        return res;
    }

    private static Item find(Char chr, long sn) {
        for (InvType type : List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME)) {
            for (Item item : chr.getInventoryByType(type).getItems()) {
                if (item.getId() == sn) {
                    return item;
                }
            }
        }
        return null;
    }

    /** Stores an item in the character's inventory as a save would have. */
    private static Item hold(Char chr, int itemId, int slot) throws Exception {
        Item item = ItemData.getItemDeepCopy(itemId);
        Inventory inv = chr.getInventoryByType(item.getInvType());
        item.setInventory(inv);
        item.setBagIndex(slot);
        item.setQuantity(1);
        item.assignId();
        save(item);
        inv.addItem(item);
        return item;
    }

    private static void save(Item item) throws Exception {
        item.setForceSaveNextFlush(true);
        var q = new ItemDao().snapshotForTransaction(item);
        try (Connection con = open()) {
            EconomicTransaction.update(con, q.getQuery(), q.getArgs());
            con.commit();
        }
        item.setInit(false);
        item.setForceSaveNextFlush(false);
        item.setLastSavedHash();
    }

    /** Puts an equip on as the client's move would, and saves it there. */
    private static void wear(Char chr, Equip equip, int slot) throws Exception {
        chr.getEquipInventory().removeItem(equip, false);
        equip.setBagIndex(slot);
        chr.getEquippedInventory().addItem(equip);
        save(equip);
    }

    /** A Zero with its own Lazuli and Lapis worn: 10 stars, an Epic potential and a Rare bonus line of its own. */
    private Char zero() throws Exception {
        return zero(HEROIC);
    }

    private Char zero(WorldId world) throws Exception {
        Char chr = character(USER, world, ZERO);
        chr.getAvatarData().setZeroAvatarLook(new AvatarLook(true));
        chr.getQuestManager().getQuests().put(ZERO_PREREQUISITE_QUEST,
                new Quest(ZERO_PREREQUISITE_QUEST, QuestStatus.Completed));
        for (int[] w : new int[][]{{ItemConstants.SHARP_SHADOW + ZERO_RANK, WEAPON},
                {ItemConstants.MASSIVE_SHADOW + ZERO_RANK, LAPIS_SLOT}}) {
            Equip weapon = (Equip) ItemData.getItemDeepCopy(w[0]);
            weapon.setChuc(ZERO_OWN_STARS);
            weapon.setOptionBonus(0, ZERO_OWN_BONUS_LINE);
            for (int line = 0; line < 3; line++) {
                weapon.setOptionBase(line, OWN_POTENTIAL);
            }
            weapon.setInventory(chr.getEquippedInventory());
            weapon.setBagIndex(w[1]);
            weapon.assignId();
            save(weapon);
            chr.getEquippedInventory().addItem(weapon);
        }
        return chr;
    }

    private static Equip worn(Char chr, int slot) {
        return (Equip) chr.getEquippedInventory().getItemBySlot(slot);
    }

    @Test
    public void participatingDesignatesOnceAndHandsOutTheUntradableBox() throws Exception {
        Char chr = character(USER, HEROIC, HERO);

        assertEquals(ActionResult.APPLIED, participate(chr));

        Item box = box(chr);
        assertNotNull(box);
        assertEquals(ITEM_BOX, (int) count("SELECT itemId FROM items WHERE inventoryid = "
                + chr.getConsumeInventory().getId()));
        assertEquals(ITEMS_EXPIRE.toEpochMilli(), box.getDateExpire().toMillis());
        assertFalse("the box binds to its character", box.isTradable());
        assertEquals(List.of(List.of(chr.getId(), "BOX", 0, box.getId())), rows("SELECT character_id, state, stage, "
                + "box_item_sn FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertTrue(chr.getBurningEvents().enrollment(run.id(), Track.ITEM_BURNING_PLUS).isPresent());

        assertEquals(ActionResult.ALREADY_APPLIED, participate(chr));
        assertEquals(1, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getConsumeInventory().getId()));
    }

    @Test
    public void aDroppedUnopenedBoxIsHandedOutAgainAndOnlyTheNewOneOpens() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        Item dropped = box(chr);
        assertEquals("still held: nothing to hand out", ActionResult.ALREADY_APPLIED, participate(chr));

        chr.getConsumeInventory().removeItem(dropped, true);
        assertEquals(ActionResult.APPLIED, participate(chr));
        Item again = box(chr);
        assertNotNull(again);
        assertNotEquals(dropped.getId(), again.getId());
        assertEquals(ITEMS_EXPIRE.toEpochMilli(), again.getDateExpire().toMillis());
        assertEquals(List.of(List.of("BOX", again.getId())), rows("SELECT state, box_item_sn FROM "
                + ItemBurningProgress.PROGRESS_TABLE));
        assertEquals("one designation", 1, count("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(ActionResult.ALREADY_APPLIED, participate(chr));

        assertEquals("the old box opens nothing", ActionResult.INELIGIBLE, equipment().openBoxNow(chr, context(chr),
                dropped.getId(), RewardChoice.NONE));
        List<Integer> weapons = ItemBurningEquipment.choices(chr, context(chr));
        assertEquals(ActionResult.APPLIED, open(chr, weapons.isEmpty() ? RewardChoice.NONE
                : RewardChoice.of(weapons.get(0))));
        assertEquals(PIECES, pieces(chr).size());
        chr.getConsumeInventory().getItems().clear();
        assertEquals("opened: no box to hand out", ActionResult.ALREADY_APPLIED, participate(chr));
    }

    @Test
    public void oneLoginJoinsOnceAcrossBothWorldsAndOthersAreChecked() throws Exception {
        Char heroic = character(USER, HEROIC, HERO);
        Char interactive = character(USER, INTERACTIVE, HERO);
        Char low = character(OTHER_USER, HEROIC, HERO, 199, true);
        Char noQuest = character(OTHER_USER, INTERACTIVE, HERO, 250, false);
        Char older = character(OTHER_USER, HEROIC, HERO, 250, true, MADE_BEFORE_THE_RUN);
        Char unrecorded = character(OTHER_USER, INTERACTIVE, HERO, 250, true, null);

        assertEquals(ActionResult.APPLIED, participate(heroic));
        assertEquals(ActionResult.INELIGIBLE, participate(interactive));
        assertEquals(ActionResult.INELIGIBLE, participate(low));
        assertEquals(ActionResult.INELIGIBLE, participate(noQuest));
        assertEquals("made before the run", ActionResult.INELIGIBLE, participate(older));
        assertEquals("no creation record", ActionResult.INELIGIBLE, participate(unrecorded));

        assertEquals(1, count("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(1, count("SELECT COUNT(*) FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertNull(box(interactive));
        assertNull(box(low));
    }

    @Test
    public void aLaterRunTakesTheLoginAgainButNotACharacterThatTookPart() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        Instant start = ITEMS_EXPIRE.plus(Duration.ofDays(1));
        Instant at = start.plus(Duration.ofHours(1));
        Instant end = start.plus(Duration.ofDays(14));
        BurningEventRun later = service.schedule(new RunDraft("Item Burning again", Set.of(HEROIC.getVal()),
                Set.of(Track.ITEM_BURNING_PLUS), start, end, end, end, BurningEventData.PROFILE_ID), NOW, "admin");
        Char next = character(USER, HEROIC, HERO, 250, true, start.plus(Duration.ofMinutes(30)).toEpochMilli());
        ItemBurningEquipment laterRun = equipment(() -> at, ItemBurningEquipment.NO_FAULTS);

        assertEquals(ActionResult.INELIGIBLE, laterRun.participateNow(chr, service.context(chr,
                Track.ITEM_BURNING_PLUS, at).orElseThrow()));
        assertEquals(ActionResult.APPLIED, laterRun.participateNow(next, service.context(next,
                Track.ITEM_BURNING_PLUS, at).orElseThrow()));
        assertEquals(List.of(List.of(run.id(), chr.getId()), List.of(later.id(), next.getId())), rows(
                "SELECT run_id, character_id FROM " + ItemBurningProgress.PROGRESS_TABLE + " ORDER BY run_id"));
    }

    @Test
    public void aFullUseInventoryOrAFaultWritesNothing() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        chr.getConsumeInventory().setSlots(0);
        assertEquals(ActionResult.FULL_INVENTORY, participate(chr));
        chr.getConsumeInventory().setSlots(SLOTS);
        assertEquals(ActionResult.RETRY, failingAt(ItemBurningEquipment.FAULT_WRITTEN).participateNow(chr,
                context(chr)));

        assertEquals(0, count("SELECT COUNT(*) FROM " + BurningEventStore.ENROLLMENTS_TABLE));
        assertEquals(0, count("SELECT COUNT(*) FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertEquals(0, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getConsumeInventory().getId()));
        assertNull(box(chr));
        assertEquals(ActionResult.APPLIED, participate(chr));
    }

    @Test
    public void theBoxIssuesEightBoundWarriorPiecesInTheirIssuedState() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        List<Integer> weapons = ItemBurningEquipment.choices(chr, context(chr));
        assertTrue("a Hero may wear several Challenger weapons: " + weapons, weapons.size() > 1);
        SetItemInfo warrior = EtcData.getSetItemInfoById(WARRIOR_SET);
        assertTrue(warrior.getItemIds().containsAll(weapons));
        assertEquals("a pick is needed", ActionResult.INELIGIBLE, open(chr, RewardChoice.NONE));
        assertEquals("a weapon the Hero can't wear", ActionResult.INELIGIBLE, open(chr, RewardChoice.of(FILLER)));

        int weapon = weapons.get(weapons.size() - 1);
        assertEquals(ActionResult.APPLIED, open(chr, RewardChoice.of(weapon)));

        assertNull("the box is used up", box(chr));
        assertEquals(0, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getConsumeInventory().getId()));
        List<Equip> pieces = pieces(chr);
        assertEquals(PIECES, pieces.size());
        assertEquals(PIECES, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getEquipInventory().getId()
                + " AND chuc = " + ISSUED_STARS + " AND fSTR = " + HEROIC_STR));
        assertTrue(pieces.stream().anyMatch(p -> p.getItemId() == weapon));
        for (Equip piece : pieces) {
            assertEquals(WARRIOR_SET, piece.getInfo().getSetItemID());
            assertEquals(ITEMS_EXPIRE.toEpochMilli(), piece.getDateExpire().toMillis());
            assertEquals(ISSUED_STARS, piece.getChuc());
            assertEquals(HEROIC_STR, piece.getfSTR());
            boolean isWeapon = piece.getItemId() == weapon;
            assertEquals(isWeapon ? 0 : ISSUED_POTENTIAL[0], piece.getOptionBase(0));
            assertFalse(piece.isTradable());
        }
        List<Binding> stored = storedBindings(chr);
        assertEquals(PIECES, stored.size());
        assertTrue(stored.stream().allMatch(b -> b.kind() == Kind.ISSUED && b.state() == State.ACTIVE
                && b.stage() == 0));
        assertEquals(List.of(List.of("ACTIVE", WARRIOR_SET)), rows("SELECT state, set_id FROM "
                + ItemBurningProgress.PROGRESS_TABLE));

        // the corrected Warrior set: eight pieces issued, its effects top out at seven
        int most = warrior.getEffectStats().keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        assertEquals(7, most);
        Map<BaseStat, Double> seven = new HashMap<>();
        Map<BaseStat, Double> eight = new HashMap<>();
        Map<BaseStat, Double> six = new HashMap<>();
        warrior.apply(7, seven, new HashMap<>());
        warrior.apply(8, eight, new HashMap<>());
        warrior.apply(6, six, new HashMap<>());
        assertEquals(seven, eight);
        assertNotEquals(six, seven);

        assertEquals(ActionResult.ALREADY_APPLIED, equipment().openBoxNow(chr, context(chr), 1, RewardChoice.NONE));
    }

    @Test
    public void heroicAndInteractiveAndEachClassGetTheirOwnValues() throws Exception {
        Char interactive = character(USER, INTERACTIVE, HERO);
        Char magician = character(OTHER_USER, HEROIC, ARCHMAGE);
        issued(interactive);
        issued(magician);

        assertTrue(pieces(interactive).stream().allMatch(p -> p.getfSTR() == INTERACTIVE_STR));
        assertTrue(pieces(magician).stream().allMatch(p -> p.getfINT() == MAGICIAN_INT && p.getfSTR() == HEROIC_STR
                && p.getInfo().getSetItemID() == MAGICIAN_SET));
    }

    @Test
    public void onlyTheEnrolledCharacterOpensItsOwnBoxAndAFullInventoryKeepsIt() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        Char sameAccount = character(USER, HEROIC, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        long box = box(chr).getId();
        int weapon = ItemBurningEquipment.choices(chr, context(chr)).get(0);

        // another character holding a box (moved over somehow) can't open it: it isn't enrolled
        assertEquals(ActionResult.INELIGIBLE, equipment().openBoxNow(sameAccount, context(sameAccount), box,
                RewardChoice.of(weapon)));
        // a box row that isn't the one handed out
        Item other = hold(chr, ITEM_BOX, 2);
        assertEquals(ActionResult.INELIGIBLE, equipment().openBoxNow(chr, context(chr), other.getId(),
                RewardChoice.of(weapon)));
        // the account-sharable box is never the event's
        Item sharable = hold(chr, ACCOUNT_BOX, 3);
        assertEquals(ActionResult.INELIGIBLE, equipment().openBoxNow(chr, context(chr), sharable.getId(),
                RewardChoice.of(weapon)));
        chr.consumeItemFull(sharable);
        db.sql("DELETE FROM items WHERE id = " + sharable.getId());

        assertEquals(ActionResult.RETRY, failingAt(ItemBurningEquipment.FAULT_WRITTEN).openBoxNow(chr, context(chr),
                box, RewardChoice.of(weapon)));
        for (int slot = 1; slot <= SLOTS - PIECES + 1; slot++) {
            hold(chr, FILLER, slot);
        }
        assertEquals(ActionResult.FULL_INVENTORY, equipment().openBoxNow(chr, context(chr), box,
                RewardChoice.of(weapon)));
        assertEquals(0, count("SELECT COUNT(*) FROM " + ItemBurningProgress.BINDINGS_TABLE));
        assertEquals(2, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getConsumeInventory().getId()));
        assertEquals(List.of(List.of("BOX")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
    }

    @Test
    public void anUpgradeTakesEveryPieceOffAndRaisesTheWholeSetAtOnce() throws Exception {
        Char chr = character(USER, INTERACTIVE, HERO);
        issued(chr);
        List<Equip> pieces = pieces(chr);
        wear(chr, pieces.get(0), HAT);
        Equip weapon = pieces.stream().filter(p -> ItemConstants.isWeapon(p.getItemId())).findFirst().orElseThrow();
        wear(chr, weapon, WEAPON);
        // fill the Equip inventory up to one free slot: the two worn pieces don't fit
        int used = chr.getEquipInventory().getItems().size();
        List<Item> fillers = new ArrayList<>();
        for (int slot = 1; used < SLOTS - 1; slot++) {
            if (chr.getEquipInventory().getItemBySlot(slot) == null) {
                fillers.add(hold(chr, FILLER, slot));
                used++;
            }
        }

        assertEquals(ActionResult.FULL_INVENTORY, upgrade(chr, 1));
        assertEquals(2, chr.getEquippedInventory().getItems().size());
        assertEquals(List.of(List.of(0)), rows("SELECT stage FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertEquals(PIECES, count("SELECT COUNT(*) FROM items WHERE id IN (SELECT item_sn FROM "
                + ItemBurningProgress.BINDINGS_TABLE + ") AND chuc = " + ISSUED_STARS));

        chr.consumeItemFull(fillers.get(0));
        db.sql("DELETE FROM items WHERE id = " + fillers.get(0).getId());
        assertEquals(ActionResult.RETRY, failingAt(ItemBurningEquipment.FAULT_WRITTEN).upgradeNow(chr, context(chr),
                1));
        assertEquals(2, chr.getEquippedInventory().getItems().size());
        assertEquals(List.of(List.of(0)), rows("SELECT stage FROM " + ItemBurningProgress.PROGRESS_TABLE));

        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));

        assertEquals("both worn pieces were taken off", 0, chr.getEquippedInventory().getItems().size());
        assertEquals(0, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getEquippedInventory().getId()));
        int ownStr = template(weapon).getiStr();
        for (Equip piece : pieces(chr)) {
            assertEquals(template(piece).getiStr() + INTERACTIVE_STAGE_1_SCROLL_STR, piece.getiStr());
            assertEquals(1, count("SELECT COUNT(*) FROM items WHERE id = " + piece.getId() + " AND inventoryid = "
                    + chr.getEquipInventory().getId() + " AND bagIndex = " + piece.getBagIndex() + " AND iStr = "
                    + piece.getiStr()));
        }
        assertTrue(ownStr >= 0);
        assertEquals(List.of(List.of(1)), rows("SELECT stage FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertTrue(storedBindings(chr).stream().allMatch(b -> b.stage() == 1));

        assertEquals(ActionResult.ALREADY_APPLIED, upgrade(chr, 1));
        assertEquals("stages go in order", ActionResult.INELIGIBLE, upgrade(chr, 3));
        assertEquals(ActionResult.APPLIED, upgrade(chr, 2));
        assertTrue(pieces(chr).stream().allMatch(p -> p.getChuc() == WEAPON_STARS_AT_2));
        assertEquals(STAGE_2_WEAPON_BONUS[0], pieces(chr).stream().filter(p -> ItemConstants.isWeapon(p.getItemId()))
                .findFirst().orElseThrow().getOptionBonus(0));
    }

    private static Equip template(Equip equip) {
        return ItemData.getEquipDeepCopy(equip.getItemId(), false);
    }

    @Test
    public void aRestartReadsTheBindingsAndSetsAStaleSaveBackToItsStage() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        issued(chr);
        Equip piece = pieces(chr).get(0);
        wear(chr, piece, HAT);
        // an old save wrote the piece without its stars
        db.sql("UPDATE items SET chuc = 0, fSTR = 0 WHERE id = " + piece.getId());
        piece.setChuc((short) 0);
        piece.setfSTR(0);

        Char again = character(USER, HEROIC, HERO);
        again.setId(chr.getId());
        again.getEquippedInventory().setId(chr.getEquippedInventory().getId());
        again.getEquipInventory().setId(chr.getEquipInventory().getId());
        again.getConsumeInventory().setId(chr.getConsumeInventory().getId());
        for (Item item : chr.getEquippedInventory().getItems()) {
            again.getEquippedInventory().addItem(item);
        }
        for (Item item : chr.getEquipInventory().getItems()) {
            again.getEquipInventory().addItem(item);
        }
        assertFalse(again.getItemBurning().isLoaded());

        equipment().enter(again);

        assertEquals(PIECES, again.getItemBurning().bindings(run.id()).size());
        Equip reloaded = worn(again, HAT);
        assertEquals(ISSUED_STARS, reloaded.getChuc());
        assertEquals(HEROIC_STR, reloaded.getfSTR());
        assertTrue(ItemBurningEquipment.isBound(reloaded));
    }

    @Test
    public void offlineExpiryRemovesThePiecesBeforeTheirStatsCount() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        issued(chr);
        Equip piece = pieces(chr).get(0);
        wear(chr, piece, HAT);
        chr.getItemBurning().forget();

        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).enter(chr);

        assertEquals(0, chr.getEquippedInventory().getItems().size());
        assertTrue(chr.getEquipInventory().getItems().isEmpty());
        assertEquals(0, count("SELECT COUNT(*) FROM items WHERE inventoryid IN (" + chr.getEquippedInventory().getId()
                + ", " + chr.getEquipInventory().getId() + ")"));
        assertTrue(storedBindings(chr).stream().allMatch(b -> b.state() == State.EXPIRED));
        assertEquals(List.of(List.of("EXPIRED")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertFalse(ItemBurningEquipment.isBound(piece));
        chr.getEquippedInventory().recalcBaseStats(chr);
        assertEquals(0D, chr.getEquippedInventory().getBaseStats().getOrDefault(BaseStat.str, 0D),
                0D);

        // a second login finds nothing left to expire
        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).enter(chr);
        assertEquals(ActionResult.INELIGIBLE, equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS)
                .upgradeNow(chr, context(chr), 1));
    }

    @Test
    public void anUnopenedBoxExpiresToo() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));

        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).expireNow(chr, AFTER_EXPIRY);

        assertNull(box(chr));
        assertEquals(0, count("SELECT COUNT(*) FROM items WHERE inventoryid = " + chr.getConsumeInventory().getId()));
        assertEquals(List.of(List.of("EXPIRED")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
    }

    @Test
    public void zeroGetsSevenPiecesAndItsOwnLazuliCountsTowardTheSetUntilExpiry() throws Exception {
        Char chr = zero();
        Equip lazuli = worn(chr, WEAPON);
        Equip lapis = worn(chr, LAPIS_SLOT);
        int lazuliHash = lazuli.getTransactionalHash();
        assertTrue("Zero has no weapon to choose", ItemBurningEquipment.choices(chr, context(chr)).isEmpty());

        issued(chr);

        List<Equip> pieces = pieces(chr);
        assertEquals(ZERO_PIECES, pieces.size());
        assertTrue(pieces.stream().noneMatch(p -> ItemConstants.isWeapon(p.getItemId())));
        assertTrue(pieces.stream().allMatch(p -> p.getInfo().getSetItemID() == WARRIOR_SET));
        assertEquals(List.of(WEAPON), chr.getItemBurning().bindings(run.id()).stream()
                .filter(b -> b.kind() == Kind.OVERLAY).map(Binding::slot).toList());
        assertEquals(Map.of(WARRIOR_SET, 1), setPieces(chr));
        assertEquals("the weapon itself never changes", lazuliHash, lazuli.getTransactionalHash());
        assertEquals(ZERO_OWN_STARS, lazuli.getChuc());
        for (Equip weapon : List.of(lazuli, lapis)) {
            assertFalse(ItemBurningEquipment.isBound(weapon));
            for (Operation op : Operation.values()) {
                assertNull(op.name(), ItemRestrictions.refusal(weapon, op));
            }
        }

        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));
        assertEquals(ActionResult.APPLIED, upgrade(chr, 2));
        assertEquals(ZERO_OWN_STARS, lazuli.getChuc());
        assertEquals(Map.of(WARRIOR_SET, 1), setPieces(chr));

        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).expireNow(chr, AFTER_EXPIRY);

        assertTrue("the event's pieces are gone", chr.getEquipInventory().getItems().isEmpty());
        assertSame(lazuli, worn(chr, WEAPON));
        assertEquals(ZERO_OWN_STARS, lazuli.getChuc());
        assertEquals(Map.of(), setPieces(chr));
    }

    private static String zeroSetRecord(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(41907);
        return q == null ? null : q.getQRValue();
    }

    private static void zeroSetRecord(Char chr, String value) {
        Quest q = new Quest(41907, QuestStatus.NotStarted);
        q.setQrValue(value);
        chr.getQuestManager().getQuests().put(41907, q);
    }

    @Test
    public void zeroSetRecordReachesTheClientOnIssueAndReentryAndClearsOnExpiry() throws Exception {
        Char chr = zero();
        issued(chr);
        assertEquals("1015", zeroSetRecord(chr));
        chr.getQuestManager().getQuests().remove(41907);
        chr.getItemBurning().forget();

        equipment().enter(chr);

        assertEquals("1015", zeroSetRecord(chr));
        assertTrue("the weapon reads the ordinary quest map, not quest-ex",
                chr.getQuestManager().getQuestsInProgress().stream().anyMatch(q -> q.getQRKey() == 41907));
        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).expireNow(chr, AFTER_EXPIRY);
        assertEquals("0", zeroSetRecord(chr));
        zeroSetRecord(chr, "321");
        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).enter(chr);
        assertEquals("later entry must not erase a replacement set", "321", zeroSetRecord(chr));
    }

    @Test
    public void zeroSetRecordRestoresItsPreviousValueFromTheCommittedBinding() throws Exception {
        Char chr = zero();
        zeroSetRecord(chr, "321");
        issued(chr);
        assertEquals("1015", zeroSetRecord(chr));
        chr.getItemBurning().forget();
        equipment().enter(chr);

        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).expireNow(chr, AFTER_EXPIRY);

        assertEquals("321", zeroSetRecord(chr));
        assertEquals(ZERO_OWN_STARS, worn(chr, WEAPON).getChuc());
    }

    @Test
    public void zeroSetRecordClearsOnEarlyReleaseAndStaysClearedAfterReload() throws Exception {
        Char chr = interactiveZero();
        assertEquals("1015", zeroSetRecord(chr));

        assertTrue(equipment().setEffect(chr, worn(chr, WEAPON)));

        assertEquals("0", zeroSetRecord(chr));
        chr.getItemBurning().forget();
        equipment().enter(chr);
        assertEquals("0", zeroSetRecord(chr));
        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));
        assertEquals("0", zeroSetRecord(chr));
    }

    @Test
    public void aFailedZeroBoxOpenLeavesItsPreviousSetRecordUntouched() throws Exception {
        Char chr = zero();
        zeroSetRecord(chr, "321");
        assertEquals(ActionResult.APPLIED, participate(chr));

        assertEquals(ActionResult.RETRY, failingAt(ItemBurningEquipment.FAULT_WRITTEN).openBoxNow(chr,
                context(chr), box(chr).getId(), RewardChoice.NONE));

        assertEquals("321", zeroSetRecord(chr));
        assertTrue(storedBindings(chr).isEmpty());
        assertNotNull(box(chr));
    }

    @Test
    public void olderZeroBindingsWithoutASnapshotClearTheProjectedSetOnOfflineExpiry() throws Exception {
        Char chr = zero();
        issued(chr);
        db.sql("UPDATE " + ItemBurningProgress.BINDINGS_TABLE + " SET snapshot = NULL WHERE kind = 'OVERLAY'");
        chr.getItemBurning().forget();

        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).enter(chr);

        assertEquals("0", zeroSetRecord(chr));
        assertEquals(ZERO_OWN_STARS, worn(chr, WEAPON).getChuc());
    }

    @Test
    public void zeroReentryRepairsASetValuePreviouslySentOnlyAsQuestEx() throws Exception {
        Char chr = zero();
        issued(chr);
        zeroSetRecord(chr, "1015"); // first F-19 build wrote the value with NotStarted status

        equipment().enter(chr);

        assertEquals("1015", zeroSetRecord(chr));
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(41907).getStatus());
    }

    private static Map<Integer, Integer> setPieces(Char chr) {
        Map<Integer, Integer> count = new HashMap<>();
        ItemBurningEquipment.addSetPieces(chr, count);
        return count;
    }

    @Test
    public void zeroOpensTheBoxWithoutItsWeaponsWornAndTheSetCountsOnlyAWornLazuli() throws Exception {
        Char chr = character(USER, HEROIC, ZERO);
        chr.getQuestManager().getQuests().put(ZERO_PREREQUISITE_QUEST,
                new Quest(ZERO_PREREQUISITE_QUEST, QuestStatus.Completed));
        assertEquals(ActionResult.APPLIED, participate(chr));
        assertEquals(ActionResult.APPLIED, open(chr, RewardChoice.NONE));
        assertEquals(ZERO_PIECES, pieces(chr).size());
        assertEquals(Map.of(), setPieces(chr));
    }

    private static final int OWN_POTENTIAL = 20041;

    /** what the character was told, for every character this test makes */
    private final List<String> said = new ArrayList<>();
    private final List<String> offenses = new ArrayList<>();
    /** what was sent to the characters this test makes */
    private final List<OutPacket> sent = new ArrayList<>();
    /** An Interactive Zero with its own Lapis and Lazuli worn (an Epic potential of their own) and its pieces out. */
    private Char interactiveZero() throws Exception {
        Char chr = zero(INTERACTIVE);
        issued(chr);
        assertEquals(Map.of(WARRIOR_SET, 1), setPieces(chr));
        return chr;
    }

    @Test
    public void anExpiryWithZerosWeaponGoneEndsTheSetEffectOnce() throws Exception {
        Char chr = interactiveZero();
        Equip lazuli = worn(chr, WEAPON);
        chr.getEquippedInventory().removeItem(lazuli, false);
        db.sql("DELETE FROM items WHERE id = " + lazuli.getId());
        ItemBurningEquipment late = equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS);

        late.expireNow(chr, AFTER_EXPIRY);

        assertEquals(List.of(List.of("EXPIRED")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
        assertTrue(storedBindings(chr).stream().allMatch(b -> b.state() == State.EXPIRED));
        late.expireNow(chr, AFTER_EXPIRY);
    }

    private static final String BOUND_REFUSAL = "Item Burning equipment can't be";
    private static final int POTION = 2000000;
    private static final int SOUL_ENCHANTER = ItemConstants.SOUL_ENCHANTER_BASE_ID;

    private static InPacket packet(Object... parts) {
        OutPacket out = new OutPacket();
        for (Object part : parts) {
            if (part instanceof Byte b) {
                out.encodeByte(b);
            } else if (part instanceof Short s) {
                out.encodeShort(s);
            } else if (part instanceof Long l) {
                out.encodeLong(l);
            } else if (part instanceof String s) {
                out.encodeString(s);
            } else {
                out.encodeInt((Integer) part);
            }
        }
        return new InPacket(out.getData());
    }

    private static Client client(Char chr) {
        Client client = new Client(null, new byte[4], new byte[4]);
        client.setChr(chr);
        return client;
    }

    private static Object call(Class<?> owner, String name, Object... args) throws Exception {
        for (Method m : owner.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(null, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    private interface Action {
        void run() throws Exception;
    }

    /** What an operation must leave alone: each item's saved state, where it is, and the Use and Equip contents. */
    private static String state(Char chr, Item... items) {
        StringBuilder sb = new StringBuilder();
        for (Item item : items) {
            sb.append(item.getId()).append(':').append(item.getTransactionalHash()).append('@').append(item.getInvType())
                    .append(item.getBagIndex()).append(';');
        }
        for (InvType type : List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME)) {
            sb.append(type).append(chr.getInventoryByType(type).getItems().stream().map(i -> i.getId() + "x"
                    + i.getQuantity()).sorted().toList());
        }
        return sb.toString();
    }

    private void refused(String what, Char chr, boolean told, Action action, Item... items) throws Exception {
        refused(what, chr, told ? BOUND_REFUSAL : null, action, items);
    }

    /** @param reason how the player's message starts, null when the handler says nothing */
    private void refused(String what, Char chr, String reason, Action action, Item... items) throws Exception {
        String before = state(chr, items);
        int offenseCount = offenses.size();
        said.clear();
        action.run();
        assertEquals(what + " changed nothing", before, state(chr, items));
        assertEquals(what + " is no offense", offenseCount, offenses.size());
        if (reason != null) {
            assertTrue(what + " says why: " + said, said.stream().anyMatch(s -> s.startsWith(reason)));
        }
    }

    /** A connection in the character's own world (a test world isn't registered with the server). */
    private static Client worldClient(Char chr) {
        Client c = new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return chr.getWorld(); }
            @Override public void write(Packet msg) { }
        };
        c.setChr(chr);
        return c;
    }

    /** A character in a town field, so the handlers that read the field find one. */
    private static void inTown(Char chr) {
        chr.setField(new Field(100000000) {
            @Override public FieldInfo getInfo() { return new FieldInfo(100000000); }
        });
    }

    /** An Interactive Hero with its Challenger pieces, a hat worn; slot 1 of Use holds a potion. */
    private Char interactiveHero() throws Exception {
        Char chr = character(USER, INTERACTIVE, HERO);
        issued(chr);
        wear(chr, pieces(chr).get(0), HAT);
        hold(chr, POTION, 1);
        return chr;
    }

    private static Equip heldPiece(Char chr) {
        return (Equip) chr.getEquipInventory().getItems().stream().filter(ItemBurningEquipment::isBound)
                .filter(i -> !ItemConstants.isWeapon(i.getItemId())).findFirst().orElseThrow();
    }

    private static Equip weaponPiece(Char chr) {
        return (Equip) chr.getEquipInventory().getItems().stream().filter(ItemBurningEquipment::isBound)
                .filter(i -> ItemConstants.isWeapon(i.getItemId())).findFirst().orElseThrow();
    }

    @Test
    public void everyItemOperationRefusesBoundPiecesAndACopyStaysUnbound() throws Exception {
        Char chr = character(USER, HEROIC, HERO);
        issued(chr);
        Equip piece = pieces(chr).get(0);

        for (Operation op : Operation.values()) {
            assertNotNull(op.name(), ItemRestrictions.refusal(piece, op));
        }
        assertFalse("trade, merchants, Duey, auction: the piece's own data", piece.isTradable());
        assertTrue("star force", piece.cannotBeEnhanced(chr));

        // a copy (a duplicated row) isn't the bound item: only its data's own flags hold it
        Equip copy = piece.deepCopy();
        copy.setInventory(chr.getEquipInventory());
        assertFalse(ItemBurningEquipment.isBound(copy));
        for (Operation op : Operation.values()) {
            assertNull(op.name(), ItemRestrictions.refusal(copy, op));
        }
        assertFalse(copy.isTradable());

        Item filler = hold(chr, FILLER, SLOTS);
        for (Operation op : Operation.values()) {
            assertNull(op.name(), ItemRestrictions.refusal(filler, op));
        }
    }

    /** a Root Abyss hat whose box says it can't be enhanced, and an AbsoLab bow; both have exceptUpgrade data */
    private static final int ROOT_ABYSS_HAT = 1006425;
    private static final int ABSOLAB_BOW = 1452260;

    /** 271.5's list of equips that can't be enhanced isn't v272's: only a bound piece is refused here. */
    @Test
    public void theRestrictedRootAbyssPiecesRefuseEveryEnhancementAndOrdinaryOnesDont() throws Exception {
        Char chr = character(USER, INTERACTIVE, HERO);
        Equip hat = (Equip) hold(chr, ROOT_ABYSS_HAT, 2);
        Equip bow = (Equip) hold(chr, ABSOLAB_BOW, 3);
        assertTrue("the hat's data has exceptUpgrade", hat.getInfo().isExceptUpgrade());
        assertTrue("so does the bow's", bow.getInfo().isExceptUpgrade());
        for (Equip equip : List.of(hat, bow)) {
            for (Operation op : Operation.values()) {
                assertNull(equip.getItemId() + " " + op, ItemRestrictions.refusal(equip, op));
            }
            assertTrue(AutoEnhanceModule.canFlame(equip));
        }
    }

    private static final long STAR_FORCE_MESOS = 10_000_000_000L;

    /**
     * The Star Force window's display and result requests, on a Heroic world (where leftover upgrade slots don't stop
     * Star Force): refused with nothing changed and no mesos taken.
     */
    private void starForceWindowRefuses(String what, Char chr, Equip equip, String reason) throws Exception {
        Client c = worldClient(chr);
        short pos = (short) equip.getBagIndex();
        chr.getAvatarData().getCharacterStat().setMoney(STAR_FORCE_MESOS);
        refused(what + ": the Star Force window", chr, reason, () -> ItemHandler
                .handleUserEquipmentEnchantWithSingleUIRequest(c, packet((byte) EquipmentEnchantType.HyperUpgradeDisplay
                        .getVal(), (int) pos, (byte) 0)), equip);
        for (EquipmentEnchantType type : List.of(EquipmentEnchantType.HyperUpgradeResult,
                EquipmentEnchantType.HyperUpgradeExtra)) {
            refused(what + ": Star Force " + type, chr, reason, () -> ItemHandler
                    .handleUserEquipmentEnchantWithSingleUIRequest(c, packet((byte) type.getVal(), 0, (int) pos, 0, 0,
                            (byte) 0, (byte) 0, (byte) 0, (byte) 0, "", 0, 0, 0)), equip);
        }
        assertEquals(what + ": no mesos taken", STAR_FORCE_MESOS, chr.getMoney());
    }

    @Test
    public void theStarForceWindowRefusesLockedAndBoundItemsOnAHeroicWorld() throws Exception {
        Char bound = character(USER, HEROIC, HERO);
        assertTrue(bound.getWorld().isReboot());
        issued(bound);
        starForceWindowRefuses("a bound Item Burning piece", bound, heldPiece(bound), BOUND_REFUSAL);
    }

    @Test
    public void eachTouchedHandlerRefusesABoundPieceAndChangesNothing() throws Exception {
        Char chr = interactiveHero();
        Equip piece = heldPiece(chr);
        Equip weapon = weaponPiece(chr);
        Item potion = chr.getConsumeInventory().getItemBySlot(1);
        short pos = (short) piece.getBagIndex();
        short wpos = (short) weapon.getBagIndex();
        inTown(chr);
        Client c = client(chr);

        // v272's own check: the piece's data refuses a drop
        refused("drop", chr, false, () -> InventoryHandler.moveSlot(chr, InvType.EQUIP, pos, (short) 0, 1), piece);
        refused("NPC sale", chr, true, () -> ShopModule.handleShopSell(chr, packet(pos, piece.getItemId(), 1),
                new NpcShopDlg()), piece);
        assertTrue("nothing to buy back", chr.getBuyBack().isEmpty());
        Trunk trunk = new Trunk(SLOTS);
        refused("storage", chr, false, () -> NpcHandlerModule.handleTrunkPutItem(packet(pos, piece.getItemId(), 1),
                chr, trunk), piece);
        assertTrue(trunk.getItems().isEmpty());
        refused("Star Force", chr, false, () -> assertFalse(ItemHandlerModule.enhanceItem(chr, piece, false, false)),
                piece);
        refused("the enhance window's scroll", chr, true, () -> ItemHandler.handleUserEquipmentEnchantWithSingleUIRequest(
                c, packet((byte) EquipmentEnchantType.ScrollUpgradeRequest.getVal(), 0, pos, 0)), piece);
        refused("a scroll", chr, true, () -> ItemUpgradeHandler.handleUserUpgradeItemUseRequest(c, packet(0, (short) 1,
                (short) 1, pos, (short) 0, (byte) 0)), piece, potion);
        refused("a Star Force scroll", chr, true, () -> ItemUpgradeHandler.handleUserHyperUpgradeItemUseRequest(chr,
                packet(0, (short) 1, pos)), piece, potion);
        refused("a potential scroll", chr, true, () -> ItemUpgradeHandler.handleUserItemOptionUpgradeItemUseRequest(c,
                packet(0, (short) 1, pos, (byte) 0)), piece, potion);
        refused("a bonus potential scroll", chr, true, () -> ItemUpgradeHandler
                .handleUserAdditionalOptUpgradeItemUseRequest(c, packet(0, (short) 1, pos, (byte) 0)), piece, potion);
        refused("a bonus potential slot", chr, true, () -> ItemUpgradeHandler
                .handleUserAdditionalSlotExtendItemUseRequest(chr, packet(0, (short) 1, pos)), piece, potion);
        refused("a potential slot", chr, true, () -> ItemUpgradeHandler.handleUserItemSlotExtendItemUseRequest(chr,
                packet(0, (short) 1, pos)), piece, potion);
        refused("a golden hammer", chr, true, () -> ItemUpgradeHandler.handleGoldHammerRequest(chr, packet(0, 1, POTION,
                (int) InvType.EQUIP.getVal(), (int) pos)), piece, potion);
        refused("an assist scroll", chr, true, () -> ItemUpgradeHandler.handleUserUpgradeAssistItemUseRequest(c,
                packet(0, (short) 1, (short) InvType.EQUIP.getVal(), pos, (byte) 0)), piece, potion);
        refused("a flame", chr, true, () -> ItemUpgradeHandler.handleUserExItemUpgradeItemUseRequest(c, packet(0, 1,
                (short) 1, POTION, pos, (byte) 0, (byte) 1)), piece, potion);
        refused("the meso flame", chr, true, () -> ItemUpgradeHandler.handleUserExItemUpgradeItemUseRequest(c,
                packet(0, 1, (short) 1, -POTION, pos, (byte) 0, (byte) 1)), piece, potion);
        Item cube = hold(chr, ItemConstants.OCCULT_CUBE, 3);
        refused("a cube", chr, true, () -> ItemHandler.handleUserFreeMiracleCubeItemUseRequest(c,
                packet(0, (short) 3, pos)), piece, cube);
        Item bonusCube = hold(chr, ItemConstants.OCCULT_CUBE, 4);
        refused("a bonus cube", chr, true, () -> ItemHandler.handleUserBonusBrightCubeItemUseRequest(c,
                packet(0, ItemConstants.OCCULT_CUBE, (short) 4, pos, 0, (byte) 1)), piece, bonusCube);
        refused("Exceptional Enhancement", chr, false, () -> ExceptionalEnchantModule.enhance(chr, pos, 0), piece);
        Item sword = hold(chr, FILLER, SLOTS);
        refused("Equipment Transfer", chr, true, () -> ItemUpgradeHandler.handleUserToadsHammerRequest(chr,
                packet((short) 1, wpos, (short) sword.getBagIndex())), weapon, sword);
        refused("disassembly", chr, false, () -> EquipExtraction.handle(chr, packet(0, 1, EquipExtraction.EXTRACT_RECIPE,
                piece.getItemId(), 0L, (int) pos, (int) pos, (int) pos)), piece);
        Item karma = ItemData.getItemDeepCopy(ItemConstants.SCISSORS_OF_KARMA);
        refused("Scissors of Karma", chr, false, () -> call(ItemHandlerModule.class, "handleScissorsOfKarma", chr,
                (int) pos, karma), piece);
        Item platinum = ItemData.getItemDeepCopy(ItemConstants.PLATINUM_SCISSORS_OF_KARMA);
        refused("Platinum Scissors of Karma", chr, true, () -> call(ItemHandlerModule.class,
                "handlePlatinumScissorsOfKarma", packet(0, (int) pos), chr, platinum), piece);
        Item guard = ItemData.getItemDeepCopy(ItemConstants.ITEM_GUARD);
        refused("an Item Guard", chr, true, () -> call(ItemHandlerModule.class, "useItemGuard", chr,
                (int) InvType.EQUIP.getVal(), (int) pos, guard), piece);
        Item anvil = ItemData.getItemDeepCopy(ItemConstants.FUSION_ANVIL);
        refused("a Fusion Anvil", chr, false, () -> call(ItemHandlerModule.class, "handleFusionAnvil",
                packet((int) pos, (int) pos), chr, anvil), piece);
        assertTrue(said.stream().anyMatch(s -> s.contains("appearance or soul")));
        Item enchanter = hold(chr, SOUL_ENCHANTER, 2);
        refused("a Soul Enchanter", chr, false, () -> ItemHandler.handleUserItemSkillSocketUpdateItemUseRequest(c,
                packet(0, (short) 2, wpos)), weapon, enchanter);
        // the worn hat: what auto-enhance and auto-gear offer leaves it out
        Equip hat = worn(chr, HAT);
        assertTrue(AutoEnhanceModule.getPlans(chr).stream().noneMatch(p -> p.equip == hat));
        assertTrue(AutoEnhanceModule.getPotentialCandidates(chr, false).stream().noneMatch(e -> e == hat));
        refused("auto potential", chr, false, () -> assertNotNull(AutoEnhanceModule.addPotential(chr, hat, false)), hat);
        refused("auto flame", chr, false, () -> assertNotNull(AutoEnhanceModule.flame(chr, hat, true)), hat);
        assertFalse(AutoEnhanceModule.canFlame(hat));
    }

    @Test
    public void zerosOwnWeaponsStillGrowAndKeepCountingTowardTheSet() throws Exception {
        Char chr = interactiveZero();
        Equip lazuli = worn(chr, WEAPON);
        hold(chr, ZeroHandler.getReqItemByNextRank(ZERO_RANK + 1), 1);

        ZeroHandler.handleInheritanceUpgradeRequest(chr, packet(lazuli.getItemId(), (byte) 1));

        Equip grown = worn(chr, WEAPON);
        assertNotSame(lazuli, grown);
        assertEquals(lazuli.getItemId() + 1, grown.getItemId());
        assertEquals(ZERO_OWN_STARS, grown.getChuc());
        assertEquals(Map.of(WARRIOR_SET, 1), setPieces(chr));
        assertTrue(AutoEnhanceModule.canFlame(grown));
    }

    @Test
    public void aSoulEnchanterOnZerosWeaponEndsTheSetEffectForGood() throws Exception {
        Char chr = interactiveZero();
        Equip lazuli = worn(chr, WEAPON);
        hold(chr, SOUL_ENCHANTER, 1);

        ItemHandler.handleUserItemSkillSocketUpdateItemUseRequest(client(chr), packet(0, (short) 1, (short) -WEAPON));

        assertSame(lazuli, worn(chr, WEAPON));
        assertEquals(ZERO_OWN_STARS, lazuli.getChuc());
        assertEquals(Map.of(), setPieces(chr));
        assertEquals(List.of(List.of("RELEASED")), rows("SELECT state FROM " + ItemBurningProgress.BINDINGS_TABLE
                + " WHERE kind = 'OVERLAY'"));
        assertEquals(ZERO_PIECES, pieces(chr).size());
        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));
        assertEquals("a later stage doesn't bring it back", Map.of(), setPieces(chr));
        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).expireNow(chr, AFTER_EXPIRY);
        assertTrue(chr.getEquipInventory().getItems().isEmpty());
    }

    @Test
    public void aLookOnABoundPieceIsRefusedWithOneMessage() throws Exception {
        Char hero = character(USER, INTERACTIVE, HERO);
        issued(hero);
        Equip hat = pieces(hero).stream().filter(p -> p.getItemId() / 10000 == ROOT_ABYSS_HAT / 10000).findFirst()
                .orElseThrow();
        wear(hero, hat, HAT);
        Item look = hold(hero, ROOT_ABYSS_HAT, SLOTS);
        said.clear();
        String answer = TransmogModule.applyLook(hero, hat.getBagIndex(), look.getItemId());
        assertTrue(answer, answer.startsWith(BOUND_REFUSAL));
        assertEquals("the dialog says it, nothing else does", List.of(), said);
        assertFalse(TransmogModule.hasLook(hat));
    }

    @Test
    public void zerosOwnLookBackKeepsTheSetEffect() throws Exception {
        Char zero = interactiveZero();
        Equip lazuli = worn(zero, WEAPON);
        // a look it had before the run
        lazuli.getOptions().set(6, (ItemConstants.SHARP_SHADOW + ZERO_RANK + 1) % 10000);
        // a copy of the weapon itself is what offers its own look
        hold(zero, lazuli.getItemId(), SLOTS);
        TransmogModule.applyLook(zero, lazuli.getBagIndex(), lazuli.getItemId());
        assertFalse("its own look is back", TransmogModule.hasLook(lazuli));
        assertEquals(Map.of(WARRIOR_SET, 1), setPieces(zero));
        assertEquals(List.of(List.of("ACTIVE")), rows("SELECT state FROM " + ItemBurningProgress.BINDINGS_TABLE
                + " WHERE kind = 'OVERLAY'"));
    }

    @Test
    public void fusingAZeroIgnitiaPieceEndsTheSetEffect() throws Exception {
        Char chr = interactiveZero();
        Equip lazuli = worn(chr, WEAPON);
        // a look to copy: another Lazuli in the Equip inventory
        hold(chr, ItemConstants.SHARP_SHADOW + ZERO_RANK + 1, SLOTS);

        TransmogModule.applyLook(chr, lazuli.getBagIndex(), ItemConstants.SHARP_SHADOW + ZERO_RANK + 1);

        assertSame(lazuli, worn(chr, WEAPON));
        assertTrue("the look is on", TransmogModule.hasLook(lazuli));
        assertEquals(Map.of(), setPieces(chr));
        assertEquals(List.of(List.of("RELEASED")), rows("SELECT state FROM " + ItemBurningProgress.BINDINGS_TABLE
                + " WHERE kind = 'OVERLAY'"));
        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));
        assertEquals("a later stage doesn't bring it back", Map.of(), setPieces(chr));
    }

    @Test
    public void aBoundPieceCannotBeStoredOnANonHeroicWorld() throws Exception {
        Char chr = character(USER, INTERACTIVE, HERO);
        assertFalse(chr.getWorld().isReboot());
        issued(chr);
        Equip piece = heldPiece(chr);
        Trunk trunk = new Trunk(SLOTS);

        refused("storage", chr, false, () -> NpcHandlerModule.handleTrunkPutItem(packet((short) piece.getBagIndex(),
                piece.getItemId(), 1), chr, trunk), piece);
        assertTrue(trunk.getItems().isEmpty());

        // an unbound equip of the same item is stored as on v272, and Store All then looks at the piece too
        hold(chr, piece.getItemId(), SLOTS);
        NpcHandlerModule.handleTrunkPutItem(packet((short) SLOTS, piece.getItemId(), 1), chr, trunk);
        assertEquals(1, trunk.getItems().size());
        assertNull(chr.getEquipInventory().getItemBySlot(SLOTS));
        refused("Store All", chr, false, () -> NpcHandlerModule.handleTrunkStoreAll(packet(0), chr, trunk), piece);
        assertEquals(1, trunk.getItems().size());
        assertSame(piece, chr.getEquipInventory().getItemBySlot(piece.getBagIndex()));
    }

    @Test
    public void aBoundPieceRefusesEnhancement() throws Exception {
        Char chr = interactiveHero();
        Equip piece = heldPiece(chr);
        Item potion = chr.getConsumeInventory().getItemBySlot(1);
        short pos = (short) piece.getBagIndex();
        inTown(chr);
        Client c = worldClient(chr);
        chr.getAvatarData().getCharacterStat().setMoney(STAR_FORCE_MESOS);

        assertTrue("Star Force", piece.cannotBeEnhanced(chr));
        refused("Star Force", chr, false, () -> assertFalse(ItemHandlerModule.enhanceItem(chr, piece, false, false)),
                piece);
        refused("the Star Force window", chr, true, () -> ItemHandler.handleUserEquipmentEnchantWithSingleUIRequest(c,
                packet((byte) EquipmentEnchantType.HyperUpgradeDisplay.getVal(), (int) pos, (byte) 0)), piece);
        refused("a flame", chr, true, () -> ItemUpgradeHandler.handleUserExItemUpgradeItemUseRequest(c, packet(0, 1,
                (short) 1, POTION, pos, (byte) 0, (byte) 1)), piece, potion);
        refused("the meso flame", chr, true, () -> ItemUpgradeHandler.handleUserExItemUpgradeItemUseRequest(c,
                packet(0, 1, (short) 1, -POTION, pos, (byte) 0, (byte) 1)), piece, potion);
        refused("a scroll", chr, true, () -> ItemUpgradeHandler.handleUserUpgradeItemUseRequest(c, packet(0, (short) 1,
                (short) 1, pos, (short) 0, (byte) 0)), piece, potion);
        refused("a potential scroll", chr, true, () -> ItemUpgradeHandler.handleUserItemOptionUpgradeItemUseRequest(c,
                packet(0, (short) 1, pos, (byte) 0)), piece, potion);
        Item cube = hold(chr, ItemConstants.OCCULT_CUBE, 3);
        refused("a cube", chr, true, () -> ItemHandler.handleUserFreeMiracleCubeItemUseRequest(c,
                packet(0, (short) 3, pos)), piece, cube);
        assertEquals("no mesos taken", STAR_FORCE_MESOS, chr.getMoney());
    }

    @Test
    public void anUnboundCopyOfTheSameItemIsUnaffected() throws Exception {
        Char chr = character(USER, INTERACTIVE, HERO);
        issued(chr);
        Equip bound = pieces(chr).stream().filter(e -> e.getItemId() == V272_CHALLENGER_SHOES).findFirst()
                .orElseThrow();
        Equip same = (Equip) hold(chr, V272_CHALLENGER_SHOES, SLOTS);
        assertFalse(ItemBurningEquipment.isBound(same));
        for (Operation op : Operation.values()) {
            assertNotNull(op.name(), ItemRestrictions.refusal(bound, op));
            assertNull(op.name(), ItemRestrictions.refusal(same, op));
        }
        assertTrue(AutoEnhanceModule.canFlame(same));
        assertFalse(AutoEnhanceModule.canFlame(bound));

        Trunk trunk = new Trunk(SLOTS);
        NpcHandlerModule.handleTrunkPutItem(packet((short) SLOTS, V272_CHALLENGER_SHOES, 1), chr, trunk);
        assertEquals("the unbound copy is stored as on v272", 1, trunk.getItems().size());
        NpcHandlerModule.handleTrunkPutItem(packet((short) bound.getBagIndex(), V272_CHALLENGER_SHOES, 1), chr, trunk);
        assertEquals("the bound one isn't", 1, trunk.getItems().size());

        // a cube on the bound piece is refused without an offense; on the copy v272's own check (no potential) holds
        Client c = worldClient(chr);
        Item cube = hold(chr, ItemConstants.OCCULT_CUBE, 3);
        refused("a cube on the bound piece", chr, true, () -> ItemHandler.handleUserFreeMiracleCubeItemUseRequest(c,
                packet(0, (short) 3, (short) bound.getBagIndex())), bound, cube);
        Equip another = (Equip) hold(chr, V272_CHALLENGER_SHOES, SLOTS + 1);
        int before = offenses.size();
        said.clear();
        ItemHandler.handleUserFreeMiracleCubeItemUseRequest(c, packet(0, (short) 3, (short) another.getBagIndex()));
        assertEquals("the copy goes through v272's no-potential check " + said, before + 1, offenses.size());
        assertTrue("and isn't told it is bound: " + said, said.stream().noneMatch(s -> s.startsWith(BOUND_REFUSAL)));
    }

    private static final int BROAD_SABER = 1402289;
    private static final int GLOVES = 8;
    private static final int SHOULDER = 51;

    /** @return the shipped rules with their two open rows closed for the test: the box resolved, one crest row */
    private BurningEventData shippedOpened() throws Exception {
        Path dir = folder.newFolder("shipped").toPath();
        for (String table : List.of("rules", "rewards", "tera", "stages", "equipment")) {
            String name = BurningEventData.PROFILE_ID + "-" + table + ".tsv";
            String text = Files.readString(BurningEventData.DIR.resolve(name), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve(name), text.replace("\tAMBIGUOUS\tI-10", "\tRESOLVED\tI-10"),
                    StandardCharsets.UTF_8);
        }
        Files.writeString(dir.resolve(BurningEventData.PROFILE_ID + "-crests.tsv"),
                "boss\tdifficulty\tcrest\tstatus\tmanifest\nZakum\tChaos\t1\tRESOLVED\tI-40\n",
                StandardCharsets.UTF_8);
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    private Equip piece(Char chr, int slot) {
        int gender = chr.getAvatarData().getCharacterStat().getGender();
        return pieces(chr).stream().filter(p -> ItemConstants.getBodyPartFromItem(p.getItemId(), gender) == slot)
                .findFirst().orElseThrow();
    }

    private static List<Integer> potential(Equip e) {
        return List.of(e.getOptionBase(0), e.getOptionBase(1), e.getOptionBase(2));
    }

    @Test
    public void theShippedPresetsMakeTheOwnersInteractiveWarriorPieces() throws Exception {
        schedule(shippedOpened());
        Char chr = character(USER, INTERACTIVE, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        assertTrue(ItemBurningEquipment.choices(chr, context(chr)).contains(BROAD_SABER));
        assertEquals(ActionResult.APPLIED, open(chr, RewardChoice.of(BROAD_SABER)));

        // the weapon as the KMS Ren tooltip shows it: base 205, flame 46, nine 70% traces ATT +45 and STR +18, STR +40
        // from 15 stars, Epic IED 15% / ATT 4% / ATT 4% at Lv160, Boss 6% Damage 3% All Stats 3%
        Equip weapon = piece(chr, WEAPON);
        assertEquals(205 + 45, weapon.getiPad());
        assertEquals(46, weapon.getfATT());
        assertEquals(60 + 18, weapon.getiStr());
        assertEquals(15, weapon.getChuc());
        assertEquals(40, weapon.getEnchantStat(EnchantStat.STR));
        assertEquals("GMS: floor(ATT / 50) + 1 per star on 205 + 45", 96, weapon.getEnchantStat(EnchantStat.PAD));
        assertEquals(255, weapon.getEnchantStat(EnchantStat.MHP));
        assertEquals(255, weapon.getEnchantStat(EnchantStat.MMP));
        assertEquals(List.of(20291, 10051, 10051), potential(weapon));
        assertEquals(List.of(6, 3, 3), List.of((int) weapon.getfBoss(), (int) weapon.getfDamage(),
                (int) weapon.getfAllStat()));
        // the Lv150 hat: 12 traces of STR +4 / HP +70 / DEF +5 and one ATT, its class flames, STR +40 from 15 stars
        Equip hat = piece(chr, HAT);
        Equip hatData = ItemData.getEquipDeepCopy(hat.getItemId(), false);
        assertEquals(hatData.getiStr() + 48, hat.getiStr());
        assertEquals(hatData.getiMaxHp() + 840, hat.getiMaxHp());
        assertEquals(hatData.getiPad() + 1, hat.getiPad());
        assertEquals(List.of(36, 12, 3, 3), List.of((int) hat.getfSTR(), (int) hat.getfDEX(), (int) hat.getfATT(),
                (int) hat.getfAllStat()));
        assertEquals(40, hat.getEnchantStat(EnchantStat.STR));
        assertEquals(List.of(20041, 10041, 10041), potential(hat));
        Equip shoulder = piece(chr, SHOULDER);
        assertEquals("the shoulder has no flames", 0, shoulder.getfSTR() + shoulder.getfATT() + shoulder.getfAllStat());

        // 15 to 17 stars add 26 stat and 18 attack, 17 to 18 another 13 and 10, on the weapon's attack at the time
        for (int stage = 1; stage <= 3; stage++) {
            assertEquals(ActionResult.APPLIED, upgrade(chr, stage));
            weapon = piece(chr, WEAPON);
            int own = ChallengerStarForce.growth(weapon.getiPad(), 15);
            int stars = weapon.getChuc();
            assertEquals(stars == 15 ? 40 : stars == 17 ? 66 : 79, weapon.getEnchantStat(EnchantStat.STR));
            assertEquals(own + (stars == 15 ? 0 : stars == 17 ? 18 : 28), weapon.getEnchantStat(EnchantStat.PAD));
            assertEquals(255, weapon.getEnchantStat(EnchantStat.MHP));
        }
        assertEquals(18, weapon.getChuc());
    }

    @Test
    public void theShippedPresetsMakeTheOwnersHeroicMagicianPiecesThroughEveryStage() throws Exception {
        schedule(shippedOpened());
        Char chr = character(USER, HEROIC, ARCHMAGE);
        issued(chr);
        assertEquals(List.of(40, 0), List.of(piece(chr, HAT).getEnchantStat(EnchantStat.INT),
                piece(chr, HAT).getEnchantStat(EnchantStat.MAD)));
        assertEquals(List.of(40, 7), List.of(piece(chr, GLOVES).getEnchantStat(EnchantStat.INT),
                piece(chr, GLOVES).getEnchantStat(EnchantStat.MAD)));
        for (int stage = 1; stage <= 3; stage++) {
            assertEquals(ActionResult.APPLIED, upgrade(chr, stage));
            if (stage == 2) {
                assertEquals(List.of(62, 19), List.of(piece(chr, HAT).getEnchantStat(EnchantStat.INT),
                        piece(chr, HAT).getEnchantStat(EnchantStat.MAD)));
                assertEquals(List.of(66, 28), List.of(piece(chr, GLOVES).getEnchantStat(EnchantStat.INT),
                        piece(chr, GLOVES).getEnchantStat(EnchantStat.MAD)));
            }
        }
        // the later season's screenshots: Lv150 hat at 18 stars INT/LUK +73 and MATT +30, Lv160 gloves INT +79 and
        // MATT +40; Heroic has no scrolls
        Equip hat = piece(chr, HAT);
        Equip hatData = ItemData.getEquipDeepCopy(hat.getItemId(), false);
        assertEquals(hatData.getiInt(), hat.getiInt());
        assertEquals(255, hat.getEnchantStat(EnchantStat.MHP));
        assertEquals(List.of(73, 73, 30), List.of(hat.getEnchantStat(EnchantStat.INT),
                hat.getEnchantStat(EnchantStat.LUK), hat.getEnchantStat(EnchantStat.MAD)));
        assertEquals(List.of(60, 20, 5, 5), List.of((int) hat.getfINT(), (int) hat.getfLUK(), (int) hat.getfMATT(),
                (int) hat.getfAllStat()));
        assertEquals(List.of(30043, 20043, 0), potential(hat));
        Equip gloves = piece(chr, GLOVES);
        assertEquals(List.of(79, 40), List.of(gloves.getEnchantStat(EnchantStat.INT),
                gloves.getEnchantStat(EnchantStat.MAD)));
        // the recorded armor table, Lv150 (stat, attack) and Lv160 gloves (stat, attack + 7) at 19 to 22 stars
        int[][] lv150 = {{84, 42}, {95, 55}, {106, 69}, {117, 85}};
        int[][] lv160 = {{92, 46}, {105, 60}, {118, 75}, {131, 92}};
        for (int stage = 4; stage <= ITEM_STAGES; stage++) {
            assertEquals(ActionResult.APPLIED, upgrade(chr, stage));
            if (stage >= 5) {
                Equip h = piece(chr, HAT);
                Equip g = piece(chr, GLOVES);
                int[] a = lv150[stage - 5];
                int[] b = lv160[stage - 5];
                assertEquals(stage + 14, h.getChuc());
                assertEquals(List.of(a[0], a[1]), List.of(h.getEnchantStat(EnchantStat.INT),
                        h.getEnchantStat(EnchantStat.MAD)));
                assertEquals(List.of(b[0], b[1] + 7), List.of(g.getEnchantStat(EnchantStat.INT),
                        g.getEnchantStat(EnchantStat.MAD)));
            }
        }
        // finished: 22 stars (Lv150 INT +117 MATT +85; Lv160 gloves INT +131 MATT +99), Unique 9% twice
        hat = piece(chr, HAT);
        gloves = piece(chr, GLOVES);
        assertEquals(List.of(117, 85), List.of(hat.getEnchantStat(EnchantStat.INT),
                hat.getEnchantStat(EnchantStat.MAD)));
        assertEquals(List.of(131, 99), List.of(gloves.getEnchantStat(EnchantStat.INT),
                gloves.getEnchantStat(EnchantStat.MAD)));
        assertEquals(List.of(30043, 30043, 0), potential(hat));
        Equip weapon = piece(chr, WEAPON);
        assertEquals(18, weapon.getChuc());
        assertEquals(List.of(40603, 30291, 30052), potential(weapon));
        assertEquals("no bonus potential in Heroic", 0, weapon.getOptionBonus(0));
    }

    @Test
    public void aChallengerWeaponMissingFromTheAttackFlameTableClosesTheTrackAndTheBoxStays() throws Exception {
        BurningEventData opened = shippedOpened();
        assertTrue(String.join("; ", opened.blockers(Track.ITEM_BURNING_PLUS)), opened.available(Track.ITEM_BURNING_PLUS));
        schedule(opened);
        Char chr = character(USER, INTERACTIVE, HERO);
        assertEquals(ActionResult.APPLIED, participate(chr));
        Item box = box(chr);

        Path dir = folder.newFolder("gap").toPath();
        for (String table : List.of("rules", "rewards", "tera", "stages", "equipment", "crests")) {
            String name = BurningEventData.PROFILE_ID + "-" + table + ".tsv";
            Path from = folder.getRoot().toPath().resolve("shipped").resolve(name);
            Files.writeString(dir.resolve(name), Files.readString(from).replace(",205:46,", ",")
                    .replace(",205:63,", ",").replace(",205:82,", ","), StandardCharsets.UTF_8);
        }
        BurningEventData gap = BurningEventData.read(dir, BurningEventData.PROFILE_ID);

        assertFalse(gap.available(Track.ITEM_BURNING_PLUS));
        assertTrue(String.join("; ", gap.blockers(Track.ITEM_BURNING_PLUS)), gap.blockers(Track.ITEM_BURNING_PLUS)
                .stream().anyMatch(b -> b.contains("Challenger weapon " + BROAD_SABER) && b.contains("base attack 205")));
        EventContext ctx = new EventContext(run, gap, Track.ITEM_BURNING_PLUS, chr.getUserId(), chr.getId(),
                INTERACTIVE.getVal(), AT);
        assertEquals(ActionResult.INELIGIBLE, equipment().openBoxNow(chr, ctx, box.getId(),
                RewardChoice.of(BROAD_SABER)));
        assertSame(box, box(chr));
        assertEquals(1, count("SELECT COUNT(*) FROM items WHERE id = " + box.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM " + ItemBurningProgress.BINDINGS_TABLE));
        assertEquals(List.of(List.of("BOX")), rows("SELECT state FROM " + ItemBurningProgress.PROGRESS_TABLE));
    }

    private static final int WINDOW_RECORD = 102705;

    private List<byte[]> stagePackets() {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.ITEM_BURNING_PLUS_MISSION_GEAR.getValue())
                .map(OutPacket::getData).toList();
    }

    @Test
    public void theWindowGetsEveryStagesEquipmentUnderItsOwnListenerOnlyWhileThePiecesAreOut() throws Exception {
        schedule(shippedOpened());
        Char chr = character(USER, INTERACTIVE, HERO);
        ItemBurningEquipment equipment = equipment();
        assertFalse("nothing out yet", ItemBurningWindow.sendStages(chr, context(chr), equipment::previewNow));
        assertTrue(stagePackets().isEmpty());
        issued(chr);
        sent.clear();

        assertTrue(ItemBurningWindow.sendStages(chr, context(chr), equipment::previewNow));

        var p = chr.getItemBurning().participation(run.id()).orElseThrow();
        int stages = ItemBurningProfile.of(profile).stages();
        List<byte[]> got = stagePackets();
        assertEquals(stages, got.size());
        for (int stage = 0; stage < stages; stage++) {
            assertArrayEquals("stage " + stage, ItemBurningPlusPacket.stage(ItemBurningWindow.LISTENER,
                    "mission" + stage, equipment.previewNow(chr, p, stage + 1)).getData(), got.get(stage));
        }
        Quest record = chr.getQuestManager().getQuestById(WINDOW_RECORD);
        assertNotNull("the window's record is written before its stages", record);
        assertEquals("1", record.getProperty(ItemBurningWindow.STARTED));
        assertEquals("0", record.getProperty(ItemBurningWindow.STEP));

        assertEquals(ActionResult.APPLIED, upgrade(chr, 1));
        sent.clear();
        assertTrue(ItemBurningWindow.sendStages(chr, context(chr), equipment::previewNow));
        record = chr.getQuestManager().getQuestById(WINDOW_RECORD);
        assertEquals("1", record.getProperty(ItemBurningWindow.STEP));
        assertEquals("a received stage is marked", "1", record.getProperty(ItemBurningWindow.RECEIVED + 0));

        sent.clear();
        Instant later = AFTER_EXPIRY;
        equipment(() -> later, ItemBurningEquipment.NO_FAULTS).expireNow(chr, later);
        assertFalse("the pieces are gone", ItemBurningWindow.sendStages(chr, context(chr), equipment::previewNow));
        assertTrue(stagePackets().isEmpty());
    }

    /** Challenger Shoes v272's 11-stage Item Burning Plus and Challenger World give (challenger-gear.tsv row 4) */
    private static final int V272_CHALLENGER_SHOES = 1073933;
    private static final int SHOES = 7;
    /** the stars item-burning-plus-gear-272.tsv issues it with */
    private static final short V272_ISSUED_STARS = 17;
    /** what challenger-star-force.tsv gives Challenger armor in Max HP; the server's own Star Force gives shoes none */
    private static final int EVENT_STAR_HP = 255;

    @Test
    public void v272BoxPiecesUntouched() throws Exception {
        Char outside = character(USER, INTERACTIVE, HERO);
        Equip v272 = (Equip) hold(outside, V272_CHALLENGER_SHOES, 1);
        assertEquals("a Challenger set item", WARRIOR_SET, v272.getInfo().getSetItemID());
        wear(outside, v272, SHOES);
        v272.setChuc(V272_ISSUED_STARS);
        assertEquals("no run piece: the server's own Star Force stats", 0, v272.getEnchantStat(EnchantStat.MHP));
        assertEquals("no Ignitia without the run", WARRIOR_SET, IgnitiaEffects.setFor(outside, v272, WARRIOR_SET));

        // a participant: its own bound shoes take the event's stars, a v272 piece of the same item doesn't
        Char chr = character(OTHER_USER, INTERACTIVE, HERO);
        issued(chr);
        Equip bound = pieces(chr).stream().filter(e -> e.getItemId() == V272_CHALLENGER_SHOES).findFirst()
                .orElseThrow();
        Equip same = (Equip) hold(chr, V272_CHALLENGER_SHOES, SLOTS);
        same.setChuc(V272_ISSUED_STARS);
        bound.setChuc(V272_ISSUED_STARS);
        assertFalse(ItemBurningEquipment.isBound(same));
        assertEquals(0, same.getEnchantStat(EnchantStat.MHP));
        assertEquals(EVENT_STAR_HP, bound.getEnchantStat(EnchantStat.MHP));
    }

    @Test
    public void moreTimeForAStartedRunsEquipmentReachesWhatItIssuedAndNeverShortens() throws Exception {
        Char opened = character(USER, HEROIC, HERO);
        issued(opened);
        Char unopened = character(OTHER_USER, INTERACTIVE, HERO);
        assertEquals(ActionResult.APPLIED, participate(unopened));
        Instant later = ITEMS_EXPIRE.plus(Duration.ofDays(7));
        RunDraft c = run.config();

        service.edit(run.id(), run.revision(), new RunDraft(c.name(), c.worlds(), c.tracks(), c.start(), c.end(),
                c.claimDeadline(), later, c.profileId()), AT, "admin");

        assertEquals("both participations", 2, count("SELECT COUNT(*) FROM " + ItemBurningProgress.PROGRESS_TABLE
                + " WHERE expires_at_ms = " + later.toEpochMilli()));
        assertEquals("every binding", 0, count("SELECT COUNT(*) FROM " + ItemBurningProgress.BINDINGS_TABLE
                + " WHERE expires_at_ms <> " + later.toEpochMilli()));
        List<Long> sns = new ArrayList<>();
        pieces(opened).forEach(p -> sns.add(p.getId()));
        sns.add(box(unopened).getId());
        assertEquals("the pieces and the unopened box, stored", List.of(later.getEpochSecond()),
                storedExpiries(sns));

        // an offline character reads it at its next login; a save that raced the change is lengthened there
        unopened.getItemBurning().forget();
        box(unopened).setDateExpire(FileTime.fromEpochMillis(ITEMS_EXPIRE.toEpochMilli()));
        equipment(() -> AFTER_EXPIRY, ItemBurningEquipment.NO_FAULTS).enter(unopened);
        assertNotNull("past the old expiry the box stays", box(unopened));
        assertEquals(later.toEpochMilli(), box(unopened).getDateExpire().toMillis());
        assertEquals(later, unopened.getItemBurning().participation(run.id()).orElseThrow().expiresAt());

        // an online character sees it at once
        Equip piece = pieces(opened).get(0);
        piece.setDateExpire(FileTime.fromEpochMillis(ITEMS_EXPIRE.toEpochMilli()));
        BurningEventExpiry.publish(new BurningEventExpiry.Extended(later, Map.of(opened.getId(),
                Set.of(piece.getId()))), id -> id == opened.getId() ? opened : null);
        assertEquals(later.toEpochMilli(), piece.getDateExpire().toMillis());
        assertEquals(later, opened.getItemBurning().participation(run.id()).orElseThrow().expiresAt());

        // never shorter: an earlier date is refused, and a direct call with one moves nothing
        run = service.runs().stream().filter(r -> r.id() == run.id()).findFirst().orElseThrow();
        RunDraft now = run.config();
        assertThrows(BurningEventRefusal.class, () -> service.edit(run.id(), run.revision(), new RunDraft(
                now.name(), now.worlds(), now.tracks(), now.start(), now.end(), now.claimDeadline(), ITEMS_EXPIRE,
                now.profileId()), AT, "admin"));
        try (Connection con = open()) {
            assertEquals(BurningEventExpiry.Extended.NONE, BurningEventExpiry.extend(con, run, profile, later,
                    ITEMS_EXPIRE, AT));
            con.rollback();
        }
        assertEquals(List.of(later.getEpochSecond()), storedExpiries(sns));
    }

    /** @return the distinct stored expiries of those item rows, in epoch seconds */
    private List<Long> storedExpiries(List<Long> sns) throws Exception {
        List<Long> res = new ArrayList<>();
        try (Connection con = open(); var ps = con.prepareStatement("SELECT DISTINCT dateexpire FROM items WHERE id IN ("
                + sns.stream().map(String::valueOf).collect(Collectors.joining(", ")) + ")");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                res.add(FileTimeConverter.fromDbColumn(rs.getTimestamp(1)).toMillis() / 1000);
            }
            con.rollback();
        }
        return res;
    }
}
