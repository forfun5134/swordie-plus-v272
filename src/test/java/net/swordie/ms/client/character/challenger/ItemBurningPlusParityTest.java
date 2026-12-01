package net.swordie.ms.client.character.challenger;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.events.IgnitiaEffects;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.EnchantStat;
import net.swordie.ms.enums.FlameStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.AutoSave;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.dao.FirstEnterRewardDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * 11-stage parity with 8-stage Item Burning Plus and GMS v272: Interactive scroll stats and bonus potential,
 * Demon Avenger and Xenon stats, Kanna/Lynn/Sia weapons and Zero overlay, Challenger Key expiry, and 8-stage vs
 * 11-stage Ignitia routing.
 */
public class ItemBurningPlusParityTest {

    private static final int BOWMASTER = 312;
    private static final int LETHE = 19200;
    private static final int DEMON_AVENGER = 3122;
    private static final int XENON = 3612;
    private static final int KANNA = 4212;
    private static final int LYNN = 17212;
    private static final int BEAST_TAMER = 11212;
    private static final int SIA_BEGINNER = 18000;
    private static final int SIA = 18212;
    private static final int ZERO = 10112;

    private static final int HAT = 1;
    private static final int TOP = 2;
    private static final int GLOVES = 6;
    private static final int SHOULDER = 7;
    private static final int WEAPON = 8;

    private static final int HAT_WARRIOR = 1006531;
    private static final int HAT_BOWMAN = 1006533;
    private static final int HAT_THIEF = 1006534;
    private static final int GLOVES_BOWMAN = 1082816;
    private static final int SHOULDER_BOWMAN = 1152227;
    private static final int BOW = 1452284;
    private static final int DESPERADO = 1232135;
    private static final int LAZULI_RANK7 = ItemConstants.SHARP_SHADOW + 7;

    private static final int KANNA_FAN = 1552151;
    private static final int KANNA_SAFE_FAN = 1254024;
    private static final int LYNN_SCEPTER = 1252128;
    private static final int SIA_LIGHT = 1253028;

    private static final int BERA = WorldId.Bera.getVal();
    private static final int CHALLENGER_WORLD = WorldId.Challenger.getVal();
    private static final int A_GREATER_POWER = 1466;
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2027-02-09T23:59:00Z");
    private static final Instant EXPIRY = Instant.parse("2027-04-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-11-20T12:00:00Z");

    @Rule
    public final StandInDatabase db = new StandInDatabase();

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final Map<Integer, EquipItemInfo> savedEquips = new HashMap<>();
    private final Set<Integer> addedEquips = new HashSet<>();
    private AccountLedger oldLedger;
    private MockedStatic<BurningEventService> serviceStatic;
    private BurningEventService mockService;

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @BeforeClass
    public static void loadStaticStringsAndSets() {
        Path setInfos = Path.of(ServerConstants.DAT_DIR, "setItemInfos.dat");
        if (Files.isRegularFile(setInfos)) {
            EtcData.loadSetItemInfos(setInfos.toFile(), true);
        }
        Path itemStrings = Path.of(ServerConstants.DAT_DIR, "strings", "items.dat");
        if (Files.isRegularFile(itemStrings) && StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings();
        }
    }

    @Before
    public void setUp() {
        seedEquip(HAT_BOWMAN, 150, 30, 30, 0, 0, 0, 0, 100);
        seedEquip(HAT_WARRIOR, 150, 30, 0, 0, 0, 0, 0, 100);
        seedEquip(HAT_THIEF, 150, 0, 30, 0, 30, 0, 0, 100);
        seedEquip(GLOVES_BOWMAN, 160, 0, 20, 0, 0, 5, 0, 50);
        seedEquip(SHOULDER_BOWMAN, 160, 0, 15, 0, 0, 10, 0, 80);
        seedEquip(BOW, 160, 0, 40, 0, 0, 192, 0, 0);
        seedEquip(DESPERADO, 160, 40, 0, 0, 0, 197, 0, 0);
        oldLedger = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return NONE;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return true;
            }
        });
        mockService = mock(BurningEventService.class);
        serviceStatic = mockStatic(BurningEventService.class);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);
        FeatureOverrides.setWorld(CHALLENGER_WORLD, Map.of(Feature.CHALLENGER_WORLD, true));
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CHALLENGER_WORLD, false));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @After
    public void tearDown() {
        serviceStatic.close();
        questData.close();
        restoreEquips();
        ItemBurningPlus.useLedger(oldLedger);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private void restoreEquips() {
        for (var e : savedEquips.entrySet()) {
            ItemData.getEquips().put(e.getKey(), e.getValue());
        }
        savedEquips.clear();
        for (int id : addedEquips) {
            ItemData.getEquips().remove(id);
        }
        addedEquips.clear();
    }

    private void seedEquip(int itemId, int reqLevel, int iStr, int iDex, int iInt, int iLuk,
                           int iPad, int iMad, int iPdd) {
        if (ItemData.getEquips().containsKey(itemId)) {
            savedEquips.putIfAbsent(itemId, ItemData.getEquips().get(itemId));
        } else {
            addedEquips.add(itemId);
        }
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(itemId);
        info.setrLevel((short) reqLevel);
        info.setiStr((short) iStr);
        info.setiDex((short) iDex);
        info.setiInt((short) iInt);
        info.setiLuk((short) iLuk);
        info.setiPad((short) iPad);
        info.setiMad((short) iMad);
        info.setiPDD((short) iPdd);
        info.setTuc((short) 8);
        info.setOptions(new ArrayList<>(Collections.nCopies(7, 0)));
        ItemData.getEquips().put(itemId, info);
    }

    private static Equip fresh(int itemId) {
        EquipItemInfo info = ItemData.getEquipInfoById(itemId);
        assertNotNull("missing seeded equip info " + itemId, info);
        return info.toEquip();
    }

    private static List<Integer> baseLines(Equip eq) {
        return List.of(eq.getOptionBase(0), eq.getOptionBase(1), eq.getOptionBase(2));
    }

    private static List<Integer> bonusLines(Equip eq) {
        return List.of(eq.getOptionBonus(0), eq.getOptionBonus(1), eq.getOptionBonus(2));
    }

    private static BurningEventRun run(long id, Set<Integer> worlds) {
        RunDraft draft = new RunDraft("Test", worlds, Set.of(Track.ITEM_BURNING_PLUS), START, END, END, EXPIRY, "p");
        return new BurningEventRun(id, draft, null, null, RunPhase.ACTIVE, 1, "t", START);
    }

    private static Char player(int id, int worldId, int job, int level) {
        Char chr = MockUtil.createPlayer(id, 500 + id, "Tester", level);
        chr.setAccount(new Account(500 + id, worldId));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.getQuestManager().addCustomQuest(new Quest(A_GREATER_POWER, QuestStatus.Completed));
        return chr;
    }

    @SuppressWarnings("unchecked")
    private void loadFullDats() {
        restoreEquips();
        GameDataAssume.dats();
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
        if (StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings();
        }
        AtomicLong nextId = new AtomicLong(100);
        IdAssigner<Item> assigner = mock(IdAssigner.class);
        org.mockito.Mockito.doAnswer(inv -> {
            ((Item) inv.getArgument(0)).setId(nextId.getAndIncrement());
            return null;
        }).when(assigner).assignId(any(Item.class));
        Item.setIdAssigner(assigner);
    }

    @Test
    public void interactiveGearGetsScrollsAndBonusPotentialWhileHeroicGetsNone() {
        // Heroic: unchanged, no scroll deltas and no bonus potential
        Equip heroicHat = fresh(HAT_BOWMAN);
        ItemBurningPlus.apply(heroicHat, BOWMASTER, ItemBurningPlus.ISSUED, HAT, false, true);
        assertEquals(List.of(0, 0, 0), bonusLines(heroicHat));
        assertEquals(30, heroicHat.getiDex());
        assertEquals(0, heroicHat.getiMaxHp());
        assertEquals(0, heroicHat.getiPad());
        assertEquals(100, heroicHat.getiPDD());

        // Interactive issued (-1): 70% traces + Rare armor / Epic weapon bonus potential
        Equip hat = fresh(HAT_BOWMAN);
        ItemBurningPlus.apply(hat, BOWMASTER, ItemBurningPlus.ISSUED, HAT, false, false);
        assertEquals(List.of(12011, 2011, 0), bonusLines(hat));
        assertEquals(30 + 48, hat.getiDex());
        assertEquals(840, hat.getiMaxHp());
        assertEquals(100 + 60, hat.getiPDD());
        assertEquals(1, hat.getiPad());

        Equip gloves = fresh(GLOVES_BOWMAN);
        ItemBurningPlus.apply(gloves, BOWMASTER, ItemBurningPlus.ISSUED, GLOVES, false, false);
        assertEquals(List.of(12011, 2011, 0), bonusLines(gloves));
        assertEquals(5 + 16, gloves.getiPad());

        Equip shoulder = fresh(SHOULDER_BOWMAN);
        ItemBurningPlus.apply(shoulder, BOWMASTER, ItemBurningPlus.ISSUED, SHOULDER, false, false);
        assertEquals(List.of(12011, 2011, 0), bonusLines(shoulder));
        assertEquals(15 + 8, shoulder.getiDex());
        assertEquals(140, shoulder.getiMaxHp());
        assertEquals(80 + 10, shoulder.getiPDD());

        Equip bow = fresh(BOW);
        ItemBurningPlus.apply(bow, BOWMASTER, ItemBurningPlus.ISSUED, WEAPON, false, false);
        assertEquals(List.of(22051, 12051, 0), bonusLines(bow));
        assertEquals(192 + 45, bow.getiPad());
        assertEquals(40 + 18, bow.getiDex());

        // Upgrading the same equip in place across stage 0 -> stage 1 sets 15% traces without double-adding
        ItemBurningPlus.apply(hat, BOWMASTER, 0, HAT, false, false);
        assertEquals(List.of(12011, 2011, 0), bonusLines(hat));
        assertEquals(30 + 48, hat.getiDex());

        ItemBurningPlus.apply(hat, BOWMASTER, 1, HAT, false, false);
        assertEquals(List.of(22042, 12011, 0), bonusLines(hat));
        assertEquals(30 + 120, hat.getiDex());
        assertEquals(2040, hat.getiMaxHp());
        assertEquals(100 + 180, hat.getiPDD());
        assertEquals(1, hat.getiPad());

        ItemBurningPlus.apply(bow, BOWMASTER, 1, WEAPON, false, false);
        assertEquals(List.of(32051, 22051, 0), bonusLines(bow));
        assertEquals(192 + 81, bow.getiPad());
        assertEquals(40 + 36, bow.getiDex());

        // Magic class (Lethe) uses MATT/INT bonus potential and Magic ATT scroll stats
        Equip mageHat = fresh(HAT_BOWMAN);
        ItemBurningPlus.apply(mageHat, LETHE, ItemBurningPlus.ISSUED, HAT, false, false);
        assertEquals(List.of(12012, 2012, 0), bonusLines(mageHat));
        assertEquals(48, mageHat.getiInt());
        assertEquals(1, mageHat.getiMad());
        assertEquals(0, mageHat.getiPad());

        ItemBurningPlus.apply(mageHat, LETHE, 1, HAT, false, false);
        assertEquals(List.of(22043, 12012, 0), bonusLines(mageHat));
        assertEquals(120, mageHat.getiInt());
        assertEquals(1, mageHat.getiMad());

        Equip mageWeapon = fresh(BOW);
        ItemBurningPlus.apply(mageWeapon, LETHE, 1, WEAPON, false, false);
        assertEquals(List.of(32053, 22052, 0), bonusLines(mageWeapon));
        assertEquals(81, mageWeapon.getiMad());
        assertEquals(18 + 18, mageWeapon.getiInt()); // base 0 + 36

        // Star Force enchantStats on Interactive pieces reflect scrolled stats (higher than unscrolled, matching recalc)
        Equip heroicBow = fresh(BOW);
        ItemBurningPlus.apply(heroicBow, BOWMASTER, 1, WEAPON, false, true);
        assertTrue(bow.getEnchantStat(EnchantStat.PAD) > heroicBow.getEnchantStat(EnchantStat.PAD));
        Equip bowCopy = (Equip) bow.deepCopy();
        bowCopy.recalcEnchantmentStats();
        assertEquals(bowCopy.getEnchantStat(EnchantStat.PAD), bow.getEnchantStat(EnchantStat.PAD));

        assertTrue(mageWeapon.getEnchantStat(EnchantStat.MAD) > 0);
        Equip mageWeaponCopy = (Equip) mageWeapon.deepCopy();
        mageWeaponCopy.recalcEnchantmentStats();
        assertEquals(mageWeaponCopy.getEnchantStat(EnchantStat.MAD), mageWeapon.getEnchantStat(EnchantStat.MAD));

        Equip heroicHatStage1 = fresh(HAT_BOWMAN);
        ItemBurningPlus.apply(heroicHatStage1, BOWMASTER, 1, HAT, false, true);
        assertTrue(hat.getEnchantStat(EnchantStat.DEF) > heroicHatStage1.getEnchantStat(EnchantStat.DEF));
        Equip hatCopy = (Equip) hat.deepCopy();
        hatCopy.recalcEnchantmentStats();
        assertEquals(hatCopy.getEnchantStat(EnchantStat.DEF), hat.getEnchantStat(EnchantStat.DEF));
    }

    @Test
    public void demonAvengerGetsHpPercentPotentialNonNullFlamesAndDaScrolls() {
        Equip heroicHat = fresh(HAT_WARRIOR);
        ItemBurningPlus.apply(heroicHat, DEMON_AVENGER, ItemBurningPlus.ISSUED, HAT, false, true);
        assertEquals(List.of(20045, 10045, 10045), baseLines(heroicHat));
        assertEquals(List.of(0, 0, 0), bonusLines(heroicHat));
        assertTrue("DA armor must receive fixed HP/STR flames", heroicHat.getExGradeOption() != 0);
        assertEquals(1350, heroicHat.getfHP());
        assertEquals(24, heroicHat.getfSTR());
        assertEquals(3, heroicHat.getfATT());
        assertEquals(3, heroicHat.getfAllStat());

        Equip daHat = fresh(HAT_WARRIOR);
        ItemBurningPlus.apply(daHat, DEMON_AVENGER, ItemBurningPlus.ISSUED, HAT, false, false);
        assertEquals(List.of(12011, 2011, 0), bonusLines(daHat));
        assertEquals(3240, daHat.getiMaxHp());
        assertEquals(100 + 60, daHat.getiPDD());
        assertEquals(1, daHat.getiPad());
        assertEquals(30, daHat.getiStr()); // base STR untouched

        ItemBurningPlus.apply(daHat, DEMON_AVENGER, 1, HAT, false, false);
        assertEquals(List.of(30045, 30045, 0), baseLines(daHat));
        assertEquals(List.of(22045, 12011, 0), bonusLines(daHat));
        assertEquals(8040, daHat.getiMaxHp());
        assertEquals(100 + 180, daHat.getiPDD());

        ItemBurningPlus.apply(daHat, DEMON_AVENGER, 3, HAT, true, false);
        assertEquals(List.of(40557, 30045, 0), baseLines(daHat));

        Equip weapon = fresh(DESPERADO);
        ItemBurningPlus.apply(weapon, DEMON_AVENGER, 1, WEAPON, false, false);
        assertEquals(List.of(30602, 20291, 20051), baseLines(weapon));
        assertEquals(List.of(32051, 22051, 0), bonusLines(weapon));
        assertTrue("DA weapon flame includes HP instead of AllStat", weapon.getfHP() > 0);
        assertEquals(0, weapon.getfAllStat());
        assertTrue(weapon.getFlameLines().stream().anyMatch(f -> f.stat() == FlameStat.MaxHP));
        assertEquals(197 + 81, weapon.getiPad());
        assertEquals(1800, weapon.getiMaxHp());
    }

    @Test
    public void xenonGetsAllStatPercentPotentialMultiStatFlamesAndAllStatScrolls() {
        Equip hat = fresh(HAT_THIEF);
        ItemBurningPlus.apply(hat, XENON, ItemBurningPlus.ISSUED, HAT, false, false);
        assertEquals(List.of(20086, 20086, 0), baseLines(hat));
        assertEquals(List.of(12011, 2011, 0), bonusLines(hat));
        assertTrue(hat.getExGradeOption() != 0);
        assertEquals(24, hat.getfLUK());
        assertEquals(12, hat.getfSTR());
        assertEquals(12, hat.getfDEX());
        assertEquals(3, hat.getfATT());
        assertEquals(3, hat.getfAllStat());
        assertEquals(30 + 48, hat.getiLuk());
        assertEquals(30, hat.getiDex());
        assertEquals(0, hat.getiStr());

        ItemBurningPlus.apply(hat, XENON, 0, HAT, false, false);
        assertEquals(List.of(30086, 20086, 0), baseLines(hat));

        ItemBurningPlus.apply(hat, XENON, 1, HAT, false, false);
        assertEquals(List.of(30086, 30086, 0), baseLines(hat));
        assertEquals(List.of(22086, 12011, 0), bonusLines(hat));
        assertEquals(48, hat.getiStr());
        assertEquals(30 + 48, hat.getiDex());
        assertEquals(48, hat.getiInt());
        assertEquals(30 + 48, hat.getiLuk());
        assertEquals(2040, hat.getiMaxHp());
        assertEquals(100 + 180, hat.getiPDD());

        ItemBurningPlus.apply(hat, XENON, 3, HAT, false, false);
        assertEquals(List.of(40086, 30086, 0), baseLines(hat));

        Equip weapon = fresh(BOW);
        ItemBurningPlus.apply(weapon, XENON, 1, WEAPON, false, false);
        assertEquals(List.of(32051, 22051, 0), bonusLines(weapon));
        assertEquals(192 + 81, weapon.getiPad());
        assertEquals(36, weapon.getiLuk());
    }

    @Test
    public void missingClassWeaponsAndZeroResolveCleanlyInChallengerGearAndItemBurningPlus() {
        ChallengerGear.Row weaponRow = ChallengerGear.rows().stream()
                .filter(r -> "weapon".equals(r.kind())).findFirst().orElseThrow();

        Char kanna = player(1, CHALLENGER_WORLD, KANNA, 200);
        Char lynn = player(2, CHALLENGER_WORLD, LYNN, 200);
        Char bt = player(3, CHALLENGER_WORLD, BEAST_TAMER, 200);
        Char sia0 = player(4, CHALLENGER_WORLD, SIA_BEGINNER, 200);
        Char sia4 = player(5, CHALLENGER_WORLD, SIA, 200);
        Char zero = player(6, CHALLENGER_WORLD, ZERO, 200);

        assertEquals(KANNA_FAN, ChallengerGear.itemOf(kanna, weaponRow));
        assertEquals(KANNA_FAN, ItemBurningPlus.itemOf(kanna, WEAPON));
        assertEquals(LYNN_SCEPTER, ChallengerGear.itemOf(lynn, weaponRow));
        assertEquals(LYNN_SCEPTER, ChallengerGear.itemOf(bt, weaponRow));
        assertEquals(SIA_LIGHT, ChallengerGear.itemOf(sia0, weaponRow));
        assertEquals(SIA_LIGHT, ChallengerGear.itemOf(sia4, weaponRow));
        assertEquals(0, ChallengerGear.itemOf(zero, weaponRow));
        assertEquals(0, ItemBurningPlus.itemOf(zero, WEAPON));

        Set<Integer> templates = ItemBurningPlus.gearTemplates();
        assertTrue(templates.containsAll(List.of(KANNA_FAN, KANNA_SAFE_FAN, LYNN_SCEPTER, SIA_LIGHT)));
    }

    @Test
    public void kannaWeaponUpgradeZeroSevenPieceStartButton1200AndZeroSetOverlayWork() {
        loadFullDats();

        Char kanna = player(21, CHALLENGER_WORLD, KANNA, 225);
        List<Equip> kannaPieces = ItemBurningPlus.issuedPieces(kanna);
        assertNotNull(kannaPieces);
        assertEquals(8, kannaPieces.size());
        assertEquals(KANNA_SAFE_FAN, kannaPieces.get(WEAPON - 1).getItemId());
        assertNull(ItemBurningPlus.start(kanna));
        ItemBurningPlus.Step step0 = ItemBurningPlus.step(0);
        kanna.getQuestManager().completeQuestSilently(step0.bossQuest());
        ItemBurningPlus.setKey(kanna, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step0.crest()));
        try (MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class)) {
            assertTrue(ItemBurningPlus.clear(kanna, 0));
        }
        Item upgradedFan = kanna.getEquipInventory().getItemByItemID(KANNA_SAFE_FAN);
        assertNotNull(upgradedFan);
        assertEquals(18, ((Equip) upgradedFan).getChuc());

        // Zero in 11-stage: 7 armor pieces, weapon=0, button 1200 sets Q41907=1015, Lazuli contributes to set 1015
        Char zero = player(22, CHALLENGER_WORLD, ZERO, 225);
        List<Equip> zeroPieces = ItemBurningPlus.issuedPieces(zero);
        assertNotNull(zeroPieces);
        assertEquals(7, zeroPieces.size());
        assertNull(ItemBurningPlus.start(zero));
        assertEquals("0", ItemBurningPlus.key(zero, ItemBurningPlus.MAIN_RECORD, "weapon"));
        assertEquals(7, zero.getEquipInventory().getItems().size());

        ItemBurningPlus.onButton(zero, ItemBurningPlus.WINDOW, 1200);
        Quest zeroSetQuest = zero.getQuestManager().getQuestById(41907);
        assertNotNull(zeroSetQuest);
        assertEquals("1015", zeroSetQuest.getQRValue());

        // Equip Challenger warrior armor top + Lazuli and verify set 1015 count adds +1 for Lazuli
        Equip top = (Equip) zero.getEquipInventory().getItems().stream()
                .filter(i -> i.getItemId() == 1042463).findFirst().orElseThrow();
        top.setBagIndex(5);
        zero.getEquipInventory().removeItem(top, false);
        zero.getEquippedInventory().addItem(top);
        Equip lazuli = ItemData.getEquipDeepCopy(LAZULI_RANK7, false);
        assertNotNull(lazuli);
        lazuli.setBagIndex(11);
        zero.getEquippedInventory().addItem(lazuli);
        zero.getEquippedInventory().recalcBaseStats(zero);
        Map<Integer, Integer> setCounts = new HashMap<>();
        ItemBurningPlus.addSetPieces(zero, setCounts);
        assertEquals(Integer.valueOf(1), setCounts.get(1015));
    }

    @Test
    public void stageClearAppliesRunExpiryOnlyToChallengerKey2340001() {
        loadFullDats();

        BurningEventData profile = BurningEventData.load();
        BurningEventRun r = run(77L, Set.of(BERA));
        BurningEventData elevenView = profile.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name(),
                        EventSettings.WORLD_SCOPE, EventSettings.WorldScope.ANY.name()),
                Map.of(), null, Map.of()));
        when(mockService.itemRunIn(eq(BERA), any())).thenReturn(Optional.of(r));
        when(mockService.profile(r)).thenReturn(elevenView);

        Char chr = player(31, BERA, BOWMASTER, 260);
        chr.setItemBurningPlusStarted(true);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");
        ItemBurningPlus.Step step0 = ItemBurningPlus.step(0);
        chr.getQuestManager().addCustomQuest(new Quest(step0.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step0.crest()));

        assertTrue(ItemBurningPlus.clear(chr, 0));
        Item key = chr.getConsumeInventory().getItemByItemID(IgnitiaSet.KEY_ITEM);
        assertNotNull(key);
        assertEquals(EXPIRY.toEpochMilli(), key.getDateExpire().toMillis());

        // Admin overrides item:key to another item (2000005): treated as a normal permanent item
        BurningEventData overriddenView = profile.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name(),
                        EventSettings.WORLD_SCOPE, EventSettings.WorldScope.ANY.name()),
                Map.of(), null, Map.of("item:key", new RunRewards.RewardValue(2000005, 5, 0))));
        when(mockService.profile(r)).thenReturn(overriddenView);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "1");
        ItemBurningPlus.Step step1 = ItemBurningPlus.step(1);
        chr.getQuestManager().addCustomQuest(new Quest(step1.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step1.crest()));

        assertTrue(ItemBurningPlus.clear(chr, 1));
        Item potion = chr.getConsumeInventory().getItemByItemID(2000005);
        assertNotNull(potion);
        assertEquals(FileTime.MAX_TIME(), potion.getDateExpire());
    }

    @Test
    public void stageKeysStackIntoTimedStackWhenConsumeInventoryIsFull() {
        loadFullDats();

        BurningEventData profile = BurningEventData.load();
        BurningEventRun r = run(78L, Set.of(BERA));
        BurningEventData elevenView = profile.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name(),
                        EventSettings.WORLD_SCOPE, EventSettings.WorldScope.ANY.name()),
                Map.of(), null, Map.of()));
        when(mockService.itemRunIn(eq(BERA), any())).thenReturn(Optional.of(r));
        when(mockService.profile(r)).thenReturn(elevenView);

        Char chr = player(32, BERA, BOWMASTER, 260);
        chr.setItemBurningPlusStarted(true);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");
        ItemBurningPlus.Step step0 = ItemBurningPlus.step(0);
        chr.getQuestManager().addCustomQuest(new Quest(step0.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step0.crest()));
        assertTrue(ItemBurningPlus.clear(chr, 0));

        // Fill every remaining Consume slot so only the existing timed 2340001 stack has room
        while (!chr.getConsumeInventory().isFull()) {
            Item filler = ItemData.getItemDeepCopy(2000005);
            assertNotNull(filler);
            filler.setQuantity(1);
            filler.setBagIndex(chr.getConsumeInventory().getFirstOpenSlot());
            chr.getConsumeInventory().addItem(filler);
        }
        assertTrue(chr.getConsumeInventory().isFull());

        ItemBurningPlus.Step step1 = ItemBurningPlus.step(1);
        chr.getQuestManager().addCustomQuest(new Quest(step1.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step1.crest()));
        assertTrue(ItemBurningPlus.clear(chr, 1));

        List<Item> keyStacks = chr.getConsumeInventory().getItems().stream()
                .filter(i -> i.getItemId() == IgnitiaSet.KEY_ITEM)
                .toList();
        assertEquals(1, keyStacks.size());
        assertEquals(4, keyStacks.get(0).getQuantity());
        assertEquals(EXPIRY.toEpochMilli(), keyStacks.get(0).getDateExpire().toMillis());
        assertTrue(chr.getFirstEnterRewards().isEmpty());
    }

    @Test
    public void stageKeysOverflowToPersistentTimedGiftWhenConsumeIsFullWithoutMatchingStack() {
        loadFullDats();
        db.keepTables("items", "first_enter_rewards");

        BurningEventData profile = BurningEventData.load();
        BurningEventRun r = run(79L, Set.of(BERA));
        BurningEventData elevenView = profile.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name(),
                        EventSettings.WORLD_SCOPE, EventSettings.WorldScope.ANY.name()),
                Map.of(), null, Map.of()));
        when(mockService.itemRunIn(eq(BERA), any())).thenReturn(Optional.of(r));
        when(mockService.profile(r)).thenReturn(elevenView);

        Char chr = player(33, BERA, BOWMASTER, 260);
        chr.getConsumeInventory().setId(9901);
        chr.setItemBurningPlusStarted(true);
        while (!chr.getConsumeInventory().isFull()) {
            Item filler = ItemData.getItemDeepCopy(2000005);
            assertNotNull(filler);
            filler.setQuantity(1);
            filler.setBagIndex(chr.getConsumeInventory().getFirstOpenSlot());
            chr.getConsumeInventory().addItem(filler);
        }

        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");
        ItemBurningPlus.Step step0 = ItemBurningPlus.step(0);
        chr.getQuestManager().addCustomQuest(new Quest(step0.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step0.crest()));
        assertTrue(ItemBurningPlus.clear(chr, 0));

        assertNull(chr.getConsumeInventory().getItemByItemID(IgnitiaSet.KEY_ITEM));
        assertEquals(1, chr.getFirstEnterRewards().size());
        FirstEnterReward gift = chr.getFirstEnterRewards().iterator().next();
        assertNotNull(gift.getItem());
        assertTrue(gift.getItem().getId() > 0);
        assertEquals(IgnitiaSet.KEY_ITEM, gift.getItem().getItemId());
        assertEquals(2, gift.getItem().getQuantity());
        assertEquals(EXPIRY.toEpochMilli(), gift.getItem().getDateExpire().toMillis());
        assertEquals(1, db.rows("first_enter_rewards").size());
        assertEquals(gift.getItem().getId(), ((Number) db.rows("first_enter_rewards").get(0).get("storeditemid")).longValue());
        assertEquals(1, db.rows("items").size());

        // Reloading after a relog and claiming into a freed slot preserves the timed item
        FirstEnterRewardDao dao = (FirstEnterRewardDao) SworDaoFactory.getByClass(FirstEnterReward.class);
        Char reloaded = player(33, BERA, BOWMASTER, 260);
        reloaded.getConsumeInventory().setId(9901);
        Set<FirstEnterReward> loadedGifts = dao.getFirstEnterRewardsByAccount(reloaded, reloaded.getAccount());
        assertEquals(1, loadedGifts.size());
        FirstEnterReward loadedGift = loadedGifts.iterator().next();
        assertNotNull(loadedGift.getItem());
        assertEquals(EXPIRY.toEpochMilli(), loadedGift.getItem().getDateExpire().toMillis());

        reloaded.getFirstEnterRewards().addAll(loadedGifts);
        try (MockedStatic<AutoSave> autoSave = mockStatic(AutoSave.class)) {
            autoSave.when(() -> AutoSave.saveNow(any())).thenReturn(true);
            assertNull(FirstEnterReward.claim(reloaded, loadedGift.getId()));
        }
        Item claimedKey = reloaded.getConsumeInventory().getItemByItemID(IgnitiaSet.KEY_ITEM);
        assertNotNull(claimedKey);
        assertEquals(2, claimedKey.getQuantity());
        assertEquals(EXPIRY.toEpochMilli(), claimedKey.getDateExpire().toMillis());
    }

    @Test
    public void ignitiaHandlersSplitEightStageFromElevenStage() {
        loadFullDats();
        BurningEventData profile = BurningEventData.load();

        // Wire 8-stage run context vs 11-stage run context and exercise InventoryHandler & ItemHandler
        Char eightChr = spy(player(41, BERA, BOWMASTER, 260));
        when(eightChr.isOnline()).thenReturn(true);

        BurningEventRun eightRun = run(88L, Set.of(BERA));
        BurningEventData eightProfile = profile.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.EIGHT.name()),
                Map.of(), null, Map.of()));
        EventContext eightCtx = new EventContext(eightRun, eightProfile, Track.ITEM_BURNING_PLUS,
                eightChr.getUserId(), eightChr.getId(), BERA, NOW);
        when(mockService.own(eq(eightChr), eq(Track.ITEM_BURNING_PLUS), any())).thenReturn(Optional.of(eightCtx));

        eightChr.setUser(new User());
        Client client = new Client(new EmbeddedChannel(), new byte[4], new byte[4]);
        client.setChr(eightChr);
        eightChr.setClient(client);

        Item keyItem = ItemData.getItemDeepCopy(IgnitiaSet.KEY_ITEM);
        keyItem.setBagIndex(1);
        keyItem.setQuantity(2);
        eightChr.getConsumeInventory().addItem(keyItem);

        Equip wornHat = fresh(HAT_BOWMAN);
        wornHat.setBagIndex(1);
        eightChr.getEquippedInventory().addItem(wornHat);

        // 8-stage drag routes to IgnitiaEffects.apply (NOT IgnitiaSet.use)
        try (MockedStatic<IgnitiaEffects> effects = mockStatic(IgnitiaEffects.class);
             MockedStatic<IgnitiaSet> ignitiaSet = mockStatic(IgnitiaSet.class)) {
            effects.when(() -> IgnitiaEffects.eightStageContext(eightChr)).thenReturn(Optional.of(eightCtx));
            effects.when(() -> IgnitiaEffects.apply(eightChr, eightCtx, keyItem.getId(), wornHat.getId()))
                    .thenReturn(ActionResult.APPLIED);

            OutPacket dragPkt = new OutPacket();
            dragPkt.encodeShort((short) 1);
            dragPkt.encodeInt(IgnitiaSet.KEY_ITEM);
            dragPkt.encodeInt(1);
            InventoryHandler.handleIgnitiaKeyApplyRequest(client, new InPacket(dragPkt.getData()));

            effects.verify(() -> IgnitiaEffects.apply(eightChr, eightCtx, keyItem.getId(), wornHat.getId()));
            ignitiaSet.verifyNoInteractions();
        }

        // 8-stage double-click refuses without calling IgnitiaSet.use or consuming key
        try (MockedStatic<IgnitiaEffects> effects = mockStatic(IgnitiaEffects.class);
             MockedStatic<IgnitiaSet> ignitiaSet = mockStatic(IgnitiaSet.class)) {
            effects.when(() -> IgnitiaEffects.eightStageContext(eightChr)).thenReturn(Optional.of(eightCtx));
            OutPacket usePkt = new OutPacket();
            usePkt.encodeInt(0);
            usePkt.encodeShort((short) 1);
            usePkt.encodeInt(IgnitiaSet.KEY_ITEM);
            usePkt.encodeInt(1);
            ItemHandler.handleUserScriptItemUseRequest(client, new InPacket(usePkt.getData()));

            ignitiaSet.verifyNoInteractions();
            assertEquals(2, keyItem.getQuantity());
        }

        // 11-stage drag and double-click both keep IgnitiaSet.use (Q12301)
        Char elevenChr = spy(player(42, CHALLENGER_WORLD, BOWMASTER, 260));
        when(elevenChr.isOnline()).thenReturn(true);
        elevenChr.setSkills(Set.of());
        elevenChr.setUser(new User());
        Client client11 = new Client(new EmbeddedChannel(), new byte[4], new byte[4]);
        client11.setChr(elevenChr);
        elevenChr.setClient(client11);

        Item key11 = ItemData.getItemDeepCopy(IgnitiaSet.KEY_ITEM);
        key11.setBagIndex(1);
        key11.setQuantity(3);
        elevenChr.getConsumeInventory().addItem(key11);
        Equip hat11 = fresh(HAT_BOWMAN);
        hat11.setBagIndex(1);
        elevenChr.getEquippedInventory().addItem(hat11);

        try (MockedStatic<IgnitiaEffects> effects = mockStatic(IgnitiaEffects.class)) {
            effects.when(() -> IgnitiaEffects.eightStageContext(elevenChr)).thenReturn(Optional.empty());
            OutPacket drag11 = new OutPacket();
            drag11.encodeShort((short) 1);
            drag11.encodeInt(IgnitiaSet.KEY_ITEM);
            drag11.encodeInt(1);
            InventoryHandler.handleIgnitiaKeyApplyRequest(client11, new InPacket(drag11.getData()));
            assertEquals(1, IgnitiaSet.count(elevenChr));
            assertEquals(2, key11.getQuantity());

            OutPacket use11 = new OutPacket();
            use11.encodeInt(0);
            use11.encodeShort((short) 1);
            use11.encodeInt(IgnitiaSet.KEY_ITEM);
            use11.encodeInt(1);
            ItemHandler.handleUserScriptItemUseRequest(client11, new InPacket(use11.getData()));
            assertEquals(2, IgnitiaSet.count(elevenChr));
            assertEquals(1, key11.getQuantity());
        }
    }
}
