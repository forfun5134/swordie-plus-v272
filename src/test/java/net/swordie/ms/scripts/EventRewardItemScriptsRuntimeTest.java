package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The new event reward item scripts, run on a mocked script manager: the reward ids and amounts they hand over, and
 * the records they write. The box scripts that call GiftBoxes are covered by GiftBoxes' own tests; this covers the
 * plain give/record/warp items and the two selectors.
 */
public class EventRewardItemScriptsRuntimeTest {

    private static void run(ScriptManagerImpl sm, Char chr, int itemId, String file) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.set("parentID", itemId);
            py.execfile(file);
        }
    }

    @Test
    public void saunaCouponAddsThirtyMinutesInFiveSecondTicks() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(sm.getQRValue(600191, "bonusTotal")).thenReturn("120");

        run(sm, chr, 2638457, "scripts/item/consume_2638457.py");

        verify(sm).setQRValue(600191, "bonusTotal", "480");
        verify(sm).consumeItem();
        verify(sm).sendSayOkay(contains("30 minutes"));
    }

    @Test
    public void advancedExpVoucherGivesItsLevelScaledAmount() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 270);

        run(sm, chr, 2638500, "scripts/item/consume_2638500.py");

        verify(sm).consumeItem();
        verify(chr).addExp(1036000000L);
        verify(sm).sendSayOkay(contains("1,036,000,000"));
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
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 270);
        when(sm.getFieldID()).thenReturn(0);

        run(sm, chr, 2832350, "scripts/item/consume_2832350.py");

        verify(sm).setQRValue(102990, "access", "1");
        verify(sm).consumeItem();
        verify(sm).warp(993300000, 0);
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
