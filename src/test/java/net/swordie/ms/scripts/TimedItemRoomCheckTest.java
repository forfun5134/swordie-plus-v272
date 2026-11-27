package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class TimedItemRoomCheckTest {
    private static final int TIMED = 5450005;
    private ItemInfo saved;

    @Before
    public void register() {
        saved = ItemData.getItems().get(TIMED);
        ItemInfo info = new ItemInfo();
        info.setItemId(TIMED);
        info.setInvType(InvType.CASH);
        info.setSlotMax(100);
        ItemData.addItemInfo(info);
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void restore() {
        Item.setIdAssigner(null);
        if (saved == null) {
            ItemData.getItems().remove(TIMED);
        } else {
            ItemData.getItems().put(TIMED, saved);
        }
    }

    private static Char charWithCashRoom(int slots, int used) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setCashInventory(new Inventory(InvType.CASH, slots));
        chr.setQuestManager(new QuestManager(chr));
        chr.getCashInventory().setSlots(slots);
        for (int i = 0; i < used; i++) {
            chr.getCashInventory().addItem(new Item(5000000 + i, i + 1, -1, FileTime.MAX_TIME(), InvType.CASH, false, Item.Type.ITEM));
        }
        return chr;
    }

    @Test
    public void timedCopiesNeedOneFreeSlotEach() {
        ScriptManagerImpl sm = new ScriptManagerImpl(charWithCashRoom(4, 2));
        assertTrue(sm.canHoldSeparate(TIMED, 2));
        assertFalse(sm.canHoldSeparate(TIMED, 3));
    }

    @Test
    public void aFullCashTabRefusesTheTimedItemWithoutAddingIt() {
        Char chr = charWithCashRoom(2, 2);
        ScriptManagerImpl sm = new ScriptManagerImpl(chr);
        assertFalse(sm.giveItemWithExpiry(TIMED, 24));
        assertEquals(2, chr.getCashInventory().getItems().size());
    }

    @Test
    public void theNxShopChecksRoomBeforeItCharges() throws Exception {
        String script = Files.readString(Path.of("scripts/npc/npc_9100019.py"));
        int check = script.indexOf("sm.canHoldSeparate(itemId, n)");
        int charge = script.indexOf("chr.deductNX(price)");
        assertTrue(check >= 0 && check < charge);
    }
}
