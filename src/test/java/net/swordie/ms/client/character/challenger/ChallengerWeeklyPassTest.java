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
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * The Weekly Progression Pass: 10,000 Maple Points, one a week, and it pays the same week's 1,500 Challenger Coins
 * the mission or the window's Complete button pays (CSS 2026-11-22, Cassandra).
 */
public class ChallengerWeeklyPassTest {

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

    private static Char player(int cash) {
        Char chr = MockUtil.createPlayer(1, ACCOUNT, "Challenger", 260);
        Account account = new Account(ACCOUNT, WorldId.Challenger.getVal());
        account.setNxPrepaid(cash);
        chr.setAccount(account);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(ChallengerMissions.CHALLENGER_POINT_RECORD,
                new Quest(ChallengerMissions.CHALLENGER_POINT_RECORD, QuestStatus.Started));
        return chr;
    }

    private int balance() {
        return records.getOrDefault(ACCOUNT + ":s" + SEASON + ":coins", 0);
    }

    @Test
    public void thePassCostsTenThousandCashAndPaysTheWeeklyReward() {
        Char chr = player(25_000);

        assertEquals("Weekly Progression Pass used: the weekly mission is complete. You received 1,500 Challe"
                + "nger Coins.", ChallengerMissions.buyWeeklyPass(chr));
        assertEquals("10,000 Cash were charged", 15_000, chr.getAccount().getNxPrepaid());
        assertEquals(1_500, balance());
        assertEquals("the pass was used", "0",
                chr.getScriptManager().getQRValue(ChallengerMissions.CHALLENGER_POINT_RECORD, "passCnt"));
    }

    @Test
    public void withoutEnoughCashNothingIsCharged() {
        Char chr = player(9_999);

        assertEquals("The Weekly Progression Pass costs 10,000 Cash. You have 9,999.",
                ChallengerMissions.buyWeeklyPass(chr));
        assertEquals(9_999, chr.getAccount().getNxPrepaid());
        assertEquals(0, balance());
    }

    @Test
    public void onePassAWeekAndOneWeeklyReward() {
        Char chr = player(100_000);

        assertTrue(ChallengerMissions.buyWeeklyPass(chr).startsWith("Weekly Progression Pass used"));
        assertTrue(ChallengerMissions.buyWeeklyPass(chr).startsWith("You can buy one Weekly Progression Pass"));
        assertEquals("the weekly reward is paid once", 1_500, balance());
        assertEquals("only one pass was charged", 90_000, chr.getAccount().getNxPrepaid());
    }

    @Test
    public void aFreshWeekOffersOnePass() {
        Char chr = player(25_000);

        ChallengerMissions.syncShopPoints(chr);

        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerMissions.CHALLENGER_POINT_RECORD,
                "passCnt"));
    }

    @Test
    public void thePassCounterIsAccountWide() {
        Char buyer = player(25_000);
        Char sibling = player(25_000);

        assertTrue(ChallengerMissions.buyWeeklyPass(buyer).startsWith("Weekly Progression Pass used"));
        ChallengerMissions.syncShopPoints(sibling);

        assertEquals("the same account already used this week's pass", "0",
                sibling.getScriptManager().getQRValue(ChallengerMissions.CHALLENGER_POINT_RECORD, "passCnt"));
        assertTrue("the sibling cannot buy a second one",
                ChallengerMissions.buyWeeklyPass(sibling).startsWith("You can buy one Weekly Progression Pass"));
    }
}
