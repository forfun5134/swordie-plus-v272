package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

public class ChallengerGearClaimTest {

    private final List<Integer> writes = new ArrayList<>();
    private boolean saves = true;
    private AccountLedger old;
    private MockedStatic<InventoryModule> inventory;
    private MockedStatic<ScriptManagerImpl> scripts;

    @Before
    public void setUp() {
        old = ChallengerGear.useLedger(new AccountLedger() {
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
        scripts = mockStatic(ScriptManagerImpl.class);
    }

    @After
    public void tearDown() {
        inventory.close();
        scripts.close();
        ChallengerGear.useLedger(old);
    }

    private static Char character(int burningType) {
        Char chr = mock(Char.class);
        AvatarData avatar = mock(AvatarData.class);
        CharacterStat cs = mock(CharacterStat.class);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(avatar.getCharacterStat()).thenReturn(cs);
        when(cs.getBurningType()).thenReturn(burningType);
        when(chr.getScriptManager()).thenReturn(mock(ScriptManagerImpl.class));
        return chr;
    }

    private static List<List<Item>> batches() {
        return List.of(new ArrayList<>(List.of(new Item())), new ArrayList<>(List.of(new Item())));
    }

    @Test
    public void onlyTheQuanahWorldLeapCharacterClaims() {
        assertFalse(ChallengerGear.claim(character(BurningModule.TYPE_HYPER_MAX)));
        assertFalse(ChallengerGear.claim(character(BurningModule.TYPE_NONE)));
        assertTrue(writes.isEmpty());
        assertTrue(ChallengerGear.isLeapCharacter(character(BurningModule.TYPE_HYPER_CHALLENGER)));
    }

    @Test
    public void theClaimIsRecordedOnceTheItemsAreIn() {
        Char chr = character(BurningModule.TYPE_HYPER_CHALLENGER);
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        inventory.when(() -> InventoryModule.addItems(any(), anyList(), anyBoolean())).thenReturn(true);
        assertTrue(ChallengerGear.grant(chr, batches()));
        assertEquals(List.of(1), writes);
    }

    @Test
    public void nothingIsRecordedWhenTheItemsDoNotGoIn() {
        Char chr = character(BurningModule.TYPE_HYPER_CHALLENGER);
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(false);
        assertFalse(ChallengerGear.grant(chr, batches()));
        assertTrue(writes.isEmpty());
        inventory.verify(() -> InventoryModule.addItems(any(), anyList(), anyBoolean()), never());
    }

    @Test
    public void nothingIsGivenWhenTheClaimCannotBeSaved() {
        saves = false;
        Char chr = character(BurningModule.TYPE_HYPER_CHALLENGER);
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        inventory.when(() -> InventoryModule.addItems(any(), anyList(), anyBoolean())).thenReturn(true);
        assertFalse(ChallengerGear.grant(chr, batches()));
        inventory.verify(() -> InventoryModule.addItems(any(), anyList(), anyBoolean()), never());
    }
}
