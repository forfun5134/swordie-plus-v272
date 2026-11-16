package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.dao.CharDao;
import org.junit.*;
import static org.junit.Assert.*;

/** An item used up in play is gone from the database once the character is saved, so it can't come back on login. */
public class RemovedItemSaveIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final int CHAR_ID = 94711;
    private static final int CONSUME_INVENTORY = 947112;
    private static final int ELIXIR = 2000019;
    private ItemInfo previous;
    private Char chr;

    @Before public void setup() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        chr = db.player(CHAR_ID, CHAR_ID, 94710, WorldType.Reboot);
        db.sql("DELETE FROM items WHERE inventoryid=" + CONSUME_INVENTORY,
                "REPLACE INTO inventories(id,type,slots) VALUES(" + CONSUME_INVENTORY + "," + InvType.CONSUME.getVal() + ",24)",
                "UPDATE characters SET consumeinventory=" + CONSUME_INVENTORY + " WHERE id=" + CHAR_ID);
        chr.getConsumeInventory().setId(CONSUME_INVENTORY);
        chr.getConsumeInventory().setSlots(24);
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        var info = new ItemInfo();
        info.setItemId(ELIXIR);
        info.setSlotMax(100);
        info.setInvType(InvType.CONSUME);
        previous = ItemData.items.put(ELIXIR, info);
    }

    @After public void cleanup() {FeatureOverrides.clear();
        if (previous == null) {
            ItemData.items.remove(ELIXIR);
        } else {
            ItemData.items.put(ELIXIR, previous);
        }
    }

    private long elixirRows() throws Exception {
        return db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=" + CONSUME_INVENTORY + " AND itemid=" + ELIXIR);
    }

    /** Saves the character; parts this test doesn't load (vessel data) fail on their own after the item steps ran. */
    private void save() {
        try {
            new CharDao().saveOrUpdate(chr.getAccount(), chr);
        } catch (DatabaseException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("not written: vessel"));
        }
    }

    @Test public void anItemUsedUpIsDeletedByTheNextSave() throws Exception {
        var elixir = ItemData.getItemDeepCopy(ELIXIR);
        elixir.setQuantity(1);
        chr.addItemToInventory(elixir);
        save();
        assertEquals(1, elixirRows());

        chr.consumeItem(elixir);
        save();
        assertEquals("a used-up item must not come back on the next login", 0, elixirRows());
    }

    @Test public void anItemTakenOutAndPutBackIsKept() throws Exception {
        var elixir = ItemData.getItemDeepCopy(ELIXIR);
        elixir.setQuantity(5);
        chr.addItemToInventory(elixir);
        save();
        chr.getConsumeInventory().removeItem(elixir, true);
        chr.addItemToInventory(elixir);
        save();
        assertEquals(1, elixirRows());
        assertEquals(5L, db.scalar("SELECT quantity FROM items WHERE id=" + elixir.getId()));
    }

    @Test public void aDeletedItemThatComesBackIsWrittenAgain() throws Exception {
        var elixir = ItemData.getItemDeepCopy(ELIXIR);
        elixir.setQuantity(3);
        chr.addItemToInventory(elixir);
        save();
        chr.getConsumeInventory().removeItem(elixir, true);
        save();
        assertEquals(0, elixirRows());
        chr.addItemToInventory(elixir);
        save();
        assertEquals("an item picked up again after its row was deleted is inserted again", 1, elixirRows());
    }
}
