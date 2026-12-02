package net.swordie.ms.client.character.union;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.client.character.quest.reward.QuestRecordReward;
import net.swordie.ms.client.character.quest.reward.QuestReward;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Champion Trial kill credit, as GMS v272 gives it: going in through the Champion button starts the trial's hidden
 * run quest (102242 for Hard Lotus), the kill of its Quest.wz monster counts for it (Lotus phase 3 is 8881152 on the
 * Hard Lotus maps, not the older Lotus 8950102 the server waited for), and its completion sets 102198 clear to the
 * trial's number, which the hand-in asks for.
 */
public class ChampionTrialKillTest {

    private static final AtomicInteger ACCOUNTS = new AtomicInteger(960_001);
    private static final int CHAMPION_ID = 102;
    private static final int LOTUS = 13;
    private static final int HARD = 2;
    private static final int LOTUS_HARD_PHASE_ONE = BossConstants.LOTUS_V265_FIELD_BASE[1] + 100;
    private static final int LOTUS_HARD_WAITING_ROOM = 350069700;
    private static final int[] RUN_QUEST_MOBS = {8881152, 8880410, 8880518, 8880614, 8880808};

    private MockedStatic<DatabaseManager> db;
    private Char chr;
    private QuestManager qm;
    private ScriptManagerImpl sm;
    private Instance inst;
    private Field field;

    @Before
    public void setup() {
        db = mockStatic(DatabaseManager.class);
        db.when(() -> DatabaseManager.queryRows(anyString(), any()))
                .thenReturn(List.of(Map.of("s", 0, "c", CHAMPION_ID, "r", 0, "t", 1_700_000_000_000L)));
        Account acc = mock(Account.class);
        when(acc.getId()).thenReturn(ACCOUNTS.getAndIncrement());
        chr = mock(Char.class);
        qm = mock(QuestManager.class);
        sm = mock(ScriptManagerImpl.class);
        inst = mock(Instance.class);
        field = mock(Field.class);
        when(chr.getAccount()).thenReturn(acc);
        when(chr.getId()).thenReturn(CHAMPION_ID);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.getInstance()).thenReturn(inst);
        when(chr.getChampionTrialSession()).thenReturn(new ChampionTrials.Session());
        when(inst.getProperties()).thenReturn(new ConcurrentHashMap<>());
        when(inst.getChars()).thenReturn(List.of(chr));
        when(field.getId()).thenReturn(LOTUS_HARD_PHASE_ONE);
        when(qm.hasQuestInProgress(ChampionModule.TRIAL_QUESTS[0])).thenReturn(true);
        when(sm.getQRValue(ChampionModule.TRIAL_RECORD, "clear")).thenReturn("0");
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void theChampionButtonStartsTheRunQuestAndItsClock() {
        Quest run = mock(Quest.class);
        try (MockedStatic<QuestData> qd = mockStatic(QuestData.class);
             MockedStatic<EventManager> em = mockStatic(EventManager.class)) {
            qd.when(() -> QuestData.createQuestFromId(ChampionTrials.RUN_QUESTS[0])).thenReturn(run);
            ChampionTrials.onBossUiEnter(chr, LOTUS, ChampionTrials.CHAMPION_DIFFICULTY);
            ChampionTrials.onFieldEnter(chr, field);
            verify(qm).addQuest(run);

            ArgumentCaptor<Runnable> clock = ArgumentCaptor.forClass(Runnable.class);
            em.verify(() -> EventManager.addEvent(clock.capture(), eq(ChampionTrials.timeLimitMs(0)),
                    eq(TimeUnit.MILLISECONDS)));
            when(qm.hasQuestInProgress(ChampionTrials.RUN_QUESTS[0])).thenReturn(true);
            assertTrue(ChampionTrials.inChampionMode(chr, 0));
            clock.getValue().run();
            verify(qm).removeQuest(ChampionTrials.RUN_QUESTS[0]);
        }
    }

    @Test
    public void theRunStartsInTheWaitingRoomAndGoesOnIntoTheFight() {
        Quest run = mock(Quest.class);
        Field waitingRoom = mock(Field.class);
        when(waitingRoom.getId()).thenReturn(LOTUS_HARD_WAITING_ROOM);
        try (MockedStatic<QuestData> qd = mockStatic(QuestData.class);
             MockedStatic<EventManager> em = mockStatic(EventManager.class)) {
            qd.when(() -> QuestData.createQuestFromId(ChampionTrials.RUN_QUESTS[0])).thenReturn(run);
            ChampionTrials.onBossUiEnter(chr, LOTUS, ChampionTrials.CHAMPION_DIFFICULTY);
            ChampionTrials.onFieldEnter(chr, waitingRoom);
            verify(qm).addQuest(run);
            when(qm.hasQuestInProgress(ChampionTrials.RUN_QUESTS[0])).thenReturn(true);
            ChampionTrials.onFieldEnter(chr, field);
            verify(qm, never()).removeQuest(anyInt());
            qd.verify(() -> QuestData.createQuestFromId(anyInt()));
        }
    }

    @Test
    public void theTwentyMinutesRunFromTheFightNotTheWaitingRoom() {
        int hardFightClock = 1800;
        int championFightClock = 1200;
        Quest run = mock(Quest.class);
        Field waitingRoom = mock(Field.class);
        when(waitingRoom.getId()).thenReturn(LOTUS_HARD_WAITING_ROOM);
        try (MockedStatic<QuestData> qd = mockStatic(QuestData.class);
             MockedStatic<EventManager> em = mockStatic(EventManager.class)) {
            qd.when(() -> QuestData.createQuestFromId(ChampionTrials.RUN_QUESTS[0])).thenReturn(run);
            ChampionTrials.onBossUiEnter(chr, LOTUS, ChampionTrials.CHAMPION_DIFFICULTY);
            ChampionTrials.onFieldEnter(chr, waitingRoom);
            when(qm.hasQuestInProgress(ChampionTrials.RUN_QUESTS[0])).thenReturn(true);

            assertEquals(championFightClock, ChampionTrials.fightClock(chr, LOTUS_HARD_WAITING_ROOM, hardFightClock));
            ArgumentCaptor<Runnable> clocks = ArgumentCaptor.forClass(Runnable.class);
            em.verify(() -> EventManager.addEvent(clocks.capture(), eq(ChampionTrials.timeLimitMs(0)),
                    eq(TimeUnit.MILLISECONDS)), times(2));
            clocks.getAllValues().get(0).run();
            verify(qm, never()).removeQuest(anyInt());
            clocks.getAllValues().get(1).run();
            verify(qm).removeQuest(ChampionTrials.RUN_QUESTS[0]);
        }
    }

    @Test
    public void theHardButtonKeepsTheHardFightClock() {
        assertEquals(1800, ChampionTrials.fightClock(chr, LOTUS_HARD_WAITING_ROOM, 1800));
    }

    @Test
    public void theHardButtonIsNoChampionMode() {
        try (MockedStatic<QuestData> qd = mockStatic(QuestData.class)) {
            when(qm.hasQuestInProgress(ChampionTrials.RUN_QUESTS[0])).thenReturn(true);
            ChampionTrials.onBossUiEnter(chr, LOTUS, HARD);
            ChampionTrials.onFieldEnter(chr, field);
            qd.verify(() -> QuestData.createQuestFromId(anyInt()), never());
            verify(qm).removeQuest(ChampionTrials.RUN_QUESTS[0]);
        }
    }

    @Test
    public void aPartyGetsNoChampionMode() {
        when(inst.getChars()).thenReturn(List.of(chr, mock(Char.class)));
        try (MockedStatic<QuestData> qd = mockStatic(QuestData.class)) {
            ChampionTrials.onBossUiEnter(chr, LOTUS, ChampionTrials.CHAMPION_DIFFICULTY);
            ChampionTrials.onFieldEnter(chr, field);
            qd.verify(() -> QuestData.createQuestFromId(anyInt()), never());
        }
    }

    @Test
    public void eachTrialIsClearedByItsOwnNumber() {
        for (int trial = 0; trial < ChampionTrials.RUN_QUESTS.length; trial++) {
            assertEquals(String.valueOf(trial + 1), ChampionTrials.clearValue(trial));
        }
        when(sm.getQRValue(ChampionModule.TRIAL_RECORD, "clear")).thenReturn(ChampionTrials.clearValue(0));
        assertEquals(ChampionTrials.CHAMPION_DIFFICULTY,
                ChampionTrials.entryDifficulty(chr, LOTUS, ChampionTrials.CHAMPION_DIFFICULTY));
    }

    @Test
    public void theRunQuestsCountTheBossKillAndSetTheClear() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "quests.dat")));
        assertEquals(BossConstants.LOTUS_V265_MOB_BASE[1] + 2, RUN_QUEST_MOBS[0]);
        for (int trial = 0; trial < ChampionTrials.RUN_QUESTS.length; trial++) {
            int id = ChampionTrials.RUN_QUESTS[trial];
            QuestInfo qi = QuestData.getQuestInfoById(id);
            Assume.assumeTrue("the game data has no quest " + id, qi != null);
            assertTrue(id + " starts with no quest alert, as GMS", qi.isHiddenInQuestLog());
            boolean setsClear = false;
            for (QuestReward reward : qi.getQuestRewards()) {
                if (reward instanceof QuestRecordReward rr && rr.getStatus() == 1
                        && rr.getQuestID() == ChampionModule.TRIAL_RECORD && "clear".equals(rr.getKey())) {
                    assertEquals(ChampionTrials.clearValue(trial), rr.getValue());
                    setsClear = true;
                }
            }
            assertTrue(id + " sets 102198 clear", setsClear);

            Quest run = QuestData.createQuestFromId(id);
            QuestProgressMobRequirement kill = (QuestProgressMobRequirement) run.getProgressRequirements().stream()
                    .filter(r -> r instanceof QuestProgressMobRequirement).findFirst().orElseThrow();
            assertEquals(RUN_QUEST_MOBS[trial], kill.getMobID());
            assertEquals(1, (int) kill.getRequiredCount());
            assertTrue(MobData.getMobInfoById(RUN_QUEST_MOBS[trial]).getQuests().contains(id));
            run.handleMobKill(RUN_QUEST_MOBS[trial]);
            assertEquals(1, (int) kill.getCurrentCount());
        }
    }
}
