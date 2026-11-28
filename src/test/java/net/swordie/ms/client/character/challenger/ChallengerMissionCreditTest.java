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
import net.swordie.ms.loaders.QuestData;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * A mission is paid in one piece: the account's mission key, its season points and its coins. A coin write that fails
 * must leave the mission unpaid, or the key would mark it done forever with the coins missing.
 */
public class ChallengerMissionCreditTest {

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;
    /** ability_unique: 100 Challenger Coins, no season points */
    private static final int MISSION_QUEST = 506014;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final Map<String, Integer> records = new HashMap<>();
    private AccountLedger old;
    private MockedStatic<ChallengerSeason> season;
    private boolean failCoins;

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @Before
    public void setUp() {
        old = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                if (failCoins && key.endsWith(":coins")) {
                    return false;
                }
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
        questData.close();
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(1, ACCOUNT, "Credit", 260);
        chr.setAccount(new Account(ACCOUNT, WorldId.Challenger.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(ChallengerMissions.CHALLENGER_POINT_RECORD,
                new Quest(ChallengerMissions.CHALLENGER_POINT_RECORD, QuestStatus.Started));
        return chr;
    }

    private static ChallengerMissions.Mission mission() {
        return ChallengerMissions.missions().stream().filter(m -> m.quest() == MISSION_QUEST)
                .findFirst().orElseThrow(() -> new AssertionError("no mission " + MISSION_QUEST));
    }

    private int missionKey() {
        return records.getOrDefault(ACCOUNT + ":s" + SEASON + ":m:" + MISSION_QUEST, AccountLedger.NONE);
    }

    private int coins() {
        return records.getOrDefault(ACCOUNT + ":s" + SEASON + ":coins", 0);
    }

    @Test
    public void aMissionPaysItsCoinsAndMarksTheAccountInOneGo() {
        Char chr = player();

        ChallengerMissions.complete(chr, ChallengerSeason.current(), mission());

        assertTrue("the account is marked", missionKey() != AccountLedger.NONE);
        assertEquals("the mission's coins were paid", 100, coins());
    }

    @Test
    public void coinsThatCannotBeSavedLeaveTheMissionUnpaid() {
        Char chr = player();
        failCoins = true;

        ChallengerMissions.complete(chr, ChallengerSeason.current(), mission());

        assertEquals("no coin balance was written", 0, coins());
        assertEquals("the mission key was given back, so a later check pays the whole mission",
                AccountLedger.NONE, missionKey());
        assertFalse("the mission is not shown done", missionKey() != AccountLedger.NONE);
    }
}
