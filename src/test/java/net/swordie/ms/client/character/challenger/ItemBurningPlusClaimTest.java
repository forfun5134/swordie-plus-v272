package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

public class ItemBurningPlusClaimTest {

    private final List<Integer> writes = new ArrayList<>();
    private boolean saves = true;
    private AccountLedger old;
    private MockedStatic<InventoryModule> inventory;

    @Before
    public void setUp() {
        old = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return writes.isEmpty() ? NONE : writes.get(0);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                if (saves) {
                    writes.add(amount);
                }
                return saves;
            }
        });
        inventory = mockStatic(InventoryModule.class);
    }

    @After
    public void tearDown() {
        inventory.close();
        ItemBurningPlus.useLedger(old);
    }

    @Test
    public void theStartIsSavedBeforeTheGearIsGiven() {
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        assertNull(ItemBurningPlus.claim(mock(Char.class), List.of(new Item())));
        assertEquals(List.of(1), writes);
    }

    @Test
    public void nothingIsGivenWhenTheStartCannotBeSaved() {
        saves = false;
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        assertEquals(ItemBurningPlus.Refusal.NOT_ISSUED, ItemBurningPlus.claim(mock(Char.class), List.of(new Item())));
    }

    @Test
    public void gearThatDoesNotFitSavesNothing() {
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(false);
        assertEquals(ItemBurningPlus.Refusal.NO_ROOM, ItemBurningPlus.claim(mock(Char.class), List.of(new Item())));
        assertTrue(writes.isEmpty());
    }
}
