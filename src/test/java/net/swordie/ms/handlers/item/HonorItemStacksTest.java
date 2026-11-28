package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import net.swordie.ms.client.character.quest.QuestManager;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/** Special Medals of Honor with different expiry dates sit in separate stacks: using several takes from all of them. */
public class HonorItemStacksTest {

    // Item.wz Consume/0263.img/02631913: Special Medal of Honor, incHonorExp 10000, timeLimited
    private static final int SPECIAL_MEDAL = 2631913;
    private static final int HONOR_EXP = 10_000;
    private ItemInfo previous;

    @Before
    public void setUp() {
        Item.setIdAssigner(mock(IdAssigner.class));
        ItemInfo ii = new ItemInfo();
        ii.setItemId(SPECIAL_MEDAL);
        ii.setInvType(InvType.CONSUME);
        ii.setSlotMax(999);
        ii.setIncHonorExp(HONOR_EXP);
        previous = ItemData.getItems().put(SPECIAL_MEDAL, ii);
    }

    @After
    public void tearDown() {
        Item.setIdAssigner(null);
        if (previous == null) {
            ItemData.getItems().remove(SPECIAL_MEDAL);
        } else {
            ItemData.getItems().put(SPECIAL_MEDAL, previous);
        }
    }

    private static Char player() {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static void addStack(Char chr, int slot, int quantity, long expiresInMs) {
        Item item = new Item(SPECIAL_MEDAL, slot, -1, FileTime.fromEpochMillis(System.currentTimeMillis() + expiresInMs),
                InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        chr.getConsumeInventory().getItems().add(item);
    }

    private static InPacket use(int quantity) {
        OutPacket out = new OutPacket();
        out.encodeInt(SPECIAL_MEDAL);
        out.encodeInt(quantity);
        return new InPacket(out.getData());
    }

    @Test
    public void usingSeveralTakesThemFromEveryStack() {
        Char chr = player();
        addStack(chr, 1, 1, 86_400_000L);
        addStack(chr, 2, 2, 3_600_000L);
        addStack(chr, 3, 4, -1_000L); // expired: not counted

        ItemHandler.handleHonorItemUse(chr, use(3));

        assertEquals(3 * HONOR_EXP, chr.getHonorExp());
        assertEquals(4, chr.getConsumeInventory().getQuantity(SPECIAL_MEDAL));
    }

    @Test
    public void usingMoreThanThereAreUsesNone() {
        Char chr = player();
        addStack(chr, 1, 1, 86_400_000L);
        addStack(chr, 2, 4, -1_000L);

        ItemHandler.handleHonorItemUse(chr, use(2));

        assertEquals(0, chr.getHonorExp());
    }
}
