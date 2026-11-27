package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.WonderPets;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Use All on a Wonderberry stack sends one In 340 whose tail ends in the count (int 1, int, int 0, int 2, int 5). */
public class WonderberryUseAllTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void ids() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    private final List<Packet> sent = new ArrayList<>();

    private Char player(int cashSlots) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.getCashInventory().setSlots(cashSlots);
        return chr;
    }

    private static Item berries(Char chr, int quantity) {
        Item berry = new Item();
        berry.setId(1);
        berry.setItemId(WonderPets.WONDERBERRY);
        berry.setQuantity(quantity);
        berry.setBagIndex(2);
        berry.setInvType(InvType.CASH);
        chr.getCashInventory().addItem(berry);
        return berry;
    }

    /** The 20 bytes after the item id in the 34-byte request. */
    private static InPacket tail(int count) {
        OutPacket out = new OutPacket();
        out.encodeInt(1);
        out.encodeInt(0x0235A233);
        out.encodeInt(0);
        out.encodeInt(2);
        out.encodeInt(count);
        return new InPacket(out.getData());
    }

    private static int pets(Char chr) {
        return chr.getCashInventory().getItems().stream().filter(i -> i.getItemId() != WonderPets.WONDERBERRY)
                .mapToInt(Item::getQuantity).sum();
    }

    private boolean use(Char chr, Item berry, InPacket tail) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(berry.getItemId());
        return ItemHandlerModule.handleDataCashItem(chr, tail, ii, berry);
    }

    private long results() {
        return sent.stream().filter(p -> new InPacket(p.getData()).decodeShort() == OutHeader.CASH_GACHAPON_RESULT.getValue()).count();
    }

    @Test public void useAllOpensTheWholeStackWithOneAnswer() {
        Assume.assumeTrue(WonderPets.rollWonderberryPet() != 0);
        Char chr = player(24);
        Item berry = berries(chr, 5);
        assertEquals(true, use(chr, berry, tail(5)));
        assertEquals(5, pets(chr));
        assertEquals(0, berry.getQuantity());
        assertEquals(1, results());
    }

    @Test public void shortRequestOpensOne() {
        Assume.assumeTrue(WonderPets.rollWonderberryPet() != 0);
        Char chr = player(24);
        Item berry = berries(chr, 5);
        use(chr, berry, new InPacket(new byte[0]));
        assertEquals(1, pets(chr));
        assertEquals(4, berry.getQuantity());
        assertEquals(1, results());
    }

    @Test public void countAboveTheStackOpensTheStack() {
        Assume.assumeTrue(WonderPets.rollWonderberryPet() != 0);
        Char chr = player(24);
        Item berry = berries(chr, 3);
        use(chr, berry, tail(9));
        assertEquals(3, pets(chr));
        assertEquals(0, berry.getQuantity());
    }

    @Test public void fullPetInventoryStopsEarly() {
        Assume.assumeTrue(WonderPets.rollWonderberryPet() != 0);
        Char chr = player(3); // the berry stack and room for two pets
        Item berry = berries(chr, 5);
        use(chr, berry, tail(5));
        assertEquals(2, pets(chr));
        assertEquals(3, berry.getQuantity());
        assertEquals(1, results());
    }
}
