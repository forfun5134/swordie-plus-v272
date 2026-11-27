package net.swordie.ms.client;

import net.swordie.ms.client.character.BurnAllowance;
import net.swordie.ms.client.character.BurnType;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterBossClears;
import net.swordie.ms.client.character.CombatPower;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.Server;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.union.AccountArtifactService;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.orm.dao.AccountDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static net.swordie.ms.world.settings.WorldFeatureSaveIntegrationTest.*;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Bera (Interactive) and Kronos (Heroic) accounts loaded with no client: each plays by its own world's burn allowance,
 * boss cooldowns, Artifact starting points and Heroic clears, and keeps what it earned when its world's settings
 * change. An account in a world without settings fails before anything it has changes. New accounts and characters
 * open the slots their world gives, and the characters character select lists carry their account.
 */
public class WorldAccountSettingsIntegrationTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    /** No profile is made for it: an account there has no game settings. */
    private static final WorldId UNKNOWN = WorldId.Elysium;
    private static final int USER = FIXTURE_ACCOUNT + 11;
    private static final int BERA_ACCOUNT = FIXTURE_ACCOUNT + 11;
    private static final int KRONOS_ACCOUNT = FIXTURE_ACCOUNT + 12;
    private static final int UNKNOWN_ACCOUNT = FIXTURE_ACCOUNT + 13;
    private static final int SELECT_ACCOUNT = FIXTURE_ACCOUNT + 14;
    private static final int LAST_ACCOUNT = SELECT_ACCOUNT;
    private static final int KRONOS_CHARACTER = FIXTURE_CHARACTER + 12;
    private static final int UNKNOWN_CHARACTER = FIXTURE_CHARACTER + 13;
    private static final int REBORN_CHARACTER = FIXTURE_CHARACTER + 14;
    /** The reborn character's six inventories, equipped to cash. */
    private static final int FIRST_INVENTORY = FIXTURE_CHARACTER + 20;
    private static final int INVENTORIES = 6;
    private static final int STORED_SLOTS = 40;
    private static final String LOGIN = "worldAccountSettings";
    private static final String ACTOR = "admin";
    private static final BossCooldown INTERACTIVE_BOSS = BossCooldown.Hilla;
    private static final BossCooldown HEROIC_BOSS = BossCooldown.Lotus;
    private static final String EARNED_COOLDOWN_END = "2099-01-01 00:00:00";
    /** 2100-01-01: a cooldown that hasn't ended. */
    private static final long UNSAVED_COOLDOWN_END = 4_102_444_800_000L;
    private static final int KRONOS_STARTING_POINTS = 500;
    private static final int OZ_FLOOR = 10;
    private static final long OZ_DURATION = 60_000L;
    private static final String OZ_REWARD_MARK = "oz record test";
    private static final int HERO = 112;
    /** An Archer passive: another class's skill for a reborn Hero. */
    private static final int OTHER_CLASS_PASSIVE = 3000001;
    private static final int SWORD = 1302000;
    private static final int SWORD_ATTACK = 100;
    private static final int FACE = 20000;
    private static final int HAIR = 30000;
    private static final int BERA_EXTRA_SLOTS = 16;

    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(BOSS_COOLDOWNS, false, EXTRA_INVENTORY_SLOTS, BERA_EXTRA_SLOTS,
            EXTRA_STORAGE_SLOTS, BERA_EXTRA_SLOTS,
            BURNING, true, BURNING_FREE_HYPER, 3, BURNING_FREE_BEYOND, 2);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(BOSS_COOLDOWNS, true, EXTRA_INVENTORY_SLOTS, 0, EXTRA_STORAGE_SLOTS, 0,
            BURNING, true, BURNING_FREE_HYPER, 1, BURNING_FREE_BEYOND, 0,
            HEROIC_ARTIFACT_STARTING_POINTS, KRONOS_STARTING_POINTS);

    private static final AccountDao accountDao = (AccountDao) SworDaoFactory.getByClass(Account.class);

    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private File worlds;
    private WorldFeatureService service;
    private EquipItemInfo previousSword;
    private Field combatPowerLoaded;
    private boolean previousCombatPowerLoaded;

    @Before
    public void twoRunningWorlds() throws Exception {
        worlds = prepareWorlds(db, folder);
        service = runningServer();
        save(BERA, BERA_SETTINGS);
        save(KRONOS, KRONOS_SETTINGS);
        db.migrate("V254_Heroic_Economic_Transactions.sql", "V256_Character_Boss_Clears.sql",
                "V264_Account_Artifact_State.sql");
        clearAccounts();
        Method load = ArtifactData.class.getDeclaredMethod("loadFromWz", WzObject.class);
        load.setAccessible(true);
        load.invoke(null, new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
        db.sql("INSERT INTO users (id, name) VALUES (" + USER + ", '" + LOGIN + "')");
        account(BERA_ACCOUNT, BERA);
        account(KRONOS_ACCOUNT, KRONOS);
        character(KRONOS_CHARACTER, KRONOS_ACCOUNT);
        // earned before: Bera used one of its free Hyper Burns and has a clear on cooldown
        String ever = SwordieCoinRewards.EVER;
        db.sql("INSERT INTO coin_rewards (accid, kind, rkey, period, amount) VALUES (" + BERA_ACCOUNT
                + ", 'burn_seeded', 'seed', '" + ever + "', 1), (" + BERA_ACCOUNT + ", 'burn_used', 'hyper_free', '"
                + ever + "', 1), (" + KRONOS_ACCOUNT + ", 'burn_seeded', 'seed', '" + ever + "', 1)",
                "INSERT INTO bosscooldowns (accid, boss, nextentrytime) VALUES (" + BERA_ACCOUNT + ", '"
                        + INTERACTIVE_BOSS.name() + "', '" + EARNED_COOLDOWN_END + "')");
        EquipItemInfo sword = new EquipItemInfo();
        sword.setItemId(SWORD);
        sword.setiPad((short) SWORD_ATTACK);
        sword.setrLevel((short) 200);
        sword.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        previousSword = ItemData.getEquips().put(SWORD, sword);
        // Combat Power without the client's calibration file: the weapons' own attack
        combatPowerLoaded = CombatPower.class.getDeclaredField("loaded");
        combatPowerLoaded.setAccessible(true);
        previousCombatPowerLoaded = combatPowerLoaded.getBoolean(null);
        combatPowerLoaded.setBoolean(null, true);
    }

    @After
    public void restore() throws Exception {
        combatPowerLoaded.setBoolean(null, previousCombatPowerLoaded);
        if (previousSword == null) {
            ItemData.getEquips().remove(SWORD);
        } else {
            ItemData.getEquips().put(SWORD, previousSword);
        }
        FeatureOverrides.clear();
        clearAccounts();
        clearWorlds(db);
    }

    @Test
    public void offlineAccountsPlayByTheirOwnWorld() throws Exception {
        User user = user();
        Account offlineBera = accountDao.getById(BERA_ACCOUNT);
        Account offlineKronos = accountDao.getById(KRONOS_ACCOUNT);
        Map<Feature, Object> beraValues = service.state(BERA).runtime().values();
        Map<Feature, Object> kronosValues = service.state(KRONOS).runtime().values();
        assertEquals(beraValues, ServerFeatures.forAccount(offlineBera).values());
        assertEquals(kronosValues, ServerFeatures.forAccount(offlineKronos).values());

        // burn allowance: the world's free burns, less what the account already used
        assertEquals(2, BurnAllowance.left(offlineBera, BurnType.HYPER, ServerFeatures.forAccount(offlineBera)));
        assertEquals(1, BurnAllowance.left(offlineKronos, BurnType.HYPER, ServerFeatures.forAccount(offlineKronos)));

        // boss cooldowns are off in Bera (on server-wide): nothing is recorded or saved, its earned clear is kept
        List<List<Object>> beraCooldowns = cooldownRows(BERA_ACCOUNT);
        offlineBera.setBossCooldown(BossCooldown.Horntail, true, ServerFeatures.forAccount(offlineBera));
        assertFalse(offlineBera.isOnBossCooldown(BossCooldown.Horntail, ServerFeatures.forAccount(offlineBera)));
        assertFalse(offlineBera.isOnBossCooldown(INTERACTIVE_BOSS, ServerFeatures.forAccount(offlineBera)));
        accountDao.saveOrUpdate(user, offlineBera, null);
        assertEquals(beraCooldowns, cooldownRows(BERA_ACCOUNT));
        // and on in Kronos: recorded and saved
        offlineKronos.setBossCooldown(INTERACTIVE_BOSS, true, ServerFeatures.forAccount(offlineKronos));
        assertTrue(offlineKronos.isOnBossCooldown(INTERACTIVE_BOSS, ServerFeatures.forAccount(offlineKronos)));
        accountDao.saveOrUpdate(user, offlineKronos, null);
        Account reloadedKronos = accountDao.getById(KRONOS_ACCOUNT);
        assertTrue(reloadedKronos.isOnBossCooldown(INTERACTIVE_BOSS, ServerFeatures.forAccount(reloadedKronos)));
        // Bera turns them on later: the clear it earned still counts
        save(BERA, Map.of(BOSS_COOLDOWNS, true));
        Account reloadedBera = accountDao.getById(BERA_ACCOUNT);
        assertTrue(reloadedBera.isOnBossCooldown(INTERACTIVE_BOSS, ServerFeatures.forAccount(reloadedBera)));

        // Artifact: a new Kronos state starts with Kronos's points, and keeps its balance when they change
        Char kronosPlayer = heroicPlayer(offlineKronos, KRONOS_CHARACTER, WorldId.Kronos);
        assertEquals(KRONOS_STARTING_POINTS, AccountArtifactService.snapshot(kronosPlayer).points());
        save(KRONOS, Map.of(HEROIC_ARTIFACT_STARTING_POINTS, KRONOS_STARTING_POINTS + 1));
        assertEquals(KRONOS_STARTING_POINTS, AccountArtifactService.snapshot(kronosPlayer).points());

        // a Heroic clear for a participant who logged out: delivered once, by Kronos's boss cooldowns
        World kronos = new World(WorldId.Kronos, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot);
        assertTrue(CharacterBossClears.recordOfflineClear(KRONOS_CHARACTER, kronos, HEROIC_BOSS));
        assertFalse(CharacterBossClears.recordOfflineClear(KRONOS_CHARACTER, kronos, HEROIC_BOSS));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM heroic_boss_clears WHERE character_id = "
                + KRONOS_CHARACTER));
    }

    /** Extra inventory and storage slots: 16 in Bera, official (0) in Kronos. */
    @Test
    public void newAccountsAndCharactersOpenTheirWorldsSlots() throws Exception {
        User user = user();
        Account beraAccount = new Account(user, BERA);
        Account kronosAccount = new Account(user, KRONOS);
        assertEquals(GameConstants.DEFAULT_TRUNK_SIZE + BERA_EXTRA_SLOTS, beraAccount.getTrunk().getSlotCount());
        assertEquals(GameConstants.DEFAULT_TRUNK_SIZE, kronosAccount.getTrunk().getSlotCount());
        int beraTab = Inventory.START_SLOTS + BERA_EXTRA_SLOTS;
        assertEquals(List.of(beraTab, beraTab, beraTab, beraTab), slots(newCharacter(beraAccount)));
        assertEquals(List.of(Inventory.START_SLOTS, Inventory.START_SLOTS, Inventory.START_SLOTS,
                Inventory.START_SLOTS), slots(newCharacter(kronosAccount)));
    }

    /**
     * Character select lists the account's characters as stored: a reborn Hero there has the Combat Power it has
     * with its account attached (another class's passive asks its world whether passives stack). So does the same
     * character on the Legion board, which loads its members on their own.
     */
    @Test
    public void characterSelectShowsTheCombatPowerOfARebornCharacter() throws Exception {
        GameDataAssume.wz();
        account(SELECT_ACCOUNT, BERA);
        rebornHeroRows();

        Account playing = accountDao.getById(SELECT_ACCOUNT);
        Char played = playing.getCharById(REBORN_CHARACTER);
        played.setAccount(playing);
        rebornHero(played);
        long attached = played.getCombatPower();

        Account selecting = accountDao.getById(SELECT_ACCOUNT);
        Char listed = selecting.getCharById(REBORN_CHARACTER);
        rebornHero(listed);
        World bera = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Login.selectWorldResult(user(), selecting, (byte) 0, bera, 1, false,
                new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE));
        long atCharacterSelect = listed.getAvatarData().getCharacterStat().getCombatPower();

        assertTrue("a sword and its STR give Combat Power", attached > 0);
        assertEquals(attached, atCharacterSelect);
        assertSame(selecting, listed.getAccount());
        assertNull("listing the characters gives none of them the storage", storageHolder(selecting));
        assertEquals("a stored character keeps its slots until it logs in", STORED_SLOTS,
                listed.getEquipInventory().getSlots());

        UnionMember member = selecting.getUnion().getUnionBoards().get(0).getActiveMembers().iterator().next();
        rebornHero(member.getChr());
        member.encode(new OutPacket());
        assertSame(selecting, member.getChr().getAccount());
        assertEquals(attached, member.getChr().getAvatarData().getCharacterStat().getCombatPower());
    }

    @Test
    public void towerOfOzRecordsReadTheRunsWorld() throws Exception {
        GameDataAssume.wz();
        account(SELECT_ACCOUNT, KRONOS);
        rebornHeroRows();
        Char online = accountDao.getById(SELECT_ACCOUNT).getCharById(REBORN_CHARACTER);
        World bera = mock(World.class);
        World kronos = mock(World.class);
        when(bera.getWorldId()).thenReturn(WorldId.Bera);
        when(kronos.getWorldId()).thenReturn(WorldId.Kronos);
        when(kronos.getCharByID(online.getId())).thenReturn(online);
        Server.getInstance().getWorlds().addAll(List.of(bera, kronos));
        try {
            OzTowerModule.saveOzInfoOntoQR(ozRun(KRONOS), online.getId());
        } finally {
            Server.getInstance().getWorlds().removeAll(List.of(bera, kronos));
        }

        assertEquals(String.valueOf(OZ_FLOOR),
                online.getQuestManager().getQuestById(QuestConstants.TOWER_OF_OZ_REWARD).getProperty("f"));
        verify(bera, never()).getCharByID(anyInt());
    }

    @Test
    public void towerOfOzRecordsAnOfflineRebornCharacterWithoutWritingItsAccount() throws Exception {
        GameDataAssume.wz();
        account(SELECT_ACCOUNT, BERA);
        rebornHeroRows();
        db.sql("INSERT INTO quests (questmanager_id, qrkey, qrvalue, status) VALUES (" + REBORN_CHARACTER + ", "
                        + GameConstants.REBIRTH_QR + ", 'count=1', " + QuestStatus.Started.ordinal() + ")",
                "INSERT INTO first_enter_rewards (accountId, charId, rewardType, itemId, quantity, descr) VALUES ("
                        + SELECT_ACCOUNT + ", 0, 'GameItem', " + SWORD + ", 1, '" + OZ_REWARD_MARK + "'), ("
                        + BERA_ACCOUNT + ", 0, 'GameItem', " + SWORD + ", 1, '" + OZ_REWARD_MARK + "')");
        List<List<Object>> rewardsBefore = firstEnterRewards();
        List<List<Object>> rewardsAfter;
        World bera = mock(World.class);
        when(bera.getWorldId()).thenReturn(WorldId.Bera);
        Server.getInstance().getWorlds().add(bera);
        try {
            try {
                // offline, loaded without its account: the Oz boost reads its stored stats, which ask no world
                OzTowerModule.saveOzInfoOntoQR(ozRun(BERA), REBORN_CHARACTER);
            } catch (DatabaseException e) {
                // this test loads no vessel data; the save's other steps ran
                assertTrue(e.getMessage(), e.getMessage().contains("not written: vessel"));
            }
            rewardsAfter = firstEnterRewards();
        } finally {
            Server.getInstance().getWorlds().remove(bera);
            db.sql("DELETE FROM first_enter_rewards WHERE descr = '" + OZ_REWARD_MARK + "'");
        }

        verify(bera).getCharByID(REBORN_CHARACTER);
        String reward;
        try (Connection con = db.open()) {
            reward = (String) HeroicTestDatabase.rows(con, "SELECT qrvalue FROM quests WHERE questmanager_id = "
                    + REBORN_CHARACTER + " AND qrkey = " + QuestConstants.TOWER_OF_OZ_REWARD).get(0).get(0);
        }
        assertTrue(reward, reward.contains("f=" + OZ_FLOOR));
        assertEquals("saving the character wrote no first-enter reward of its account or another", rewardsBefore,
                rewardsAfter);
    }

    /** A Tower of Oz run of that world that reached floor OZ_FLOOR. */
    private static Instance ozRun(int worldId) {
        Instance run = mock(Instance.class);
        when(run.getWorldId()).thenReturn(worldId);
        when(run.getProperty(OzConstants.CURRENT_FLOOR)).thenReturn(OZ_FLOOR);
        when(run.getTotalInstanceDuration()).thenReturn(OZ_DURATION);
        return run;
    }

    private List<List<Object>> firstEnterRewards() throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM first_enter_rewards ORDER BY id");
        }
    }

    // ------------------------------------------------------------------------------------------------- settings

    /** The settings part of a server start, installed as the start installs it. */
    private WorldFeatureService runningServer() throws Exception {
        WorldFeatureService started = new WorldFeatureService(db::open);
        started.load(startServer(db, worlds), enabledIds(db, worlds));
        FeatureOverrides.installWorldFeatures(started);
        return started;
    }

    private void save(int worldId, Map<Feature, Object> changes) throws Exception {
        service.save(worldId, service.state(worldId).profile().revision(), changes, ACTOR);
    }

    // ------------------------------------------------------------------------------------------------- accounts

    private static User user() {
        User user = new User(LOGIN);
        user.setId(USER);
        return user;
    }

    /** An account as stored: its storage, Monster Collection, Legion and Legion raid rows. */
    private void account(int id, int worldId) throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO trunks (id, slotcount, money) VALUES (" + id + ", 20, 0)",
                "INSERT INTO monster_collections (id) VALUES (" + id + ")",
                "INSERT INTO unions (id, unionCoin, unionRank, presets) VALUES (" + id + ", 0, 0, 0)",
                "INSERT INTO unionraid (id) VALUES (" + id + ")",
                "INSERT INTO accounts (id, worldid, userid, trunkid, monstercollectionid, unionid, unionraidid) VALUES ("
                        + id + ", " + worldId + ", " + USER + ", " + id + ", " + id + ", " + id + ", " + id + ")",
                "SET FOREIGN_KEY_CHECKS=1");
    }

    /** The characters row the Artifact and boss records check the owner by. */
    private void character(int id, int accountId) throws Exception {
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO characters (id, userid, accid) VALUES (" + id + ", " + USER + ", " + accountId + ")",
                "SET FOREIGN_KEY_CHECKS=1");
    }

    /** A Heroic player of the account, as the Artifact sees one: in the game, with the Legion open. */
    private static Char heroicPlayer(Account account, int id, WorldId world) {
        Char chr = WorldTestUtil.player(WorldType.Reboot, world);
        chr.setId(id);
        chr.setUserId(USER);
        chr.setAccount(account);
        account.setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(QuestConstants.UNION_START_QUEST,
                new Quest(QuestConstants.UNION_START_QUEST, QuestStatus.Completed));
        return chr;
    }

    private static Char newCharacter(Account account) {
        return new Char(account, "SlotTest", 0, 0, 0, (short) 0, (byte) 0, (byte) 0, FACE, HAIR, new int[0]);
    }

    private static List<Integer> slots(Char chr) {
        return List.of(chr.getEquipInventory().getSlots(), chr.getConsumeInventory().getSlots(),
                chr.getEtcInventory().getSlots(), chr.getInstallInventory().getSlots());
    }

    /** The character the account's storage belongs to: only the one being played gets it. */
    private static Char storageHolder(Account account) throws Exception {
        Field holder = Trunk.class.getDeclaredField("chr");
        holder.setAccessible(true);
        return (Char) holder.get(account.getTrunk());
    }

    private List<List<Object>> cooldownRows(int accountId) throws Exception {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT boss, nextentrytime FROM bosscooldowns WHERE accid = "
                    + accountId + " ORDER BY boss");
        }
    }

    /** What the account has: its cooldowns in memory, and its cooldown, Artifact and burn rows. */
    private List<Object> rewards(Account account) throws Exception {
        List<Object> rewards = new ArrayList<>();
        for (AccountBossCooldown cooldown : account.getBossCooldowns()) {
            rewards.add(List.of(cooldown.getBossCooldown(), cooldown.getNextEntryTime().toMillis()));
        }
        int id = account.getId();
        try (Connection con = db.open()) {
            rewards.add(HeroicTestDatabase.rows(con, "SELECT boss, nextentrytime FROM bosscooldowns WHERE accid = "
                    + id));
            rewards.add(HeroicTestDatabase.rows(con, "SELECT * FROM heroic_artifact_state WHERE account_id = " + id));
            rewards.add(HeroicTestDatabase.rows(con, "SELECT kind, rkey, amount FROM coin_rewards WHERE accid = "
                    + id));
        }
        return rewards;
    }

    // ------------------------------------------------------------------------------------------------- reborn Hero

    /** Every row character select loads a character from, and the passive its earlier class left. */
    private void rebornHeroRows() throws Exception {
        int id = REBORN_CHARACTER;
        List<String> sql = new ArrayList<>(List.of("SET FOREIGN_KEY_CHECKS=0",
                "INSERT INTO noncombatstatdaylimit (id) VALUES (" + id + ")",
                "INSERT INTO extendsp (id) VALUES (" + id + ")",
                "INSERT INTO characterstats (id, characterid, name, level, job, str, dex, extendsp, "
                        + "noncombatstatdaylimit) VALUES (" + id + ", " + id + ", 'RebornHero', 200, " + HERO
                        + ", 1000, 100, " + id + ", " + id + ")",
                "INSERT INTO avatarlook (id, face, hair, job) VALUES (" + id + ", " + FACE + ", " + HAIR + ", " + HERO
                        + ")",
                "INSERT INTO avatardata (id, characterstat, avatarlook) VALUES (" + id + ", " + id + ", " + id + ")",
                "INSERT INTO questmanagers (id) VALUES (" + id + ")",
                "INSERT INTO monsterbookinfos (id) VALUES (" + id + ")"));
        for (int i = 0; i < INVENTORIES; i++) {
            sql.add("INSERT INTO inventories (id, type, slots) VALUES (" + (FIRST_INVENTORY + i) + ", " + i + ", "
                    + STORED_SLOTS + ")");
        }
        sql.add("INSERT INTO characters (id, userid, accid, avatardata, questmanager, monsterbook, equippedinventory, "
                + "equipinventory, consumeinventory, etcinventory, installinventory, cashinventory, quickslotKeys, "
                + "petfunckeymap, towerChairs, hyperrockfields) VALUES (" + id + ", " + USER + ", " + SELECT_ACCOUNT
                + ", " + id + ", " + id + ", " + id + ", " + FIRST_INVENTORY + ", " + (FIRST_INVENTORY + 1) + ", "
                + (FIRST_INVENTORY + 2) + ", " + (FIRST_INVENTORY + 3) + ", " + (FIRST_INVENTORY + 4) + ", "
                + (FIRST_INVENTORY + 5) + ", '', '0,0,0', '0,0,0,0,0,0', '')");
        sql.add("INSERT INTO skills (charid, skillid, rootid, maxlevel, currentlevel, masterlevel) VALUES (" + id
                + ", " + OTHER_CLASS_PASSIVE + ", " + OTHER_CLASS_PASSIVE / 10000 + ", 1, 1, 1)");
        sql.add("INSERT INTO unionboards (id, unionid, unionpower, uniondamage, synergyGrid) VALUES (" + SELECT_ACCOUNT
                + ", " + SELECT_ACCOUNT + ", 0, 0, '0,1,2,3,4,5,6,7')");
        sql.add("INSERT INTO unionmembers (id, unionboardid, type, charid, gridpos, gridrotation) VALUES ("
                + SELECT_ACCOUNT + ", " + SELECT_ACCOUNT + ", 1, " + id + ", 0, 0)");
        sql.add("SET FOREIGN_KEY_CHECKS=1");
        db.sql(sql.toArray(String[]::new));
    }

    /** Reborn once, with a sword in its hand. */
    private static void rebornHero(Char chr) {
        chr.getQuestManager().setHiddenRecord(GameConstants.REBIRTH_QR, "count=1");
        Equip sword = ItemData.getEquipDeepCopy(SWORD, false);
        sword.setBagIndex(BodyPart.Weapon.getVal());
        sword.setQuantity(1);
        chr.getEquippedInventory().getItems().add(sword);
    }

    private void clearAccounts() throws Exception {
        String accounts = " BETWEEN " + BERA_ACCOUNT + " AND " + LAST_ACCOUNT;
        String characters = " BETWEEN " + KRONOS_CHARACTER + " AND " + REBORN_CHARACTER;
        db.sql("SET FOREIGN_KEY_CHECKS=0",
                "DELETE FROM users WHERE id = " + USER,
                "DELETE FROM trunks WHERE id" + accounts,
                "DELETE FROM monster_collections WHERE id" + accounts,
                "DELETE FROM unions WHERE id" + accounts,
                "DELETE FROM unionraid WHERE id" + accounts,
                "DELETE FROM unionmembers WHERE id" + accounts,
                "DELETE FROM unionboards WHERE id" + accounts,
                "DELETE FROM bosscooldowns WHERE accid" + accounts,
                "DELETE FROM coin_rewards WHERE accid" + accounts,
                "DELETE FROM heroic_artifact_crystals WHERE account_id" + accounts,
                "DELETE FROM heroic_artifact_progress WHERE account_id" + accounts,
                "DELETE FROM heroic_artifact_events WHERE account_id" + accounts,
                "DELETE FROM heroic_artifact_state WHERE account_id" + accounts,
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'artifact:" + FIXTURE_ACCOUNT / 1000 + "%'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'artifact:" + FIXTURE_ACCOUNT / 1000 + "%'",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'boss:" + FIXTURE_CHARACTER / 1000 + "%'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'boss:" + FIXTURE_CHARACTER / 1000 + "%'",
                "DELETE FROM heroic_boss_clears WHERE character_id" + characters,
                "DELETE FROM heroic_boss_entries WHERE character_id" + characters,
                "DELETE FROM characters WHERE id" + characters,
                "DELETE FROM quests WHERE questmanager_id" + characters,
                "DELETE FROM skills WHERE charid" + characters,
                "DELETE FROM characterstats WHERE id" + characters,
                "DELETE FROM avatardata WHERE id" + characters,
                "DELETE FROM avatarlook WHERE id" + characters,
                "DELETE FROM questmanagers WHERE id" + characters,
                "DELETE FROM monsterbookinfos WHERE id" + characters,
                "DELETE FROM noncombatstatdaylimit WHERE id" + characters,
                "DELETE FROM extendsp WHERE id" + characters,
                "DELETE FROM items WHERE inventoryid BETWEEN " + FIRST_INVENTORY + " AND "
                        + (FIRST_INVENTORY + INVENTORIES - 1),
                "DELETE FROM inventories WHERE id BETWEEN " + FIRST_INVENTORY + " AND "
                        + (FIRST_INVENTORY + INVENTORIES - 1),
                "SET FOREIGN_KEY_CHECKS=1");
    }
}
