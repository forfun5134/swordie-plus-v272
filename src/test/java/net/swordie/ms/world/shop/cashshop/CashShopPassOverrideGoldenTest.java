package net.swordie.ms.world.shop.cashshop;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.HeroicNxShop;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.challenger.ChallengerPassStore;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ActivateResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.BuyPointsResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimAllResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PassTrack;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PurchaseResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.State;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.Stage;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.shop.cashshop.CashShop.CommodityOverride;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Golden wire bytes (v272.3 0x14067f710 CS_COMMODITY::DecodeModifiedData + 0x14067fa25 sign-extension quirk),
 * SET_CASH_SHOP / HeroicCatalog overrides, Interactive NX-Cash-only & Heroic atomic per-run Cash Shop purchases,
 * and Cash Inventory ticket activation for Challenger Pass commodities 130000122 / 130000123.
 */
public class CashShopPassOverrideGoldenTest {

    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int CHALLENGER = WorldId.Challenger.getVal();

    private static final int EXP_SN = ChallengerPass.EXP_PASS_SN;
    private static final int PREMIUM_SN = ChallengerPass.PREMIUM_PASS_SN;
    private static final int EXP_ITEM = ChallengerPass.EXP_PASS_ITEM;
    private static final int PREMIUM_ITEM = ChallengerPass.PREMIUM_PASS_ITEM;
    private static final int LIMIT_TYPE_CHALLENGER = 3;

    private static final int PAY_NX_CREDIT = 1;
    private static final int PAY_MAPLE_POINTS = 2;

    private static final Instant RUN1_START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant RUN1_END = Instant.parse("2026-12-09T23:59:00Z");
    private static final Instant RUN1_CLAIM = Instant.parse("2026-12-16T23:59:00Z");
    private static final Instant RUN1_ACTIVE_NOW = Instant.parse("2026-11-12T12:00:00Z");
    private static final Instant RUN1_CLAIM_NOW = Instant.parse("2026-12-11T12:00:00Z");

    // Dates strictly past shipped Commodity.img termEnd (20270209/235900) to prove overrides control visibility
    private static final Instant RUN2_START = Instant.parse("2027-03-01T00:00:00Z");
    private static final Instant RUN2_END = Instant.parse("2027-04-01T00:00:00Z");
    private static final Instant RUN2_CLAIM = Instant.parse("2027-04-08T00:00:00Z");
    private static final Instant RUN2_NOW = Instant.parse("2027-03-05T12:00:00Z");

    private static final BurningEventData SHIPPED = BurningEventData.load();

    private ChallengerPassStore prevStore;
    private InMemoryPassStore store;
    private MockedStatic<QuestData> questData;
    private MockedStatic<BurningEventService> serviceStatic;
    private BurningEventService mockService;
    private final List<BurningEventRun> runs = new ArrayList<>();
    private final Map<Long, BurningEventData> profiles = new HashMap<>();

    private Map<Integer, CommodityItem> commodities;
    private CommodityItem savedExpCi;
    private CommodityItem savedPremCi;
    private ItemInfo savedExpItemInfo;
    private ItemInfo savedPremItemInfo;

    @Before
    @SuppressWarnings("unchecked")
    public void setUp() throws Exception {
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
        at(RUN1_ACTIVE_NOW);

        store = new InMemoryPassStore();
        prevStore = ChallengerPass.useStore(store);

        questData = mockStatic(QuestData.class);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();

        mockService = mock(BurningEventService.class);
        when(mockService.runs()).thenAnswer(i -> List.copyOf(runs));
        when(mockService.openIn(anyInt(), any(), any())).thenAnswer(inv -> {
            int worldId = inv.getArgument(0);
            Track track = inv.getArgument(1);
            Instant at = inv.getArgument(2);
            return runs.stream()
                    .filter(r -> r.includes(worldId) && r.offers(track) && r.phase(at).claimsOpen())
                    .findFirst();
        });
        when(mockService.profile(any(BurningEventRun.class))).thenAnswer(inv -> {
            BurningEventRun r = inv.getArgument(0);
            return profiles.getOrDefault(r.id(), SHIPPED);
        });
        serviceStatic = mockStatic(BurningEventService.class, Answers.CALLS_REAL_METHODS);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);

        Field commodityField = EtcData.class.getDeclaredField("commodityItems");
        commodityField.setAccessible(true);
        commodities = (Map<Integer, CommodityItem>) commodityField.get(null);
        savedExpCi = commodities.put(EXP_SN, commodity(EXP_SN, EXP_ITEM));
        savedPremCi = commodities.put(PREMIUM_SN, commodity(PREMIUM_SN, PREMIUM_ITEM));

        savedExpItemInfo = ItemData.getItems().put(EXP_ITEM, itemInfo(EXP_ITEM));
        savedPremItemInfo = ItemData.getItems().put(PREMIUM_ITEM, itemInfo(PREMIUM_ITEM));

        AtomicLong nextItemId = new AtomicLong(1000L);
        @SuppressWarnings("unchecked")
        IdAssigner<Item> itemAssigner = mock(IdAssigner.class);
        doAnswer(inv -> {
            ((Item) inv.getArgument(0)).setId(nextItemId.incrementAndGet());
            return null;
        }).when(itemAssigner).assignId(any());
        Item.setIdAssigner(itemAssigner);

        AtomicLong nextCashId = new AtomicLong(2000L);
        @SuppressWarnings("unchecked")
        IdAssigner<CashItemInfo> cashAssigner = mock(IdAssigner.class);
        doAnswer(inv -> {
            ((CashItemInfo) inv.getArgument(0)).setId(nextCashId.incrementAndGet());
            return null;
        }).when(cashAssigner).assignId(any());
        CashItemInfo.setIdAssigner(cashAssigner);
    }

    @After
    public void tearDown() {
        Item.setIdAssigner(null);
        CashItemInfo.setIdAssigner(null);
        restoreCommodity(EXP_SN, savedExpCi);
        restoreCommodity(PREMIUM_SN, savedPremCi);
        restoreItemInfo(EXP_ITEM, savedExpItemInfo);
        restoreItemInfo(PREMIUM_ITEM, savedPremItemInfo);
        serviceStatic.close();
        questData.close();
        ChallengerPass.useStore(prevStore);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private void restoreCommodity(int sn, CommodityItem saved) {
        if (saved == null) {
            commodities.remove(sn);
        } else {
            commodities.put(sn, saved);
        }
    }

    private static void restoreItemInfo(int itemId, ItemInfo saved) {
        if (saved == null) {
            ItemData.getItems().remove(itemId);
        } else {
            ItemData.getItems().put(itemId, saved);
        }
    }

    private static CommodityItem commodity(int sn, int itemId) {
        CommodityItem ci = new CommodityItem();
        ci.setSn(sn);
        ci.setItemId(itemId);
        ci.setCount(1);
        ci.setPrice(19_800);
        ci.setOnSale(true);
        ci.setLimitType(LIMIT_TYPE_CHALLENGER);
        ci.setLimitMax(1);
        ci.setWorlds(new int[]{48, 49, 52, 54});
        ci.setSaleStart(Instant.parse("2026-11-11T14:00:00Z").toEpochMilli());
        ci.setSaleEnd(Instant.parse("2027-02-09T23:59:00Z").toEpochMilli());
        return ci;
    }

    private static ItemInfo itemInfo(int itemId) {
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setCash(true);
        info.setInvType(InvType.CASH);
        info.setSlotMax(1);
        return info;
    }

    private static void at(Instant instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private BurningEventRun installRun(long id, Set<Integer> worlds, Instant start, Instant end, Instant claim,
                                       Map<String, String> rules) {
        RunDraft draft = new RunDraft("Challenger Cash Test", worlds, Set.of(Track.CHALLENGER_PASS),
                start, end, claim, claim, BurningEventData.PROFILE_ID);
        BurningEventRun run = new BurningEventRun(id, draft, null, null, RunPhase.ACTIVE, 1, "admin", start);
        runs.add(run);
        profiles.put(id, SHIPPED.with(RunOverrides.of(rules, Map.of(), null, Map.of())));
        return run;
    }

    private static Char player(int charId, int accId, int worldId, WorldType type, int level, List<Packet> sent) {
        WorldId wId = Arrays.stream(WorldId.values()).filter(w -> w.getVal() == worldId).findFirst().orElse(null);
        World world = mock(World.class);
        when(world.getWorldId()).thenReturn(wId == null ? WorldId.Bera : wId);
        when(world.isReboot()).thenReturn(type == WorldType.Reboot);
        when(world.getWorldType()).thenReturn(type);

        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }
        };
        chr.setId(charId);
        chr.setUserId(accId);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setName("Cash" + charId);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));

        User user = new User();
        user.setId(accId);
        Account account = new Account(accId, worldId);
        account.setUser(user);
        Trunk trunk = new Trunk();
        trunk.setId(accId);
        trunk.setLocker(new ArrayList<>());
        account.setTrunk(trunk);
        chr.setUser(user);
        chr.setAccount(account);

        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void write(Packet packet) {
                if (sent != null) {
                    sent.add(packet);
                }
            }
        };
        client.setWorldId((byte) worldId);
        client.setUser(user);
        client.setAccount(account);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    private static byte[] encodeTailAfterModifiedList() {
        OutPacket base = new OutPacket();
        new CashShop().encodeV271(base, List.of());
        byte[] raw = base.getData();
        // 5 V272_FLAGS bytes + 2-byte modified count (0)
        return Arrays.copyOfRange(raw, 7, raw.length);
    }

    private static String hex(byte[] data, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            sb.append(String.format("%02X", data[i] & 0xFF));
        }
        return sb.toString();
    }

    private static void interactiveBuy(Char chr, boolean maplePointsByte, int paymentMethod, boolean useRp, int sn) {
        byte[] request = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
                .put((byte) CashItemType.Req_Buy.getVal())
                .put((byte) (maplePointsByte ? 1 : 0))
                .putInt(paymentMethod)
                .put((byte) (useRp ? 1 : 0))
                .put((byte) 0)
                .putInt(sn)
                .putInt(0)
                .array();
        CashShopHandler.handleCashShopCashItemRequest(chr.getClient(), new InPacket(request));
    }

    @Test
    public void encodeV271MatchesDecodeModifiedDataByteOrderAndBit33CheckQuestQuirk() {
        CashShop cs = new CashShop();
        OutPacket out = new OutPacket();
        CommodityOverride full = new CommodityOverride(
                EXP_SN,
                true,
                (byte) 1,
                5000,
                LocalDateTime.of(2026, 11, 11, 14, 0, 0),
                LocalDateTime.of(2026, 12, 16, 23, 59, 0),
                true);

        cs.encodeV271(out, List.of(), List.of(full));
        byte[] tail = encodeTailAfterModifiedList();
        byte[] actual = out.getData();
        int prefixLen = actual.length - tail.length;
        assertEquals(54, prefixLen);
        assertArrayEquals(tail, Arrays.copyOfRange(actual, prefixLen, actual.length));

        // 5 V272_FLAGS (00 01 00 00 01) + count=1 (01 00) + sn=130000122 (FA A4 BF 07)
        // + flags = 0x4 | 0x400 | 0x80000 | 0x100000 | 0x1000000 | 0x200000000 (04 04 18 01 02 00 00 00)
        // + price=5000 (88 13 00 00) + onSale=1 (01)
        // + termStart (EA07 0B00 0B00 0E00 0000 0000)
        // + termEnd   (EA07 0C00 1000 1700 3B00 0000)
        // + gameWorld=1 (01) + 0x14067fa25 sign-extension mileageRate byte=0 (00) + CheckQuest=0 (00 00 00 00)
        String expectedPrefixHex =
                "0001000001"
                + "0100"
                + "FAA4BF07"
                + "0404180102000000"
                + "88130000"
                + "01"
                + "EA070B000B000E0000000000"
                + "EA070C00100017003B000000"
                + "01"
                + "00"
                + "00000000";
        assertEquals(expectedPrefixHex, hex(actual, 0, prefixLen));
    }

    @Test
    public void encodeV271ClearCheckQuestAloneUsesBit33WithFourByteIntNotBit17Short() {
        CashShop cs = new CashShop();
        OutPacket out = new OutPacket();
        cs.encodeV271(out, List.of(EXP_SN), List.of(
                new CommodityOverride(EXP_SN, false, null, null, null, null, false),
                CommodityOverride.clearQuest(PREMIUM_SN)));

        byte[] tail = encodeTailAfterModifiedList();
        byte[] actual = out.getData();
        int prefixLen = actual.length - tail.length;
        // Deduplicated EXP_SN (offSale) + PREMIUM_SN (clearCheckQuest bit 33 -> 1-byte quirk + 4-byte 0)
        String expectedPrefixHex =
                "0001000001"
                + "0200"
                + "FAA4BF07" + "0004000000000000" + "00"
                + "FBA4BF07" + "0000000002000000" + "00" + "00000000";
        assertEquals(expectedPrefixHex, hex(actual, 0, prefixLen));
    }

    @Test
    public void challengerPassOverridesAndHeroicCatalogFollowOpenRunScopeAndZeroPrice() {
        installRun(20L, Set.of(BERA, KRONOS), RUN2_START, RUN2_END, RUN2_CLAIM, Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "5000",
                "challenger.premium_pass_price", "0"));

        at(RUN2_NOW);
        Char kronos = player(10, 100, KRONOS, WorldType.Reboot, 260, null);
        Char bera = player(11, 101, BERA, WorldType.Normal, 260, null);

        // HeroicCatalog honors override even outside WZ world list and shipped dates, and hides 0-price pass
        assertTrue(HeroicCatalog.offered(kronos, EtcData.getCommodityItem(EXP_SN)));
        assertFalse("0-price pass must not be offered in Cash Shop",
                HeroicCatalog.offered(kronos, EtcData.getCommodityItem(PREMIUM_SN)));
        assertFalse(HeroicCatalog.hiddenOffers(kronos).contains(EXP_SN));

        List<CommodityOverride> overrides = ChallengerPass.cashShopOverrides(bera);
        assertEquals(2, overrides.size());
        CommodityOverride exp = overrides.stream().filter(o -> o.sn() == EXP_SN).findFirst().orElseThrow();
        CommodityOverride prem = overrides.stream().filter(o -> o.sn() == PREMIUM_SN).findFirst().orElseThrow();
        assertEquals(Boolean.TRUE, exp.onSale());
        assertEquals(Byte.valueOf((byte) 1), exp.gameWorld());
        assertEquals(Integer.valueOf(5000), exp.price());
        assertEquals(LocalDateTime.ofInstant(RUN2_START, FileTime.clientZone()), exp.termStart());
        assertEquals(LocalDateTime.ofInstant(RUN2_CLAIM, FileTime.clientZone()), exp.termEnd());
        assertTrue(exp.clearCheckQuest());
        assertEquals(Boolean.FALSE, prem.onSale());
        assertNull(prem.price());

        // Stage.setCashShop encodes the overrides automatically
        OutPacket stagePacket;
        try (MockedStatic<CharEncoder> encoder = mockStatic(CharEncoder.class)) {
            stagePacket = Stage.setCashShop(kronos, new CashShop(), HeroicCatalog.hiddenOffers(kronos));
        }
        assertNotNull(stagePacket);
        assertEquals(OutHeader.SET_CASH_SHOP.getValue(), stagePacket.getHeader());
        OutPacket expectedBody = new OutPacket();
        new CashShop().encodeV271(expectedBody, HeroicCatalog.hiddenOffers(kronos), overrides);
        byte[] stageBytes = stagePacket.getData();
        // 2-byte header + 8-byte FileTime + 0 mocked CharacterData bytes
        assertArrayEquals(expectedBody.getData(), Arrays.copyOfRange(stageBytes, 10, stageBytes.length));

        // Restricting scope to CHALLENGER turns both passes offSale on Bera / Kronos
        profiles.put(20L, SHIPPED.with(RunOverrides.of(
                Map.of("challenger.world_scope", "CHALLENGER", "challenger.exp_pass_price", "5000"),
                Map.of(), null, Map.of())));
        assertFalse(HeroicCatalog.offered(kronos, EtcData.getCommodityItem(EXP_SN)));
        List<CommodityOverride> restricted = ChallengerPass.cashShopOverrides(bera);
        assertTrue(restricted.stream().allMatch(o -> Boolean.FALSE.equals(o.onSale())));
    }

    @Test
    public void interactiveCashShopBuyRequiresNxCashEnforcesPriceScopeClaimOnlyAndPerRunLimit() {
        installRun(30L, Set.of(BERA), RUN1_START, RUN1_END, RUN1_CLAIM, Map.of(
                "challenger.world_scope", "ANY",
                "challenger.min_level", "260",
                "challenger.exp_pass_price", "5000",
                "challenger.premium_pass_price", "7000"));

        List<Packet> sent = new ArrayList<>();
        Char bera = player(21, 200, BERA, WorldType.Normal, 260, sent);
        bera.getAccount().setNxCredit(20_000);
        bera.getUser().setMaplePoints(50_000);
        bera.setRewardPoints(10_000);

        // Maple Points and Reward Points discount must be rejected on Interactive
        commodities.get(EXP_SN).setMileageRate(30);
        interactiveBuy(bera, true, PAY_MAPLE_POINTS, false, EXP_SN);
        assertEquals(50_000, bera.getUser().getMaplePoints());
        assertEquals(20_000, bera.getAccount().getNxCredit());
        assertTrue(bera.getAccount().getTrunk().getLocker().isEmpty());

        interactiveBuy(bera, false, PAY_NX_CREDIT, true, EXP_SN);
        assertEquals(20_000, bera.getAccount().getNxCredit());
        assertEquals(10_000, bera.getRewardPoints());
        assertTrue(bera.getAccount().getTrunk().getLocker().isEmpty());

        // Ineligible character (< min_level) refused
        Char under = player(22, 201, BERA, WorldType.Normal, 259, sent);
        under.getAccount().setNxCredit(20_000);
        interactiveBuy(under, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(20_000, under.getAccount().getNxCredit());
        assertTrue(under.getAccount().getTrunk().getLocker().isEmpty());

        // CLAIM_ONLY with lv == 0 refused
        at(RUN1_CLAIM_NOW);
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(20_000, bera.getAccount().getNxCredit());
        assertTrue(bera.getAccount().getTrunk().getLocker().isEmpty());

        // Reach lv = 1 while ACTIVE, then buy EXP Pass at run's configured 5000 NX price
        at(RUN1_ACTIVE_NOW);
        ChallengerPass.prepare(bera);
        ChallengerPass.sync(bera);
        ChallengerPass.onEpicDungeonClear(bera);
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(15_000, bera.getAccount().getNxCredit());
        assertEquals(1, bera.getAccount().getTrunk().getLocker().size());
        assertEquals(EXP_ITEM, bera.getAccount().getTrunk().getLocker().get(0).getItemId());
        assertTrue(store.load(30L, 200, BERA).orElseThrow().expPurchased());
        assertFalse(store.load(30L, 200, BERA).orElseThrow().expActive());

        // Second purchase of EXP Pass in the same run is blocked even before double-clicking ticket
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(15_000, bera.getAccount().getNxCredit());
        assertEquals(1, bera.getAccount().getTrunk().getLocker().size());

        // Premium Pass cannot be bought until EXP Pass is active in ChallengerPassStore
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, PREMIUM_SN);
        assertEquals(15_000, bera.getAccount().getNxCredit());

        // Double-clicking unconsumed 5681480 activates Run 1 EXP Pass; now Premium can be bought & activated in CLAIM_ONLY
        Item expTicket = bera.getAccount().getTrunk().getLocker().remove(0).getItem();
        bera.addItemToInventory(expTicket);
        ChallengerPass.useCashPass(bera, expTicket);
        assertTrue(store.load(30L, 200, BERA).orElseThrow().expActive());

        at(RUN1_CLAIM_NOW);
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, PREMIUM_SN);
        assertEquals(8_000, bera.getAccount().getNxCredit());
        assertEquals(1, bera.getAccount().getTrunk().getLocker().size());
        Item premTicket = bera.getAccount().getTrunk().getLocker().remove(0).getItem();
        bera.addItemToInventory(premTicket);
        ChallengerPass.useCashPass(bera, premTicket);
        assertTrue(store.load(30L, 200, BERA).orElseThrow().premiumActive());

        // Later Run 2 in the SAME world is NOT blocked by Run 1's purchase
        runs.clear();
        installRun(31L, Set.of(BERA), RUN2_START, RUN2_END, RUN2_CLAIM, Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "4000",
                "challenger.premium_pass_price", "0"));
        at(RUN2_NOW);
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(4_000, bera.getAccount().getNxCredit());
        assertTrue(store.load(31L, 200, BERA).orElseThrow().expPurchased());

        // Price == 0 Premium Pass is refused in Cash Shop
        interactiveBuy(bera, false, PAY_NX_CREDIT, false, PREMIUM_SN);
        assertEquals(4_000, bera.getAccount().getNxCredit());

        // Insufficient NX must NOT burn the per-run expPurchased purchase gate
        Char broke = player(23, 202, BERA, WorldType.Normal, 260, new ArrayList<>());
        broke.getAccount().setNxCredit(3_999);
        interactiveBuy(broke, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(3_999, broke.getAccount().getNxCredit());
        assertTrue(broke.getAccount().getTrunk().getLocker().isEmpty());
        assertTrue("Short NX must leave run row unpurchased", store.load(31L, 202, BERA).isEmpty());
    }

    @Test
    public void interactiveBuyRefundsNxOnPurchaseFailureAndIneligibleDirectCallSkipsStoreEnsure() {
        installRun(32L, Set.of(BERA), RUN1_START, RUN1_END, RUN1_CLAIM, Map.of(
                "challenger.world_scope", "ANY",
                "challenger.min_level", "260",
                "challenger.exp_pass_price", "5000",
                "challenger.premium_pass_price", "0"));
        at(RUN1_ACTIVE_NOW);

        // Ineligible or 0-price direct purchaseCashPass must not create an empty store row
        Char under = player(24, 203, BERA, WorldType.Normal, 259, new ArrayList<>());
        assertNotNull(ChallengerPass.purchaseCashPass(under, EXP_SN));
        assertTrue(store.load(32L, 203, BERA).isEmpty());

        Char ok = player(25, 204, BERA, WorldType.Normal, 260, new ArrayList<>());
        assertNotNull(ChallengerPass.purchaseCashPass(ok, PREMIUM_SN));
        assertTrue(store.load(32L, 204, BERA).isEmpty());

        ok.getAccount().setNxCredit(10_000);
        ok.getAccount().setNxPrepaid(3_000);

        store.refuseMarkPurchased = true;
        interactiveBuy(ok, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(10_000, ok.getAccount().getNxCredit());
        assertEquals(3_000, ok.getAccount().getNxPrepaid());
        assertTrue(ok.getAccount().getTrunk().getLocker().isEmpty());

        store.refuseMarkPurchased = false;
        store.throwOnMarkPurchased = true;
        interactiveBuy(ok, false, PAY_NX_CREDIT, false, EXP_SN);
        assertEquals(10_000, ok.getAccount().getNxCredit());
        assertEquals(3_000, ok.getAccount().getNxPrepaid());
        assertTrue(ok.getAccount().getTrunk().getLocker().isEmpty());
        store.throwOnMarkPurchased = false;
    }

    @Test
    public void heroicNxShopEnforcesPerRunStoreTransactionRollbackAndMultipleRuns() throws Exception {
        FakeHeroicJdbc fake = new FakeHeroicJdbc();
        Field poolField = HikariCPDataSource.class.getDeclaredField("ds");
        poolField.setAccessible(true);
        Object prevPool = poolField.get(null);
        HikariConfig cfg = new HikariConfig();
        cfg.setDataSource(fake.dataSource());
        cfg.setAutoCommit(false);
        cfg.setMaximumPoolSize(2);
        try (HikariDataSource pool = new HikariDataSource(cfg)) {
            poolField.set(null, pool);
            ChallengerPassStore jdbcStore = new ChallengerPassStore(HikariCPDataSource::getConnection);
            ChallengerPass.useStore(jdbcStore);

            installRun(40L, Set.of(KRONOS), RUN1_START, RUN1_END, RUN1_CLAIM, Map.of(
                    "challenger.world_scope", "ANY",
                    "challenger.exp_pass_price", "5000",
                    "challenger.premium_pass_price", "7000"));
            at(RUN1_ACTIVE_NOW);

            Char kronos = player(31, 300, KRONOS, WorldType.Reboot, 260, new ArrayList<>());
            kronos.getAccount().setNxPrepaid(12_000);
            CommodityItem expOffer = EtcData.getCommodityItem(EXP_SN);

            // Reward Points must never apply to pass SNs
            assertEquals(HeroicNxShop.Result.INVALID_OFFER, HeroicNxShop.buy(kronos, expOffer, true));
            assertEquals(12_000, kronos.getAccount().getNxPrepaid());

            // Full locker forces atomic rollback: neither NX nor burning_event_challenger_pass is persisted
            Trunk full = kronos.getAccount().getTrunk();
            for (int i = 0; i < GameConstants.MAX_LOCKER_SIZE; i++) {
                CashItemInfo filler = new CashItemInfo();
                filler.setItem(ItemData.getItemDeepCopy(EXP_ITEM));
                full.addCashItem(filler);
            }
            fake.committedLockerCount = GameConstants.MAX_LOCKER_SIZE;
            assertEquals(HeroicNxShop.Result.NO_SPACE, HeroicNxShop.buy(kronos, expOffer, false));
            assertEquals(12_000, kronos.getAccount().getNxPrepaid());
            assertTrue(jdbcStore.load(40L, 300, KRONOS).isEmpty());

            // Normal buy deducts configured 5000 (not 19800), updates limitInfo, blocks 2nd buy in Run 1
            full.getLocker().clear();
            fake.committedLockerCount = 0;
            assertEquals(HeroicNxShop.Result.PURCHASED, HeroicNxShop.buy(kronos, expOffer, false));
            assertEquals(7_000, kronos.getAccount().getNxPrepaid());
            assertEquals(5_000, fake.lastPaidPrepaid);
            assertTrue(jdbcStore.load(40L, 300, KRONOS).orElseThrow().expPurchased());

            InPacket limit1 = new InPacket(HeroicNxShop.limitInfo(kronos, EXP_SN, LIMIT_TYPE_CHALLENGER).getData());
            limit1.decodeShort();
            assertEquals(EXP_SN, limit1.decodeInt());
            assertEquals(LIMIT_TYPE_CHALLENGER, limit1.decodeInt());
            assertEquals(1, limit1.decodeInt());

            assertEquals(HeroicNxShop.Result.LIMIT_REACHED, HeroicNxShop.buy(kronos, expOffer, false));
            assertEquals(7_000, kronos.getAccount().getNxPrepaid());

            // Simulate lifetime heroic_cash_purchases having rows from Run 1: Run 2 in Kronos MUST still succeed!
            fake.lifetimePurchaseCount = 5;
            runs.clear();
            installRun(41L, Set.of(KRONOS), RUN2_START, RUN2_END, RUN2_CLAIM, Map.of(
                    "challenger.world_scope", "ANY",
                    "challenger.exp_pass_price", "6000"));
            at(RUN2_NOW);

            InPacket limit2 = new InPacket(HeroicNxShop.limitInfo(kronos, EXP_SN, LIMIT_TYPE_CHALLENGER).getData());
            limit2.decodeShort();
            limit2.decodeInt();
            limit2.decodeInt();
            assertEquals("New run resets Can Buy even when heroic_cash_purchases has old rows", 0, limit2.decodeInt());

            assertEquals(HeroicNxShop.Result.PURCHASED, HeroicNxShop.buy(kronos, expOffer, false));
            assertEquals(1_000, kronos.getAccount().getNxPrepaid());
            assertTrue(jdbcStore.load(41L, 300, KRONOS).orElseThrow().expPurchased());
        } finally {
            poolField.set(null, prevPool);
        }
    }

    @Test
    public void useCashPassFromCashInventoryEnforcesExpBeforePremiumAndClosedRunRefusal() {
        installRun(50L, Set.of(BERA), RUN1_START, RUN1_END, RUN1_CLAIM, Map.of("challenger.world_scope", "ANY"));
        Char bera = player(41, 400, BERA, WorldType.Normal, 260, new ArrayList<>());

        // Unconsumed Premium ticket cannot activate before EXP Pass
        Item prem = ItemData.getItemDeepCopy(PREMIUM_ITEM);
        prem.setQuantity(1);
        bera.addItemToInventory(prem);
        ChallengerPass.useCashPass(bera, prem);
        assertEquals(1, bera.getConsumeInventory().getQuantity(PREMIUM_ITEM)
                + bera.getCashInventory().getQuantity(PREMIUM_ITEM));
        assertTrue(store.load(50L, 400, BERA).isEmpty());

        // Activating EXP ticket unlocks Premium ticket activation cleanly
        Item exp = ItemData.getItemDeepCopy(EXP_ITEM);
        exp.setQuantity(1);
        bera.addItemToInventory(exp);
        ChallengerPass.useCashPass(bera, exp);
        assertTrue(store.load(50L, 400, BERA).orElseThrow().expActive());
        assertEquals(0, bera.getCashInventory().getQuantity(EXP_ITEM));

        ChallengerPass.useCashPass(bera, prem);
        assertTrue(store.load(50L, 400, BERA).orElseThrow().premiumActive());
        assertEquals(0, bera.getCashInventory().getQuantity(PREMIUM_ITEM));

        // When the run is closed (outside start..claimDeadline), an unconsumed pass stays unconsumed cleanly
        at(RUN1_CLAIM.plusSeconds(60));
        Char late = player(42, 401, BERA, WorldType.Normal, 260, new ArrayList<>());
        Item closedExp = ItemData.getItemDeepCopy(EXP_ITEM);
        closedExp.setQuantity(1);
        late.addItemToInventory(closedExp);
        ChallengerPass.useCashPass(late, closedExp);
        assertEquals(1, late.getCashInventory().getQuantity(EXP_ITEM));
        assertTrue(store.load(50L, 401, BERA).isEmpty());
    }

    /** Minimal transactional JDBC double backing EconomicTransaction + ChallengerPassStore without live MySQL. */
    private static final class FakeHeroicJdbc {
        final Map<String, State> committedStates = new HashMap<>();
        int committedLockerCount;
        long lifetimePurchaseCount;
        int lastPaidPrepaid;

        DataSource dataSource() {
            return proxy(DataSource.class, (self, method, args) ->
                    "getConnection".equals(method.getName()) ? connection() : zero(method));
        }

        private Connection connection() {
            Map<String, State> working = new HashMap<>(committedStates);
            int[] paid = {lastPaidPrepaid};
            return proxy(Connection.class, (self, method, args) -> switch (method.getName()) {
                case "setAutoCommit", "close" -> null;
                case "isValid" -> true;
                case "getTransactionIsolation" -> Connection.TRANSACTION_REPEATABLE_READ;
                case "commit" -> {
                    committedStates.clear();
                    committedStates.putAll(working);
                    lastPaidPrepaid = paid[0];
                    yield null;
                }
                case "rollback" -> {
                    working.clear();
                    working.putAll(committedStates);
                    yield null;
                }
                case "prepareStatement" -> statement((String) args[0], working, paid);
                default -> zero(method);
            });
        }

        private PreparedStatement statement(String sql, Map<String, State> working, int[] paid) {
            TreeMap<Integer, Object> params = new TreeMap<>();
            return proxy(PreparedStatement.class, (self, method, args) -> switch (method.getName()) {
                case "setInt", "setLong", "setString", "setBoolean", "setObject" -> {
                    params.put((Integer) args[0], args[1]);
                    yield null;
                }
                case "close" -> null;
                case "executeQuery" -> query(sql, params, working);
                case "executeUpdate" -> update(sql, params, working, paid);
                default -> zero(method);
            });
        }

        private ResultSet query(String sql, TreeMap<Integer, Object> p, Map<String, State> working) {
            String lower = sql.toLowerCase();
            if (lower.contains("heroic_economic_receipts")) {
                return rows(List.of());
            }
            if (lower.contains("heroic_rp_lots")) {
                return rows(List.of(List.of(0L, 0L)));
            }
            if (lower.contains("from characters") || lower.contains("from accounts")) {
                return rows(List.of(List.of(1L)));
            }
            if (lower.contains("heroic_cash_purchases")) {
                return rows(List.of(List.of(lifetimePurchaseCount)));
            }
            if (lower.contains("from cashiteminfos")) {
                return rows(List.of(List.of((long) committedLockerCount)));
            }
            if (lower.contains(ChallengerPassStore.TABLE)) {
                String k = p.get(1) + ":" + p.get(2) + ":" + p.get(3);
                State s = working.get(k);
                return s == null ? stateRs(null) : stateRs(s);
            }
            return rows(List.of());
        }

        private int update(String sql, TreeMap<Integer, Object> p, Map<String, State> working, int[] paid)
                throws SQLException {
            String lower = sql.toLowerCase();
            if (lower.contains("insert into " + ChallengerPassStore.TABLE)) {
                String k = p.get(1) + ":" + p.get(2) + ":" + p.get(3);
                working.putIfAbsent(k, State.empty(((Number) p.get(1)).longValue(),
                        ((Number) p.get(2)).intValue(), ((Number) p.get(3)).intValue(),
                        ((Number) p.get(4)).longValue()));
                return 1;
            }
            if (lower.contains("update " + ChallengerPassStore.TABLE)) {
                long runId = ((Number) p.get(23)).longValue();
                int accId = ((Number) p.get(24)).intValue();
                int worldId = ((Number) p.get(25)).intValue();
                State next = new State(runId, accId, worldId,
                        (Integer) p.get(1), (Integer) p.get(2), (Integer) p.get(3), (Integer) p.get(4),
                        (Integer) p.get(5), (String) p.get(6), (String) p.get(7),
                        (Integer) p.get(8), (Integer) p.get(9), (Integer) p.get(10), (Integer) p.get(11),
                        (Integer) p.get(12), (Integer) p.get(13), (Integer) p.get(14),
                        (Boolean) p.get(15), (Boolean) p.get(16), (Boolean) p.get(17), (Boolean) p.get(18),
                        ((Number) p.get(19)).longValue(), ((Number) p.get(20)).longValue(),
                        ((Number) p.get(21)).longValue(), ((Number) p.get(22)).longValue());
                working.put(runId + ":" + accId + ":" + worldId, next);
                return 1;
            }
            if (lower.contains("insert into heroic_cash_purchases")) {
                paid[0] = ((Number) p.get(6)).intValue();
                return 1;
            }
            return 1;
        }

        private static ResultSet stateRs(State s) {
            boolean[] nexted = {false};
            return proxy(ResultSet.class, (self, method, args) -> switch (method.getName()) {
                case "next" -> {
                    if (s == null || nexted[0]) {
                        yield false;
                    }
                    nexted[0] = true;
                    yield true;
                }
                case "getLong" -> switch ((Integer) args[0]) {
                    case 1 -> s.runId();
                    case 22 -> s.normalClaimedMask();
                    case 23 -> s.expClaimedMask();
                    case 24 -> s.premiumClaimedMask();
                    case 25 -> s.updatedAtMs();
                    default -> 0L;
                };
                case "getInt" -> switch ((Integer) args[0]) {
                    case 2 -> s.accountId();
                    case 3 -> s.worldId();
                    case 4 -> s.lv();
                    case 5 -> s.exp();
                    case 6 -> s.thisWeekExp();
                    case 7 -> s.priorEarned();
                    case 8 -> s.totalBought();
                    case 11 -> s.da();
                    case 12 -> s.ed();
                    case 13 -> s.mp();
                    case 14 -> s.wb();
                    case 15 -> s.m0();
                    case 16 -> s.bp();
                    case 17 -> s.missionsMask();
                    default -> 0;
                };
                case "getString" -> switch ((Integer) args[0]) {
                    case 9 -> s.resetDate();
                    case 10 -> s.lastLoginDate();
                    default -> "";
                };
                case "getBoolean" -> switch ((Integer) args[0]) {
                    case 18 -> s.expPurchased();
                    case 19 -> s.expActive();
                    case 20 -> s.premiumPurchased();
                    case 21 -> s.premiumActive();
                    default -> false;
                };
                default -> zero(method);
            });
        }

        private static ResultSet rows(List<List<Object>> rows) {
            int[] idx = {-1};
            return proxy(ResultSet.class, (self, method, args) -> switch (method.getName()) {
                case "next" -> ++idx[0] < rows.size();
                case "getLong" -> ((Number) rows.get(idx[0]).get((Integer) args[0] - 1)).longValue();
                case "getInt" -> ((Number) rows.get(idx[0]).get((Integer) args[0] - 1)).intValue();
                case "getString" -> String.valueOf(rows.get(idx[0]).get((Integer) args[0] - 1));
                default -> zero(method);
            });
        }

        private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler h) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, h));
        }

        private static Object zero(java.lang.reflect.Method m) {
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class) return 0;
            if (r == long.class) return 0L;
            return null;
        }
    }

    /** In-memory test double for ChallengerPassStore for unit tests without live MySQL. */
    private static final class InMemoryPassStore extends ChallengerPassStore {
        private final Map<String, State> rows = new HashMap<>();
        boolean refuseMarkPurchased;
        boolean throwOnMarkPurchased;

        InMemoryPassStore() {
            super(() -> {
                throw new UnsupportedOperationException("No SQL connection in unit test");
            });
        }

        private static String key(long runId, int accountId, int worldId) {
            return runId + ":" + accountId + ":" + worldId;
        }

        @Override
        public Optional<State> load(long runId, int accountId, int worldId) {
            return Optional.ofNullable(rows.get(key(runId, accountId, worldId)));
        }

        @Override
        public synchronized State ensure(long runId, int accountId, int worldId, long nowMs) {
            return rows.computeIfAbsent(key(runId, accountId, worldId),
                    k -> State.empty(runId, accountId, worldId, nowMs));
        }

        @Override
        public synchronized State update(long runId, int accountId, int worldId, UnaryOperator<State> mutator,
                                         long nowMs) {
            State current = ensure(runId, accountId, worldId, nowMs);
            State next = mutator.apply(current).withUpdatedAtMs(nowMs);
            rows.put(key(runId, accountId, worldId), next);
            return next;
        }

        @Override
        public synchronized ClaimResult claimSlot(long runId, int accountId, int worldId, PassTrack track, int level,
                                                  long nowMs) {
            return new ClaimResult(false, ensure(runId, accountId, worldId, nowMs));
        }

        @Override
        public synchronized ClaimAllResult claimAll(long runId, int accountId, int worldId, PassTrack track,
                                                    long nowMs) {
            return new ClaimAllResult(List.of(), ensure(runId, accountId, worldId, nowMs));
        }

        @Override
        public synchronized PurchaseResult markPurchased(long runId, int accountId, int worldId, PassTrack track,
                                                       boolean alsoActivate, long nowMs) throws SQLException {
            if (throwOnMarkPurchased) {
                throw new SQLException("Simulated markPurchased failure");
            }
            State current = ensure(runId, accountId, worldId, nowMs);
            if (refuseMarkPurchased) {
                return new PurchaseResult(false, current);
            }
            if (track == PassTrack.EXP) {
                if (current.expPurchased() || current.expActive()) {
                    return new PurchaseResult(false, current);
                }
                State next = current.toBuilder().expPurchased(true).expActive(alsoActivate).updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new PurchaseResult(true, next);
            }
            if (track == PassTrack.PREMIUM) {
                if (current.premiumPurchased() || current.premiumActive() || (alsoActivate && !current.expActive())) {
                    return new PurchaseResult(false, current);
                }
                State next = current.toBuilder().premiumPurchased(true).premiumActive(alsoActivate)
                        .updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new PurchaseResult(true, next);
            }
            return new PurchaseResult(false, current);
        }

        @Override
        public synchronized ActivateResult activateTrack(long runId, int accountId, int worldId, PassTrack track,
                                                       long nowMs) {
            State current = ensure(runId, accountId, worldId, nowMs);
            if (track == PassTrack.EXP && !current.expActive()) {
                State next = current.toBuilder().expPurchased(true).expActive(true).updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new ActivateResult(true, next);
            }
            if (track == PassTrack.PREMIUM && current.expActive() && !current.premiumActive()) {
                State next = current.toBuilder().premiumPurchased(true).premiumActive(true).updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new ActivateResult(true, next);
            }
            return new ActivateResult(false, current);
        }

        @Override
        public synchronized BuyPointsResult buyPoints(long runId, int accountId, int worldId, int points,
                                                      int weeklyCap, ToIntFunction<State> maxAllowanceFn, long nowMs) {
            return new BuyPointsResult(false, ensure(runId, accountId, worldId, nowMs));
        }
    }
}
