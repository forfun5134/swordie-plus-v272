package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.union.ChampionModule;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 272 0x142f37750 / 0x142f37690: BOSS_UI_OPEN sends state 13 (SID_BOSSENTER_FAILTYPE_CLEARCOUNTCHECK) for difficulties
 * whose boss cooldown is active so the client disables (grays out) their difficulty buttons while keeping Practice Mode
 * enabled, and returns to state 7 (ENTERABLE) after boss reset.
 */
public class BossUiClearStateTest {

    private static final int ZAKUM = 1;
    private static final int LOTUS = 13;
    private static final Map<Integer, Integer> ZAKUM_LEVELS = new TreeMap<>(Map.of(0, 50, 1, 90, 3, 90));
    private static final Map<Integer, Integer> LOTUS_LEVELS = new TreeMap<>(Map.of(1, 190, 2, 190, 4, 190));
    private static final int STATE_ENTERABLE = BossUiPacket.EntryState.ENTERABLE.getVal();
    private static final int STATE_LEVEL_TOO_LOW = BossUiPacket.EntryState.LEVEL_TOO_LOW.getVal();
    private static final int STATE_ALREADY_CLEARED = BossUiPacket.EntryState.ALREADY_CLEARED.getVal();

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final Instant START = ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, ResetClock.DEFAULT_ZONE).toInstant();

    @Before
    public void setup() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(START, ZoneOffset.UTC));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS, true));
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private record DecodedEntry(int state, boolean practice, int practiceState) {
    }

    private static Map<Integer, DecodedEntry> openAndDecode(Char chr, int boss, Map<Integer, Integer> levels) {
        OutPacket packet = BossUiPacket.open(boss, BossUiEntry.entries(chr, boss, levels));
        InPacket in = new InPacket(packet.getData());
        assertEquals(OutHeader.BOSS_UI_OPEN.getValue(), in.decodeShort());
        assertEquals(boss, in.decodeInt());
        assertEquals(0, in.decodeByte());
        int count = in.decodeInt();
        Map<Integer, DecodedEntry> res = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            int diff = in.decodeInt();
            int state = in.decodeInt();
            in.decodeInt();
            boolean practice = in.decodeByte() != 0;
            int practiceState = in.decodeInt();
            in.decodeInt();
            in.decodeByte();
            in.decodeInt();
            in.decodeInt();
            res.put(diff, new DecodedEntry(state, practice, practiceState));
        }
        return res;
    }

    private static Char player(WorldType type, int level) {
        Char chr = WorldTestUtil.player(type);
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAccount().setBossCooldowns(new HashSet<>());
        return chr;
    }

    @Test
    public void clearedZakumDisablesSharedDifficultiesAndReenablesOnDailyReset() {
        Char chr = player(WorldType.Normal, 200);

        Map<Integer, DecodedEntry> before = openAndDecode(chr, ZAKUM, ZAKUM_LEVELS);
        assertEquals(STATE_ENTERABLE, before.get(0).state());
        assertEquals(STATE_ENTERABLE, before.get(1).state());
        assertEquals(STATE_ENTERABLE, before.get(3).state());

        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.Zakum));

        Map<Integer, DecodedEntry> cleared = openAndDecode(chr, ZAKUM, ZAKUM_LEVELS);
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(0).state());
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(1).state());
        assertFalse(cleared.get(1).practice());
        assertEquals(0, cleared.get(1).practiceState());
        assertEquals(STATE_ENTERABLE, cleared.get(3).state());

        long nextDaily = CharacterBossClears.nextReset(BossCooldown.Zakum);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(nextDaily), ZoneOffset.UTC));

        Map<Integer, DecodedEntry> afterReset = openAndDecode(chr, ZAKUM, ZAKUM_LEVELS);
        assertEquals(STATE_ENTERABLE, afterReset.get(0).state());
        assertEquals(STATE_ENTERABLE, afterReset.get(1).state());
        assertEquals(STATE_ENTERABLE, afterReset.get(3).state());
    }

    @Test
    public void clearedLotusDisablesAllModesKeepsPracticeAndReenablesOnManualAndWeeklyReset() {
        Char chr = player(WorldType.Normal, 260);

        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.Lotus));

        Map<Integer, DecodedEntry> cleared = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        for (int diff : List.of(1, 2, 4)) {
            assertEquals("difficulty " + diff, STATE_ALREADY_CLEARED, cleared.get(diff).state());
            assertTrue("practice stays enabled for " + diff, cleared.get(diff).practice());
            assertEquals(STATE_ENTERABLE, cleared.get(diff).practiceState());
        }

        CharacterBossClears.resetAll(chr);
        Map<Integer, DecodedEntry> afterManual = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        for (int diff : List.of(1, 2, 4)) {
            assertEquals("difficulty " + diff, STATE_ENTERABLE, afterManual.get(diff).state());
        }

        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.LotusHard));
        long nextWeekly = CharacterBossClears.nextReset(BossCooldown.LotusHard);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(nextWeekly), ZoneOffset.UTC));

        Map<Integer, DecodedEntry> afterWeekly = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        for (int diff : List.of(1, 2, 4)) {
            assertEquals("difficulty " + diff, STATE_ENTERABLE, afterWeekly.get(diff).state());
        }
    }

    @Test
    public void heroicClearDisablesUntilResetAndReenablesAtResetBoundary() {
        Char chr = player(WorldType.Reboot, 260);
        long resetAt = CharacterBossClears.nextReset(BossCooldown.Lotus);
        db.answer("heroic_boss_clears", List.of(resetAt));

        Map<Integer, DecodedEntry> cleared = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(1).state());
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(2).state());
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(4).state());

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(resetAt), ZoneOffset.UTC));
        Map<Integer, DecodedEntry> afterReset = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ENTERABLE, afterReset.get(1).state());
        assertEquals(STATE_ENTERABLE, afterReset.get(2).state());
        assertEquals(STATE_ENTERABLE, afterReset.get(4).state());
    }

    @Test
    public void lowLevelStaysLevelTooLowAndDisabledCooldownFeatureStaysEnterable() {
        Char chr = player(WorldType.Normal, 180);
        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.Lotus));

        Map<Integer, DecodedEntry> lowLevel = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_LEVEL_TOO_LOW, lowLevel.get(1).state());
        assertFalse(lowLevel.get(1).practice());

        chr.getAvatarData().getCharacterStat().setLevel(260);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS, false));
        Map<Integer, DecodedEntry> featureOff = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ENTERABLE, featureOff.get(1).state());
    }

    @Test
    public void hookIgnoringBossCooldownKeepsButtonEnterable() {
        Char chr = player(WorldType.Normal, 260);
        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.Lotus));

        ServerHooks.Hooks hook = new ServerHooks.Hooks() {
            @Override
            public boolean ignoresBossCooldown(Char member, Char leader) {
                return member == chr;
            }
        };
        ServerHooks.register(hook);
        try {
            Map<Integer, DecodedEntry> res = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
            assertEquals(STATE_ENTERABLE, res.get(1).state());
        } finally {
            ServerHooks.unregister(hook);
        }
    }

    @Test
    public void alreadyClearedWireValueMatchesV272ClientAndClearBossCooldownReenables() {
        assertEquals(13, BossUiPacket.EntryState.ALREADY_CLEARED.getVal());
        Char chr = player(WorldType.Normal, 260);
        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.Lotus));
        assertEquals(STATE_ALREADY_CLEARED, openAndDecode(chr, LOTUS, LOTUS_LEVELS).get(2).state());

        chr.getAccount().clearBossCooldown(BossCooldown.LotusHard);
        assertEquals(STATE_ENTERABLE, openAndDecode(chr, LOTUS, LOTUS_LEVELS).get(2).state());
    }

    @Test
    public void championTrialButtonDisablesWhenBaseBossIsClearedAndReenablesOnReset() {
        Char chr = player(WorldType.Normal, 260);
        chr.getAccount().setId(970_101);
        db.answer("union_champions", List.of(0, chr.getId(), 0, 1_700_000_000_000L));
        Quest trial = new Quest(ChampionModule.TRIAL_QUESTS[0], QuestStatus.Started);
        chr.getQuestManager().getQuests().put(ChampionModule.TRIAL_QUESTS[0], trial);

        Map<Integer, DecodedEntry> available = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ENTERABLE, available.get(ChampionTrials.CHAMPION_DIFFICULTY).state());

        assertTrue(CharacterBossClears.recordClear(chr, BossCooldown.LotusHard));
        Map<Integer, DecodedEntry> cleared = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ALREADY_CLEARED, cleared.get(ChampionTrials.CHAMPION_DIFFICULTY).state());
        assertTrue(cleared.get(ChampionTrials.CHAMPION_DIFFICULTY).practice());
        assertEquals(STATE_ENTERABLE, cleared.get(ChampionTrials.CHAMPION_DIFFICULTY).practiceState());

        CharacterBossClears.resetAll(chr);
        Map<Integer, DecodedEntry> afterReset = openAndDecode(chr, LOTUS, LOTUS_LEVELS);
        assertEquals(STATE_ENTERABLE, afterReset.get(ChampionTrials.CHAMPION_DIFFICULTY).state());
    }
}
