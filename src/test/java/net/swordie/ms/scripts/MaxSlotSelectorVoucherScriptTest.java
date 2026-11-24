package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MaxSlotSelectorVoucherScriptTest {

    private static final int VOUCHER = 5681265;
    private static final int MAX_SLOT_SELECTOR = 2639827;

    private static void run(ScriptManagerImpl sm) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", mock(Char.class));
            py.set("parentID", VOUCHER);
            py.execfile("scripts/item/cash_5681265.py");
        }
    }

    @Test
    public void theVoucherGivesFourMaxSlotSelectorCoupons() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.canHold(MAX_SLOT_SELECTOR, 4)).thenReturn(true);

        run(sm);

        verify(sm).consumeItem();
        verify(sm).giveItem(MAX_SLOT_SELECTOR, 4);
    }

    @Test
    public void theVoucherStaysWhenTheUseTabIsFull() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);

        run(sm);

        verify(sm, never()).consumeItem();
        verify(sm, never()).giveItem(anyInt(), anyInt());
    }
}
