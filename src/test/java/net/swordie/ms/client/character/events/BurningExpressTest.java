package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.events.BurningExpressStore.State;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.EventListClicks;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSetting.Kind;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Unit and behavioral tests for {@link BurningExpress} (`UI 1752`, `QuestEx 600270..600272`,
 * Event List `2/90` injection, kill batching, NX pass/catchup purchases, and timed reward delivery).
 */
public class BurningExpressTest {

    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = 45;
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2026-12-10T23:59:00Z");
    private static final Instant CLAIM = Instant.parse("2026-12-17T23:59:00Z");
    private static final Instant DAY_1 = Instant.parse("2026-11-11T15:00:00Z");
    private static final Instant DAY_2 = Instant.parse("2026-11-12T00:05:00Z");
    private static final Instant DAY_4 = Instant.parse("2026-11-14T12:00:00Z");
    private static final Instant CLAIM_NOW = Instant.parse("2026-12-12T12:00:00Z");
    private static final Instant ENDED_NOW = Instant.parse("2026-12-19T12:00:00Z");
    private static final int POWER_ELIXIR = 2000005;

    private static final BurningEventData SHIPPED = BurningEventData.load();

    private BurningExpressStore prevStore;
    private InMemoryExpressStore store;
    private BurningEventService mockService;
    private MockedStatic<BurningEventService> serviceStatic;
    private final List<BurningEventRun> runs = new ArrayList<>();
    private final Map<Long, BurningEventData> profiles = new HashMap<>();

    @Before
    public void setUp() {
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CASH_SHOP_PREFER_PREPAID, false));
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.CASH_SHOP_PREFER_PREPAID, true));
        at(DAY_1);
        store = new InMemoryExpressStore();
        prevStore = BurningExpress.useStore(store);

        mockService = mock(BurningEventService.class);
        when(mockService.runs()).thenAnswer(i -> List.copyOf(runs));
        when(mockService.openIn(any(Integer.class), any(), any())).thenAnswer(inv -> {
            int worldId = inv.getArgument(0);
            Track track = inv.getArgument(1);
            Instant at = inv.getArgument(2);
            return runs.stream()
                    .filter(r -> r.includes(worldId) && r.offers(track) && r.phase(at).claimsOpen())
                    .findFirst();
        });
        when(mockService.activeIn(any(Integer.class), any(), any())).thenAnswer(inv -> {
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
        serviceStatic = mockStatic(BurningEventService.class, Answers.CALLS_REAL_METHODS);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);
    }

    @After
    public void tearDown() {
        serviceStatic.close();
        Item.setIdAssigner(null);
        BurningExpress.useStore(prevStore);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static void at(Instant instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private BurningEventRun installRun(long id, Set<Integer> worlds, Map<String, String> rules,
                                       Map<String, RunRewards.RewardValue> rewards) {
        var draft = new RunDraft("Burning Express Test", worlds, Set.of(Track.BURNING_EXPRESS),
                START, END, CLAIM, CLAIM, BurningEventData.PROFILE_ID);
        BurningEventRun run = new BurningEventRun(id, draft, null, null, RunPhase.SCHEDULED, 1, "admin", START);
        runs.add(run);
        profiles.put(id, SHIPPED.with(RunOverrides.of(rules, Map.of(), null, rewards)));
        return run;
    }

    private static World world(WorldId id, WorldType type) {
        World w = mock(World.class);
        when(w.getWorldId()).thenReturn(id == null ? WorldId.Bera : id);
        when(w.isReboot()).thenReturn(type == WorldType.Reboot);
        return w;
    }

    private static Char player(int charId, int accId, int worldId, WorldType type, int level, List<OutPacket> sent) {
        WorldId wId = Arrays.stream(WorldId.values()).filter(w -> w.getVal() == worldId).findFirst().orElse(null);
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
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setName("Exp" + charId);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        User user = new User();
        Account account = new Account(accId, worldId);
        account.setUser(user);
        chr.setUser(user);
        chr.setAccount(account);
        if (sent != null) {
            Client client = new Client(null, new byte[4], new byte[4]) {
                @Override
                public void write(net.swordie.ms.connection.Packet packet) {
                    sent.add((OutPacket) packet);
                }
            };
            client.setWorldId((byte) worldId);
            client.setUser(user);
            client.setChr(chr);
            client.setAccount(account);
            chr.setClient(client);
        }
        return chr;
    }

    private static void killMob(Char chr, Field field, int mobLevel, boolean boss) {
        chr.setField(field);
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(100100);
        when(mob.getLevel()).thenReturn(mobLevel);
        when(mob.isBoss()).thenReturn(boss);
        when(mob.getField()).thenReturn(field);
        Map<Char, Long> dmg = new ConcurrentHashMap<>();
        dmg.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(dmg);
        BurningExpress.onMobKilled(mob);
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

    @Test
    public void allSevenRulesAnd42RewardSlotsRegisteredWithShippedDefaults() {
        List<String> keys = List.of(
                "express.min_level",
                "express.max_days",
                "express.kills_per_day",
                "express.pass_price",
                "express.catchup_enabled",
                "express.catchup_price",
                "express.reward_expiry_days");
        for (String key : keys) {
            EventSetting s = EventSettings.of(key).orElseThrow(() -> new AssertionError("Missing setting " + key));
            assertEquals(key, Track.BURNING_EXPRESS, s.track());
            assertFalse(key, EventSettings.defaultValue(SHIPPED, key).isEmpty());
        }
        assertEquals(Kind.SWITCH, EventSettings.of("express.catchup_enabled").orElseThrow().kind());
        assertEquals("260", EventSettings.defaultValue(SHIPPED, "express.min_level"));
        assertEquals("21", EventSettings.defaultValue(SHIPPED, "express.max_days"));
        assertEquals("1000", EventSettings.defaultValue(SHIPPED, "express.kills_per_day"));
        assertEquals("29900", EventSettings.defaultValue(SHIPPED, "express.pass_price"));
        assertEquals("on", EventSettings.defaultValue(SHIPPED, "express.catchup_enabled"));
        assertEquals("3000", EventSettings.defaultValue(SHIPPED, "express.catchup_price"));
        assertEquals("0", EventSettings.defaultValue(SHIPPED, "express.reward_expiry_days"));

        List<RunRewards.SlotSpec> specs = RunRewards.specsFor(Track.BURNING_EXPRESS);
        assertEquals(42, specs.size());
        assertEquals(42, BurningExpress.shippedRewards().size());
        for (int i = 0; i < 21; i++) {
            RunRewards.SlotSpec gen = specs.get(i);
            assertEquals("express:general:" + (i + 1), gen.key());
            assertEquals("Normal", gen.group());
            assertEquals(i + 1, gen.index());
            assertFalse(gen.requiresCountPicture());
            assertFalse(gen.checkDuplicateInStep());

            RunRewards.SlotSpec spec = specs.get(21 + i);
            assertEquals("express:special:" + (i + 1), spec.key());
            assertEquals("Flame Pass", spec.group());
            assertEquals(i + 1, spec.index());
            assertFalse(spec.requiresCountPicture());
            assertFalse(spec.checkDuplicateInStep());
        }
    }

    @Test
    public void syncProjectsQuestEx600270To600272AndMobKillBatchesEvery25Kills() {
        GameDataAssume.wz();
        installRun(1L, Set.of(BERA), Map.of(
                "express.min_level", "200",
                "express.kills_per_day", "50",
                "express.max_days", "21"), Map.of());

        Char under = player(1, 10, BERA, WorldType.Normal, 199, null);
        Char chr = player(2, 10, BERA, WorldType.Normal, 200, null);
        Field field = mock(Field.class);

        BurningExpress.sync(under);
        assertNull(under.getQuestManager().getQuestById(BurningExpress.RECORD_PROGRESS));

        BurningExpress.sync(chr);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "complete"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "buy"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "passCount"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "scrollPos"));
        for (int i = 1; i <= 42; i++) {
            assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, String.valueOf(i)));
        }

        // Out-of-level-range (+/- 21) and party > 1 do not count
        killMob(chr, field, 221, false);
        killMob(chr, field, 179, false);
        Party multiParty = mock(Party.class);
        PartyMember m1 = mock(PartyMember.class);
        PartyMember m2 = mock(PartyMember.class);
        when(multiParty.getPartyMembers()).thenReturn(new PartyMember[]{m1, m2});
        chr.setParty(multiParty);
        killMob(chr, field, 200, false);
        chr.setParty(null);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));

        // Reset DB write counter after initial sync
        store.writeCount.set(0);

        // Kills 1..24 stay buffered in memory (0 DB writes!) and scale m0 into 0..1000
        for (int i = 0; i < 24; i++) {
            killMob(chr, field, 200, false);
        }
        assertEquals(0, store.writeCount.get());
        assertEquals("480", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));

        // Kill 25 flushes to store
        killMob(chr, field, 200, false);
        assertEquals(1, store.writeCount.get());
        assertEquals("500", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));
        assertEquals(25, store.load(1L, 10, BERA).orElseThrow().kills());

        // Kills 26..50 flush upon reaching kills_per_day (50)
        for (int i = 0; i < 25; i++) {
            killMob(chr, field, 200, false);
        }
        assertEquals(2, store.writeCount.get());
        assertEquals("1000", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));
        assertEquals(50, store.load(1L, 10, BERA).orElseThrow().kills());

        // Further kills short-circuit immediately with 0 DB writes
        for (int i = 0; i < 30; i++) {
            killMob(chr, field, 200, false);
        }
        assertEquals(2, store.writeCount.get());
    }

    @Test
    public void attendBuyPassCatchupAndClaimRespectRulesAndExpiryAndGiftBox() {
        GameDataAssume.dats();
        installRun(2L, Set.of(BERA), Map.of(
                "express.min_level", "260",
                "express.max_days", "21",
                "express.kills_per_day", "10",
                "express.pass_price", "1000",
                "express.catchup_enabled", "on",
                "express.catchup_price", "500",
                "express.reward_expiry_days", "7"),
                Map.of("express:general:1", new RunRewards.RewardValue(POWER_ELIXIR, 3, 0),
                        "express:special:1", new RunRewards.RewardValue(POWER_ELIXIR, 4, 0)));

        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(5, 20, BERA, WorldType.Normal, 260, sent);
        chr.getAccount().setNxPrepaid(500);
        chr.getAccount().setNxCredit(2000);
        Field field = mock(Field.class);

        // Day 4: 3 elapsed full UTC days -> passCount = 3
        at(DAY_4);
        BurningExpress.sync(chr);
        assertEquals("3", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "passCount"));

        // Catch up 1 missed day -> charges 500 credit (prefer_prepaid=false on Bera), day=1, passCount=2
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_CATCHUP);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));
        assertEquals("2", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "passCount"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "1"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "22"));
        assertEquals(1500, chr.getAccount().getNxCredit());
        assertEquals(500, chr.getAccount().getNxPrepaid());
        assertFalse(packetsOf(sent, OutHeader.CASH_SHOP_QUERY_CASH_RESULT).isEmpty());

        // Kill 10 mobs and click attend -> day=2, complete=1, passCount=1
        for (int i = 0; i < 10; i++) {
            killMob(chr, field, 260, false);
        }
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_ATTEND);
        assertEquals("2", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "complete"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "2"));

        // Buy Flame Pass -> charges 1000 credit, unlocks 22 and 23 retroactively
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_BUY_PASS);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "buy"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "22"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "23"));
        assertEquals(500, chr.getAccount().getNxCredit());

        // Claim general:1 (goes to inventory with 7-day expiry)
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_GENERAL_BASE + 1);
        assertEquals("2", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "1"));
        Item invItem = chr.getInventoryByType(InvType.CONSUME).getItemByItemID(POWER_ELIXIR);
        assertNotNull(invItem);
        assertEquals(3, invItem.getQuantity());
        assertNotNull(invItem.getDateExpire());
        assertTrue(invItem.getDateExpire().toMillis() > DAY_4.toEpochMilli());

        // Fill CONSUME inventory with non-matching items -> special:1 goes to Gift Box with 7-day expiry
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
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_SPECIAL_BASE + 1);
        assertEquals("2", chr.getScriptManager().getQRValue(BurningExpress.RECORD_CLAIMS, "22"));
        Set<FirstEnterReward> gifts = chr.getFirstEnterRewards();
        assertEquals(1, gifts.size());
        FirstEnterReward gift = gifts.iterator().next();
        assertEquals(POWER_ELIXIR, gift.getItemId());
        assertEquals(4, gift.getQuantity());
        assertNotNull(gift.getItem());
        assertNotNull(gift.getItem().getDateExpire());

        // Online midnight UTC rollover resets daily complete/m0 and refreshes passCount
        at(DAY_4.plus(Duration.ofDays(1)));
        BurningExpress.onNewDay(chr);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "complete"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_PROGRESS, "m0"));
        assertEquals("2", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "passCount"));
    }

    @Test
    public void serverSideCatchupValidationAndClaimOnlyWindowAndHelpButton() {
        GameDataAssume.wz();
        installRun(3L, Set.of(BERA), Map.of(
                "express.catchup_enabled", "off",
                "express.catchup_price", "0",
                "express.pass_price", "0",
                "express.kills_per_day", "1"), Map.of());

        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(9, 30, BERA, WorldType.Normal, 260, sent);
        Field field = mock(Field.class);

        at(DAY_4);
        BurningExpress.sync(chr);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "passCount"));

        // Even if forged button 2001 arrives when catchup_enabled=off, server refuses
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_CATCHUP);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));

        // Earn day 1 during active phase
        killMob(chr, field, 260, false);
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_ATTEND);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));

        // During claim-only window: attend & catchup refused, free buyPass (day>0) and claims allowed
        at(CLAIM_NOW);
        BurningExpress.sync(chr);
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_ATTEND);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "day"));

        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_BUY_PASS);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningExpress.RECORD_STATE, "buy"));

        // Help button opens Maple Administrator dialog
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
        BurningExpress.onButton(helpChr, BurningExpress.WINDOW, BurningExpress.BUTTON_HELP);
        org.mockito.Mockito.verify(recordingSm).startScript(BurningExpress.ADMIN_NPC,
                BurningExpress.HELP_SCRIPT, ScriptType.Npc);

        // After claim deadline ends, claims refused
        at(ENDED_NOW);
        assertFalse(BurningExpress.eligible(chr));
    }

    @Test
    public void eventList2_90InjectsEntryAndClickingOpensUi1752() {
        GameDataAssume.wz();
        installRun(4L, Set.of(BERA), Map.of("express.min_level", "220"), Map.of());

        List<OutPacket> sent = new ArrayList<>();
        Char bera = player(12, 40, BERA, WorldType.Normal, 220, sent);
        List<OutPacket> underSent = new ArrayList<>();
        Char underLevel = player(14, 41, BERA, WorldType.Normal, 200, underSent);
        Char kronos = player(13, 40, KRONOS, WorldType.Reboot, 260, new ArrayList<>());

        List<EventList.Entry> beraEntries = RunEntries.injected(RunEntries.SERVER, bera, 2, DAY_1);
        assertEquals(1, beraEntries.size());
        EventList.Entry entry = beraEntries.get(0);
        assertEquals(2, entry.category());
        assertEquals(90, entry.id());
        assertEquals("Burning Express", entry.title());
        assertEquals(EventList.ActionKind.SCRIPT, entry.action().kind());
        assertEquals(EventList.ActionKind.SCRIPT, entry.openAction().kind());
        assertEquals(101, entry.minLevel());
        assertTrue(entry.eligibility(), entry.eligibility().contains("Lv. 220+"));
        assertTrue(Arrays.stream(entry.worlds()).anyMatch(w -> w == BERA));
        assertTrue(entry.period(), entry.period().contains("[Claim Period]"));

        assertTrue(RunEntries.injected(RunEntries.SERVER, kronos, 2, DAY_1).isEmpty());
        assertTrue(RunEntries.injected(RunEntries.SERVER, bera, 1, DAY_1).isEmpty());
        assertTrue(RunEntries.injected(RunEntries.SERVER, bera, 2, ENDED_NOW).isEmpty());

        EventListClicks.onEntry(underLevel, 2, 90, false);
        assertTrue(packetsOf(underSent, OutHeader.OPEN_UI).isEmpty());
        assertTrue(underSent.stream().anyMatch(p -> new String(p.getData()).contains("Lv. 220+")));

        EventListClicks.onEntry(bera, 2, 90, false);
        assertNotNull(bera.getQuestManager().getQuestById(BurningExpress.RECORD_STATE));
        assertFalse(packetsOf(sent, OutHeader.OPEN_UI).isEmpty());
    }

    @Test
    public void buyPassAndCatchupRefundNxOnStoreRefusalOrSqlException() {
        GameDataAssume.wz();
        installRun(5L, Set.of(BERA), Map.of(
                "express.pass_price", "5000",
                "express.catchup_enabled", "on",
                "express.catchup_price", "3000"), Map.of());
        at(DAY_4);
        Char chr = player(14, 41, BERA, WorldType.Normal, 260, new ArrayList<>());
        chr.getAccount().setNxPrepaid(2000);
        chr.getAccount().setNxCredit(4000);

        store.refuseBuyPass = true;
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_BUY_PASS);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertFalse(store.ensure(5L, 41, BERA, DAY_4.toEpochMilli()).passBought());

        store.refuseBuyPass = false;
        store.throwOnBuyPass = true;
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_BUY_PASS);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertFalse(store.ensure(5L, 41, BERA, DAY_4.toEpochMilli()).passBought());
        store.throwOnBuyPass = false;

        store.refuseCatchup = true;
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_CATCHUP);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertEquals(0, store.ensure(5L, 41, BERA, DAY_4.toEpochMilli()).day());

        store.refuseCatchup = false;
        store.throwOnCatchup = true;
        BurningExpress.onButton(chr, BurningExpress.WINDOW, BurningExpress.BUTTON_CATCHUP);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertEquals(0, store.ensure(5L, 41, BERA, DAY_4.toEpochMilli()).day());
    }

    private static final class InMemoryExpressStore extends BurningExpressStore {
        private final Map<String, State> rows = new ConcurrentHashMap<>();
        final AtomicInteger writeCount = new AtomicInteger();
        boolean refuseBuyPass;
        boolean throwOnBuyPass;
        boolean refuseCatchup;
        boolean throwOnCatchup;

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
        public State addKill(long runId, int accountId, int worldId, String killDate, String currentDate,
                             int delta, int killsPerDay, int maxDays, long nowMs) {
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            State next = computeAddKill(current, killDate, currentDate, delta, killsPerDay, maxDays, nowMs);
            if (!next.equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, next);
            }
            return next;
        }

        @Override
        public AttendResult attend(long runId, int accountId, int worldId, String todayUtc, int killsPerDay,
                                   int maxDays, long nowMs) {
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            AttendResult res = computeAttend(current, todayUtc, killsPerDay, maxDays, nowMs);
            if (!res.state().equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, res.state());
            }
            return res;
        }

        @Override
        public BuyPassResult buyPass(long runId, int accountId, int worldId, long nowMs) throws SQLException {
            if (throwOnBuyPass) {
                throw new SQLException("Simulated buyPass failure");
            }
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            if (refuseBuyPass) {
                return new BuyPassResult(false, current);
            }
            BuyPassResult res = computeBuyPass(current, nowMs);
            if (!res.state().equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, res.state());
            }
            return res;
        }

        @Override
        public CatchupResult catchupPass(long runId, int accountId, int worldId, int maxAllowedDay, int maxDays,
                                         long nowMs) throws SQLException {
            if (throwOnCatchup) {
                throw new SQLException("Simulated catchupPass failure");
            }
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            if (refuseCatchup) {
                return new CatchupResult(false, current);
            }
            CatchupResult res = computeCatchup(current, maxAllowedDay, maxDays, nowMs);
            if (!res.state().equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, res.state());
            }
            return res;
        }

        @Override
        public ClaimResult claimSlot(long runId, int accountId, int worldId, ExpressTrack track, int day, long nowMs) {
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            ClaimResult res = computeClaim(current, track, day, nowMs);
            if (!res.state().equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, res.state());
            }
            return res;
        }

        @Override
        public State resetDay(long runId, int accountId, int worldId, long nowMs) {
            String k = key(runId, accountId, worldId);
            State current = rows.computeIfAbsent(k, x -> State.empty(runId, accountId, worldId, nowMs));
            State next = computeResetDay(current, nowMs);
            if (!next.equals(current)) {
                writeCount.incrementAndGet();
                rows.put(k, next);
            }
            return next;
        }
    }
}
