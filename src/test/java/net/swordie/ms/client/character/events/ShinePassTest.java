package net.swordie.ms.client.character.events;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.DeathPenaltyModule;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.info.ExpIncreaseInfo;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.Stage;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.ReviveType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.MigrationHandler;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.EventListClicks;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Behavioral and integration tests for {@link ShinePass}, `In 1332`, UI `140080`/`140081`,
 * `2886` config pushes, hunting perks, Time Gift tracking, and Event List `5/90` injection.
 */
public class ShinePassTest {

    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = 45;
    private static final int EREL_1 = JobConstants.JobEnum.EREL_LIGHT_1.getJobId();
    private static final int EREL_4 = JobConstants.JobEnum.EREL_LIGHT_4.getJobId();
    private static final int SIA_4 = JobConstants.JobEnum.SIA_ASTELLE_4.getJobId();
    private static final int HERO = JobConstants.JobEnum.HERO.getJobId();
    private static final int POWER_ELIXIR = 2000005;
    private static final int ARCANE_SYMBOL = 1712001;
    private static final int HENESYS = 100000000;
    private static final int FIELD_RETURN = 100000000;
    private static final int HUNT_FIELD = 100010000;

    private static final Instant START = Instant.parse("2026-12-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-12-30T23:59:00Z");
    private static final Instant CLAIM = Instant.parse("2027-01-06T23:59:00Z");
    private static final Instant DAY_1 = Instant.parse("2026-12-01T15:00:00Z");
    private static final Instant DAY_2 = Instant.parse("2026-12-02T12:00:00Z");
    private static final Instant CLAIM_NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final Instant ENDED_NOW = Instant.parse("2027-01-08T12:00:00Z");

    private static final BurningEventData SHIPPED = BurningEventData.load();

    private ShinePassStore prevStore;
    private InMemoryShineStore store;
    private BurningEventService mockService;
    private MockedStatic<BurningEventService> serviceStatic;
    private MockedStatic<QuestData> questData;
    private MockedStatic<ItemData> itemData;
    private MockedStatic<RewardPointWallet> rpWallet;
    private MockedStatic<Stage> stageStatic;
    private final List<BurningEventRun> runs = new ArrayList<>();
    private final Map<Long, BurningEventData> profiles = new HashMap<>();

    @Before
    public void setUp() {
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CASH_SHOP_PREFER_PREPAID, false));
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.CASH_SHOP_PREFER_PREPAID, true));
        at(DAY_1);
        store = new InMemoryShineStore();
        prevStore = ShinePass.useStore(store);

        questData = mockStatic(QuestData.class);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();

        itemData = mockStatic(ItemData.class);
        itemData.when(() -> ItemData.getItemDeepCopy(anyInt())).thenAnswer(inv -> {
            int itemId = inv.getArgument(0);
            if (ItemConstants.isEquip(itemId)) {
                Equip eq = new Equip();
                eq.setItemId(itemId);
                eq.setInvType(InvType.EQUIP);
                eq.setType(Item.Type.EQUIP);
                eq.setOptions(new ArrayList<>(List.of(0, 0, 0, 0, 0, 0, 0)));
                eq.setSockets(new ArrayList<>(List.of(0, 0, 0)));
                return eq;
            }
            Item item = new Item();
            item.setItemId(itemId);
            item.setQuantity(1);
            item.setInvType(testInvType(itemId));
            item.setType(Item.Type.ITEM);
            return item;
        });
        itemData.when(() -> ItemData.getItemInfoByID(anyInt())).thenAnswer(inv -> {
            int itemId = inv.getArgument(0);
            if (ItemConstants.isEquip(itemId)) {
                return null;
            }
            ItemInfo ii = new ItemInfo();
            ii.setItemId(itemId);
            ii.setInvType(testInvType(itemId));
            ii.setSlotMax(200);
            return ii;
        });
        itemData.when(() -> ItemData.isOneOfAKind(anyInt())).thenReturn(false);

        mockService = mock(BurningEventService.class);
        when(mockService.runs()).thenAnswer(i -> List.copyOf(runs));
        when(mockService.run(any(Long.class))).thenAnswer(inv -> {
            long id = inv.getArgument(0);
            return runs.stream().filter(r -> r.id() == id).findFirst();
        });
        when(mockService.openIn(anyInt(), any(), any())).thenAnswer(inv -> {
            int worldId = inv.getArgument(0);
            Track track = inv.getArgument(1);
            Instant at = inv.getArgument(2);
            return runs.stream()
                    .filter(r -> r.includes(worldId) && r.offers(track) && r.phase(at).claimsOpen())
                    .findFirst();
        });
        when(mockService.activeIn(anyInt(), any(), any())).thenAnswer(inv -> {
            int worldId = inv.getArgument(0);
            Track track = inv.getArgument(1);
            Instant at = inv.getArgument(2);
            return runs.stream()
                    .filter(r -> r.includes(worldId) && r.offers(track) && r.phase(at).progressionOpen())
                    .findFirst();
        });
        when(mockService.profile(any(BurningEventRun.class))).thenAnswer(inv -> {
            BurningEventRun r = inv.getArgument(0);
            return profiles.getOrDefault(r.id(), SHIPPED);
        });

        Item.setIdAssigner(mock(IdAssigner.class));
        rpWallet = mockStatic(RewardPointWallet.class);
        rpWallet.when(() -> RewardPointWallet.snapshot(any())).thenReturn(new RewardPointWallet.Balance(0, 0));
        stageStatic = mockStatic(Stage.class);
        stageStatic.when(() -> Stage.setAuctionField(any())).thenReturn(new OutPacket());
        serviceStatic = mockStatic(BurningEventService.class, Answers.CALLS_REAL_METHODS);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);
    }

    @After
    public void tearDown() {
        serviceStatic.close();
        stageStatic.close();
        rpWallet.close();
        itemData.close();
        questData.close();
        Item.setIdAssigner(null);
        ShinePass.useStore(prevStore);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static void at(Instant instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private BurningEventRun installRun(long id, Set<Integer> worlds, Map<String, String> rules,
                                       Map<String, RunRewards.RewardValue> rewards) {
        var draft = new RunDraft("Shine Pass Test", worlds, Set.of(Track.SHINE_PASS),
                START, END, CLAIM, CLAIM, BurningEventData.PROFILE_ID);
        BurningEventRun run = new BurningEventRun(id, draft, null, null, RunPhase.SCHEDULED, 1, "admin", START);
        runs.add(run);
        profiles.put(id, SHIPPED.with(RunOverrides.of(rules, Map.of(), null, rewards)));
        return run;
    }

    private static InvType testInvType(int itemId) {
        return switch (itemId / 1_000_000) {
            case 1 -> InvType.EQUIP;
            case 2 -> InvType.CONSUME;
            case 3 -> InvType.INSTALL;
            case 4 -> InvType.ETC;
            default -> InvType.CASH;
        };
    }

    private static World world(WorldId id, WorldType type) {
        World w = mock(World.class);
        when(w.getWorldId()).thenReturn(id == null ? WorldId.Bera : id);
        when(w.getWorldType()).thenReturn(type == null ? WorldType.Normal : type);
        when(w.isReboot()).thenReturn(type == WorldType.Reboot);
        return w;
    }

    private static Field normalField(int fieldId) {
        FieldInfo info = new FieldInfo(fieldId);
        info.setReturnMap(FIELD_RETURN);
        info.setForcedReturn(FIELD_RETURN);
        Field field = new Field(fieldId) {
            @Override
            public FieldInfo getInfo() {
                return info;
            }
        };
        field.setChannelField(true);
        return field;
    }

    private static Char player(int charId, int accId, int worldId, WorldType type, int job, int level,
                               Instant createdAt, List<OutPacket> sent) {
        WorldId wId = Arrays.stream(WorldId.values()).filter(w -> w.getVal() == worldId).findFirst().orElse(WorldId.Bera);
        World world = world(wId, type);
        Char chr = new Char() {
            private final Set<FirstEnterReward> testGifts = ConcurrentHashMap.newKeySet();

            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Set<FirstEnterReward> getFirstEnterRewards() {
                return testGifts;
            }

            @Override
            public boolean addItemGift(Item item, String description) {
                testGifts.add(new FirstEnterReward(getId(), item, description));
                return true;
            }
        };
        chr.setId(charId);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPotentials(ConcurrentHashMap.newKeySet());
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setJob(job);
        cs.setLevel(level);
        cs.setHp(10_000);
        cs.setMaxHp(10_000);
        cs.setMp(1_000);
        cs.setMaxMp(1_000);
        cs.setName("Shine" + charId);
        cs.setCreatedTime(FileTime.fromEpochMillis(createdAt.toEpochMilli()));
        chr.getAvatarData().setCharacterStat(cs);
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> {
            inv.setChr(chr);
            inv.setSlots((byte) 36);
        });
        User user = new User();
        user.setId(accId);
        user.setOffenseManager(new OffenseManager(true));
        Account account = new Account(accId, worldId);
        account.setUser(user);
        Union union = new Union();
        union.setAccount(account);
        account.setUnion(union);
        chr.setUser(user);
        chr.setAccount(account);
        if (sent != null) {
            Client client = new Client(null, new byte[4], new byte[4]) {
                @Override
                public void write(Packet packet) {
                    sent.add((OutPacket) packet);
                }
            };
            client.setWorldId((byte) worldId);
            client.setUser(user);
            client.setChr(chr);
            client.setAccount(account);
            chr.setClient(client);
        }
        Field field = normalField(HUNT_FIELD);
        chr.setField(field);
        chr.initBaseStats();
        return chr;
    }

    private static List<OutPacket> packetsOf(List<OutPacket> sent, OutHeader header) {
        List<OutPacket> res = new ArrayList<>();
        for (OutPacket p : sent) {
            byte[] data = p.getData();
            if (data.length >= 2) {
                int op = ByteBuffer.wrap(data, 0, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
                if (op == header.getValue()) {
                    res.add(p);
                }
            }
        }
        return res;
    }

    private static InPacket initPacket(int passIndex, int subtype, byte[] trailingSalt) {
        OutPacket out = new OutPacket();
        out.encodeInt(passIndex);
        out.encodeInt(subtype);
        if (trailingSalt != null) {
            out.encodeArr(trailingSalt);
        }
        return new InPacket(out.getData());
    }

    private static OutPacket lastConfigPacket(List<OutPacket> sent) {
        List<OutPacket> configs = packetsOf(sent, OutHeader.SHINE_PASS_CONFIG);
        assertFalse("Expected at least one SHINE_PASS_CONFIG packet", configs.isEmpty());
        return configs.get(configs.size() - 1);
    }

    private static long readLongLe(byte[] data, int offset) {
        return ByteBuffer.wrap(data, offset, Long.BYTES).order(ByteOrder.LITTLE_ENDIAN).getLong();
    }

    private static int readIntLe(byte[] data, int offset) {
        return ByteBuffer.wrap(data, offset, Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    @Test
    public void eligibilityAllowsErelAlwaysGatesSiaAndAppliesNewCharactersOnlyDate() {
        installRun(1L, Set.of(BERA), Map.of(
                "shine.allow_sia", "off",
                "shine.new_characters_only", "off"), Map.of());

        Instant oldDate = Instant.parse("2025-05-01T00:00:00Z");
        List<OutPacket> erelSent = new ArrayList<>();
        Char erel = player(1, 10, BERA, WorldType.Normal, EREL_4, 150, oldDate, erelSent);
        List<OutPacket> siaSent = new ArrayList<>();
        Char sia = player(2, 11, BERA, WorldType.Normal, SIA_4, 150, START.plusSeconds(60), siaSent);
        List<OutPacket> heroSent = new ArrayList<>();
        Char hero = player(3, 12, BERA, WorldType.Normal, HERO, 260, START.plusSeconds(60), heroSent);

        assertTrue(ShinePass.isEligibleJob(JobConstants.JobEnum.EREL_LIGHT.getJobId(), false));
        assertTrue(ShinePass.isEligibleJob(EREL_1, false));
        assertTrue(ShinePass.isEligibleJob(EREL_4, false));
        assertFalse(ShinePass.isEligibleJob(SIA_4, false));
        assertTrue(ShinePass.isEligibleJob(SIA_4, true));
        assertFalse(ShinePass.isEligibleJob(HERO, true));

        assertTrue(ShinePass.eligible(erel));
        assertFalse(ShinePass.eligible(sia));
        assertFalse(ShinePass.eligible(hero));

        ShinePass.sync(erel);
        ShinePass.sync(sia);
        ShinePass.sync(hero);

        byte[] erelCfg = lastConfigPacket(erelSent).getData();
        assertEquals(3, readIntLe(erelCfg, 2));
        assertEquals(1, readIntLe(erelCfg, 6));
        assertEquals(FileTime.fromEpochMillis(ShinePass.SENTINEL_START.toEpochMilli()).toClientFileTime(),
                readLongLe(erelCfg, 10));

        byte[] siaCfg = lastConfigPacket(siaSent).getData();
        assertEquals(3, readIntLe(siaCfg, 2));
        assertEquals(0, readIntLe(siaCfg, 6));

        byte[] heroCfg = lastConfigPacket(heroSent).getData();
        assertEquals(0, readIntLe(heroCfg, 6));

        // Flip both switches: Sia allowed, new_characters_only on
        profiles.put(1L, SHIPPED.with(RunOverrides.of(Map.of(
                "shine.allow_sia", "on",
                "shine.new_characters_only", "on"), Map.of(), null, Map.of())));

        assertFalse(ShinePass.eligible(erel));
        assertTrue(ShinePass.eligible(sia));
        assertFalse(ShinePass.eligible(hero));

        erelSent.clear();
        siaSent.clear();
        ShinePass.sync(erel);
        ShinePass.sync(sia);

        assertEquals(0, readIntLe(lastConfigPacket(erelSent).getData(), 6));
        byte[] siaActiveCfg = lastConfigPacket(siaSent).getData();
        assertEquals(1, readIntLe(siaActiveCfg, 6));
        assertEquals(FileTime.fromEpochMillis(START.toEpochMilli()).toClientFileTime(), readLongLe(siaActiveCfg, 10));

        // Wrong passIndex 1332 cannot bypass eligibility
        ShinePass.handleInitRequest(erel, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, new byte[6]));
        assertTrue(store.load(1L, 10, BERA).isEmpty());
    }

    @Test
    public void init1332AndMilestonesCompleteAndQuestExKeysMatchClient() {
        installRun(2L, Set.of(BERA), Map.of(), Map.of());
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(10, 20, BERA, WorldType.Normal, EREL_4, 200, START.plusSeconds(10), sent);

        // Ignored passIndex must do nothing
        ShinePass.handleInitRequest(chr, initPacket(99, ShinePass.INIT_SUBTYPE, new byte[5]));
        assertTrue(store.load(2L, 20, BERA).isEmpty());

        // Real 1332 payload carries trailing salt (routed via UserHandler)
        UserHandler.handleShinePassInitRequest(chr,
                initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, new byte[]{1, 2, 3, 4, 5, 6, 7}));

        ShinePassStore.State st = store.load(2L, 20, BERA).orElseThrow();
        assertTrue(st.started());
        assertEquals(200, st.maxLevel());

        ScriptManagerImpl sm = chr.getScriptManager();
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_PROGRESS, "start"));
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_PROGRESS, "firstStart"));
        assertEquals("200", sm.getQRValue(ShinePass.RECORD_PROGRESS, "level"));
        assertEquals("5", sm.getQRValue(ShinePass.RECORD_PROGRESS, "gauge"));
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_PROGRESS, "AT"));
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_PROGRESS, "TT"));
        assertEquals(ShinePass.SENTINEL_LT_PAUSED, sm.getQRValue(ShinePass.RECORD_PROGRESS, "LT"));

        // r0..r4 (Start, 30, 100, 150, 200) unlocked = "1", r5..r14 = "0", premium r15..r29 = "0"
        for (int i = 0; i <= 4; i++) {
            assertEquals("slot r" + i, "1", sm.getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r" + i));
        }
        for (int i = 5; i < 30; i++) {
            assertEquals("slot r" + i, "0", sm.getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r" + i));
        }

        // Complete s30..s32 unlocked at Lv 200, s33..s38 locked; Time Gift keys pt53..pt56 = "0"
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pPass"));
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "fPass"));
        for (int i = 30; i <= 32; i++) {
            assertEquals("1", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s" + i));
        }
        for (int i = 33; i <= 38; i++) {
            assertEquals("0", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s" + i));
        }
        for (int i = 39; i <= 52; i++) {
            assertEquals("0", sm.getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f" + i));
        }
        for (int i = 53; i <= 56; i++) {
            assertEquals("0", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt" + i));
        }

        // Level up to 235 unlocks milestones up to r9 and Complete s33..s35
        chr.getAvatarData().getCharacterStat().setLevel(235);
        ShinePass.onLevelUp(chr, 200, 235);
        assertEquals("235", sm.getQRValue(ShinePass.RECORD_PROGRESS, "level"));
        assertEquals("10", sm.getQRValue(ShinePass.RECORD_PROGRESS, "gauge"));
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r9"));
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r10"));
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s35"));
        assertEquals("0", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s36"));

        // Level up to 260 during ACTIVE unlocks all 15 milestones and Complete s36..s38
        chr.getAvatarData().getCharacterStat().setLevel(260);
        ShinePass.onLevelUp(chr, 235, 260);
        assertEquals("15", sm.getQRValue(ShinePass.RECORD_PROGRESS, "gauge"));
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r14"));
        assertEquals("1", sm.getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s38"));
    }

    @Test
    public void buttonsHelpBonusPassesFashionDailyVsImmediateAndClaimsWithExpiryAndGiftBox() {
        installRun(3L, Set.of(BERA), Map.of(
                "shine.premium_pass_price", "1000",
                "shine.fashion_pass_price", "500",
                "shine.fashion_daily_unlock", "on",
                "shine.reward_expiry_days", "7"),
                Map.of("shine:normal:0", new RunRewards.RewardValue(POWER_ELIXIR, 3, 0),
                        "shine:premium:15", new RunRewards.RewardValue(ARCANE_SYMBOL, 1, 5),
                        "shine:complete:30", new RunRewards.RewardValue(POWER_ELIXIR, 4, 0),
                        "shine:fashion:39", new RunRewards.RewardValue(POWER_ELIXIR, 2, 0)));

        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(20, 30, BERA, WorldType.Normal, EREL_4, 200, START.plusSeconds(10), sent);
        chr.getAccount().setNxPrepaid(300);
        chr.getAccount().setNxCredit(2_000);
        ShinePass.handleInitRequest(chr, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));

        // Claim locked Complete group s33 before Lv 235 -> refused
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_COMPLETE_BASE + 3));
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s30"));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s33"));

        // Claim normal:0 with inventory space -> receives override POWER_ELIXIR x3 with 7-day expiry
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_NORMAL_BASE));
        assertEquals("2", chr.getScriptManager().getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r0"));
        Item invItem = chr.getInventoryByType(InvType.CONSUME).getItemByItemID(POWER_ELIXIR);
        assertNotNull(invItem);
        assertEquals(3, invItem.getQuantity());
        assertNotNull(invItem.getDateExpire());
        assertEquals(DAY_1.plus(Duration.ofDays(7)).toEpochMilli(), invItem.getDateExpire().toMillis());

        // Claim complete:30 when CONSUME inventory full -> Gift Box receives timed Item before check
        var consume = chr.getInventoryByType(InvType.CONSUME);
        consume.removeItem(invItem, false);
        for (int slot = 1; slot <= consume.getSlots(); slot++) {
            if (consume.getItemBySlot(slot) == null) {
                Item filler = new Item();
                filler.setItemId(2000000);
                filler.setQuantity(1);
                filler.setBagIndex(slot);
                consume.addItem(filler);
            }
        }
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_COMPLETE_BASE));
        assertEquals("2", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "s30"));
        Set<FirstEnterReward> gifts = chr.getFirstEnterRewards();
        assertEquals(1, gifts.size());
        FirstEnterReward gift = gifts.iterator().next();
        assertEquals(POWER_ELIXIR, gift.getItemId());
        assertEquals(4, gift.getQuantity());
        assertNotNull(gift.getItem());
        assertNotNull(gift.getItem().getDateExpire());
        assertEquals(DAY_1.plus(Duration.ofDays(7)).toEpochMilli(), gift.getItem().getDateExpire().toMillis());

        // Buy Premium Pass -> deducts 1000 Credit (Bera prefer_prepaid=false), starts LT, unlocks r15..r19
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM));
        assertEquals(1_000, chr.getAccount().getNxCredit());
        assertEquals(300, chr.getAccount().getNxPrepaid());
        assertFalse(packetsOf(sent, OutHeader.CASH_SHOP_QUERY_CASH_RESULT).isEmpty());
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pPass"));
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r15"));
        assertEquals("20261201150000", chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "LT"));

        // Claim overridden symbol reward on premium:15 -> symbol level 5 with expiry
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_PREMIUM_BASE));
        assertEquals("2", chr.getScriptManager().getQRValue(ShinePass.RECORD_LEVEL_REWARDS, "r15"));
        Item symbolItem = chr.getInventoryByType(InvType.EQUIP).getItemByItemID(ARCANE_SYMBOL);
        assertTrue(symbolItem instanceof Equip);
        assertEquals(5, ((Equip) symbolItem).getSymbolLevel());
        assertNotNull(symbolItem.getDateExpire());

        // Buy Fashion Pass -> daily_unlock=on unlocks f39 only on Day 1
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_FASHION));
        assertEquals(500, chr.getAccount().getNxCredit());
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "fPass"));
        assertEquals("2026-12-01", store.load(3L, 30, BERA).orElseThrow().fashionBoughtDate());
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f39"));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f40"));

        // Cannot claim Day 2 fashion reward on Day 1
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_FASHION_BASE + 1));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f40"));

        // Advance to Day 2 -> Day 2 fashion f40 unlocks; Day 3 stays locked
        at(DAY_2);
        ShinePass.onNewDay(chr);
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f40"));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f41"));

        // Switching fashion_daily_unlock=off unlocks all f39..f52 immediately
        profiles.put(3L, SHIPPED.with(RunOverrides.of(Map.of("shine.fashion_daily_unlock", "off"),
                Map.of(), null, Map.of())));
        ShinePass.sync(chr);
        for (int i = 39; i <= 52; i++) {
            assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "f" + i));
        }

        // Help button 1001 & Bonus info buttons 1011/1012
        ScriptManagerImpl recordingSm = mock(ScriptManagerImpl.class);
        Char helpChr = new Char() {
            @Override
            public ScriptManagerImpl getScriptManager() {
                return recordingSm;
            }
        };
        helpChr.setAccount(chr.getAccount());
        helpChr.setAvatarData(chr.getAvatarData());
        helpChr.setQuestManager(new QuestManager(helpChr));
        ShinePass.onButton(helpChr, ShinePass.UI_MAIN, ShinePass.BUTTON_HELP);
        verify(recordingSm).startScript(ShinePass.ADMIN_NPC, ShinePass.HELP_SCRIPT, ScriptType.Npc);

        assertTrue(ShinePass.helpText(chr).contains("+50% EXP"));
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_PASS_BONUS_1));
        assertTrue(ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_PASS_BONUS_2));
    }

    @Test
    public void freePassAndPrepaidPreferenceWorkAndInsufficientCashRefuses() {
        installRun(4L, Set.of(BERA, KRONOS), Map.of(
                "shine.premium_pass_price", "0",
                "shine.fashion_pass_price", "1200"), Map.of());

        Char kronos = player(30, 40, KRONOS, WorldType.Reboot, EREL_4, 150, START, new ArrayList<>());
        kronos.getAccount().setNxPrepaid(800);
        kronos.getAccount().setNxCredit(800);
        ShinePass.handleInitRequest(kronos, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));

        // Price 0 Premium Pass activates free without touching NX
        ShinePass.onButton(kronos, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);
        assertEquals("1", kronos.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pPass"));
        assertEquals(800, kronos.getAccount().getNxPrepaid());
        assertEquals(800, kronos.getAccount().getNxCredit());

        // Fashion Pass costs 1200: Kronos prefers Prepaid (800 prepaid + 400 credit)
        ShinePass.onButton(kronos, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_FASHION);
        assertEquals("1", kronos.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "fPass"));
        assertEquals(0, kronos.getAccount().getNxPrepaid());
        assertEquals(400, kronos.getAccount().getNxCredit());

        // Insufficient NX refuses Fashion Pass purchase cleanly on Bera
        Char poor = player(31, 41, BERA, WorldType.Normal, EREL_4, 150, START, new ArrayList<>());
        poor.getAccount().setNxPrepaid(100);
        poor.getAccount().setNxCredit(200);
        ShinePass.handleInitRequest(poor, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));
        ShinePass.onButton(poor, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_FASHION);
        assertEquals("0", poor.getScriptManager().getQRValue(ShinePass.RECORD_FASHION_REWARDS, "fPass"));
        assertEquals(100, poor.getAccount().getNxPrepaid());
        assertEquals(200, poor.getAccount().getNxCredit());
    }

    @Test
    public void timeGiftTracksNormalFieldPausesOnCsAhCapsDailyRollsOverUtcAndClaims140081() {
        installRun(5L, Set.of(BERA), Map.of(
                "shine.premium_pass_price", "0",
                "shine.daily_time_cap_minutes", "60",
                "shine.time_gift_hours_1", "1",
                "shine.time_gift_hours_2", "2",
                "shine.time_gift_hours_3", "3",
                "shine.time_gift_hours_4", "4"), Map.of());

        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(40, 50, BERA, WorldType.Normal, EREL_4, 200, START, sent);
        ShinePass.handleInitRequest(chr, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));
        ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);
        assertNotNull(chr.getShinePassTimeGiftSession());

        // Play 40 minutes on normal field
        at(DAY_1.plus(Duration.ofMinutes(40)));
        // Enter Cash Shop -> flushes 40m = 2400s and pauses session
        chr.setInCashShop(true);
        assertNull(chr.getShinePassTimeGiftSession());
        assertEquals(2400L, store.load(5L, 50, BERA).orElseThrow().accumulatedSec());
        assertEquals("2400", chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "AT"));
        assertEquals("2400", chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "TT"));
        assertEquals(ShinePass.SENTINEL_LT_PAUSED, chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "LT"));

        // Time spent in Cash Shop does not accumulate
        at(DAY_1.plus(Duration.ofHours(2)));
        ShinePass.sync(chr);
        assertNull(chr.getShinePassTimeGiftSession());
        assertEquals(2400L, store.load(5L, 50, BERA).orElseThrow().accumulatedSec());

        // Return to normal field -> resumes session at DAY_1 + 2h
        chr.setInCashShop(false);
        ShinePass.sync(chr);
        assertNotNull(chr.getShinePassTimeGiftSession());

        // Play 30 more minutes (only 20m remains under 60m daily cap -> total 3600s) -> enter Auction House
        at(DAY_1.plus(Duration.ofHours(2)).plus(Duration.ofMinutes(30)));
        chr.sendToAuctionHouse();
        assertNull(chr.getShinePassTimeGiftSession());
        assertEquals(3600L, store.load(5L, 50, BERA).orElseThrow().accumulatedSec());
        assertEquals(3600, store.load(5L, 50, BERA).orElseThrow().todaySec());

        // Return next UTC day -> TT resets to 0 while AT keeps 3600, claim pt53 (1h) via 140081 / 3001
        chr.setInAuctionHouse(false);
        at(DAY_2);
        ShinePass.onNewDay(chr);
        assertEquals("3600", chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "AT"));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "TT"));
        assertEquals("1", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt53"));
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt54"));

        // Cannot claim pt54 before 2h (7200s)
        ShinePass.onButton(chr, ShinePass.UI_TIME_GIFT, ShinePass.BUTTON_TIME_GIFT_BASE + 1);
        assertEquals("0", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt54"));

        // Claim pt53 (slot 0) via 140081 button 3001 routed through UserHandler
        OutPacket uiBtn = new OutPacket();
        uiBtn.encodeInt(ShinePass.UI_TIME_GIFT);
        uiBtn.encodeInt(ShinePass.BUTTON_TIME_GIFT_BASE);
        UserHandler.handleUiButton(chr, new InPacket(uiBtn.getData()));
        assertEquals("2", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt53"));
        assertNotNull(chr.getInventoryByType(InvType.CONSUME).getItemByItemID(2832147));

        // Enter Cash Shop on Day 2 before leaving, then resume just before UTC midnight:
        // overnight session spanning UTC midnight credits capped Day 2 + new Day 3 independently
        chr.setInCashShop(true);
        Instant beforeMidnight = Instant.parse("2026-12-02T23:50:00Z");
        at(beforeMidnight);
        chr.setInCashShop(false);
        ShinePass.sync(chr);
        assertNotNull(chr.getShinePassTimeGiftSession());

        Instant afterMidnight = Instant.parse("2026-12-03T00:20:00Z");
        at(afterMidnight);
        ShinePass.onLogout(chr);
        assertNull(chr.getShinePassTimeGiftSession());
        ShinePassStore.State rolled = store.load(5L, 50, BERA).orElseThrow();
        assertEquals(5400L, rolled.accumulatedSec()); // 3600 Day 1 + 600 Day 2 + 1200 Day 3
        assertEquals("2026-12-03", rolled.todayDate());
        assertEquals(1200, rolled.todaySec());

        // Accumulate 30 more minutes on Day 3 -> total AT = 7200 (2h), flushed on shutdown seam
        at(afterMidnight.plus(Duration.ofMinutes(20)));
        ShinePass.sync(chr);
        at(afterMidnight.plus(Duration.ofMinutes(50)));
        ShinePass.flushTimeGift(chr);
        assertEquals(7200L, store.load(5L, 50, BERA).orElseThrow().accumulatedSec());

        at(CLAIM_NOW);
        ShinePass.sync(chr);
        assertNull(chr.getShinePassTimeGiftSession());
        assertEquals(ShinePass.SENTINEL_LT_PAUSED, chr.getScriptManager().getQRValue(ShinePass.RECORD_PROGRESS, "LT"));
        ShinePass.onButton(chr, ShinePass.UI_TIME_GIFT, ShinePass.BUTTON_TIME_GIFT_BASE + 1);
        assertEquals("2", chr.getScriptManager().getQRValue(ShinePass.RECORD_PASS_COMPLETE_TIME, "pt54"));
    }

    @Test
    public void huntingPerksBoostExpRespectingAddExactExpBoostDropAndReviveInPlace() {
        installRun(6L, Set.of(BERA), Map.of(
                "shine.premium_pass_price", "0",
                "shine.bonus_exp_pct", "50",
                "shine.bonus_drop_pct", "25",
                "shine.revive_in_place", "on"), Map.of());

        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(50, 60, BERA, WorldType.Normal, EREL_4, 200, START, sent);

        // Before Premium: base EXP & Drop 100%, no free revive in place
        assertEquals(100, chr.getTotalStat(BaseStat.dropR));
        assertFalse(ShinePass.canReviveInPlace(chr));

        ExpIncreaseInfo baseEii = new ExpIncreaseInfo();
        baseEii.setIncEXP(1_000L);
        chr.addExp(1_000L, baseEii);
        assertEquals(1_000L, chr.getAvatarData().getCharacterStat().getExp());

        // Buy free Premium Pass -> perks active!
        ShinePass.handleInitRequest(chr, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));
        ShinePass.onButton(chr, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);

        assertEquals(125, chr.getTotalStat(BaseStat.dropR));
        assertTrue(ShinePass.canReviveInPlace(chr));

        // Normal addExp applies +50% EXP bonus (1,000 + 500 = 1,500; total = 2,500)
        ExpIncreaseInfo boostedEii = new ExpIncreaseInfo();
        boostedEii.setIncEXP(1_000L);
        chr.addExp(1_000L, boostedEii);
        assertEquals(500, boostedEii.getIndieBonusExp());
        assertEquals(2_500L, chr.getAvatarData().getCharacterStat().getExp());

        // addExactExp NEVER receives Shine Pass EXP bonus (total = 3,500)
        chr.addExactExp(1_000L, true);
        assertEquals(3_500L, chr.getAvatarData().getCharacterStat().getExp());

        // Revive in place: even if owning a Respawn Token, normal non-boss field uses free Shine Pass revive
        Item token = new Item();
        token.setId(700L);
        token.setBagIndex(1);
        token.setItemId(ItemConstants.RESPAWN_TOKEN);
        token.setQuantity(2);
        token.setInvType(InvType.CASH);
        chr.getCashInventory().addItem(token);

        assertEquals(ReviveType.NORMAL, DeathPenaltyModule.reviveType(chr, false));
        chr.setPosition(new Position(123, 456));
        chr.die();
        assertEquals(0, chr.getHP());

        OutPacket reviveReq = new OutPacket();
        reviveReq.encodeByte(0);
        reviveReq.encodeByte(0);
        reviveReq.encodeInt(HUNT_FIELD);
        reviveReq.encodeString("");
        reviveReq.encodeByte(0);
        reviveReq.encodeByte(0);
        reviveReq.encodeByte(ReviveType.NORMAL.getVal());
        MigrationHandler.handleUserTransferFieldRequest(chr.getClient(), new InPacket(reviveReq.getData()));

        assertEquals("Character must stay on normal hunting field on free revive in place", HUNT_FIELD, chr.getFieldID());
        assertEquals(chr.getMaxHP(), chr.getHP());
        assertEquals(2, chr.getCashInventory().getQuantity(ItemConstants.RESPAWN_TOKEN));
        assertTrue(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.IndieNotDamaged));

        // Boss/instance field -> cannot free revive in place
        Instance inst = mock(Instance.class);
        chr.setInstance(inst);
        assertFalse(ShinePass.canReviveInPlace(chr));
        chr.setInstance(null);

        // Toggle revive_in_place off -> disabled
        profiles.put(6L, SHIPPED.with(RunOverrides.of(Map.of(
                "shine.premium_pass_price", "0",
                "shine.revive_in_place", "off"), Map.of(), null, Map.of())));
        assertFalse(ShinePass.canReviveInPlace(chr));

        // In CLAIM_ONLY phase -> hunting perks turn off
        at(CLAIM_NOW);
        assertEquals(100, chr.getTotalStat(BaseStat.dropR));
        assertEquals(0, ShinePass.bonusExpPct(chr));
        assertFalse(ShinePass.canReviveInPlace(chr));
    }

    @Test
    public void concurrentClaimAndPurchaseAllowAtMostOneSuccess() throws Exception {
        GameDataAssume.wz();
        installRun(7L, Set.of(BERA), Map.of(
                "shine.premium_pass_price", "1000"), Map.of());

        Char initChr = player(60, 70, BERA, WorldType.Normal, EREL_4, 150, START, new ArrayList<>());
        ShinePass.handleInitRequest(initChr, initPacket(ShinePass.PASS_INDEX, ShinePass.INIT_SUBTYPE, null));

        RunEntries.Runs threadSafeRuns = new RunEntries.Runs() {
            @Override
            public Optional<BurningEventRun> holding(int worldId, Track track, Instant at) {
                return runs.stream()
                        .filter(r -> r.includes(worldId) && r.offers(track) && r.phase(at).claimsOpen())
                        .findFirst();
            }

            @Override
            public boolean eightStages(BurningEventRun run) {
                return false;
            }

            @Override
            public BurningEventData profile(BurningEventRun run) {
                return profiles.getOrDefault(run.id(), SHIPPED);
            }
        };
        RunEntries.Runs prevRuns = ShinePass.useRuns(threadSafeRuns);
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int idOffset = i;
                futures.add(pool.submit(() -> {
                    Char c = player(60 + idOffset, 70, BERA, WorldType.Normal, EREL_4, 150, START, new ArrayList<>());
                    c.setAccount(initChr.getAccount());
                    ready.countDown();
                    go.await();
                    ShinePass.onButton(c, ShinePass.UI_MAIN, ShinePass.BUTTON_NORMAL_BASE + 1);
                    return null;
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();
            for (Future<?> f : futures) {
                f.get(5, TimeUnit.SECONDS);
            }
            assertEquals(1, store.claimSuccessCount.get());

            initChr.getAccount().setNxCredit(2_000);
            CountDownLatch readyBuy = new CountDownLatch(threads);
            CountDownLatch goBuy = new CountDownLatch(1);
            List<Future<?>> buyFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int idOffset = i;
                buyFutures.add(pool.submit(() -> {
                    Char c = player(80 + idOffset, 70, BERA, WorldType.Normal, EREL_4, 150, START, new ArrayList<>());
                    c.setAccount(initChr.getAccount());
                    readyBuy.countDown();
                    goBuy.await();
                    ShinePass.onButton(c, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);
                    return null;
                }));
            }
            assertTrue(readyBuy.await(5, TimeUnit.SECONDS));
            goBuy.countDown();
            for (Future<?> f : buyFutures) {
                f.get(5, TimeUnit.SECONDS);
            }
            assertEquals(1, store.activatePremiumSuccessCount.get());
            assertEquals(1_000, initChr.getAccount().getNxCredit());
        } finally {
            pool.shutdownNow();
            ShinePass.useRuns(prevRuns);
        }
    }

    @Test
    public void eventList5_90InjectionClickAndLive2886PushRespectEligibilityAndPhases() {
        BurningEventRun run = installRun(8L, Set.of(BERA), Map.of(
                "shine.allow_sia", "off"), Map.of());

        List<OutPacket> erelSent = new ArrayList<>();
        Char erel = player(90, 80, BERA, WorldType.Normal, EREL_4, 120, START, erelSent);
        List<OutPacket> siaSent = new ArrayList<>();
        Char sia = player(91, 81, BERA, WorldType.Normal, SIA_4, 120, START, siaSent);
        List<OutPacket> heroSent = new ArrayList<>();
        Char hero = player(92, 82, BERA, WorldType.Normal, HERO, 260, START, heroSent);
        List<OutPacket> kronosSent = new ArrayList<>();
        Char kronosErel = player(93, 83, KRONOS, WorldType.Reboot, EREL_4, 120, START, kronosSent);

        List<EventList.Entry> entries = RunEntries.injected(RunEntries.SERVER, erel, 5, DAY_1);
        assertEquals(1, entries.size());
        EventList.Entry entry = entries.get(0);
        assertEquals(5, entry.category());
        assertEquals(90, entry.id());
        assertEquals("Shine Pass", entry.title());
        assertEquals(ShinePass.UI_MAIN, entry.ui());
        assertEquals(EventList.ActionKind.SCRIPT, entry.action().kind());
        assertEquals(EventList.ActionKind.SCRIPT, entry.openAction().kind());
        assertEquals(0, entry.jobs().length);
        assertTrue(entry.eligibility(), entry.eligibility().contains("Erel Light"));
        assertFalse(entry.eligibility(), entry.eligibility().contains("Sia Astelle"));
        assertTrue(RunEntries.injected(RunEntries.SERVER, erel, 2, DAY_1).isEmpty());
        // Visible to all characters in the world so non-Erel players see the pass and get a clear click refusal
        assertEquals(1, RunEntries.injected(RunEntries.SERVER, sia, 5, DAY_1).size());
        assertEquals(1, RunEntries.injected(RunEntries.SERVER, hero, 5, DAY_1).size());
        assertTrue(RunEntries.injected(RunEntries.SERVER, kronosErel, 5, DAY_1).isEmpty());

        // Clicking 5/90 as an ineligible job opens the Maple Administrator refusal modal and does not open UI 140080
        ScriptManagerImpl refusalSm = mock(ScriptManagerImpl.class);
        Char heroWithMockSm = new Char() {
            @Override
            public ScriptManagerImpl getScriptManager() {
                return refusalSm;
            }
        };
        heroWithMockSm.setAccount(hero.getAccount());
        heroWithMockSm.setAvatarData(hero.getAvatarData());
        heroWithMockSm.setQuestManager(new QuestManager(heroWithMockSm));
        heroWithMockSm.setClient(hero.getClient());
        EventListClicks.onEntry(heroWithMockSm, 5, 90, false);
        assertTrue(packetsOf(heroSent, OutHeader.OPEN_UI).isEmpty());
        verify(refusalSm).startScript(ShinePass.ADMIN_NPC, ShinePass.REFUSAL_SCRIPT, ScriptType.Npc);

        // Maple Administrator refusal modal displays the job eligibility message
        ShinePass.talkRefusal(refusalSm, heroWithMockSm);
        verify(refusalSm).setSpeakerType((byte) 3);
        verify(refusalSm).setParam(4);
        verify(refusalSm).setInnerOverrideSpeakerTemplateID(ShinePass.ADMIN_NPC);
        verify(refusalSm).sendSayOkay(ShinePass.refusalReason(heroWithMockSm));
        assertTrue(ShinePass.refusalReason(heroWithMockSm).contains("Erel Light"));
        assertNull(ShinePass.refusalReason(erel));

        // Clicking 5/90 as Erel Light syncs records, sends 2886, and opens UI 140080
        EventListClicks.onEntry(erel, 5, 90, false);
        assertNotNull(erel.getQuestManager().getQuestById(ShinePass.RECORD_PROGRESS));
        assertFalse(packetsOf(erelSent, OutHeader.SHINE_PASS_CONFIG).isEmpty());
        assertFalse(packetsOf(erelSent, OutHeader.OPEN_UI).isEmpty());

        // Run settings change pushes 2886 to online Bera characters (Sia now active, Hero inactive)
        erelSent.clear();
        siaSent.clear();
        profiles.put(8L, SHIPPED.with(RunOverrides.of(Map.of("shine.allow_sia", "on"), Map.of(), null, Map.of())));
        ShinePass.worldsChanged(Set.of(BERA), List.of(erel, sia, kronosErel));
        assertEquals(1, packetsOf(erelSent, OutHeader.SHINE_PASS_CONFIG).size());
        assertEquals(1, packetsOf(siaSent, OutHeader.SHINE_PASS_CONFIG).size());
        assertEquals(1, readIntLe(lastConfigPacket(siaSent).getData(), 6));
        assertTrue(packetsOf(kronosSent, OutHeader.SHINE_PASS_CONFIG).isEmpty());
        assertTrue(RunEntries.injected(RunEntries.SERVER, sia, 5, DAY_1).get(0).eligibility().contains("Sia Astelle"));

        // Claim-only period still lists 5/90; ended hides 5/90 and pushes inactive 2886
        assertEquals(1, RunEntries.injected(RunEntries.SERVER, erel, 5, CLAIM_NOW).size());
        assertTrue(RunEntries.injected(RunEntries.SERVER, erel, 5, ENDED_NOW).isEmpty());

        at(ENDED_NOW);
        erelSent.clear();
        ShinePass.runPhasesChanged(List.of(run), List.of(erel, kronosErel));
        assertEquals(0, readIntLe(lastConfigPacket(erelSent).getData(), 6));
    }

    @Test
    public void buyPremiumAndFashionRefundNxOnStoreRefusalOrSqlException() {
        installRun(9L, Set.of(BERA), Map.of(
                "shine.premium_pass_price", "4000",
                "shine.fashion_pass_price", "3000"), Map.of());
        Char erel = player(94, 84, BERA, WorldType.Normal, EREL_4, 120, START, new ArrayList<>());
        erel.getAccount().setNxPrepaid(1500);
        erel.getAccount().setNxCredit(3500);

        store.refuseActivatePremium = true;
        ShinePass.onButton(erel, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);
        assertEquals(1500, erel.getAccount().getNxPrepaid());
        assertEquals(3500, erel.getAccount().getNxCredit());
        assertFalse(store.ensure(9L, 84, BERA, DAY_1.toEpochMilli()).premiumActive());

        store.refuseActivatePremium = false;
        store.throwOnActivatePremium = true;
        ShinePass.onButton(erel, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_PREMIUM);
        assertEquals(1500, erel.getAccount().getNxPrepaid());
        assertEquals(3500, erel.getAccount().getNxCredit());
        assertFalse(store.ensure(9L, 84, BERA, DAY_1.toEpochMilli()).premiumActive());
        store.throwOnActivatePremium = false;

        store.refuseActivateFashion = true;
        ShinePass.onButton(erel, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_FASHION);
        assertEquals(1500, erel.getAccount().getNxPrepaid());
        assertEquals(3500, erel.getAccount().getNxCredit());
        assertFalse(store.ensure(9L, 84, BERA, DAY_1.toEpochMilli()).fashionActive());

        store.refuseActivateFashion = false;
        store.throwOnActivateFashion = true;
        ShinePass.onButton(erel, ShinePass.UI_MAIN, ShinePass.BUTTON_BUY_FASHION);
        assertEquals(1500, erel.getAccount().getNxPrepaid());
        assertEquals(3500, erel.getAccount().getNxCredit());
        assertFalse(store.ensure(9L, 84, BERA, DAY_1.toEpochMilli()).fashionActive());
    }

    private static final class InMemoryShineStore extends ShinePassStore {
        private final Map<String, State> rows = new ConcurrentHashMap<>();
        final AtomicInteger claimSuccessCount = new AtomicInteger();
        final AtomicInteger activatePremiumSuccessCount = new AtomicInteger();
        boolean refuseActivatePremium;
        boolean throwOnActivatePremium;
        boolean refuseActivateFashion;
        boolean throwOnActivateFashion;

        private static String key(long runId, int accId, int worldId) {
            return runId + ":" + accId + ":" + worldId;
        }

        @Override
        public Optional<State> load(long runId, int accountId, int worldId) {
            return Optional.ofNullable(rows.get(key(runId, accountId, worldId)));
        }

        @Override
        public State ensure(long runId, int accountId, int worldId, long nowMs) {
            return rows.computeIfAbsent(key(runId, accountId, worldId),
                    k -> State.empty(runId, accountId, worldId, nowMs));
        }

        @Override
        public State initOrSync(long runId, int accountId, int worldId, int charLevel, String todayUtc, long nowMs) {
            String k = key(runId, accountId, worldId);
            return rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                return ShinePassStore.computeSync(base, true, charLevel, todayUtc, nowMs);
            });
        }

        @Override
        public State syncLevel(long runId, int accountId, int worldId, int charLevel, String todayUtc, long nowMs) {
            String k = key(runId, accountId, worldId);
            return rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                return ShinePassStore.computeSync(base, false, charLevel, todayUtc, nowMs);
            });
        }

        @Override
        public ActivateResult activatePremium(long runId, int accountId, int worldId, long nowMs) throws SQLException {
            if (throwOnActivatePremium) {
                throw new SQLException("Simulated activatePremium failure");
            }
            String k = key(runId, accountId, worldId);
            if (refuseActivatePremium) {
                return new ActivateResult(false, rows.computeIfAbsent(k,
                        x -> State.empty(runId, accountId, worldId, nowMs)));
            }
            boolean[] activated = new boolean[1];
            State next = rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                if (base.premiumActive()) {
                    return base;
                }
                activated[0] = true;
                return base.toBuilder().premiumActive(true).updatedAtMs(nowMs).build();
            });
            if (activated[0]) {
                activatePremiumSuccessCount.incrementAndGet();
            }
            return new ActivateResult(activated[0], next);
        }

        @Override
        public ActivateResult activateFashion(long runId, int accountId, int worldId, String todayUtc, long nowMs)
                throws SQLException {
            if (throwOnActivateFashion) {
                throw new SQLException("Simulated activateFashion failure");
            }
            String k = key(runId, accountId, worldId);
            if (refuseActivateFashion) {
                return new ActivateResult(false, rows.computeIfAbsent(k,
                        x -> State.empty(runId, accountId, worldId, nowMs)));
            }
            boolean[] activated = new boolean[1];
            State next = rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                if (base.fashionActive()) {
                    return base;
                }
                activated[0] = true;
                return base.toBuilder()
                        .fashionActive(true)
                        .fashionBoughtDate(todayUtc == null ? "" : todayUtc)
                        .updatedAtMs(nowMs)
                        .build();
            });
            return new ActivateResult(activated[0], next);
        }

        @Override
        public ClaimResult claimSlot(long runId, int accountId, int worldId, SlotTrack track, int slot,
                                     java.util.function.Predicate<State> eligible, long nowMs) {
            String k = key(runId, accountId, worldId);
            boolean[] claimed = new boolean[1];
            State next = rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                if (!track.contains(slot) || !base.isTrackActive(track) || base.isClaimed(track, slot)
                        || !eligible.test(base)) {
                    return base;
                }
                claimed[0] = true;
                return base.withClaimed(track, slot).withUpdatedAtMs(nowMs);
            });
            if (claimed[0]) {
                claimSuccessCount.incrementAndGet();
            }
            return new ClaimResult(claimed[0], next);
        }

        @Override
        public TimeResult addOnlineTime(long runId, int accountId, int worldId, String sessionDate, String currentDate,
                                        int deltaSec, int dailyCapSec, long nowMs) throws SQLException {
            String k = key(runId, accountId, worldId);
            int[] added = new int[1];
            State next = rows.compute(k, (ignored, cur) -> {
                State base = cur != null ? cur : State.empty(runId, accountId, worldId, nowMs);
                TimeResult res = ShinePassStore.computeAddOnlineTime(
                        base, sessionDate, currentDate, deltaSec, dailyCapSec, nowMs);
                added[0] = res.addedSec();
                return res.state();
            });
            return new TimeResult(added[0], next);
        }
    }
}
