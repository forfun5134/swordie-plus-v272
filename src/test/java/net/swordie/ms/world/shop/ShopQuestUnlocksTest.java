package net.swordie.ms.world.shop;

import java.util.ArrayList;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.ShopDlg;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Collector's shop (9001212) offers its elixirs only to level 200+ characters, once [Collector's Request] Hero's
 * Potion (102016) is completed on a character of the same world; its other rows and other shops are offered as listed.
 */
public class ShopQuestUnlocksTest {
    private static final int COLLECTOR_SHOP = 9001212;
    private static final int HEROS_POTION = 102016;
    private static final int ELIXIR = 2000004;
    private static final int SAYRAMS_ELIXIR = 2024234;
    private static final int AURELIAS_ELIXIR = 2024235;
    private static final int COLLECTORS_ELIXIR = 2024290;
    private static final int HONORABLE_ELIXIR = 2024304;
    /** SHOP_OPEN: opcode, npc, pet flag, then int, int, empty text, int before the row count */
    private static final int ITEM_COUNT = 2 + 4 + 1 + 4 + 4 + 2 + 4;
    private static final List<Integer> ELIXIRS = List.of(SAYRAMS_ELIXIR, AURELIAS_ELIXIR, COLLECTORS_ELIXIR,
            HONORABLE_ELIXIR);

    private static NpcShopDlg shop(int shopId, int... itemIds) {
        NpcShopDlg nsd = new NpcShopDlg();
        nsd.setShopID(shopId);
        nsd.setNpcTemplateID(shopId);
        for (int itemId : itemIds) {
            NpcShopItem nsi = new NpcShopItem();
            nsi.setItemID(itemId);
            nsd.addItem(nsi);
        }
        return nsd;
    }

    private static NpcShopDlg collector() {
        return shop(COLLECTOR_SHOP, ELIXIR, SAYRAMS_ELIXIR, AURELIAS_ELIXIR, COLLECTORS_ELIXIR, HONORABLE_ELIXIR);
    }

    private static Char character(int id, int level, boolean completed, Char... others) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(qm.hasQuestCompleted(HEROS_POTION)).thenReturn(completed);
        when(chr.getId()).thenReturn(id);
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getQuestManager()).thenReturn(qm);
        Account account = mock(Account.class);
        when(account.getCharacters()).thenReturn(Set.of(others));
        when(chr.getAccount()).thenReturn(account);
        return chr;
    }

    private static List<Integer> offered(NpcShopDlg nsd, Char chr) {
        return nsd.visibleTo(chr).getItems().stream().map(NpcShopItem::getItemID).toList();
    }

    @Test
    public void theElixirsWaitForHerosPotion() {
        assertEquals(List.of(ELIXIR), offered(collector(), character(1, 220, false)));
    }

    @Test
    public void herosPotionCompletedHereOffersTheElixirsAfterTheRest() {
        List<Integer> all = new ArrayList<>(List.of(ELIXIR));
        all.addAll(ELIXIRS);
        assertEquals(all, offered(collector(), character(1, 200, true)));
    }

    @Test
    public void herosPotionCompletedOnAnotherCharacterOfTheWorldCounts() {
        Char done = character(2, 230, true);
        Char self = character(1, 210, false);
        when(self.getAccount().getCharacters()).thenReturn(Set.of(self, done));
        assertEquals(5, offered(collector(), self).size());
    }

    @Test
    public void belowLevel200TheElixirsStayHidden() {
        assertEquals(List.of(ELIXIR), offered(collector(), character(1, 199, true)));
    }

    @Test
    public void theViewKeepsTheShop() {
        NpcShopDlg view = collector().visibleTo(character(1, 220, false));
        assertEquals(COLLECTOR_SHOP, view.getShopID());
        assertEquals(COLLECTOR_SHOP, view.getNpcTemplateID());
    }

    @Test
    public void shopsWithoutUnlocksAreTheirOwnView() {
        NpcShopDlg other = shop(1012123, SAYRAMS_ELIXIR);
        assertSame(other, other.visibleTo(character(1, 10, false)));
        NpcShopDlg done = collector();
        assertSame(done, done.visibleTo(character(1, 250, true)));
    }

    @Test
    public void theShopWindowListsTheRowsTheCharacterIsOffered() {
        Char waiting = character(1, 220, false);
        assertArrayEquals(ShopDlg.openShop(waiting, 0, shop(COLLECTOR_SHOP, ELIXIR)).getData(),
                ShopDlg.openShop(waiting, 0, collector()).getData());
        byte[] one = ShopDlg.openShop(waiting, 0, collector()).getData();
        byte[] five = ShopDlg.openShop(character(1, 220, true), 0, collector()).getData();
        assertEquals(1, Byte.toUnsignedInt(one[ITEM_COUNT]) | Byte.toUnsignedInt(one[ITEM_COUNT + 1]) << 8);
        assertEquals(5, Byte.toUnsignedInt(five[ITEM_COUNT]) | Byte.toUnsignedInt(five[ITEM_COUNT + 1]) << 8);
    }
}
