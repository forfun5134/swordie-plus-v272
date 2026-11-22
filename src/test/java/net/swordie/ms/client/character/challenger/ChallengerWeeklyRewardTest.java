package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import net.swordie.ms.loaders.QuestData;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * A week's 1,500 Challenger Coins are paid once per account, whichever path pays them: the mission payout at 5,000
 * near-level kills and the window's Complete button share one ledger key (CW-01).
 */
public class ChallengerWeeklyRewardTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;

    private final Map<String, Integer> records = new HashMap<>();
    private AccountLedger old;
    private MockedStatic<ChallengerSeason> season;

    @Before
    public void setUp() {
        old = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                records.put(accId + ":" + key, amount);
                return true;
            }
        });
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 12, 0);
        season = Mockito.mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(10),
                now.plusDays(10), now.minusDays(10), now.plusDays(10), 5, 64));
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        season.close();
        ChallengerMissions.useLedger(old);
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(1, ACCOUNT, "Challenger", 260);
        chr.setAccount(new Account(ACCOUNT, WorldId.Challenger.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(ChallengerMissions.CHALLENGER_POINT_RECORD,
                new Quest(ChallengerMissions.CHALLENGER_POINT_RECORD, QuestStatus.Started));
        chr.getQuestManager().getQuests().put(ChallengerWorld.WEEKLY_HUNT_RECORD,
                new Quest(ChallengerWorld.WEEKLY_HUNT_RECORD, QuestStatus.Started));
        ChallengerWorld.syncWeekly(chr); // starts the week, so completeWeekly does not reset the mission records
        chr.getQuestManager().getQuestById(ChallengerWorld.WEEKLY_HUNT_RECORD)
                .setProperty("m0", ChallengerWorld.HUNT_GOAL);
        return chr;
    }

    private int balance(int season) {
        return records.getOrDefault(ACCOUNT + ":s" + season + ":coins", 0);
    }

    @Test
    public void theWindowPaysTheWeeksRewardOnce() {
        Char chr = player();
        assertEquals("the hunt mission is done", "5000",
                chr.getScriptManager().getQRValue(ChallengerWorld.WEEKLY_HUNT_RECORD, "m0"));
        assertTrue("the season is running", ChallengerSeason.current().isRunning(ChallengerSeason.nowUtc()));
        ChallengerWorld.completeWeekly(chr);
        assertEquals(1500, balance(SEASON));
        ChallengerWorld.completeWeekly(chr);
        assertEquals(1500, balance(SEASON));
    }

    @Test
    public void theWindowDoesNotPayWhatTheMissionAlreadyPaid() {
        Char chr = player();
        assertTrue(ChallengerMissions.claimWeekly(chr, ChallengerSeason.current()));
        ChallengerWorld.completeWeekly(chr);
        assertEquals("the hunt's 1,500 is already the week's one reward", 0, balance(SEASON));
    }
}
