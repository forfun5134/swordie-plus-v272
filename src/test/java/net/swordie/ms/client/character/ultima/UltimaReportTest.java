package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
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
 * The Supply Report (window 1795): the 60-step ladder pays once per step and the stored 3x EXP coupons are claimed and
 * traded through the coupon dialog (npc 9063969).
 */
public class UltimaReportTest {

    private static final int LADDER = UltimaReport.LADDER_RECORD;
    private static final int LADDER_2 = UltimaReport.LADDER_RECORD_2;
    private static final int VIEW_COUNT = UltimaReport.VIEW_COUNT_RECORD;
    private static final int COUPONS = UltimaReport.COUPON_RECORD;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeMocks() {
        gifts.close();
        questData.close();
    }

    private static Char player() {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.getAvatarData().getCharacterStat().setName("Ultima");
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static String get(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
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

        gifts.verify(() -> EventGifts.give(eq(chr), eq(2637168), eq(50), contains("step 36")));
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
}
