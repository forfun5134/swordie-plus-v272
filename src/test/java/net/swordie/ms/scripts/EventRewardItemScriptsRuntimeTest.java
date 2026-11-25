package net.swordie.ms.scripts;

import net.swordie.ms.client.character.BlueberryFarm;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.ResetClock;
import org.junit.Rule;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The new event reward item scripts, run on a mocked script manager: the reward ids and amounts they hand over, and
 * the records they write. The box scripts that call GiftBoxes are covered by GiftBoxes' own tests; this covers the
 * plain give/record/warp items and the two selectors.
 */
public class EventRewardItemScriptsRuntimeTest {

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private static void run(ScriptManagerImpl sm, Char chr, int itemId, String file) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.set("parentID", itemId);
            py.execfile(file);
        }
    }

    @Test
    public void saunaCouponOpensTheCouponWindowForItself() {
        // the coupon is notConsume: it opens the coupon window (UI 1879), which counts quest-ex 600190 useItemID;
        // the window's Charge (In 1216) asks, and the question's Yes takes the coupons and adds the time (LuxeSauna)
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.putExKeys(anyInt(), any())).thenReturn(mock(Quest.class));

        duringTheSauna(() -> run(sm, chr, 2831211, "scripts/item/consume_2831211.py"));

        verify(qm).putExKeys(eq(600190), eq(Map.of("useItemID", "2831211")));
        verify(chr).write(any(OutPacket.class));
        verify(chr).dispose();
        verify(sm, never()).consumeItem();
    }

    @Test
    public void saunaCouponAddsThirtyMinutesInFiveSecondTicks() {
        // the coupon question's Yes (scripts/npc/luxeSaunaCoupon.py): one coupon, 360 ticks of 5 s on bonusCoupon
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        Quest record = mock(Quest.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(600190)).thenReturn(record);
        when(record.getProperty("bonusCoupon")).thenReturn("2160");
        when(record.getProperty("bonusUsed")).thenReturn("6");
        when(qm.putExKeys(anyInt(), any())).thenReturn(mock(Quest.class));
        when(chr.hasItemCount(2638457, 1)).thenReturn(true);
        when(sm.sendAskYesNo(anyString())).thenReturn(true);

        duringTheSauna(() -> {
            try (PythonInterpreter py = new PythonInterpreter()) {
                py.set("sm", sm);
                py.set("chr", chr);
                py.set("item", 2638457);
                py.set("count", 1);
                py.execfile("scripts/npc/luxeSaunaCoupon.py");
            }
        });

        verify(chr).consumeItem(2638457, 1);
        verify(qm).putExKeys(eq(600190), eq(Map.of("bonusCoupon", "2520", "bonusUsed", "6")));
        verify(sm).sendSayOkay(contains("#e30 minute(s)#n"));
    }

    private static void duringTheSauna(Runnable r) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC));
        try {
            r.run();
        } finally {
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        }
    }

    @Test
    public void advancedExpVoucherGivesItsLevelScaledAmount() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 270);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm).consumeItem();
        verify(chr).addExp(550174000L);
        verify(sm).sendSayOkay(contains("550,174,000"));
    }

    private static void assertVoucherAt(int level, long exp) {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) level);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm).consumeItem();
        verify(chr).addExp(exp);
    }

    @Test
    public void advancedExpVoucherAtTheEdgesAndTheWikiLevel() {
        assertVoucherAt(260, 388229000L);
        assertVoucherAt(265, 462779000L);
        assertVoucherAt(289, 959736000L);
        assertVoucherAt(290, 1078497000L);
    }

    @Test
    public void advancedExpVoucherAbove290GivesTheLevel290Amount() {
        assertVoucherAt(295, 1078497000L);
    }

    @Test
    public void advancedExpVoucherBelow260IsRefused() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 259);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm, never()).consumeItem();
        verify(chr, never()).addExp(anyLong());
    }

    @Test
    public void advancedExpVoucherRefusesAZeroBeforeStoryQuestAct2() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getLevel()).thenReturn((short) 270);
        when(chr.getJob()).thenReturn((short) 10112);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.hasQuestCompleted(40914)).thenReturn(false);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm, never()).consumeItem();
        verify(chr, never()).addExp(anyLong());
        verify(sm).sendSayOkay(contains("Story Quest Act 2"));
    }

    @Test
    public void advancedExpVoucherWorksForAZeroWhoFinishedAct2() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getLevel()).thenReturn((short) 270);
        when(chr.getJob()).thenReturn((short) 10112);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.hasQuestCompleted(40914)).thenReturn(true);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm).consumeItem();
        verify(chr).addExp(550174000L);
    }

    @Test
    public void miracleCirculatorCouponGivesTen() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.canHold(5062800, 10)).thenReturn(true);

        run(sm, chr, 2637170, "scripts/item/consume_2637170.py");

        verify(sm).consumeItem();
        verify(sm).giveItem(5062800, 10);
    }

    @Test
    public void sweetSpiritBoxGivesTheThirtyDayPet() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.canHold(5002796)).thenReturn(true);

        run(sm, chr, 2639829, "scripts/item/consume_2639829.py");

        verify(sm).consumeItem();
        verify(sm).givePet(5002796);
    }

    @Test
    public void lilFelPackageGivesThePetAndItsStarTrail() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.canHold(5002902)).thenReturn(true);
        when(sm.canHold(1803225)).thenReturn(true);

        run(sm, chr, 2832485, "scripts/item/consume_2832485.py");

        verify(sm).consumeItem();
        verify(sm).givePet(5002902);
        verify(sm).giveItem(1803225);
    }

    @Test
    public void blueberryPassWritesAccessThenWarps() {
        Char chr = BlueberryFarmScriptsTest.player(BlueberryFarmScriptsTest.HENESYS, 112);
        ScriptManagerImpl sm = BlueberryFarmScriptsTest.sm(BlueberryFarmScriptsTest.HENESYS);

        run(sm, chr, 2832350, BlueberryFarmScriptsTest.PASS);

        verify(sm).sendAskYesNo(startsWith("Would you like to go to the #b#eBlueberry Farm#k#n now?"));
        verify(sm).consumeItem();
        verify(sm).systemMessage("A Blueberry Farm Entry Pass has been used.");
        verify(sm).warp(BlueberryFarm.ENTRANCE, 0);
        assertEquals("1", BlueberryFarmScriptsTest.value(chr, "access"));
        assertEquals("0", BlueberryFarmScriptsTest.value(chr, "wave"));
        assertEquals(String.valueOf(BlueberryFarmScriptsTest.HENESYS), BlueberryFarmScriptsTest.value(chr, "rMap"));
    }

    @Test
    public void blueberryPassIsRefusedWhileAnotherIsInUse() {
        Char chr = BlueberryFarmScriptsTest.player(BlueberryFarmScriptsTest.HENESYS, 112);
        BlueberryFarm.openPass(chr, System.currentTimeMillis());
        ScriptManagerImpl sm = BlueberryFarmScriptsTest.sm(BlueberryFarmScriptsTest.HENESYS);

        run(sm, chr, 2832350, BlueberryFarmScriptsTest.PASS);

        verify(sm, never()).consumeItem();
        verify(sm, never()).warp(anyInt(), anyInt());
    }

    /** A Zero with Act 1 (40905) but not the end of Act 2 (40914) can't use the pass. */
    @Test
    public void blueberryPassIsRefusedForAZeroWithoutStoryAct2() {
        Char chr = BlueberryFarmScriptsTest.player(BlueberryFarmScriptsTest.HENESYS, 10112);
        chr.getQuestManager().getQuests().put(40905, new Quest(40905, QuestStatus.Completed));
        ScriptManagerImpl sm = BlueberryFarmScriptsTest.sm(BlueberryFarmScriptsTest.HENESYS);
        when(sm.hasQuestCompleted(40905)).thenReturn(true);

        run(sm, chr, 2832350, BlueberryFarmScriptsTest.PASS);

        verify(sm).sendSayOkay(BlueberryFarm.RULES);
        verify(sm, never()).consumeItem();

        when(sm.hasQuestCompleted(40914)).thenReturn(true);
        run(sm, chr, 2832350, BlueberryFarmScriptsTest.PASS);
        verify(sm).consumeItem();
    }

    @Test
    public void backgroundCouponWritesTheLetheBackgroundId() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);

        run(sm, chr, 2832481, "scripts/item/consume_2832481.py");

        verify(sm).setQRValue(7295, "41", false);
        verify(sm).consumeItem();
    }

    @Test
    public void symbolSelectorGivesFiveArcaneOrTwoSacred() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.sendNext(anyString())).thenReturn(0);
        when(sm.canHold(2630437, 5)).thenReturn(true);

        run(sm, chr, 2639250, "scripts/item/consume_2639250.py");

        verify(sm).consumeItem();
        verify(sm).giveItem(2630437, 5);
    }

    @Test
    public void solErdaSelectorUsesTheNewCouponId() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.getChr()).thenReturn(chr);
        when(chr.getLevel()).thenReturn((short) 270);
        when(sm.getQuantityOfItem(2830255)).thenReturn(2);
        when(sm.sendNext(anyString())).thenReturn(1);
        when(sm.sendAskNumber(anyString(), anyInt(), anyInt(), anyInt())).thenReturn(1);
        when(sm.sendAskText(anyString(), anyString(), anyShort(), anyShort())).thenReturn("Claim");
        when(sm.canHold(2637338, 1)).thenReturn(true);
        when(sm.consumeItemWithoutEffect(2830255, 1)).thenReturn(1);

        run(sm, chr, 2830255, "scripts/item/consume_2830255.py");

        verify(sm).consumeItemWithoutEffect(2830255, 1);
        verify(sm).giveItemWithoutEffect(2637338, 1, 7);
    }
}
