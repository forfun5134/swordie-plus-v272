package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.MonsterPark;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.ultima.ShadowBounties;
import net.swordie.ms.client.character.ultima.UltimaEvent;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.events.BurningEventRefusal;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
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
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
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
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Run governance, non-Challenger world support, mission hooks, weekly cap, catch-up, and bug fixes for Challenger Pass. */
public class ChallengerPassRunTest {

    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = 45;
    private static final int CHALLENGER = WorldId.Challenger.getVal();
    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2026-12-09T23:59:00Z");
    private static final Instant CLAIM = Instant.parse("2026-12-16T23:59:00Z");
    private static final Instant WEEK_1 = Instant.parse("2026-11-12T12:00:00Z");
    private static final Instant WEEK_2 = Instant.parse("2026-11-19T12:00:00Z");
    private static final Instant CLAIM_NOW = Instant.parse("2026-12-11T12:00:00Z");
    private static final Instant ENDED_NOW = Instant.parse("2026-12-18T12:00:00Z");

    private static final int SUPPORT_SKILL = 80000894;
    private static final int HEROIC_CUBE = 2710054;
    private static final int BONUS_CUBE = 2730018;
    private static final int POWER_ELIXIR = 2000005;

    private static final BurningEventData SHIPPED = BurningEventData.load();

    private ChallengerPassStore prevStore;
    private InMemoryPassStore store;
    private MockedStatic<QuestData> questData;
    private BurningEventService mockService;
    private MockedStatic<BurningEventService> serviceStatic;
    private final List<BurningEventRun> runs = new ArrayList<>();
    private final Map<Long, BurningEventData> profiles = new HashMap<>();

    @Before
    public void setUp() {
        FeatureOverrides.setWorld(BERA, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(KRONOS, Map.of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(CHALLENGER, Map.of(Feature.CHALLENGER_WORLD, true));
        at(WEEK_1);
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
        serviceStatic = mockStatic(BurningEventService.class, Answers.CALLS_REAL_METHODS);
        serviceStatic.when(BurningEventService::get).thenReturn(mockService);
    }

    @After
    public void tearDown() {
        serviceStatic.close();
        questData.close();
        Item.setIdAssigner(null);
        ChallengerPass.useStore(prevStore);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static void at(Instant instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private BurningEventRun installRun(long id, Set<Integer> worlds, Map<String, String> rules,
                                       Map<String, RunRewards.RewardValue> rewards) {
        var draft = new RunDraft("Challenger Pass Test", worlds, Set.of(Track.CHALLENGER_PASS),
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
            @Override
            public World getWorld() {
                return world;
            }
        };
        chr.setId(charId);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setName("Pass" + charId);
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

    private static void killMob(Char chr, Field field, int templateId, int level, boolean practice) {
        chr.setBossPractice(practice);
        chr.setField(field);
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(templateId);
        when(mob.getLevel()).thenReturn(level);
        when(mob.getField()).thenReturn(field);
        Map<Char, Long> dmg = new ConcurrentHashMap<>();
        dmg.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(dmg);
        ChallengerPass.onMobKilled(mob);
    }

    private static List<String> packetOpNames(List<OutPacket> sent, OutHeader header) {
        List<String> res = new ArrayList<>();
        for (OutPacket p : sent) {
            byte[] data = p.getData();
            if (data.length >= 2) {
                int op = ByteBuffer.wrap(data, 0, 2).order(ByteOrder.LITTLE_ENDIAN).getShort() & 0xFFFF;
                if (op == header.getValue()) {
                    res.add(header.name());
                }
            }
        }
        return res;
    }

    @Test
    public void allTwelveRulesAndNinetyRewardSlotsRegisteredWithShippedDefaults() {
        List<String> keys = List.of(
                "challenger.world_scope",
                "challenger.min_level",
                "challenger.weekly_reset",
                "challenger.weekly_exp_cap",
                "challenger.points_per_mission",
                "challenger.exp_pass_price",
                "challenger.premium_pass_price",
                "challenger.buy_points_price",
                "challenger.buy_points_weekly_cap",
                "challenger.catchup_missed_only",
                "challenger.grant_support_skill",
                "challenger.reward_expiry_days");
        for (String key : keys) {
            EventSetting s = EventSettings.of(key).orElseThrow(() -> new AssertionError("Missing setting " + key));
            assertEquals(key, Track.CHALLENGER_PASS, s.track());
            assertFalse(key, EventSettings.defaultValue(SHIPPED, key).isEmpty());
        }
        assertEquals(EventSettings.WorldScope.CHALLENGER, EventSettings.challengerWorldScope(SHIPPED));
        assertEquals(Kind.CHOICE, EventSettings.of("challenger.world_scope").orElseThrow().kind());
        assertEquals(Kind.WEEK_START, EventSettings.of("challenger.weekly_reset").orElseThrow().kind());
        assertEquals(Kind.SWITCH, EventSettings.of("challenger.catchup_missed_only").orElseThrow().kind());
        assertEquals(Kind.SWITCH, EventSettings.of("challenger.grant_support_skill").orElseThrow().kind());
        assertEquals("260", EventSettings.defaultValue(SHIPPED, "challenger.min_level"));
        assertEquals("WEDNESDAY 00:00 UTC", EventSettings.defaultValue(SHIPPED, "challenger.weekly_reset"));
        assertEquals("500", EventSettings.defaultValue(SHIPPED, "challenger.weekly_exp_cap"));
        assertEquals("100", EventSettings.defaultValue(SHIPPED, "challenger.points_per_mission"));
        assertEquals("19800", EventSettings.defaultValue(SHIPPED, "challenger.exp_pass_price"));
        assertEquals("19800", EventSettings.defaultValue(SHIPPED, "challenger.premium_pass_price"));
        assertEquals("1000", EventSettings.defaultValue(SHIPPED, "challenger.buy_points_price"));
        assertEquals("1000", EventSettings.defaultValue(SHIPPED, "challenger.buy_points_weekly_cap"));
        assertEquals("off", EventSettings.defaultValue(SHIPPED, "challenger.catchup_missed_only"));
        assertEquals("on", EventSettings.defaultValue(SHIPPED, "challenger.grant_support_skill"));
        assertEquals("0", EventSettings.defaultValue(SHIPPED, "challenger.reward_expiry_days"));

        List<RunRewards.SlotSpec> specs = RunRewards.specsFor(Track.CHALLENGER_PASS);
        assertEquals(90, specs.size());
        for (int i = 0; i < 30; i++) {
            assertEquals("Normal", specs.get(i).group());
            assertEquals(i + 1, specs.get(i).index());
            assertEquals("EXP Support", specs.get(30 + i).group());
            assertEquals(i + 1, specs.get(30 + i).index());
            assertEquals("Premium", specs.get(60 + i).group());
            assertEquals(i + 1, specs.get(60 + i).index());
        }
        assertEquals(30, specs.stream().filter(s -> s.key().startsWith("challenger:normal:")
                && "Normal".equals(s.group()) && !s.requiresCountPicture() && !s.checkDuplicateInStep()).count());
        assertEquals(30, specs.stream().filter(s -> s.key().startsWith("challenger:exp:")
                && "EXP Support".equals(s.group()) && !s.requiresCountPicture() && !s.checkDuplicateInStep()).count());
        assertEquals(30, specs.stream().filter(s -> s.key().startsWith("challenger:premium:")
                && "Premium".equals(s.group()) && !s.requiresCountPicture() && !s.checkDuplicateInStep()).count());
        RunRewards.SlotSpec prem29 = RunRewards.specOf("challenger:premium:29").orElseThrow();
        assertEquals(new RunRewards.RewardValue(BONUS_CUBE, 20, 0), prem29.shipped());
        assertFalse(RunRewards.sharesItem(Map.of("challenger:normal:1", new RunRewards.RewardValue(POWER_ELIXIR, 1, 0),
                "challenger:normal:2", new RunRewards.RewardValue(POWER_ELIXIR, 1, 0)), "challenger:normal:2"));
    }

    @Test
    public void serviceChallengerScopeDefaultsToChallengerAndRespectsOverride() {
        assertEquals(EventSettings.WorldScope.CHALLENGER, BurningEventService.challengerScope(SHIPPED, List.of()));
        BurningEventData any = SHIPPED.with(RunOverrides.of(Map.of("challenger.world_scope", "ANY"), Map.of(), null));
        assertEquals(EventSettings.WorldScope.ANY, BurningEventService.challengerScope(any, List.of()));
    }

    @Test
    public void nonChallengerAnyScopeEnablesEligibilitySharedStoreAndEventListOverlay() {
        installRun(10L, Set.of(BERA, KRONOS), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.min_level", "220"), Map.of());

        List<OutPacket> underSent = new ArrayList<>();
        Char under = player(1, 77, BERA, WorldType.Normal, 219, underSent);
        Char beraA = player(2, 77, BERA, WorldType.Normal, 220, null);
        Char beraB = player(3, 77, BERA, WorldType.Normal, 260, null);
        Char kronos = player(4, 77, KRONOS, WorldType.Reboot, 260, null);

        assertFalse(ChallengerPass.eligible(under));
        assertEquals("Only Lv. 220+ characters can participate in Challenger Pass.", ChallengerPass.refusalReason(under));
        assertNull(ChallengerPass.refusalReason(beraA));
        assertTrue(ChallengerPass.eligible(beraA));
        assertTrue(ChallengerPass.eligible(kronos));

        ChallengerPass.start(under);
        assertTrue(underSent.stream().anyMatch(p -> new String(p.getData()).contains("Lv. 220+")));
        assertTrue(underSent.stream().noneMatch(p -> p.getHeader() == OutHeader.OPEN_UI.getValue()));

        underSent.clear();
        ChallengerPass.open(under);
        assertTrue(underSent.stream().anyMatch(p -> new String(p.getData()).contains("Lv. 220+")));
        assertTrue(underSent.stream().noneMatch(p -> p.getHeader() == OutHeader.OPEN_UI.getValue()));

        ChallengerPass.prepare(beraA);
        ChallengerPass.sync(beraA);
        assertEquals("1", beraA.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        ChallengerPass.onEpicDungeonClear(beraA);
        assertEquals("2", beraA.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));

        // Second character in the same world shares progress and mission quest state via ChallengerPassStore
        ChallengerPass.sync(beraB);
        assertEquals("2", beraB.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        assertEquals("1", beraB.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));
        assertEquals(QuestStatus.Completed, beraB.getQuestManager().getQuestById(506182).getStatus());

        // Separate world has separate store state (login da=1 -> lv=1, but ed stays 0 and 506182 not completed)
        ChallengerPass.sync(kronos);
        assertEquals("1", kronos.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        assertEquals("0", kronos.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));
        assertEquals(QuestStatus.Started, kronos.getQuestManager().getQuestById(506182).getStatus());

        // Event List group 1, entry 1 overlay: clears season, includes Bera, updates eligibility, rebuilds alert_if FILETIMEs
        EventList.Entry base = EventList.find(1, 1);
        assertNotNull(base);
        EventList.Entry overlaid = RunEntries.overlay(RunEntries.SERVER, beraA, base, WEEK_1);
        assertEquals("", overlaid.season());
        assertTrue(Arrays.stream(overlaid.worlds()).anyMatch(w -> w == BERA));
        assertTrue(overlaid.eligibility(), overlaid.eligibility().contains("Lv. 220+"));
        assertFalse(overlaid.eligibility(), overlaid.eligibility().contains("Challenger World"));
        assertFalse(Arrays.equals(base.alertIf(), overlaid.alertIf()));

        // Low challenger.min_level lowers Event List minLevel below 101
        profiles.put(10L, SHIPPED.with(RunOverrides.of(
                Map.of("challenger.world_scope", "ANY", "challenger.min_level", "50"), Map.of(), null, Map.of())));
        EventList.Entry lowMin = RunEntries.overlay(RunEntries.SERVER, beraA, base, WEEK_1);
        assertEquals(50, lowMin.minLevel());
    }

    @Test
    public void missionHooksQuests506179To506189AndWeeklyCapWorkWithoutUltimaGating() {
        installRun(11L, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.weekly_exp_cap", "500",
                "challenger.points_per_mission", "100"), Map.of());

        Char chr = player(10, 88, BERA, WorldType.Normal, 270, null);
        // Ultima is NOT started on this character, verifying weekly boss is NOT gated on Ultima/ShadowBounties
        assertFalse(chr.getQuestManager().hasQuestCompleted(UltimaEvent.STORY_QUEST));

        ChallengerPass.prepare(chr);
        ChallengerPass.sync(chr); // Week 1 Day 1 -> da=1 (mission 506179 complete: +100 pts)
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "da"));
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506179).getStatus());
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506180).getStatus());

        // Online midnight rollover (Char.onNewDay -> Day 2, Day 3, Day 4, Day 5)
        at(WEEK_1.plus(Duration.ofDays(1)));
        ChallengerPass.onNewDay(chr);
        at(WEEK_1.plus(Duration.ofDays(2)));
        ChallengerPass.onNewDay(chr); // da=3 -> 506180 complete (+100, total 200)
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506180).getStatus());
        at(WEEK_1.plus(Duration.ofDays(3)));
        ChallengerPass.onNewDay(chr);
        at(WEEK_1.plus(Duration.ofDays(4)));
        ChallengerPass.onNewDay(chr); // da=5 -> 506181 complete (+100, total 300)
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506181).getStatus());

        // Epic Dungeon final stage clear (Story mode / incomplete stage test is in EpicDungeonRecordsTest)
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));
        ChallengerPass.onEpicDungeonClear(chr); // ed=1 -> 506182 complete (+100, total 400)
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506182).getStatus());

        // Monster Park 7 clears -> mp=7 -> 506183 complete (+100, total 500 = weekly_exp_cap)
        for (int i = 0; i < 7; i++) {
            ChallengerPass.onMonsterParkClear(chr);
        }
        assertEquals("7", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "mp"));
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506183).getStatus());

        // Weekly bosses: 6 non-Ultima Chaos Vellum clears + ShadowBounties path must NOT double-count or bypass cap
        Field field = mock(Field.class);
        // Slime pre-chest mob must NOT count; Chaos Slime chest counts once; Daily Horntail & Practice ignored
        killMob(chr, field, BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_MOB, 250, false);
        killMob(chr, field, BossConstants.HORNTAIL_NORMAL, 160, false);
        killMob(chr, field, BossConstants.VELLUM_CHAOS, 190, true); // practice ignored
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "wb"));

        killMob(chr, field, BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST, 250, false); // wb=1
        // Also run ShadowBounties.onMobKilled on Lotus Normal (without Ultima, and with Ultima active)
        killMob(chr, field, BossConstants.lotusV265Core(0), 210, false); // wb=2
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        Mob ultimaBoss = mock(Mob.class);
        when(ultimaBoss.getTemplateId()).thenReturn(BossConstants.VELLUM_CHAOS);
        when(ultimaBoss.getLevel()).thenReturn(190);
        when(ultimaBoss.getField()).thenReturn(field);
        Map<Char, Long> dmg = new ConcurrentHashMap<>();
        dmg.put(chr, 1_000L);
        when(ultimaBoss.getDamageDone()).thenReturn(dmg);
        ChallengerPass.onMobKilled(ultimaBoss);
        ShadowBounties.onMobKilled(ultimaBoss); // wb must be 3, NOT 4!
        assertEquals("3", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "wb"));

        for (int i = 0; i < 3; i++) {
            killMob(chr, field, BossConstants.VELLUM_CHAOS, 190, false);
        }
        assertEquals("6", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "wb"));
        assertEquals("6", chr.getQuestManager().getQuestById(506184).getQRValue());
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506184).getStatus());
        assertEquals("6", chr.getQuestManager().getQuestById(506185).getQRValue());
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506185).getStatus());

        // Near-level mob kill updates m0 and mirrors 506186..506189 Exm0
        killMob(chr, field, 8640000, 270, false);
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "m0"));
        assertEquals("1", chr.getScriptManager().getQRValue(506186, "m0"));
        assertEquals("1", chr.getScriptManager().getQRValue(506189, "m0"));

        // 6 missions completed (c1..c6 = 600 pts), but weekly cap 500 keeps lv=5, thisWeekExp=500!
        assertEquals("5", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        assertEquals("500", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "thisWeekExp"));

        // Buying catch-up points does NOT inflate thisWeekExp
        chr.getAccount().setNxCredit(2_000);
        String bought = ChallengerPass.buyPoints(chr, 100);
        assertTrue(bought, bought.contains("Bought 100"));
        assertEquals("6", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        assertEquals("500", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "thisWeekExp"));
        assertEquals("100", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "bp"));

        // Next reset week rolls counters over and sync counts Week 2 Day 1 (da=1 -> thisWeekExp=100)
        at(WEEK_2);
        ChallengerPass.sync(chr);
        assertEquals("100", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "thisWeekExp"));
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "da"));
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506179).getStatus());
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "wb"));
        assertEquals("0", chr.getQuestManager().getQuestById(506184).getQRValue());
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506184).getStatus());
        assertEquals("0", chr.getScriptManager().getQRValue(506186, "m0"));
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506180).getStatus());
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506182).getStatus());
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(506183).getStatus());
    }

    @Test
    public void catchupMissedOnlyGatesWeek1AndLimitsWeek2ByMissedPoints() {
        installRun(12L, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.weekly_exp_cap", "500",
                "challenger.buy_points_weekly_cap", "1000",
                "challenger.catchup_missed_only", "on"), Map.of());

        Char chr = player(20, 99, BERA, WorldType.Normal, 260, null);
        chr.getAccount().setNxCredit(10_000);

        // Week 1: no prior weeks exist -> canBuyExp = 0 and buyPoints refused
        ChallengerPass.prepare(chr);
        ChallengerPass.sync(chr); // da=1 -> 100 earned
        ChallengerPass.onEpicDungeonClear(chr); // ed=1 -> +100 -> 200 earned this week
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "canBuyExp"));
        String week1Refusal = ChallengerPass.buyPoints(chr, 100);
        assertFalse(week1Refusal, week1Refusal.contains("Bought"));
        assertEquals("2", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));

        // Week 2: elapsedWeeks = 1 -> missed allowance = 500*1 - 200 = 300
        at(WEEK_2);
        ChallengerPass.sync(chr);
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "canBuyExp"));

        // 400 exceeds 300 allowance -> refused
        String tooMuch = ChallengerPass.buyPoints(chr, 400);
        assertFalse(tooMuch, tooMuch.contains("Bought"));
        assertEquals(10_000, chr.getAccount().getNxCredit());

        // 300 succeeds -> remaining allowance becomes 0 -> canBuyExp flips to 0
        String ok = ChallengerPass.buyPoints(chr, 300);
        assertTrue(ok, ok.contains("Bought 300"));
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "canBuyExp"));
        assertEquals(7_000, chr.getAccount().getNxCredit());
    }

    @Test
    public void heroicLevel29PremiumDefaultCubeVsOverrideAndExpiryDays() {
        GameDataAssume.dats();
        long heroicRun = 13L;
        long interactiveRun = 14L;
        installRun(heroicRun, Set.of(KRONOS), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.reward_expiry_days", "7"), Map.of());
        installRun(interactiveRun, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "0",
                "challenger.premium_pass_price", "0",
                "challenger.reward_expiry_days", "7"), Map.of());

        Char kronos = player(30, 101, KRONOS, WorldType.Reboot, 265, null);
        Char bera = player(31, 102, BERA, WorldType.Normal, 265, null);
        for (Char c : List.of(kronos, bera)) {
            ChallengerPass.prepare(c);
            ChallengerPass.sync(c);
        }
        store.update(heroicRun, 101, KRONOS, s -> s.toBuilder().lv(29).expActive(true).premiumActive(true).build(),
                WEEK_1.toEpochMilli());
        store.update(interactiveRun, 102, BERA, s -> s.toBuilder().lv(29).expActive(true).premiumActive(true).build(),
                WEEK_1.toEpochMilli());
        ChallengerPass.sync(kronos);
        ChallengerPass.sync(bera);

        ChallengerPass.onButton(kronos, ChallengerPass.WINDOW, 4200 + 29);
        ChallengerPass.onButton(bera, ChallengerPass.WINDOW, 4200 + 29);

        assertEquals(20, kronos.getConsumeInventory().getQuantity(HEROIC_CUBE));
        assertEquals(0, kronos.getConsumeInventory().getQuantity(BONUS_CUBE));
        assertEquals(20, bera.getConsumeInventory().getQuantity(BONUS_CUBE));
        assertEquals(0, bera.getConsumeInventory().getQuantity(HEROIC_CUBE));

        // Verify 7-day expiry was applied to claimed item
        Item beraCube = bera.getConsumeInventory().getItemByItemID(BONUS_CUBE);
        assertNotNull(beraCube);
        assertNotNull(beraCube.getDateExpire());
        assertFalse("Item must have 7-day expiry", beraCube.getDateExpire().isMaxTime());
        long expectedMs = WEEK_1.plus(Duration.ofDays(7)).toEpochMilli();
        assertEquals(expectedMs, beraCube.getDateExpire().toMillis());

        // Overriding challenger:premium:29 overrides both Heroic and Interactive worlds cleanly
        profiles.put(heroicRun, SHIPPED.with(RunOverrides.of(
                Map.of("challenger.world_scope", "ANY", "challenger.reward_expiry_days", "5"),
                Map.of(), null,
                Map.of("challenger:premium:29", new RunRewards.RewardValue(POWER_ELIXIR, 3, 0)))));
        store.update(heroicRun, 101, KRONOS,
                s -> s.toBuilder().premiumClaimedMask(0L).build(), WEEK_1.toEpochMilli());
        ChallengerPass.onButton(kronos, ChallengerPass.WINDOW, 4200 + 29);
        assertEquals(3, kronos.getConsumeInventory().getQuantity(POWER_ELIXIR));
    }

    @Test
    public void claimOnlyAllowsPassPurchaseOnlyWithProgressBlocksBuyPointsAndEndsSupportSkill() {
        GameDataAssume.dats();
        long runId = 15L;
        installRun(runId, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "0",
                "challenger.premium_pass_price", "1000"), Map.of());

        List<OutPacket> sent = new ArrayList<>();
        Char activeChar = player(40, 200, BERA, WorldType.Normal, 260, sent);
        Char zeroLvChar = player(41, 201, BERA, WorldType.Normal, 260, null);
        activeChar.getAccount().setNxPrepaid(5_000);
        activeChar.getAccount().setNxCredit(2_000);

        ChallengerPass.prepare(activeChar);
        ChallengerPass.sync(activeChar);
        ChallengerPass.onEpicDungeonClear(activeChar); // lv = 1 while ACTIVE

        // Switch clock to CLAIM_ONLY: sync on a zero-progress character must not advance missions
        at(CLAIM_NOW);
        ChallengerPass.prepare(zeroLvChar);
        ChallengerPass.sync(zeroLvChar);
        assertEquals("0", zeroLvChar.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        ChallengerPass.onEpicDungeonClear(zeroLvChar); // blocked in CLAIM_ONLY
        assertEquals("0", zeroLvChar.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "lv"));
        String zeroUpgrade = ChallengerPass.buyWithCash(zeroLvChar, false);
        assertFalse(zeroUpgrade, zeroUpgrade.contains("activated"));

        String claimOnlyBuyPts = ChallengerPass.buyPoints(activeChar, 100);
        assertFalse(claimOnlyBuyPts, claimOnlyBuyPts.contains("Bought"));

        // lv >= 1 allows upgrading in CLAIM_ONLY: price 0 free EXP pass + PREFER_PREPAID for Premium
        String expRes = ChallengerPass.buyWithCash(activeChar, false);
        assertTrue(expRes, expRes.contains("activated"));
        assertEquals(5_000, activeChar.getAccount().getNxPrepaid());
        assertEquals(0, ChallengerPass.passPrice(activeChar, false));
        assertEquals(1_000, ChallengerPass.passPrice(activeChar, true));
        assertEquals(1_000, ChallengerPass.buyPointsPrice(activeChar));
        assertEquals(1_000, ChallengerPass.buyPointsWeeklyCap(activeChar));

        FeatureOverrides.setWorld(BERA, Map.of(
                Feature.CHALLENGER_WORLD, false,
                Feature.CASH_SHOP_PREFER_PREPAID, true));
        sent.clear();
        String premRes = ChallengerPass.buyWithCash(activeChar, true);
        assertTrue(premRes, premRes.contains("activated"));
        assertEquals(4_000, activeChar.getAccount().getNxPrepaid());
        assertEquals(2_000, activeChar.getAccount().getNxCredit());
        assertFalse("queryCashResult must be sent after NX purchase",
                packetOpNames(sent, OutHeader.CASH_SHOP_QUERY_CASH_RESULT).isEmpty());

        // Claims still work in CLAIM_ONLY
        ChallengerPass.onButton(activeChar, ChallengerPass.WINDOW, 4200 + 1);
        assertEquals(2, activeChar.getConsumeInventory().getQuantity(2450198));

        // Grant support skill only during ACTIVE; CLAIM_ONLY / ENDED removes skill 80000894
        assertNull("80000894 should not stay active in CLAIM_ONLY", activeChar.getSkill(SUPPORT_SKILL));
        at(WEEK_1);
        ChallengerPass.reconcileSkill(activeChar);
        assertNotNull("80000894 granted during ACTIVE when grant_support_skill=on", activeChar.getSkill(SUPPORT_SKILL));

        at(ENDED_NOW);
        ChallengerPass.reconcileSkill(activeChar);
        assertNull("80000894 removed when run ended", activeChar.getSkill(SUPPORT_SKILL));
    }

    @Test
    public void grantSupportSkillOffPreventsAddingSkillEvenDuringActive() {
        GameDataAssume.dats();
        installRun(16L, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "0",
                "challenger.grant_support_skill", "off"), Map.of());

        Char chr = player(50, 300, BERA, WorldType.Normal, 260, null);
        ChallengerPass.prepare(chr);
        ChallengerPass.sync(chr);
        String res = ChallengerPass.buyWithCash(chr, false);
        assertTrue(res, res.contains("activated"));
        assertNull(chr.getSkill(SUPPORT_SKILL));
    }

    @Test
    public void cashShopSnAndUseCashPassWorkAcrossWorldScopeAndSharedStore() {
        GameDataAssume.dats();
        long runId = 17L;
        installRun(runId, Set.of(BERA), Map.of("challenger.world_scope", "ANY"), Map.of());

        Char chrA = player(60, 400, BERA, WorldType.Normal, 260, null);
        Char chrB = player(61, 400, BERA, WorldType.Normal, 260, null);
        ChallengerPass.prepare(chrA);
        ChallengerPass.sync(chrA);

        assertNull(ChallengerPass.cashShopRefusal(chrA, ChallengerPass.EXP_PASS_SN));
        assertNotNull(ChallengerPass.cashShopRefusal(chrA, ChallengerPass.PREMIUM_PASS_SN));

        ChallengerPass.markPurchased(chrA, ChallengerPass.EXP_PASS_SN);
        assertTrue(ChallengerPass.boughtBySn(chrB, ChallengerPass.EXP_PASS_SN));
        assertNotNull(ChallengerPass.cashShopRefusal(chrB, ChallengerPass.EXP_PASS_SN));

        Item expItem = ItemData.getItemDeepCopy(ChallengerPass.EXP_PASS_ITEM);
        chrB.addItemToInventory(expItem);
        ChallengerPass.useCashPass(chrB, expItem);
        assertEquals("1", chrB.getScriptManager().getQRValue(ChallengerPass.EXP_RECORD, "active"));
        assertNull(ChallengerPass.cashShopRefusal(chrA, ChallengerPass.PREMIUM_PASS_SN));
    }

    @Test
    public void nearLevelKillBufferingFlushAnd40kCapShortCircuit() {
        long runId = 18L;
        installRun(runId, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.weekly_exp_cap", "500"), Map.of());

        Char chr = player(70, 500, BERA, WorldType.Normal, 270, null);
        Field field = mock(Field.class);
        ChallengerPass.prepare(chr);
        ChallengerPass.sync(chr);

        // Single kills below batch size 50 must NOT hit store.update until flushed
        store.resetCounts();
        for (int i = 0; i < 10; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        assertEquals("10", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "m0"));
        assertEquals("10", chr.getScriptManager().getQRValue(506186, "m0"));
        assertEquals(0, store.load(runId, 500, BERA).orElseThrow().m0());

        // Flushing persists buffered kills cleanly
        ChallengerPass.flushPendingKills(chr);
        assertEquals(1, store.updateCalls);
        assertEquals(10, store.load(runId, 500, BERA).orElseThrow().m0());
        // Second flush with empty buffer does zero DB work
        ChallengerPass.flushPendingKills(chr);
        assertEquals(1, store.updateCalls);

        // Batch of 50 kills flushes exactly once on the 50th kill
        store.resetCounts();
        for (int i = 0; i < 49; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        killMob(chr, field, 8640000, 270, false);
        assertEquals(1, store.updateCalls);
        assertEquals(60, store.load(runId, 500, BERA).orElseThrow().m0());

        // Crossing a hunt threshold (10,000) flushes immediately and credits mission 506186
        store.update(runId, 500, BERA, s -> s.toBuilder().m0(9_995).build(), WEEK_1.toEpochMilli());
        ChallengerPass.sync(chr);
        store.resetCounts();
        for (int i = 0; i < 4; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        killMob(chr, field, 8640000, 270, false);
        assertEquals(1, store.updateCalls);
        assertEquals(10_000, store.load(runId, 500, BERA).orElseThrow().m0());
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506186).getStatus());
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "c8"));

        // Flushing on open() persists buffered kills cleanly without hitting store.update before open()
        store.update(runId, 500, BERA, s -> s.toBuilder().m0(19_990).build(), WEEK_1.toEpochMilli());
        ChallengerPass.sync(chr);
        store.resetCounts();
        for (int i = 0; i < 5; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        ChallengerPass.open(chr);
        assertEquals(1, store.updateCalls);
        assertEquals(19_995, store.load(runId, 500, BERA).orElseThrow().m0());

        // Crossing 20,000 flushes and credits mission 506187
        store.resetCounts();
        for (int i = 0; i < 4; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        killMob(chr, field, 8640000, 270, false);
        assertEquals(1, store.updateCalls);
        assertEquals(20_000, store.load(runId, 500, BERA).orElseThrow().m0());
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506187).getStatus());

        // Reaching 40,000 flushes once, then subsequent kills short-circuit with zero DB calls
        store.update(runId, 500, BERA, s -> s.toBuilder().m0(39_999).build(), WEEK_1.toEpochMilli());
        ChallengerPass.sync(chr);
        store.resetCounts();
        killMob(chr, field, 8640000, 270, false);
        assertEquals(1, store.updateCalls);
        assertEquals(40_000, store.load(runId, 500, BERA).orElseThrow().m0());
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(506189).getStatus());

        store.resetCounts();
        for (int i = 0; i < 100; i++) {
            killMob(chr, field, 8640000, 270, false);
        }
        assertEquals(0, store.updateCalls);
        assertEquals(0, store.ensureCalls);
        assertEquals(0, store.loadCalls);
    }

    @Test
    public void claimAllUsesStoreClaimAllPerActiveTrackAndClaimsAllNinetySlots() {
        GameDataAssume.dats();
        long runId = 19L;
        installRun(runId, Set.of(BERA), Map.of("challenger.world_scope", "ANY"), Map.of());

        Char chr = player(80, 600, BERA, WorldType.Normal, 270, null);
        ChallengerPass.prepare(chr);
        ChallengerPass.sync(chr);
        store.update(runId, 600, BERA,
                s -> s.toBuilder().lv(30).expActive(true).premiumActive(true).build(),
                WEEK_1.toEpochMilli());
        ChallengerPass.sync(chr);

        store.resetCounts();
        ChallengerPass.onButton(chr, ChallengerPass.WINDOW, 9999);
        assertTrue("claimAll must use at most 3 store.claimAll calls, was " + store.claimAllCalls,
                store.claimAllCalls <= 3);
        assertEquals(3, store.claimAllCalls);
        assertEquals(0, store.claimSlotCalls);

        for (int lv = 1; lv <= 30; lv++) {
            assertEquals("normal:" + lv, "1", chr.getScriptManager().getQRValue(ChallengerPass.NORMAL_RECORD, "r" + lv));
            assertEquals("exp:" + lv, "1", chr.getScriptManager().getQRValue(ChallengerPass.EXP_RECORD, "r" + lv));
            assertEquals("premium:" + lv, "1",
                    chr.getScriptManager().getQRValue(ChallengerPass.PREMIUM_RECORD, "r" + lv));
        }
    }

    @Test
    public void prepareRollsOverWeekBeforeSetField() {
        long runId = 20L;
        installRun(runId, Set.of(BERA), Map.of("challenger.world_scope", "ANY"), Map.of());

        Char chrA = player(90, 700, BERA, WorldType.Normal, 270, null);
        ChallengerPass.prepare(chrA);
        ChallengerPass.sync(chrA);
        ChallengerPass.onEpicDungeonClear(chrA);
        assertEquals("1", chrA.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "da"));
        assertEquals("1", chrA.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));

        at(WEEK_2);
        Char chrB = player(91, 700, BERA, WorldType.Normal, 270, null);
        ChallengerPass.prepare(chrB);
        assertEquals("26/11/18", chrB.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "resetDate"));
        assertEquals("0", chrB.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "da"));
        assertEquals("0", chrB.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "ed"));
        assertEquals("0", chrB.getScriptManager().getQRValue(ChallengerPass.PROGRESS_RECORD, "m0"));
        assertEquals("0", chrB.getScriptManager().getQRValue(ChallengerPass.MAIN_RECORD, "thisWeekExp"));
    }

    @Test
    public void projectTrackClearsStalePurchasedAcrossRuns() {
        installRun(201L, Set.of(BERA), Map.of("challenger.world_scope", "ANY"), Map.of());
        Char chr = player(92, 701, BERA, WorldType.Normal, 270, null);
        chr.getScriptManager().setQRValue(ChallengerPass.EXP_RECORD, "purchased", "1");
        chr.getScriptManager().setQRValue(ChallengerPass.PREMIUM_RECORD, "purchased", "1");

        ChallengerPass.prepare(chr);

        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.EXP_RECORD, "purchased"));
        assertEquals("0", chr.getScriptManager().getQRValue(ChallengerPass.PREMIUM_RECORD, "purchased"));
    }

    @Test
    public void buyWithCashAndBuyPointsRefundNxOnStoreRefusalOrSqlException() {
        installRun(202L, Set.of(BERA), Map.of(
                "challenger.world_scope", "ANY",
                "challenger.exp_pass_price", "5000",
                "challenger.buy_points_price", "1000"), Map.of());
        Char chr = player(93, 702, BERA, WorldType.Normal, 270, new ArrayList<>());
        ChallengerPass.prepare(chr);
        chr.getAccount().setNxPrepaid(2000);
        chr.getAccount().setNxCredit(4000);

        store.refuseActivate = true;
        ChallengerPass.buyWithCash(chr, false);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertFalse(store.load(202L, 702, BERA).orElseThrow().expActive());

        store.refuseActivate = false;
        store.throwOnActivate = true;
        assertEquals("Try again.", ChallengerPass.buyWithCash(chr, false));
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertFalse(store.load(202L, 702, BERA).orElseThrow().expActive());
        store.throwOnActivate = false;

        store.refuseBuyPoints = true;
        ChallengerPass.buyPoints(chr, 100);
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertEquals(0, store.load(202L, 702, BERA).orElseThrow().bp());

        store.refuseBuyPoints = false;
        store.throwOnBuyPoints = true;
        assertEquals("Try again.", ChallengerPass.buyPoints(chr, 100));
        assertEquals(2000, chr.getAccount().getNxPrepaid());
        assertEquals(4000, chr.getAccount().getNxCredit());
        assertEquals(0, store.load(202L, 702, BERA).orElseThrow().bp());
    }

    /** In-memory test double for ChallengerPassStore avoiding live MySQL in unit tests. */
    private static final class InMemoryPassStore extends ChallengerPassStore {
        private final Map<String, State> rows = new HashMap<>();
        int updateCalls;
        int ensureCalls;
        int loadCalls;
        int claimSlotCalls;
        int claimAllCalls;
        boolean refuseActivate;
        boolean throwOnActivate;
        boolean refuseBuyPoints;
        boolean throwOnBuyPoints;

        InMemoryPassStore() {
            super(() -> {
                throw new UnsupportedOperationException("No SQL connection in unit test");
            });
        }

        void resetCounts() {
            updateCalls = 0;
            ensureCalls = 0;
            loadCalls = 0;
            claimSlotCalls = 0;
            claimAllCalls = 0;
        }

        private static String key(long runId, int accountId, int worldId) {
            return runId + ":" + accountId + ":" + worldId;
        }

        @Override
        public Optional<State> load(long runId, int accountId, int worldId) {
            loadCalls++;
            return Optional.ofNullable(rows.get(key(runId, accountId, worldId)));
        }

        @Override
        public synchronized State ensure(long runId, int accountId, int worldId, long nowMs) {
            ensureCalls++;
            return rows.computeIfAbsent(key(runId, accountId, worldId),
                    k -> State.empty(runId, accountId, worldId, nowMs));
        }

        @Override
        public synchronized State update(long runId, int accountId, int worldId, UnaryOperator<State> mutator,
                                         long nowMs) {
            updateCalls++;
            State current = ensure(runId, accountId, worldId, nowMs);
            State next = mutator.apply(current).withUpdatedAtMs(nowMs);
            rows.put(key(runId, accountId, worldId), next);
            return next;
        }

        @Override
        public synchronized ClaimResult claimSlot(long runId, int accountId, int worldId, PassTrack track, int level,
                                                  long nowMs) {
            claimSlotCalls++;
            State current = ensure(runId, accountId, worldId, nowMs);
            if (level < MIN_LEVEL || level > MAX_LEVEL || !current.isTrackActive(track)
                    || current.lv() < level || current.isClaimed(track, level)) {
                return new ClaimResult(false, current);
            }
            State next = current.withClaimed(track, level).withUpdatedAtMs(nowMs);
            rows.put(key(runId, accountId, worldId), next);
            return new ClaimResult(true, next);
        }

        @Override
        public synchronized ClaimAllResult claimAll(long runId, int accountId, int worldId, PassTrack track,
                                                    long nowMs) {
            claimAllCalls++;
            State current = ensure(runId, accountId, worldId, nowMs);
            if (!current.isTrackActive(track) || current.lv() < MIN_LEVEL) {
                return new ClaimAllResult(List.of(), current);
            }
            List<Integer> claimed = new ArrayList<>();
            State next = current;
            int max = Math.min(current.lv(), MAX_LEVEL);
            for (int lv = MIN_LEVEL; lv <= max; lv++) {
                if (!next.isClaimed(track, lv)) {
                    next = next.withClaimed(track, lv);
                    claimed.add(lv);
                }
            }
            if (claimed.isEmpty()) {
                return new ClaimAllResult(List.of(), current);
            }
            next = next.withUpdatedAtMs(nowMs);
            rows.put(key(runId, accountId, worldId), next);
            return new ClaimAllResult(claimed, next);
        }

        @Override
        public synchronized PurchaseResult markPurchased(long runId, int accountId, int worldId, PassTrack track,
                                                       boolean alsoActivate, long nowMs) {
            State current = ensure(runId, accountId, worldId, nowMs);
            if (track == PassTrack.EXP) {
                if (current.expPurchased() || current.expActive()) {
                    return new PurchaseResult(false, current);
                }
                State next = current.toBuilder().expPurchased(true).expActive(alsoActivate)
                        .updatedAtMs(nowMs).build();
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
                                                       long nowMs) throws SQLException {
            if (throwOnActivate) {
                throw new SQLException("Simulated activateTrack failure");
            }
            State current = ensure(runId, accountId, worldId, nowMs);
            if (refuseActivate) {
                return new ActivateResult(false, current);
            }
            if (track == PassTrack.EXP && !current.expActive()) {
                State next = current.toBuilder().expPurchased(true).expActive(true).updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new ActivateResult(true, next);
            }
            if (track == PassTrack.PREMIUM && current.expActive() && !current.premiumActive()) {
                State next = current.toBuilder().premiumPurchased(true).premiumActive(true)
                        .updatedAtMs(nowMs).build();
                rows.put(key(runId, accountId, worldId), next);
                return new ActivateResult(true, next);
            }
            return new ActivateResult(false, current);
        }

        @Override
        public synchronized BuyPointsResult buyPoints(long runId, int accountId, int worldId, int points,
                                                      int weeklyCap, ToIntFunction<State> maxAllowanceFn, long nowMs)
                throws SQLException {
            if (throwOnBuyPoints) {
                throw new SQLException("Simulated buyPoints failure");
            }
            State current = ensure(runId, accountId, worldId, nowMs);
            if (refuseBuyPoints) {
                return new BuyPointsResult(false, current);
            }
            int maxAllowance = maxAllowanceFn.applyAsInt(current);
            if (points <= 0 || current.lv() >= MAX_LEVEL || weeklyCap < 0 || maxAllowance < 0
                    || (long) current.bp() + points > weeklyCap || points > maxAllowance) {
                return new BuyPointsResult(false, current);
            }
            int lv = current.lv();
            int exp = current.exp() + points;
            while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
                exp -= EXP_PER_LEVEL;
                lv++;
            }
            if (lv >= MAX_LEVEL) {
                lv = MAX_LEVEL;
                exp = 0;
            }
            State next = current.toBuilder().lv(lv).exp(exp).bp(current.bp() + points)
                    .totalBought(current.totalBought() + points).updatedAtMs(nowMs).build();
            rows.put(key(runId, accountId, worldId), next);
            return new BuyPointsResult(true, next);
        }
    }
}
