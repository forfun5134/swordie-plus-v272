package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The account's Challenger Coins are one ledger row shared by its characters. A write that fails, or a read that
 * cannot be answered, must leave the ledger as it was instead of replacing it with a guessed value (EVT-07, CW-03,
 * CW-05, CW-07), and a shop spend that cannot be saved must be refused (CW-03).
 */
public class ChallengerCoinsTest {

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;
    private static final int COINS = ChallengerMissions.CHALLENGER_POINT_RECORD;

    private final Map<String, Integer> records = new HashMap<>();
    private boolean failWrites;
    private boolean failReads;
    private AccountLedger old;
    private MockedStatic<ChallengerSeason> season;

    @Before
    public void setUp() {
        old = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                if (failReads) {
                    return Integer.MAX_VALUE;
                }
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                if (failWrites) {
                    return false;
                }
                records.put(accId + ":" + key, amount);
                return true;
            }
        });
        LocalDateTime now = LocalDateTime.now();
        season = Mockito.mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(1),
                now.plusDays(1), now.minusDays(1), now.plusDays(1), 5, 64));
    }

    @After
    public void tearDown() {
        season.close();
        ChallengerMissions.useLedger(old);
    }

    private static String key(String name) {
        return ACCOUNT + ":" + name;
    }

    private static Char player(int id) {
        Char chr = MockUtil.createPlayer(id, ACCOUNT, "Alt" + id, 260);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(COINS, new Quest(COINS, QuestStatus.Started));
        return chr;
    }

    @Test
    public void aWriteThatFailsLeavesTheBalanceAndTheRecordAlone() {
        records.put(key("s" + SEASON + ":coins"), 500);
        Char chr = player(1);
        failWrites = true;
        assertFalse(ChallengerMissions.grantCoins(chr, 100));
        assertEquals(500, (int) records.get(key("s" + SEASON + ":coins")));
        assertNull("the character record was not touched", chr.getQuestManager().getQuestById(COINS)
                .getProperty("point"));
    }

    @Test
    public void anUnreadableBalanceIsNotOverwritten() {
        failReads = true;
        Char chr = player(1);
        assertFalse(ChallengerMissions.grantCoins(chr, 100));
        assertFalse(records.containsKey(key("s" + SEASON + ":coins")));
    }

    @Test
    public void aSpendThatCannotBeSavedIsRefused() {
        records.put(key("s" + SEASON + ":coins"), 500);
        Char chr = player(1);
        failWrites = true;
        assertEquals(-1, ChallengerMissions.spendCoin(chr, COINS, 100));
        assertEquals(500, (int) records.get(key("s" + SEASON + ":coins")));
    }

    @Test
    public void theBalanceIsTheAccountsNotTheCharacters() {
        records.put(key("s" + SEASON + ":coins"), 900);
        Char main = player(1);
        Char alt = player(2);
        assertEquals(900, ChallengerMissions.coinBalance(main, COINS));
        assertEquals(900, ChallengerMissions.coinBalance(alt, COINS));
        assertTrue(ChallengerMissions.grantCoins(main, 100));
        assertEquals("the alt sees the main's coins", 1000, ChallengerMissions.coinBalance(alt, COINS));
        assertEquals(1000, (int) records.get(key("s" + SEASON + ":coins")));
    }

    @Test
    public void theWeeksRewardIsPaidOncePerAccount() {
        Char main = player(1);
        Char alt = player(2);
        ChallengerSeason current = ChallengerSeason.current();
        assertTrue(ChallengerMissions.claimWeekly(main, current));
        assertFalse("the same account cannot claim the week twice", ChallengerMissions.claimWeekly(main, current));
        assertFalse("not even from another character", ChallengerMissions.claimWeekly(alt, current));
    }
}
