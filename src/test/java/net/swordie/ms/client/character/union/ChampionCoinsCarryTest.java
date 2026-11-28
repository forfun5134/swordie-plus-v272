package net.swordie.ms.client.character.union;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Champion Coins as on GMS v272: coins left at the month's end are kept until the 7th of the next month (gone at
 * midnight on the 8th), a spend takes them first, and the client shows them from quest-ex 505005
 * carryPoint / carryExpire.
 */
public class ChampionCoinsCarryTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int ACC = 7;
    private static final ChampionRaid.Coins NOVEMBER = new ChampionRaid.Coins("2026-11", 900, 500, "2026-11", 0);

    @After
    public void realClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static LocalDate day(String d) {
        return LocalDate.parse(d);
    }

    @Test
    public void lastMonthsCoinsCarryOverUntilTheSeventh() {
        for (String d : new String[]{"2026-12-01", "2026-12-07"}) {
            ChampionRaid.Coins c = ChampionRaid.Coins.on(NOVEMBER, day(d));
            assertEquals(d, "2026-12", c.month());
            assertEquals(d, 0, c.best());
            assertEquals(d, 0, c.coins());
            assertEquals(d, 500, c.carry());
            assertEquals(d, 500, c.usable());
        }
    }

    @Test
    public void carriedCoinsAreGoneOnTheEighth() {
        assertEquals(0, ChampionRaid.Coins.on(NOVEMBER, day("2026-12-08")).carry());
        ChampionRaid.Coins december = new ChampionRaid.Coins("2026-12", 100, 100, "2026-12", 500);
        assertEquals(500, ChampionRaid.Coins.on(december, day("2026-12-07")).carry());
        ChampionRaid.Coins eighth = ChampionRaid.Coins.on(december, day("2026-12-08"));
        assertEquals(0, eighth.carry());
        assertEquals(100, eighth.usable());
    }

    @Test
    public void onlyLastMonthCarriesOver() {
        assertEquals(0, ChampionRaid.Coins.on(NOVEMBER, day("2027-01-03")).usable());
        ChampionRaid.Coins december = new ChampionRaid.Coins("2026-12", 50, 300, "2026-12", 500);
        ChampionRaid.Coins january = ChampionRaid.Coins.on(december, day("2027-01-02"));
        assertEquals("2027-01", january.month());
        assertEquals(300, january.carry());
        assertEquals("27/01/08/00/00", january.carryExpire());
    }

    @Test
    public void aNewScoreKeepsTheCarry() {
        ChampionRaid.Coins c = ChampionRaid.Coins.on(NOVEMBER, day("2026-12-02")).withScore(1200);
        assertEquals(1200, c.best());
        assertEquals(1200, c.coins());
        assertEquals(500, c.carry());
        assertEquals(1700, c.usable());
        assertEquals(1700, c.withScore(1000).usable());
    }

    @Test
    public void renownSpendsCarriedCoinsFirst() {
        ChampionRaid.Coins c = new ChampionRaid.Coins("2026-12", 100, 100, "2026-12", 500);
        ChampionRaid.Coins some = c.spend(300);
        assertEquals(200, some.carry());
        assertEquals(100, some.coins());
        ChampionRaid.Coins more = c.spend(550);
        assertEquals(0, more.carry());
        assertEquals(50, more.coins());
        assertNull(c.spend(601));
        assertNull(c.spend(0));
    }

    @Test
    public void theClientRecordHasTheCarryOnlyWhileThereIsOne() {
        Quest q = new Quest(ChampionRaid.COIN_QUEST, QuestStatus.Started);
        new ChampionRaid.Coins("2026-12", 100, 100, "2026-12", 500).writeTo(q);
        assertEquals("100", q.getProperty("point"));
        assertEquals("500", q.getProperty("carryPoint"));
        assertEquals("26/12/08/00/00", q.getProperty("carryExpire"));
        new ChampionRaid.Coins("2026-12", 100, 100, "2026-12", 0).writeTo(q);
        assertEquals("100", q.getProperty("point"));
        assertFalse(q.hasProperty("carryPoint"));
        assertFalse(q.hasProperty("carryExpire"));
    }

    private static Account account() {
        Account acc = mock(Account.class);
        when(acc.getId()).thenReturn(ACC);
        return acc;
    }

    private static Char champion(Quest q) {
        Account acc = account();
        QuestManager qm = mock(QuestManager.class);
        when(qm.getOrCreateQuestById(ChampionRaid.COIN_QUEST)).thenReturn(q);
        Char chr = mock(Char.class);
        when(chr.getAccount()).thenReturn(acc);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }

    private static void now(String instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    /** One champion_raid row as the query reads it: month, best, coins, carry_coins, carry_month. */
    private static List<Object> row(String month, int best, int coins, int carry, String carryMonth) {
        return Arrays.asList(month, best, coins, carry, carryMonth);
    }

    @Test
    public void theAccountsRowCarriesLastMonthsCoins() {
        now("2026-12-03T12:00:00Z");
        db.answer("FROM champion_raid", row("2026-11", 900, 500, 0, null));
        Account acc = account();
        assertEquals(500, ChampionRaid.getCoins(acc));
        now("2026-12-08T00:00:00Z");
        assertEquals(0, ChampionRaid.getCoins(acc));
    }

    @Test
    public void spendingSavesTheCarryOnTheAccountsOwnRowAndSendsTheRecord() {
        now("2026-12-05T12:00:00Z");
        db.answer("FROM champion_raid", row("2026-12", 100, 100, 500, "2026-12"));
        Quest q = new Quest(ChampionRaid.COIN_QUEST, QuestStatus.Started);
        Char chr = champion(q);

        assertTrue(ChampionRaid.spendCoins(chr, 300));

        assertEquals(db.events.toString(), List.of(Arrays.asList(ACC, "2026-12", 100, 100, 200, "2026-12")), db.saved);
        assertEquals("200", q.getProperty("carryPoint"));
        assertFalse(ChampionRaid.spendCoins(chr, 601));
    }

    @Test
    public void aSpentCarryLeavesNoCarryMonth() {
        now("2026-12-05T12:00:00Z");
        db.answer("FROM champion_raid", row("2026-12", 100, 100, 500, "2026-12"));
        Char chr = champion(new Quest(ChampionRaid.COIN_QUEST, QuestStatus.Started));

        assertTrue(ChampionRaid.spendCoins(chr, 550));

        assertEquals(db.events.toString(), List.of(Arrays.asList(ACC, "2026-12", 100, 50, 0, null)), db.saved);
    }

    /** Hamselot explains the carry, but promises no way to spend it: Champion's Renown isn't built. */
    @Test
    public void hamselotPromisesNoSpendThereIsNoWayToMake() throws IOException {
        String npc = Files.readString(Path.of("scripts/npc/npc_3006971.py"));
        assertTrue(npc.contains("7th of the next month"));
        assertFalse(npc.contains("Renown"));
        assertFalse(npc.contains("be spent"));
    }
}
