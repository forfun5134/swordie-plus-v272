package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.RelogBuffMemory;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cash items that give a buff (Item.wz info/stateChangeItem). A use is not known on GMS, so who gets it follows the
 * String.wz text: the weather items give it to everyone in the map, 5880000 to the user alone.
 */
public class CashBuffItemsTest {

    private static Item item(int id) {
        Item i = mock(Item.class);
        when(i.getItemId()).thenReturn(id);
        return i;
    }

    private static void mapWide(int cashId, int buffId) {
        assertEquals(buffId, RelogBuffMemory.buffItemOf(cashId)); // the relog table keeps the same buff
        Char user = mock(Char.class);
        Char other = mock(Char.class);
        Item cash = item(cashId);
        Item buff = item(buffId);

        ItemHandlerModule.giveCashBuff(user, List.of(user, other), cash, buff);

        verify(user, times(1)).consumeItem(cash, 1);
        verify(user, times(1)).useStatChangeItem(argThat(i -> i.getItemId() == buffId), org.mockito.ArgumentMatchers.eq(false));
        verify(other, times(1)).useStatChangeItem(argThat(i -> i.getItemId() == buffId), org.mockito.ArgumentMatchers.eq(false));
        verify(other, never()).consumeItem(any(Item.class), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    public void masarayusGiftBuffsEveryoneInTheMap() {
        mapWide(5121057, 2023520);
    }

    @Test
    public void heartyPartyBearBuffsEveryoneInTheMap() {
        mapWide(5122000, 2022302);
    }

    @Test
    public void cutePartyBearBuffsEveryoneInTheMap() {
        mapWide(5121171, 2024307);
    }

    @Test
    public void mvpSuperpowerBuffsTheUserOnly() {
        assertEquals(2023544, RelogBuffMemory.buffItemOf(5880000));
        Char user = mock(Char.class);
        Char other = mock(Char.class);
        Item cash = item(5880000);

        ItemHandlerModule.giveCashBuff(user, List.of(user), cash, item(2023544));

        verify(user, times(1)).consumeItem(cash, 1);
        verify(user, times(1)).useStatChangeItem(argThat(i -> i.getItemId() == 2023544), org.mockito.ArgumentMatchers.eq(false));
        verify(other, never()).useStatChangeItem(any(Item.class), anyBoolean());
    }
}
