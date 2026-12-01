package net.swordie.ms.client.character.challenger;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrideStore;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.SettingChange;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ItemBurningPlusNonChallengerTest {

    private static final int BERA = WorldId.Bera.getVal();
    private static final int SCANIA = WorldId.Scania.getVal();
    private static final int CHALLENGER = WorldId.Challenger.getVal();
    private static final int A_GREATER_POWER = 1466;
    private static final int CHALLENGER_KEY = 2340001;
    private static final int POTION_KEY_OVERRIDE = 2000005;
    private static final Instant START = Instant.parse("2026-11-11T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant CLAIMS_END = Instant.parse("2026-12-15T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-11-18T20:00:00Z");
    private static final Instant CLAIM_ONLY_NOW = Instant.parse("2026-12-05T00:00:00Z");

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private MockedStatic<BurningEventService> serviceStatic;
    private BurningEventService mockService;
    private AccountLedger oldLedger;
    private ItemBurningPlus.RunStartStore oldRunStore;
    private final Set<Integer> startedAccounts = new HashSet<>();
    private final Map<Long, Map<Integer, Integer>> runEnrollments = new HashMap<>();
    private final List<int[]> grantedGifts = new ArrayList<>();

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @Before
    public void setUp() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(NOW, ZoneOffset.UTC));
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(SCANIA, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
        oldLedger = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return startedAccounts.contains(accId) ? 1 : NONE;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                if (amount == NONE) {
                    startedAccounts.remove(accId);
                } else {
                    startedAccounts.add(accId);
                }
                return true;
            }
        });
        oldRunStore = ItemBurningPlus.useRunStartStore(new ItemBurningPlus.RunStartStore() {
            @Override
            public boolean hasLoginEnrollment(long runId, int userId) {
                return runEnrollments.getOrDefault(runId, Map.of()).containsKey(userId);
            }

            @Override
            public boolean isCharacterEnrolled(long runId, int characterId) {
                return runEnrollments.getOrDefault(runId, Map.of()).containsValue(characterId);
            }

            @Override
            public ItemBurningPlus.Refusal commit(Char chr, BurningEventRun run, BurningEventData view,
                                                  List<HeroicItemReward> plans, Instant at) {
                if (EventSettings.itemLimitScope(view) == EventSettings.ItemLimitScope.PER_RUN_LOGIN) {
                    Map<Integer, Integer> byUser = runEnrollments.computeIfAbsent(run.id(), k -> new HashMap<>());
                    if (byUser.containsKey(chr.getUserId())) {
                        return ItemBurningPlus.Refusal.ACCOUNT;
                    }
                    byUser.put(chr.getUserId(), chr.getId());
                } else {
                    int accId = chr.getAccount().getId();
                    if (!startedAccounts.add(accId)) {
                        return ItemBurningPlus.Refusal.ACCOUNT;
                    }
                }
                return null;
            }
        });
        mockService = mock(BurningEventService.class);
        serviceStatic = mockStatic(BurningEventService.class);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);
    }

    @After
    public void tearDown() {
        serviceStatic.close();
        questData.close();
        ItemBurningPlus.useRunStartStore(oldRunStore);
        ItemBurningPlus.useLedger(oldLedger);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        startedAccounts.clear();
        runEnrollments.clear();
        grantedGifts.clear();
    }

    private static BurningEventRun run(long id, Set<Integer> worlds) {
        RunDraft draft = new RunDraft("Test Run", worlds, Set.of(Track.ITEM_BURNING_PLUS),
                START, END, CLAIMS_END, CLAIMS_END, BurningEventData.PROFILE_ID);
        return new BurningEventRun(id, draft, null, null, RunPhase.ACTIVE, 1L, "admin", START.minus(Duration.ofDays(1)));
    }

    private void bindRun(BurningEventRun run, Map<String, String> rules, Map<String, RunRewards.RewardValue> rewards) {
        BurningEventData shipped = BurningEventData.load();
        BurningEventData view = shipped.with(RunOverrides.of(rules, Map.of(), null, rewards));
        for (int worldId : run.config().worlds()) {
            when(mockService.itemRunIn(worldId, NOW)).thenReturn(Optional.of(run));
            when(mockService.itemRunIn(worldId, CLAIM_ONLY_NOW)).thenReturn(Optional.of(run));
        }
        when(mockService.run(run.id())).thenReturn(Optional.of(run));
        when(mockService.profile(run)).thenReturn(view);
        when(mockService.profile(run.id())).thenReturn(view);
    }

    private static Char player(int charId, int userId, int accId, int worldId, int level, boolean greaterPower) {
        Char chr = MockUtil.createChar();
        chr.setId(charId);
        chr.setUserId(userId);
        Account acc = new Account(accId, worldId);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(312);
        if (greaterPower) {
            chr.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        }
        return chr;
    }

    @BeforeClass
    public static void loadStringsOnce() {
        Path setInfos = Path.of(ServerConstants.DAT_DIR, "setItemInfos.dat");
        if (Files.isRegularFile(setInfos)) {
            EtcData.loadSetItemInfos(setInfos.toFile(), true);
        }
        Path itemStrings = Path.of(ServerConstants.DAT_DIR, "strings", "items.dat");
        if (Files.isRegularFile(itemStrings) && StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings();
        }
    }

    @SuppressWarnings("unchecked")
    private static void loadItemData() {
        GameDataAssume.dats();
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
        if (StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings();
        }
        AtomicLong nextId = new AtomicLong(1);
        IdAssigner<Item> assigner = mock(IdAssigner.class);
        org.mockito.Mockito.doAnswer(inv -> {
            Item item = inv.getArgument(0);
            item.setId(nextId.getAndIncrement());
            return null;
        }).when(assigner).assignId(any(Item.class));
        Item.setIdAssigner(assigner);
    }

    private static String mainRecordStart(Char chr) {
        Quest quest = chr.getQuestManager().getQuestById(ItemBurningPlus.MAIN_RECORD);
        return quest == null ? null : quest.getProperty("start");
    }

    private static void markStage0Clearable(Char chr) {
        ItemBurningPlus.Step step0 = ItemBurningPlus.step(0);
        chr.getAvatarData().getCharacterStat().setLevel(step0.level());
        chr.getQuestManager().getQuests().put(step0.bossQuest(), new Quest(step0.bossQuest(), QuestStatus.Completed));
        ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step0.crest()));
    }

    @Test
    public void nonChallengerInElevenAnyRunSyncsStartsAndClearsWithDefaultKeys() throws Exception {
        loadItemData();
        BurningEventRun r = run(10L, Set.of(BERA));
        bindRun(r, Map.of(EventSettings.WORLD_SCOPE, "ANY"), Map.of());

        Char beraChr = player(101, 50, 7, BERA, 200, true);
        ItemBurningPlus.sync(beraChr);
        assertEquals("0", mainRecordStart(beraChr));
        assertNull(ItemBurningPlus.refusal(beraChr));

        try (MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class)) {
            gifts.when(() -> EventGifts.give(org.mockito.ArgumentMatchers.any(), anyInt(), anyInt(),
                    org.mockito.ArgumentMatchers.anyString())).thenAnswer(inv -> {
                grantedGifts.add(new int[]{inv.getArgument(1), inv.getArgument(2)});
                return null;
            });

            assertNull(ItemBurningPlus.start(beraChr));
            assertTrue(ItemBurningPlus.participating(beraChr));
            assertEquals(ItemBurningPlus.gearSlots(), beraChr.getEquipInventory().getItems().size());

            markStage0Clearable(beraChr);
            assertTrue(ItemBurningPlus.clear(beraChr, 0));
            assertEquals("1", ItemBurningPlus.key(beraChr, ItemBurningPlus.MAIN_RECORD, "step"));
            assertEquals(1, grantedGifts.size());
            assertEquals(CHALLENGER_KEY, grantedGifts.get(0)[0]);
            assertEquals(2, grantedGifts.get(0)[1]);
        }
    }

    @Test
    public void mixedRunWithChallengerScopeIgnoresSyncAndRefusesWorldOnBera() {
        BurningEventRun r = run(11L, Set.of(BERA, CHALLENGER));
        bindRun(r, Map.of(EventSettings.WORLD_SCOPE, "CHALLENGER"), Map.of());

        Char beraChr = player(102, 51, 8, BERA, 200, true);
        ItemBurningPlus.sync(beraChr);
        assertNull(beraChr.getQuestManager().getQuestById(ItemBurningPlus.MAIN_RECORD));
        assertEquals(ItemBurningPlus.Refusal.WORLD, ItemBurningPlus.refusal(beraChr));

        Char chalChr = player(103, 51, 9, CHALLENGER, 200, true);
        ItemBurningPlus.sync(chalChr);
        assertEquals("0", mainRecordStart(chalChr));
        assertNull(ItemBurningPlus.refusal(chalChr));
    }

    @Test
    public void customLevelAndZeroPrereqQuestAreEnforcedByRefusalAndStartInRun() throws Exception {
        loadItemData();
        BurningEventRun r = run(12L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                "item.min_level", "150",
                "item.prerequisite_quest", "0"), Map.of());

        Char low = player(104, 52, 10, BERA, 149, false);
        assertEquals(ItemBurningPlus.Refusal.LEVEL, ItemBurningPlus.refusal(low));
        List<Equip> lowPieces = ItemBurningPlus.issuedPieces(low);
        assertNotNull(lowPieces);
        assertEquals(ItemBurningPlus.Refusal.LEVEL, ItemBurningPlus.startInRun(low, r, lowPieces));

        Char ready = player(105, 53, 11, BERA, 150, false);
        assertNull(ItemBurningPlus.refusal(ready));
        List<Equip> readyPieces = ItemBurningPlus.issuedPieces(ready);
        assertNotNull(readyPieces);
        assertNull(ItemBurningPlus.startInRun(ready, r, readyPieces));
    }

    @Test
    public void newCharactersOnlyRefusesOldCharactersAndAllowsNewOnes() throws Exception {
        loadItemData();
        BurningEventRun r = run(13L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_NEW_CHARACTERS_ONLY, EventSetting.ON), Map.of());

        Char oldChr = player(106, 54, 12, BERA, 200, true);
        oldChr.setCreatedAt(START.minus(Duration.ofHours(1)));
        assertEquals(ItemBurningPlus.Refusal.NEW_CHARACTER, ItemBurningPlus.refusal(oldChr));
        assertEquals(ItemBurningPlus.Refusal.NEW_CHARACTER,
                ItemBurningPlus.startInRun(oldChr, r, ItemBurningPlus.issuedPieces(oldChr)));

        Char newChr = player(107, 55, 13, BERA, 200, true);
        newChr.setCreatedAt(START.plus(Duration.ofHours(1)));
        assertNull(ItemBurningPlus.refusal(newChr));
        assertNull(ItemBurningPlus.startInRun(newChr, r, ItemBurningPlus.issuedPieces(newChr)));
    }

    @Test
    public void perRunLoginIgnoresLegacyEverRowsRefusesQ102992AndSharesAcrossWorldsInRun() throws Exception {
        loadItemData();
        BurningEventRun r = run(14L, Set.of(BERA, SCANIA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_LIMIT_SCOPE, EventSettings.ItemLimitScope.PER_RUN_LOGIN.name()), Map.of());

        startedAccounts.add(14);
        Char chr1 = player(108, 60, 14, BERA, 200, true);
        ItemBurningPlus.sync(chr1);
        assertEquals("0", mainRecordStart(chr1));
        assertNull(ItemBurningPlus.refusal(chr1));

        assertNull(ItemBurningPlus.startInRun(chr1, r, ItemBurningPlus.issuedPieces(chr1)));
        assertTrue(ItemBurningPlus.participating(chr1));

        // Same character with Q102992.start=1 is refused even in another PER_RUN_LOGIN run
        BurningEventRun r2 = run(15L, Set.of(BERA));
        bindRun(r2, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_LIMIT_SCOPE, EventSettings.ItemLimitScope.PER_RUN_LOGIN.name()), Map.of());
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.refusal(chr1));

        // Same login in another world of run 14 is refused
        Char sameLoginScania = player(109, 60, 15, SCANIA, 200, true);
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.refusal(sameLoginScania));
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT,
                ItemBurningPlus.startInRun(sameLoginScania, r, ItemBurningPlus.issuedPieces(sameLoginScania)));

        // Different login in run 14 succeeds
        Char otherLogin = player(110, 61, 16, SCANIA, 200, true);
        assertNull(ItemBurningPlus.refusal(otherLogin));
        assertNull(ItemBurningPlus.startInRun(otherLogin, r, ItemBurningPlus.issuedPieces(otherLogin)));
    }

    @Test
    public void keysPerStageKeyStagesAndItemKeyOverrideAreAppliedInClear() {
        BurningEventRun r = run(16L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                "item.keys_per_stage", "3",
                "item.key_stages", "2"), Map.of());

        Char chr = player(111, 62, 17, BERA, 260, true);
        chr.setItemBurningPlusStarted(true);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");

        try (MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class)) {
            gifts.when(() -> EventGifts.give(org.mockito.ArgumentMatchers.any(), anyInt(), anyInt(),
                    org.mockito.ArgumentMatchers.anyString())).thenAnswer(inv -> {
                grantedGifts.add(new int[]{inv.getArgument(1), inv.getArgument(2)});
                return null;
            });

            for (int s = 0; s < 3; s++) {
                ItemBurningPlus.Step step = ItemBurningPlus.step(s);
                chr.getQuestManager().addCustomQuest(new Quest(step.bossQuest(), QuestStatus.Completed));
                ItemBurningPlus.setKey(chr, ItemBurningPlus.COIN_RECORD, "coin", String.valueOf(step.crest()));
                assertTrue(ItemBurningPlus.clear(chr, s));
            }
            assertEquals(2, grantedGifts.size());
            assertEquals(CHALLENGER_KEY, grantedGifts.get(0)[0]);
            assertEquals(3, grantedGifts.get(0)[1]);
            assertEquals(CHALLENGER_KEY, grantedGifts.get(1)[0]);
            assertEquals(3, grantedGifts.get(1)[1]);

            grantedGifts.clear();
            bindRun(r, Map.of(
                    EventSettings.WORLD_SCOPE, "ANY",
                    "item.keys_per_stage", "3",
                    "item.key_stages", "2"),
                    Map.of("item:key", new RunRewards.RewardValue(POTION_KEY_OVERRIDE, 7, 0)));
            ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");
            assertTrue(ItemBurningPlus.clear(chr, 0));
            assertEquals(1, grantedGifts.size());
            assertEquals(POTION_KEY_OVERRIDE, grantedGifts.get(0)[0]);
            assertEquals(7, grantedGifts.get(0)[1]);
        }
    }

    @Test
    public void freeAndCustomPassSettingsAreEnforcedByPassRefusalAndBuyPasses() {
        BurningEventRun r = run(17L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_PASS_PRICE, "0",
                EventSettings.ITEM_CREST_PER_PASS, "250",
                EventSettings.ITEM_PASSES_PER_WEEK, "3",
                EventSettings.ITEM_KILLS_PER_PASS, "500"), Map.of());

        Char chr = player(112, 63, 18, BERA, 200, true);
        chr.setUser(new User());
        chr.setItemBurningPlusStarted(true);

        assertEquals(3, ItemBurningPlus.passesLeft(chr));
        assertNull(ItemBurningPlus.passRefusal(chr));
        assertNull(ItemBurningPlus.buyPasses(chr, 2));
        assertEquals(1, ItemBurningPlus.passesLeft(chr));
        assertEquals("500", ItemBurningPlus.key(chr, ItemBurningPlus.COIN_RECORD, "coin"));
        assertEquals(ItemBurningPlus.PassRefusal.NO_PASSES, ItemBurningPlus.buyPasses(chr, 2));
    }

    @Test
    public void paidPassRespectsCashShopPreferPrepaidAndSendsQueryCashResult() {
        BurningEventRun r = run(18L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_PASS_PRICE, "500",
                EventSettings.ITEM_CREST_PER_PASS, "120"), Map.of());

        FeatureOverrides.setWorld(BERA, Map.of(
                Feature.CHALLENGER_WORLD, false,
                Feature.CASH_SHOP_PREFER_PREPAID, true));
        Char chr = spy(player(113, 64, 19, BERA, 200, true));
        chr.setUser(new User());
        chr.getAccount().setNxPrepaid(300);
        chr.getAccount().setNxCredit(400);
        chr.setItemBurningPlusStarted(true);

        List<Integer> headers = new ArrayList<>();
        org.mockito.Mockito.doAnswer(inv -> {
            OutPacket pkt = inv.getArgument(0);
            if (pkt != null) {
                headers.add((int) pkt.getHeader());
            }
            return null;
        }).when(chr).write(any(OutPacket.class));

        assertNull(ItemBurningPlus.buyPass(chr));
        assertEquals(0, chr.getAccount().getNxPrepaid());
        assertEquals(200, chr.getAccount().getNxCredit());
        assertEquals("120", ItemBurningPlus.key(chr, ItemBurningPlus.COIN_RECORD, "coin"));
        assertTrue(headers.contains((int) OutHeader.CASH_SHOP_QUERY_CASH_RESULT.getValue()));

        FeatureOverrides.setWorld(BERA, Map.of(
                Feature.CHALLENGER_WORLD, false,
                Feature.CASH_SHOP_PREFER_PREPAID, false));
        chr.getAccount().setNxPrepaid(300);
        chr.getAccount().setNxCredit(400);
        assertNull(ItemBurningPlus.buyPass(chr));
        assertEquals(200, chr.getAccount().getNxPrepaid());
        assertEquals(0, chr.getAccount().getNxCredit());
    }

    @Test
    public void killsPerPassAndCrestWeekStartAreHonored() {
        BurningEventRun r = run(20L, Set.of(BERA));
        Instant thursday = Instant.parse("2026-11-19T12:00:00Z");
        Instant friday = Instant.parse("2026-11-20T01:00:00Z");
        when(mockService.itemRunIn(BERA, thursday)).thenReturn(Optional.of(r));
        when(mockService.itemRunIn(BERA, friday)).thenReturn(Optional.of(r));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                EventSettings.ITEM_CREST_PER_PASS, "250",
                EventSettings.ITEM_PASSES_PER_WEEK, "2",
                EventSettings.ITEM_KILLS_PER_PASS, "3",
                "item.crest_week_start", "FRIDAY 00:00 UTC"), Map.of());

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(thursday, ZoneOffset.UTC));
        Char chr = player(115, 66, 21, BERA, 200, true);
        Field field = mock(Field.class);
        chr.setField(field);
        chr.setItemBurningPlusStarted(true);
        ItemBurningPlus.passesLeft(chr);

        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getTemplateId()).thenReturn(100100);
        when(mob.getLevel()).thenReturn(200);
        Map<Char, Long> dmg = new ConcurrentHashMap<>();
        dmg.put(chr, 100L);
        when(mob.getDamageDone()).thenReturn(dmg);

        for (int i = 0; i < 7; i++) {
            ItemBurningPlus.onMobKilled(mob);
        }
        // passes_per_week=2, kills_per_pass=3 => max 6 kills (2 * 250 = 500 crests)
        assertEquals("500", ItemBurningPlus.key(chr, ItemBurningPlus.COIN_RECORD, "coin"));

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(friday, ZoneOffset.UTC));
        assertEquals(2, ItemBurningPlus.passesLeft(chr));
    }

    @Test
    public void newItemSettingsAreCataloguedAndZeroPrereqQuestValidates() throws BurningEventRefusal {
        BurningEventData shipped = BurningEventData.load();
        for (String key : List.of(
                EventSettings.ITEM_NEW_CHARACTERS_ONLY,
                EventSettings.ITEM_LIMIT_SCOPE,
                EventSettings.ITEM_CREST_PER_PASS,
                EventSettings.ITEM_PASSES_PER_WEEK,
                EventSettings.ITEM_KILLS_PER_PASS,
                EventSettings.ITEM_PASS_PRICE)) {
            EventSetting setting = EventSettings.of(key).orElseThrow(() -> new AssertionError(key));
            assertEquals(Track.ITEM_BURNING_PLUS, setting.track());
            assertFalse(EventSettings.defaultValue(shipped, key).isEmpty());
        }
        BurningEventRun r = run(21L, Set.of(BERA));
        EventSettings.validate(shipped, r, RunPhase.SCHEDULED, Track.ITEM_BURNING_PLUS, RunOverrides.EMPTY,
                List.of(new SettingChange(RunOverrideStore.Scope.RULE, "item.prerequisite_quest", "0", false)));
    }

    @Test
    public void clearReturnsFalseDuringClaimOnly() {
        BurningEventRun r = run(19L, Set.of(BERA));
        bindRun(r, Map.of(EventSettings.WORLD_SCOPE, "ANY"), Map.of());

        Char chr = player(114, 65, 20, BERA, 260, true);
        chr.setItemBurningPlusStarted(true);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "0");
        markStage0Clearable(chr);

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(CLAIM_ONLY_NOW, ZoneOffset.UTC));
        assertFalse(ItemBurningPlus.clear(chr, 0));
        assertEquals("0", ItemBurningPlus.key(chr, ItemBurningPlus.MAIN_RECORD, "step"));
    }

    @Test
    public void scriptGettersReflectConfiguredRunRules() {
        BurningEventRun r = run(22L, Set.of(BERA));
        bindRun(r, Map.of(
                EventSettings.WORLD_SCOPE, "ANY",
                "item.min_level", "160",
                "item.prerequisite_quest", "0",
                "item.prerequisite_hint", "Talk to Maple Admin",
                EventSettings.ITEM_LIMIT_SCOPE, EventSettings.ItemLimitScope.PER_RUN_LOGIN.name(),
                EventSettings.ITEM_CREST_PER_PASS, "150",
                EventSettings.ITEM_PASS_PRICE, "0"), Map.of());

        Char chr = player(116, 67, 22, BERA, 160, false);
        chr.getAccount().setNxPrepaid(300);
        chr.getAccount().setNxCredit(400);
        assertEquals(160, ItemBurningPlus.minLevel(chr));
        assertEquals(0, ItemBurningPlus.prerequisiteQuest(chr));
        assertEquals("", ItemBurningPlus.prerequisiteQuestName(chr));
        assertEquals("Talk to Maple Admin", ItemBurningPlus.prerequisiteHint(chr));
        assertTrue(ItemBurningPlus.isPerRunLogin(chr));
        assertEquals(150, ItemBurningPlus.crestPerPass(chr));
        assertEquals(0, ItemBurningPlus.passPrice(chr));
        assertEquals(700L, ItemBurningPlus.availableCash(chr));
    }

    @Test
    public void elevenStageEnrollmentSqlTracksLoginAndCharacterInRun() throws Exception {
        Connection con = mock(Connection.class);
        PreparedStatement psCheck = mock(PreparedStatement.class);
        ResultSet rsCheck = mock(ResultSet.class);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.contains("WHERE run_id = ? AND user_id = ?")))
                .thenReturn(psCheck);
        when(psCheck.executeQuery()).thenReturn(rsCheck);
        when(rsCheck.next()).thenReturn(true, false);
        assertTrue(BurningEventEnrollment.hasRunEnrollment(con, 23L, 88, Track.ITEM_BURNING_PLUS));
        assertFalse(BurningEventEnrollment.hasRunEnrollment(con, 23L, 88, Track.ITEM_BURNING_PLUS));

        PreparedStatement psChar = mock(PreparedStatement.class);
        ResultSet rsChar = mock(ResultSet.class);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.contains("WHERE run_id = ? AND character_id = ?")))
                .thenReturn(psChar);
        when(psChar.executeQuery()).thenReturn(rsChar);
        when(rsChar.next()).thenReturn(true);
        assertTrue(BurningEventEnrollment.isCharacterEnrolled(con, 23L, 501, Track.ITEM_BURNING_PLUS));

        // Duplicate login already holding an ENROLLED row returns null without inserting
        PreparedStatement psLocked = mock(PreparedStatement.class);
        ResultSet rsLocked = mock(ResultSet.class);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.contains("FOR UPDATE"))).thenReturn(psLocked);
        when(psLocked.executeQuery()).thenReturn(rsLocked);
        when(rsLocked.next()).thenReturn(true, false);
        when(rsLocked.getString(4)).thenReturn("ENROLLED");
        Char chr = player(501, 88, 30, BERA, 200, true);
        assertNull(BurningEventEnrollment.enrollElevenStage(con, run(23L, Set.of(BERA)), chr, BERA, START, NOW));

        // Fresh login inserts quota + recipient rows and returns ENROLLED enrollment
        PreparedStatement psSeq = mock(PreparedStatement.class);
        ResultSet rsSeq = mock(ResultSet.class);
        PreparedStatement psInsQuota = mock(PreparedStatement.class);
        PreparedStatement psInsRecipient = mock(PreparedStatement.class);
        when(rsLocked.next()).thenReturn(false);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.contains("COALESCE(MAX(seq)"))).thenReturn(psSeq);
        when(psSeq.executeQuery()).thenReturn(rsSeq);
        when(rsSeq.next()).thenReturn(true);
        when(rsSeq.getInt(1)).thenReturn(0);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.startsWith("INSERT INTO burning_event_enrollments")))
                .thenReturn(psInsQuota);
        when(con.prepareStatement(org.mockito.ArgumentMatchers.startsWith("INSERT INTO burning_event_recipients")))
                .thenReturn(psInsRecipient);

        BurningEventEnrollment.Enrollment enrolled = BurningEventEnrollment.enrollElevenStage(
                con, run(23L, Set.of(BERA)), chr, BERA, START, NOW);
        assertNotNull(enrolled);
        assertEquals(Track.ITEM_BURNING_PLUS, enrolled.track());
        assertEquals(501, enrolled.characterId());
        assertEquals(BurningEventEnrollment.Enrollment.State.ENROLLED, enrolled.state());
        verify(psInsQuota, atLeastOnce()).executeUpdate();
        verify(psInsRecipient, atLeastOnce()).executeUpdate();
    }
}
