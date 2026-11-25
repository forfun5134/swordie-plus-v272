package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.LuxeSaunaPacket;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Luxe Sauna: the packet shapes read from the 272.3 client, and the rules the windows show. */
public class LuxeSaunaTest {

    private static final LocalDateTime DURING = LocalDateTime.of(2026, 11, 25, 12, 0);

    private static Char chr(int level, String coupon, String used) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        Quest record = mock(Quest.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getLevel()).thenReturn((short) level);
        when(qm.getQuestById(LuxeSauna.RECORD)).thenReturn(record);
        when(record.getProperty("bonusCoupon")).thenReturn(coupon);
        when(record.getProperty("bonusUsed")).thenReturn(used);
        when(qm.putExKeys(anyInt(), any())).thenReturn(mock(Quest.class));
        return chr;
    }

    @Test
    public void expPacketIsTwoLongsAfterItsHeader() {
        OutPacket packet = LuxeSaunaPacket.exp(218_558_394L, 7L);
        ByteBuffer b = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);

        assertEquals(2 + 8 + 8, packet.getData().length);
        assertEquals(2717, Short.toUnsignedInt(b.getShort()));
        assertEquals(218_558_394L, b.getLong());
        assertEquals(7L, b.getLong());
        assertEquals(2717, OutHeader.LUXE_SAUNA_EXP.getValue());
    }

    @Test
    public void inboundOpsAreTheClientsSenders() {
        assertEquals(1215, InHeader.LUXE_SAUNA_CHARGE_MP.getValue());
        assertEquals(1216, InHeader.LUXE_SAUNA_CHARGE_COUPON.getValue());
        assertEquals(1217, InHeader.LUXE_SAUNA_EXIT_LEVEL.getValue());
        assertEquals(1218, InHeader.LUXE_SAUNA_ROOM_START.getValue());
        assertEquals(1221, InHeader.LUXE_SAUNA_RESULT_SEEN.getValue());
    }

    @Test
    public void aChargeMayPassTheEventsEndByLessThanOneUnit() {
        // 2 hours left: two Maple Point hours, the third would start after the end
        assertEquals(2, LuxeSauna.chargeableUnits(7200, 0, LuxeSauna.MP_TICKS));
        assertEquals(3, LuxeSauna.chargeableUnits(7201, 0, LuxeSauna.MP_TICKS));
        // the time already charged counts against it
        assertEquals(0, LuxeSauna.chargeableUnits(7200, 1440, LuxeSauna.MP_TICKS));
        assertEquals(3, LuxeSauna.chargeableUnits(5400, 0, LuxeSauna.COUPON_TICKS));
        assertEquals(0, LuxeSauna.chargeableUnits(0, 0, LuxeSauna.COUPON_TICKS));
    }

    @Test
    public void aTickGivesTheClientsBonusTableAtTheLevel() {
        assertEquals(40_542L, LuxeSauna.expPerTick(101));
        assertEquals(5_346_684L, LuxeSauna.expPerTick(200));
        assertEquals(748_876_894L, LuxeSauna.expPerTick(299));
        assertEquals(0L, LuxeSauna.expPerTick(100));
        assertEquals(0L, LuxeSauna.expPerTick(300));
    }

    @Test
    public void rewardButtonsAre10000PlusTheirIndex() {
        assertEquals("30", LuxeSauna.rewardOfButton(10000).key());
        assertEquals(4037458, LuxeSauna.rewardOfButton(10003).itemId());
        assertEquals(360000, LuxeSauna.rewardOfButton(10003).ticks());
        assertNull(LuxeSauna.rewardOfButton(10004));
        assertNull(LuxeSauna.rewardOfButton(9999));
    }

    @Test
    public void resultRecordHasTheKeysTheResultWindowReads() {
        LuxeSauna.Stay s = new LuxeSauna.Stay(260, 1_000L, 720);
        s.incedExp = 437_116_788L;
        s.incedTick = 2;

        Map<String, String> r = LuxeSauna.resultRecord(s, 261, 5_000L);

        assertEquals("[exist, startLevel, startExp, startRemainTick, eventEndDate, incedExp, incedExpRedPC, incedTick, "
                + "ended, endLevel, endExp]", r.keySet().toString());
        assertEquals("1", r.get("exist"));
        assertEquals("2027/06/08 23:59:00", r.get("eventEndDate"));
        assertEquals("720", r.get("startRemainTick"));
        assertEquals("437116788", r.get("incedExp"));
        assertEquals("261", r.get("endLevel"));
    }

    @Test
    public void theEventRunsFromNovember11ToJune8() {
        assertTrue(LuxeSauna.isOpen(LocalDateTime.of(2026, 11, 11, 0, 0)));
        assertTrue(LuxeSauna.isOpen(LocalDateTime.of(2027, 6, 8, 23, 59)));
        assertFalse(LuxeSauna.isOpen(LocalDateTime.of(2026, 11, 10, 23, 59)));
        assertFalse(LuxeSauna.isOpen(LocalDateTime.of(2027, 6, 9, 0, 0)));
    }

    @Test
    public void theWeeklyCountResetsWednesdayMidnightUtc() {
        try {
            ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
            assertEquals("20261118", LuxeSauna.week(LocalDateTime.of(2026, 11, 24, 23, 59)));
            assertEquals("20261125", LuxeSauna.week(LocalDateTime.of(2026, 11, 25, 0, 0)));
            assertEquals("20261125", LuxeSauna.week(LocalDateTime.of(2026, 12, 1, 23, 59)));
            assertEquals("20261202", LuxeSauna.week(LocalDateTime.of(2026, 12, 2, 0, 0)));
            // in the default Los Angeles zone (UTC-8 in winter) the week turns Tuesday 16:00
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
            assertEquals("20261118", LuxeSauna.week(LocalDateTime.of(2026, 11, 24, 15, 59)));
            assertEquals("20261125", LuxeSauna.week(LocalDateTime.of(2026, 11, 24, 16, 0)));
        } finally {
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        }
    }

    @Test
    public void timeLeftIsChargedMinusUsed() {
        assertEquals(680, LuxeSauna.remainingTicks(chr(200, "720", "40")));
        assertEquals(0, LuxeSauna.remainingTicks(chr(200, "40", "720")));
        assertEquals(0, LuxeSauna.remainingTicks(chr(200, null, null)));
    }

    @Test
    public void theRoomIsForLevel101To299WithTimeLeft() {
        assertNull(LuxeSauna.enterRefusal(chr(101, "720", "0"), DURING));
        assertNull(LuxeSauna.enterRefusal(chr(299, "1", "0"), DURING));
        assertNotNull(LuxeSauna.enterRefusal(chr(100, "720", "0"), DURING));
        assertNotNull(LuxeSauna.enterRefusal(chr(300, "720", "0"), DURING));
        assertNotNull(LuxeSauna.enterRefusal(chr(200, "720", "720"), DURING));
        assertNotNull(LuxeSauna.enterRefusal(chr(200, "720", "0"), LocalDateTime.of(2027, 6, 9, 0, 0)));
    }

    @Test
    public void theAutoExitLevelGoesToItsRecord() {
        Char chr = chr(250, "720", "0");

        LuxeSauna.setExitLevel(chr, 255);
        LuxeSauna.setExitLevel(chr, 301);

        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.EXIT_RECORD), eq(Map.of("exitLevel", "255")));
        verify(chr.getQuestManager(), never()).putExKeys(eq(LuxeSauna.EXIT_RECORD), eq(Map.of("exitLevel", "301")));
    }

    private static void during(Runnable r) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,
                Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC));
        try {
            r.run();
        } finally {
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,
                    Clock.systemUTC());
        }
    }

    @Test
    public void maplePointChargesPayFromTheBalanceTheWindowShows() {
        // the window's "Maple Points Owned" is the field's Maple Point balance, the account's NX Prepaid here
        Char chr = chr(276, null, null);
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getNxPrepaid()).thenReturn(1_217_321_371);

        during(() -> LuxeSauna.chargeMaplePoints(chr, 48));

        verify(account).deductNXPrepaid(144_000);
        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), eq(Map.of("bonusCoupon", "34560", "bonusUsed",
                "0", "weekCnt", "48", "week", "20261125")));
    }

    @Test
    public void aMaplePointChargeNeedsTheWholePrice() {
        Char chr = chr(276, null, null);
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getNxPrepaid()).thenReturn(143_999);

        during(() -> LuxeSauna.chargeMaplePoints(chr, 48));

        verify(account, never()).deductNXPrepaid(anyInt());
        verify(chr.getQuestManager(), never()).putExKeys(eq(LuxeSauna.RECORD), any());
    }

    @Test
    public void otherWindowsAreNotTheSaunas() {
        Char chr = chr(250, "720", "0");

        assertFalse(LuxeSauna.onButton(chr, 1803, 2000));
        verify(chr, never()).warp(anyInt());
    }

    private static Char chrWithWeek(int level, String coupon, String used, String weekCnt, String week) {
        Char chr = chr(level, coupon, used);
        Quest record = chr.getQuestManager().getQuestById(LuxeSauna.RECORD);
        when(record.getProperty("weekCnt")).thenReturn(weekCnt);
        when(record.getProperty("week")).thenReturn(week);
        return chr;
    }

    @Test
    public void aChargeAddsToBonusCouponAndKeepsBonusUsedAsGmsDoes() {
        // GMS: a coupon took 600190 from bonusCoupon=2160, bonusUsed=6 to bonusCoupon=2520, bonusUsed=6
        Char chr = chr(276, "2160", "6");
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getNxPrepaid()).thenReturn(3_000);

        during(() -> LuxeSauna.chargeMaplePoints(chr, 1));

        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), eq(Map.of("bonusCoupon", "2880", "bonusUsed",
                "6", "weekCnt", "1", "week", "20261125")));
    }

    @Test
    public void aHugeWeeklyCountIsRefusedNotWrapped() {
        Char chr = chrWithWeek(276, null, null, "1", "20261125");
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getNxPrepaid()).thenReturn(Integer.MAX_VALUE);

        during(() -> LuxeSauna.chargeMaplePoints(chr, Integer.MAX_VALUE));
        during(() -> LuxeSauna.chargeMaplePoints(chr, 48));

        verify(account, never()).deductNXPrepaid(anyInt());
        verify(chr.getQuestManager(), never()).putExKeys(eq(LuxeSauna.RECORD), any());
    }

    @Test
    public void theAccountsTimeGoesIntoTheCharacterAtLogin() {
        Char chr = chr(250, "720", "0");

        LuxeSauna.mirrorTime(chr, LuxeSaunaAccount.State.of(218_520, "30,", true, 2160, 6, 3, "20261125"));
        LuxeSauna.mirrorTime(chr, LuxeSaunaAccount.State.of(0, ""));

        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), eq(Map.of("bonusCoupon", "2160", "bonusUsed", "6",
                "weekCnt", "3", "week", "20261125")));
        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), any());
    }

    @Test
    public void aCouponChargeAsksFirstAsGmsDoes() {
        Char chr = chr(250, "720", "0");
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.hasItemCount(2638457, 2)).thenReturn(true);

        during(() -> LuxeSauna.askCoupons(chr, 2));

        verify(chr, never()).consumeItem(anyInt(), anyInt());
        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), eq(Map.of("useItemID", "0")));
        verify(sm).startScript(eq(9063353), eq("luxeSaunaCoupon"), eq(ScriptType.Npc),
                eq(Map.<String, Object>of("count", 2, "item", 2638457)));
    }

    @Test
    public void theCouponQuestionsYesTakesTheCoupons() {
        Char chr = chr(250, "2160", "6");
        when(chr.hasItemCount(2638457, 1)).thenReturn(true);

        during(() -> assertTrue(LuxeSauna.chargeCoupons(chr, 2638457, 1)));
        during(() -> assertFalse(LuxeSauna.chargeCoupons(chr, 4001126, 1)));

        verify(chr).consumeItem(2638457, 1);
        verify(chr, never()).consumeItem(eq(4001126), anyInt());
        verify(chr.getQuestManager()).putExKeys(eq(LuxeSauna.RECORD), eq(Map.of("bonusCoupon", "2520", "bonusUsed", "6")));
    }

    @Test
    public void aCouponChargeWithoutTheCouponsTakesNothing() {
        Char chr = chr(250, "720", "0");

        during(() -> assertFalse(LuxeSauna.chargeCoupons(chr, 2638457, 3)));

        verify(chr, never()).consumeItem(anyInt(), anyInt());
        verify(chr.getQuestManager(), never()).putExKeys(eq(LuxeSauna.RECORD), any());
    }

    @Test
    public void theCouponTextsAreGmsOwn() {
        assertEquals("\r\nDo you want to use #e#b1#n#k#i2638457:# #b#t2638457:##k now\r\nto charge Luxe Sauna usage time "
                + "#e#b30#n#k minute(s)?\r\n\r\n#r#e[Event Period]#n\r\n - Until 6/8/2027 (Tue) 11:59 PM #k\r\n\r\n"
                + "#r* When the Luxe Sauna event ends, any remaining charged time will be lost.#k\r\n\r\n"
                + "#r* The charged Luxe Sauna usage time is shared with all characters within your account.#k",
                LuxeSauna.couponQuestion(2638457, 1));
        assertEquals("#bLuxe Sauna usage time has been charged by\r\n#e30 minute(s)#n#k.\r\n\r\n"
                + "#eLuxe Sauna Usage Time: #b3 hour(s) 29 minute(s)  30 second(s) #k#n",
                LuxeSauna.chargedText(chr(250, "2520", "6"), 30));
    }

    /** GMS sent 353 chars for the question and 136 for the Say: every break is \r\n, a bare \n cut the client. */
    @Test
    public void theCouponTextsUseCrLfAsOnGms() {
        String question = LuxeSauna.couponQuestion(2638457, 1);
        assertEquals(0x161, question.length());
        assertEquals(136, LuxeSauna.chargedText(chr(250, "2520", "6"), 30).length());
        assertFalse(question.replace("\r\n", "").contains("\n"));
    }
}
