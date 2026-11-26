package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The Supply Report (window 1795): the 60-step ladder pays once per step, the stored 3x EXP coupons are claimed and
 * traded through the coupon dialog (npc 9063969), and the daily check-in fills the ladder. Also 1794's two passes,
 * which buy a missed check-in and a missed Training Report completion.
 */
public class UltimaReportTest {

    private static final int LADDER = UltimaReport.LADDER_RECORD;
    private static final int LADDER_2 = UltimaReport.LADDER_RECORD_2;
    private static final int VIEW_COUNT = UltimaReport.VIEW_COUNT_RECORD;
    private static final int COUPONS = UltimaReport.COUPON_RECORD;
    private static final int SUPPLY_PASS = UltimaReport.SUPPLY_PASS_RECORD;
    private static final int DEFENCE_PASS = UltimaReport.DEFENCE_PASS_RECORD;
    private static final int KILLS = UltimaTraining.KILL_RECORD;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @Before
    public void setUp() {
        // the 2026-11-23 check-in capture (21:46:16.958), inside the Event List 4/1 period
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-23T21:46:16Z"), ZoneOffset.UTC));
    }

    @After
    public void closeMocks() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        gifts.close();
        questData.close();
    }

    private static Char player() {
        return player(0);
    }

    private static Char player(int maplePoints) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.getAvatarData().getCharacterStat().setName("Ultima");
        chr.getAvatarData().getCharacterStat().setLevel(200);
        Account account = new Account(7, WorldId.Scania.getVal());
        account.setNxPrepaid(maplePoints);
        chr.setAccount(account);
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new java.util.HashSet<>());
        // the report shows for characters that finished the story quest
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        // the Training Report's week key and kill record, as a login gives them
        UltimaTraining.sync(chr);
        return chr;
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static String get(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private static boolean claimable(Char chr, int record, int step) {
        return "1".equals(get(chr, record, String.valueOf(step)));
    }

    private void verifyGifts(int times) {
        gifts.verify(() -> EventGifts.give(any(), anyInt(), anyInt(), anyString()), times(times));
    }

    @Test
    public void aClaimPaysOnceAndFlipsTheKeyToTwo() {
        Char chr = player();
        // capture 2026-11-22 21:48:51: the supply ladder reads 6xx528 "1=2;2=2;3=1" after step 2 was claimed
        set(chr, LADDER, "2", "1");

        UltimaReport.claimStep(chr, 2);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(2638457), eq(1), contains("step 2")));
        assertEquals("2", get(chr, LADDER, "2"));
    }

    @Test
    public void aSecondClickRefuses() {
        Char chr = player();
        set(chr, LADDER, "2", "1");

        UltimaReport.claimStep(chr, 2);
        UltimaReport.claimStep(chr, 2);

        verifyGifts(1);
        assertEquals("2", get(chr, LADDER, "2"));
    }

    @Test
    public void aStepWithoutTheClaimableKeyPaysNothing() {
        Char chr = player();
        // the window's getReward2 showBy only draws the button while 600528 2 == 1, so an unset key is not a claim
        UltimaReport.claimStep(chr, 2);

        verifyGifts(0);
        assertEquals("", get(chr, LADDER, "2"));
    }

    @Test
    public void claimAllPaysOnlyClaimableSteps() {
        Char chr = player();
        set(chr, LADDER, "1", "2");
        set(chr, LADDER, "2", "1");
        set(chr, LADDER, "3", "1");

        assertEquals(2, UltimaReport.claimAll(chr));

        verifyGifts(2);
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2638457), eq(1), contains("step 2")));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2637168), eq(10), contains("step 3")));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2437095), eq(1), anyString()), never());
        assertEquals("2", get(chr, LADDER, "1"));
        assertEquals("2", get(chr, LADDER, "2"));
        assertEquals("2", get(chr, LADDER, "3"));
    }

    @Test
    public void steps36To60AreOnTheSecondRecord() {
        Char chr = player();
        // getReward36..60's showBy reads 600529 (getReward1..35 reads 600528)
        set(chr, LADDER_2, "36", "1");

        UltimaReport.claimStep(chr, 36);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(2831743), eq(50), contains("step 36")));
        assertEquals("2", get(chr, LADDER_2, "36"));
        assertEquals("", get(chr, LADDER, "36"));
    }

    @Test
    public void theFifthClaimOpensTheFirstArchiveRow() {
        Char chr = player();
        for (int step = 1; step <= 5; step++) {
            set(chr, LADDER, String.valueOf(step), "1");
        }
        set(chr, VIEW_COUNT, "viewCnt", "0");

        for (int step = 1; step <= 5; step++) {
            UltimaReport.claimStep(chr, step);
        }

        // 600530 viewCnt counts the archive's viewed records (the window lights twelve dots at >= 1..12), so a supply
        // claim must not move it; the claim opens the archive's first row instead
        assertEquals("0", get(chr, VIEW_COUNT, "viewCnt"));
        assertEquals(1, UltimaArchive.rowState(chr, 1));
        assertEquals(0, UltimaArchive.rowState(chr, 2));
    }

    @Test
    public void aFailedGrantStillBurnsTheClaim() {
        Char chr = player();
        set(chr, LADDER, "2", "1");
        // the gift box failing must not leave the step claimable twice, so the key is written before the item is given
        gifts.when(() -> EventGifts.give(any(), anyInt(), anyInt(), anyString()))
                .thenThrow(new IllegalStateException("gift box"));

        try {
            UltimaReport.claimStep(chr, 2);
            org.junit.Assert.fail("the grant failed but the claim said it paid");
        } catch (IllegalStateException expected) {
            // the grant is what threw
        }

        assertEquals("2", get(chr, LADDER, "2"));
    }

    @Test
    public void theCouponClaimRefusesMoreThanTheStoredCount() {
        Char chr = player();
        set(chr, COUPONS, "coupon", "3");

        UltimaReport.claimCoupons(chr, 4);

        verifyGifts(0);
        assertEquals("3", get(chr, COUPONS, "coupon"));
    }

    @Test
    public void aCouponClaimTakesThemOffTheRecordAndGrantsThem() {
        Char chr = player();
        // capture 2026-11-22 21:47:57..21:48:03: coupon=9, then 8 after one claim
        set(chr, COUPONS, "coupon", "9");

        UltimaReport.claimCoupons(chr, 1);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(UltimaReport.EXP_COUPON_3X), eq(1), anyString()));
        assertEquals("8", get(chr, COUPONS, "coupon"));
    }

    @Test
    public void theTradeNeedsFifteenCoupons() {
        Char chr = player();
        set(chr, COUPONS, "coupon", "14");

        UltimaReport.tradeCoupons(chr);

        verifyGifts(0);
        assertEquals("14", get(chr, COUPONS, "coupon"));
    }

    @Test
    public void fifteenCouponsBuyOneFourTimesCoupon() {
        Char chr = player();
        set(chr, COUPONS, "coupon", "15");

        UltimaReport.tradeCoupons(chr);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(UltimaReport.EXP_COUPON_4X), eq(1), anyString()));
        assertEquals("0", get(chr, COUPONS, "coupon"));
    }

    @Test
    public void aClaimLeavesThreeStoredCouponsWithoutClampingToCouponMax() {
        Char chr = player();
        // capture 2026-11-23: coupon sits at 10 while couponMax is 9, so the claim only adds
        set(chr, COUPONS, "coupon", "10");
        set(chr, COUPONS, "couponMax", "9");
        set(chr, LADDER, "2", "1");

        UltimaReport.claimStep(chr, 2);

        assertEquals("13", get(chr, COUPONS, "coupon"));
        assertEquals("9", get(chr, COUPONS, "couponMax"));
    }

    @Test
    public void aFirstCheckInStartsAtDayOneUnlocksStepOneAndSetsCouponMaxThree() {
        Char chr = player();

        UltimaReport.checkIn(chr);

        assertEquals("1", get(chr, COUPONS, "day"));
        assertEquals("3", get(chr, COUPONS, "couponMax"));
        assertEquals("1", get(chr, LADDER, "1"));
        // the check-in writes no coupons itself; only a ladder claim does
        assertEquals(0, UltimaReport.coupons(chr));
    }

    @Test
    public void aSecondCheckInTheSameDayDoesNothing() {
        Char chr = player();
        UltimaReport.checkIn(chr);
        // step 1 claimed between the two opens: a second check-in would unlock step 2 and move the day
        set(chr, LADDER, "1", "2");

        UltimaReport.checkIn(chr);

        assertEquals("1", get(chr, COUPONS, "day"));
        assertEquals("3", get(chr, COUPONS, "couponMax"));
        assertFalse(claimable(chr, LADDER, 2));
    }

    @Test
    public void dayFiveStopsTheCheckIn() {
        Char chr = player();
        set(chr, COUPONS, "week", UltimaReport.weekKey());
        set(chr, COUPONS, "day", "5");
        set(chr, COUPONS, "couponMax", "15");
        // yesterday's marker, so only the five-day cap can refuse
        set(chr, COUPONS, "chk", "26/11/22");
        for (int step = 1; step <= 4; step++) {
            set(chr, LADDER, String.valueOf(step), "2");
        }
        set(chr, LADDER, "5", "1");

        UltimaReport.checkIn(chr);

        assertEquals("5", get(chr, COUPONS, "day"));
        assertEquals("15", get(chr, COUPONS, "couponMax"));
        assertTrue(claimable(chr, LADDER, 5));
        assertFalse(claimable(chr, LADDER, 6));
    }

    @Test
    public void theWeeklyResetZeroesTheDayAndCouponMaxButKeepsTheLadder() {
        Char chr = player();
        set(chr, COUPONS, "week", "26/11/11");
        set(chr, COUPONS, "day", "4");
        set(chr, COUPONS, "couponMax", "12");
        set(chr, LADDER, "1", "2");
        set(chr, LADDER, "2", "1");

        UltimaReport.resetWeek(chr);

        assertEquals("0", get(chr, COUPONS, "day"));
        assertEquals("0", get(chr, COUPONS, "couponMax"));
        assertEquals(UltimaReport.weekKey(), get(chr, COUPONS, "week"));
        assertEquals("2", get(chr, LADDER, "1"));
        assertEquals("1", get(chr, LADDER, "2"));
    }

    @Test
    public void aSupplyPassCostsExactly3000AndUnlocksOneStep() {
        Char chr = player(UltimaReport.PASS_COST);
        set(chr, SUPPLY_PASS, "aPass", "1");
        set(chr, COUPONS, "week", UltimaReport.weekKey());
        set(chr, COUPONS, "day", "2");
        set(chr, COUPONS, "couponMax", "6");
        set(chr, LADDER, "1", "2");
        set(chr, LADDER, "2", "2");

        assertNull(UltimaReport.useSupplyPass(chr));

        assertEquals(0, chr.getNX());
        assertEquals("0", get(chr, SUPPLY_PASS, "aPass"));
        assertEquals("3", get(chr, COUPONS, "day"));
        assertEquals("9", get(chr, COUPONS, "couponMax"));
        assertEquals("1", get(chr, LADDER, "3"));
    }

    @Test
    public void aSupplyPassStopsAtFifteenAndRefusesOnDayFive() {
        Char chr = player(2 * UltimaReport.PASS_COST);
        set(chr, SUPPLY_PASS, "aPass", "2");
        set(chr, COUPONS, "week", UltimaReport.weekKey());
        set(chr, COUPONS, "day", "4");
        set(chr, COUPONS, "couponMax", "15");

        assertNull(UltimaReport.useSupplyPass(chr));
        assertEquals("5", get(chr, COUPONS, "day"));
        assertEquals("15", get(chr, COUPONS, "couponMax"));
        assertEquals("1", get(chr, SUPPLY_PASS, "aPass"));

        // all five check-ins are in: there is no missed one to buy, and nothing is charged
        assertEquals(UltimaReport.PassRefusal.NO_MISSED_CHECK_IN, UltimaReport.useSupplyPass(chr));
        assertEquals(UltimaReport.PASS_COST, chr.getNX());
        assertEquals("1", get(chr, SUPPLY_PASS, "aPass"));
    }

    @Test
    public void aDefencePassAdds2000KillsAndStopsAtTheWeeklyCap() {
        Char chr = player(2 * UltimaReport.PASS_COST);
        set(chr, DEFENCE_PASS, "wPass", "2");
        set(chr, KILLS, "m0", "8000");

        assertNull(UltimaReport.useDefencePass(chr));
        assertEquals(10_000, UltimaTraining.kills(chr));

        // the week's 10,000 are done: no missed completion to buy, and nothing is charged
        assertEquals(UltimaReport.PassRefusal.NO_MISSED_COMPLETION, UltimaReport.useDefencePass(chr));
        assertEquals(10_000, UltimaTraining.kills(chr));
        assertEquals(UltimaReport.PASS_COST, chr.getNX());
        assertEquals("1", get(chr, DEFENCE_PASS, "wPass"));
    }

    @Test
    public void bothPassesRefuseWithNoBalanceOrNoPass() {
        Char chr = player(UltimaReport.PASS_COST - 1);
        set(chr, SUPPLY_PASS, "aPass", "1");

        assertEquals(UltimaReport.PassRefusal.NO_POINTS, UltimaReport.useSupplyPass(chr));
        assertEquals("1", get(chr, SUPPLY_PASS, "aPass"));
        assertEquals(UltimaReport.PASS_COST - 1, chr.getNX());
        assertEquals(0, UltimaReport.day(chr));

        Char poor = player(UltimaReport.PASS_COST - 1);
        set(poor, DEFENCE_PASS, "wPass", "1");

        assertEquals(UltimaReport.PassRefusal.NO_POINTS, UltimaReport.useDefencePass(poor));
        assertEquals("1", get(poor, DEFENCE_PASS, "wPass"));
        assertEquals(0, UltimaTraining.kills(poor));

        Char noSupplyPass = player(UltimaReport.PASS_COST);
        assertEquals(UltimaReport.PassRefusal.NO_SUPPLY_PASS, UltimaReport.useSupplyPass(noSupplyPass));
        assertEquals(UltimaReport.PASS_COST, noSupplyPass.getNX());

        Char noDefencePass = player(UltimaReport.PASS_COST);
        assertEquals(UltimaReport.PassRefusal.NO_DEFENCE_PASS, UltimaReport.useDefencePass(noDefencePass));
        assertEquals(UltimaReport.PASS_COST, noDefencePass.getNX());
    }

    /**
     * The five dots under "Claimable Supplies" read 600546, not 600527: the 2026-11-23 capture's check-in wrote
     * "600546 weeklyCount=4;lastReset=20261118;lastDate=20261123;day=4" in the same burst as the ladder step.
     */
    @Test
    public void aCheckInLightsTheFiveDotsRecord() {
        Char chr = player();

        UltimaReport.checkIn(chr);

        assertEquals("1", get(chr, UltimaReport.ATTEND_RECORD, "weeklyCount"));
        assertEquals("1", get(chr, UltimaReport.ATTEND_RECORD, "day"));
        assertEquals("20261118", get(chr, UltimaReport.ATTEND_RECORD, "lastReset"));
        assertEquals("20261123", get(chr, UltimaReport.ATTEND_RECORD, "lastDate"));
    }

    @Test
    public void aSupplyPassWithNoMissedCheckInLeftIsRefused() {
        Char chr = player(UltimaReport.PASS_COST);
        set(chr, SUPPLY_PASS, "aPass", "5");
        set(chr, COUPONS, "week", UltimaReport.weekKey());
        set(chr, COUPONS, "day", "5");

        assertEquals(UltimaReport.PassRefusal.NO_MISSED_CHECK_IN, UltimaReport.useSupplyPass(chr));
        assertEquals(UltimaReport.PASS_COST, chr.getNX());
        assertEquals("5", get(chr, SUPPLY_PASS, "aPass"));
        assertEquals("5", get(chr, COUPONS, "day"));
    }

    @Test
    public void aDefencePassAtTheWeeklyKillCapIsRefused() {
        Char chr = player(UltimaReport.PASS_COST);
        set(chr, DEFENCE_PASS, "wPass", "5");
        set(chr, KILLS, "m0", String.valueOf(UltimaTraining.KILLS_PER_WEEK));

        assertEquals(UltimaReport.PassRefusal.NO_MISSED_COMPLETION, UltimaReport.useDefencePass(chr));
        assertEquals(UltimaReport.PASS_COST, chr.getNX());
        assertEquals("5", get(chr, DEFENCE_PASS, "wPass"));
        assertEquals(UltimaTraining.KILLS_PER_WEEK, UltimaTraining.kills(chr));
    }

    @Test
    public void theStoryButtonRunsAlienesPrompt() {
        Char chr = org.mockito.Mockito.mock(Char.class);
        net.swordie.ms.scripts.ScriptManagerImpl sm = org.mockito.Mockito.mock(net.swordie.ms.scripts.ScriptManagerImpl.class);
        org.mockito.Mockito.when(chr.getScriptManager()).thenReturn(sm);

        UltimaReport.onButton(chr, UltimaEvent.REPORT, 2008);

        verify(sm).startScript(UltimaReport.STORY_NPC, "ultimaStory_prompt", net.swordie.ms.scripts.ScriptType.Npc);
        verify(chr, never()).warp(anyInt());
    }

    @Test
    public void theCouponButtonOpensGmsSelectWindow() {
        Char chr = org.mockito.Mockito.mock(Char.class);
        org.mockito.Mockito.when(chr.getScriptManager())
                .thenReturn(org.mockito.Mockito.mock(net.swordie.ms.scripts.ScriptManagerImpl.class));

        UltimaReport.onButton(chr, UltimaEvent.SUPPLY, 2000);

        var packet = org.mockito.ArgumentCaptor.forClass(net.swordie.ms.connection.OutPacket.class);
        verify(chr).write(packet.capture());
        assertEquals("FE04BC060000",
                net.swordie.ms.connection.packet.PacketBytes.hex(packet.getValue()).replace(" ", ""));
    }

    @Test
    public void theSelectWindowClaimsAndTrades() {
        Char chr = org.mockito.Mockito.mock(Char.class);
        net.swordie.ms.scripts.ScriptManagerImpl sm = org.mockito.Mockito.mock(net.swordie.ms.scripts.ScriptManagerImpl.class);
        org.mockito.Mockito.when(chr.getScriptManager()).thenReturn(sm);

        UltimaReport.onButton(chr, UltimaReport.COUPON_SELECT_WINDOW, 2002);

        verify(sm).startScript(UltimaReport.COUPON_NPC, "npc_9063969", net.swordie.ms.scripts.ScriptType.Npc,
                java.util.Map.of("action", "trade"));
    }

    /**
     * A character that started the story and stopped has 103101 in progress, and then the Event List shows neither
     * 4/0 (needs not-started) nor 4/1..4/5 (need completed), so the whole group disappears. Login finishes it.
     */
    @Test
    public void aHalfFinishedStoryIsCompletedAtLogin() {
        Char chr = player();
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Started));

        UltimaEvent.sync(chr);

        assertEquals(QuestStatus.Completed,
                chr.getQuestManager().getQuestById(UltimaEvent.STORY_QUEST).getStatus());
    }
}
