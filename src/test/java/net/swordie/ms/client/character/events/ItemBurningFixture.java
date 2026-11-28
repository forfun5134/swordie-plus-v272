package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RewardChoice;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.ItemDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static net.swordie.ms.world.events.BurningEventTestProfile.ITEM_PREREQUISITE_QUEST;
import static org.junit.Assert.assertEquals;

/**
 * Stored characters and an Item Burning Plus run in both world types on the burning test schema, within one id range
 * a test class owns, for the mission and Ignitia tests.
 */
final class ItemBurningFixture {
    static final WorldId HEROIC = WorldId.Euboot;
    static final WorldId INTERACTIVE = WorldId.ArcaneKR;
    static final int SLOTS = 24;
    private static final String SCOPES = "burning-event:%";
    private static final List<InvType> INVENTORIES = List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME,
            InvType.ETC, InvType.INSTALL);
    private static final Map<InvType, String> COLUMNS = Map.of(InvType.EQUIPPED, "equippedinventory", InvType.EQUIP,
            "equipinventory", InvType.CONSUME, "consumeinventory", InvType.ETC, "etcinventory", InvType.INSTALL,
            "installinventory");

    final HeroicTestDatabase db;
    private final int firstId;
    private final int firstInventory;
    private final int range;
    private int nextId;
    private int nextInventory;
    final Instant start;
    final Instant end;
    final Instant itemsExpire;
    final Instant claimsEnd;
    final List<String> said = new ArrayList<>();
    BurningEventData profile;
    BurningEventService service;
    BurningEventRun run;

    /** A run starting a day before now (the set count asks the real clock whether the equipment is out). */
    ItemBurningFixture(HeroicTestDatabase db, int firstId, int firstInventory, int range) {
        this.db = db;
        this.firstId = firstId;
        this.firstInventory = firstInventory;
        this.range = range;
        this.nextId = firstId + 100;
        this.nextInventory = firstInventory;
        Instant today = Instant.now().truncatedTo(ChronoUnit.HOURS);
        this.start = today.minus(Duration.ofDays(1));
        this.end = today.plus(Duration.ofDays(30));
        this.itemsExpire = end.plus(Duration.ofDays(1));
        this.claimsEnd = end.plus(Duration.ofDays(7));
    }

    /** A run of Item Burning Plus in both worlds under these rules, scheduled before it starts, on a clean database. */
    void schedule(BurningEventData rules) throws Exception {
        profile = rules;
        clear();
        for (WorldId world : List.of(HEROIC, INTERACTIVE)) {
            // a row another class left behind would make the insert fail
            db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE world_id = " + world.getVal());
            db.sql("INSERT INTO " + WorldRegistryStore.TABLE + " (world_id, name, world_type, channels, is_open) "
                    + "VALUES (" + world.getVal() + ", 'W" + world.getVal() + "', '"
                    + (world == HEROIC ? "heroic" : "interactive") + "', 1, TRUE)");
            FeatureOverrides.setWorld(world.getVal(), Map.of(Feature.BURNING, false));
        }
        service = new BurningEventService(profile);
        run = service.schedule(new RunDraft("Item Burning", Set.of(HEROIC.getVal(), INTERACTIVE.getVal()),
                Set.of(Track.ITEM_BURNING_PLUS), start, end, claimsEnd, itemsExpire, BurningEventData.PROFILE_ID),
                start.minus(Duration.ofDays(1)), "admin");
        // the 8-stage event whichever profile reads the run: the server's own service reads it with the shipped one
        try (Connection con = open()) {
            RunOverrideStore.put(con, run.id(), Scope.RULE, EventSettings.STAGE_PROFILE,
                    EventSettings.StageProfile.EIGHT.name(), "admin", start);
            con.commit();
        }
        service.reconcile(start);
    }

    void clear() throws Exception {
        db.sql("DELETE FROM " + RunOverrideStore.TABLE,
                "DELETE FROM " + ItemBurningProgress.KEYS_TABLE,
                "DELETE FROM " + ItemBurningProgress.STAGE_CLAIMS_TABLE,
                "DELETE FROM " + ItemBurningProgress.CREST_WEEKS_TABLE,
                "DELETE FROM " + ItemBurningProgress.PROOFS_TABLE,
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
        db.clearCharacters(firstId, firstId + range, firstInventory, firstInventory + range);
        FeatureOverrides.clear();
    }

    /** A stored character of the login in that world, made during the run, with the prerequisite quest done. */
    Char character(int user, WorldId world, int job, int level) throws Exception {
        int id = nextId++;
        long created = start.plus(Duration.ofMinutes(30)).toEpochMilli();
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "REPLACE INTO characterstats(id,level,job) VALUES(" + id + "," + level + "," + job + ")",
                "REPLACE INTO avatardata(id,characterstat) VALUES(" + id + "," + id + ")",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + id + "," + user + "," + world.getVal() + ")",
                "REPLACE INTO characters(id,userid,accid,avatardata,created_at_ms) VALUES(" + id + "," + user + ","
                        + id + "," + id + "," + created + ")",
                "SET FOREIGN_KEY_CHECKS=1");
        int first = nextInventory;
        nextInventory += INVENTORIES.size();
        for (int i = 0; i < INVENTORIES.size(); i++) {
            db.sql("REPLACE INTO inventories(id,type,slots) VALUES(" + (first + i) + "," + INVENTORIES.get(i).ordinal()
                    + "," + SLOTS + ")", "UPDATE characters SET " + COLUMNS.get(INVENTORIES.get(i)) + "=" + (first + i)
                    + " WHERE id=" + id);
        }
        WorldType type = world == HEROIC ? WorldType.Reboot : WorldType.Normal;
        World w = new World(world, "test", 0, "", 100, 100, 0, 1, false, type);
        Char chr = new Char() {
            private ScriptManagerImpl scripts;
            @Override public World getWorld() { return w; }
            @Override public void broadcastRemoteAvatarModified() { }
            // a fighter in a boss instance without a client: it is in the party's field and never really warps
            @Override public boolean isOnline() { return true; }
            @Override public boolean isInSameField(Char other) { return true; }
            @Override public int getChannel() { return 1; }
            @Override public void warp(int fieldId, int portalId) { }
            @Override public synchronized ScriptManagerImpl getScriptManager() {
                if (scripts == null) {
                    scripts = new ScriptManagerImpl(this);
                }
                return scripts;
            }
            @Override public void chatMessage(ChatType type, String msg) {
                said.add(msg);
            }
            @Override public void chatMessage(ChatType type, String msg, Object... args) {
                said.add(String.format(msg, args));
            }
        };
        chr.setUser(new User("Ibm" + id));
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(id);
        chr.setUserId(user);
        chr.setAccount(new Account(id, world.getVal()));
        chr.getAccount().setCurrentChr(chr);
        chr.getAccount().setUnion(new Union());
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Normal); // a party broadcast draws the look
        var stat = chr.getAvatarData().getCharacterStat();
        stat.setId(id);
        stat.setLevel(level);
        stat.setJob(job);
        stat.setName("Ibm" + id);
        for (int i = 0; i < INVENTORIES.size(); i++) {
            Inventory inv = chr.getInventoryByType(INVENTORIES.get(i));
            inv.setId(first + i);
            inv.setSlots(SLOTS);
        }
        chr.getQuestManager().getQuests().put(ITEM_PREREQUISITE_QUEST,
                new Quest(ITEM_PREREQUISITE_QUEST, QuestStatus.Completed));
        return chr;
    }

    static Connection open() throws SQLException {
        return HikariCPDataSource.getConnection();
    }

    /** an instant inside the run, an hour after it started */
    Instant at() {
        return start.plus(Duration.ofHours(1));
    }

    ItemBurningEquipment equipment(Supplier<Instant> clock) {
        return new ItemBurningEquipment(ItemBurningFixture::open, ItemBurningEquipment.NO_FAULTS, clock, () -> profile);
    }

    EventContext context(Char chr, Instant at) {
        return service.context(chr, Track.ITEM_BURNING_PLUS, at).orElseThrow();
    }

    /** Joins and opens the box at that time, choosing the first offered weapon. */
    void issued(Char chr, Instant at) {
        ItemBurningEquipment equipment = equipment(() -> at);
        assertEquals(ActionResult.APPLIED, equipment.participateNow(chr, context(chr, at)));
        List<Integer> weapons = ItemBurningEquipment.choices(chr, context(chr, at));
        Item box = chr.getConsumeInventory().getItemByItemID(ItemBurningProfile.of(profile).box());
        assertEquals(ActionResult.APPLIED, equipment.openBoxNow(chr, context(chr, at), box.getId(),
                weapons.isEmpty() ? RewardChoice.NONE : RewardChoice.of(weapons.get(0))));
    }

    /** Stores an item in the character's inventory as a save would have. */
    static Item hold(Char chr, int itemId, int slot) throws Exception {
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

    static void save(Item item) throws Exception {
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

    /** Puts an equip on (from wherever it is) and saves it there. */
    static void wear(Char chr, Equip equip, int slot) throws Exception {
        if (equip.getInventory() != null) {
            equip.getInventory().removeItem(equip, false);
        }
        equip.setInventory(chr.getEquippedInventory());
        equip.setBagIndex(slot);
        chr.getEquippedInventory().addItem(equip);
        save(equip);
    }
}
