package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.client.character.modules.BagItemModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/**
 * The 272 bag window buttons: Sort sends In 331 and Gather In 330, 9 bytes each: int tick, byte tab, int bag index. Bytes
 * below are from a live 272 log (Minerals bag index 0, Herbs bag index 1). The tab buttons (In 323/324) are untouched.
 */
public class BagSortRequestTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final List<Packet> sent = new ArrayList<>();
    private Char chr;

    @Before
    public void setUp() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setId(106);
        chr.setUser(new User());
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
    }

    private Item item(int itemId, int slot, int bagItemIndex) {
        Item item = new Item();
        item.setItemId(itemId);
        item.setQuantity(1);
        item.setInvType(InvType.ETC);
        item.setBagIndex(slot);
        item.setBagItemIndex(bagItemIndex);
        chr.getEtcInventory().addItem(item);
        return item;
    }

    private static InPacket pkt(String hex) {
        return new InPacket(HexFormat.of().parseHex(hex.replace(" ", "")));
    }

    @Test
    public void liveBytesParse() {
        InPacket sortMinerals = pkt("41 31 69 04 04 00 00 00 00");
        assertEquals(0x04693141, sortMinerals.decodeInt());
        assertEquals(4, sortMinerals.decodeByte());
        assertEquals(0, sortMinerals.decodeInt());
        assertEquals(0, sortMinerals.getUnreadAmount());
        InPacket sortHerbs = pkt("9D 2C 6C 04 04 01 00 00 00");
        sortHerbs.decodeInt();
        sortHerbs.decodeByte();
        assertEquals(1, sortHerbs.decodeInt());
        InPacket gatherHerbs = pkt("47 AF 6C 04 04 01 00 00 00");
        gatherHerbs.decodeInt();
        gatherHerbs.decodeByte();
        assertEquals(1, gatherHerbs.decodeInt());
        assertEquals(330, InHeader.BAG_GATHER_ITEM_REQUEST.getValue());
        assertEquals(331, InHeader.BAG_SORT_ITEM_REQUEST.getValue());
    }

    @Test
    public void sortingBagIndexOneChangesOnlyThatBag() {
        Item bag0 = item(4330000, 3, 0);
        Item bag1 = item(4330000, 4, 1);
        Item z0 = item(4000003, 10101, 0);
        Item a0 = item(4000001, 10102, 0);
        Item c1 = item(4000003, 10201, 1);
        Item a1 = item(4000001, 10203, 1);
        Item b1 = item(4000002, 10205, 1);
        Item tabItem = item(4000009, 7, -1);

        InventoryHandler.handleBagSortItemRequest(chr, pkt("9D 2C 6C 04 04 01 00 00 00"));

        assertSame(a1, chr.getEtcInventory().getItemBySlot(10201));
        assertSame(b1, chr.getEtcInventory().getItemBySlot(10202));
        assertSame(c1, chr.getEtcInventory().getItemBySlot(10203));
        assertEquals(10101, z0.getBagIndex());
        assertEquals(10102, a0.getBagIndex());
        assertEquals(3, bag0.getBagIndex());
        assertEquals(4, bag1.getBagIndex());
        assertEquals(7, tabItem.getBagIndex());
        assertEquals(OutHeader.INVENTORY_OPERATION.getValue(), (int) sent.get(0).getHeader());
        assertEquals(OutHeader.SORT_ITEM_RESULT.getValue(), (int) sent.get(1).getHeader());
    }

    @Test
    public void gatheringBagIndexZeroClosesGapsKeepingOrder() {
        item(4330000, 3, 0);
        item(4330000, 4, 1);
        Item z = item(4000003, 10103, 0);
        Item a = item(4000001, 10106, 0);
        Item other = item(4000001, 10205, 1);

        InventoryHandler.handleBagGatherItemRequest(chr, pkt("47 AF 6C 04 04 00 00 00 00"));

        assertSame(z, chr.getEtcInventory().getItemBySlot(10101));
        assertSame(a, chr.getEtcInventory().getItemBySlot(10102));
        assertEquals(10205, other.getBagIndex());
        assertEquals(OutHeader.GATHER_ITEM_RESULT.getValue(), (int) sent.get(1).getHeader());
    }

    @Test
    public void unknownBagIndexChangesNothing() {
        Item z = item(4000003, 5, -1);
        InventoryHandler.handleBagSortItemRequest(chr, pkt("01 00 00 00 04 07 00 00 00"));
        assertEquals(5, z.getBagIndex());
    }

    private static final int STACKED_ITEM = 4000001;
    private static final int STACK_MAX = 100;

    private ItemInfo stackable() {
        ItemInfo info = new ItemInfo();
        info.setItemId(STACKED_ITEM);
        info.setSlotMax(STACK_MAX);
        ItemData.getItems().put(STACKED_ITEM, info);
        return info;
    }

    private Item stack(int slot, int quantity) {
        Item stack = item(STACKED_ITEM, slot, 0);
        stack.setQuantity(quantity);
        return stack;
    }

    @Test
    public void gatheringABagMergesPartialStacksAndClosesTheGap() {
        stackable();
        try {
            item(4330000, 3, 0);
            Item first = stack(10101, 30);
            Item second = stack(10103, 40);
            Item other = item(4000002, 10104, 0);

            InventoryHandler.handleBagGatherItemRequest(chr, pkt("47 AF 6C 04 04 00 00 00 00"));

            assertEquals(70, first.getQuantity());
            assertEquals(0, second.getQuantity());
            assertSame(first, chr.getEtcInventory().getItemBySlot(10101));
            assertSame(other, chr.getEtcInventory().getItemBySlot(10102));
            assertEquals(null, chr.getEtcInventory().getItemBySlot(10104));
        } finally {
            ItemData.getItems().remove(STACKED_ITEM);
        }
    }

    @Test
    public void aFullStackIsLeftAlone() {
        stackable();
        try {
            item(4330000, 3, 0);
            Item full = stack(10101, STACK_MAX);
            Item partial = stack(10102, 30);

            List<ItemOperation> ops = BagItemModule.gatherBag(chr, InvType.ETC, 0);

            assertEquals(STACK_MAX, full.getQuantity());
            assertEquals(30, partial.getQuantity());
            assertEquals(0, ops.size());
        } finally {
            ItemData.getItems().remove(STACKED_ITEM);
        }
    }

    @Test
    public void aStackThatOverflowsKeepsTheRest() {
        stackable();
        try {
            item(4330000, 3, 0);
            Item first = stack(10101, 80);
            Item second = stack(10102, 50);

            BagItemModule.gatherBag(chr, InvType.ETC, 0);

            assertEquals(STACK_MAX, first.getQuantity());
            assertEquals(30, second.getQuantity());
            assertSame(second, chr.getEtcInventory().getItemBySlot(10102));
        } finally {
            ItemData.getItems().remove(STACKED_ITEM);
        }
    }

    @Test
    public void aLockedStackIsNotMerged() {
        stackable();
        try {
            item(4330000, 3, 0);
            Item first = stack(10101, 30);
            Item locked = stack(10102, 40);
            locked.setPositionLocked(true);

            BagItemModule.gatherBag(chr, InvType.ETC, 0);

            assertEquals(30, first.getQuantity());
            assertEquals(40, locked.getQuantity());
        } finally {
            ItemData.getItems().remove(STACKED_ITEM);
        }
    }

    /** INVENTORY_OPERATION 8 (bag quantity: byte op, byte tab, short slot, int quantity) and 9 (bag remove: byte op, byte tab, short slot), as 145fec360 reads them. */
    @Test
    public void theMergeBytesFollowTheClientsReadOrder() {
        stackable();
        try {
            item(4330000, 3, 0);
            stack(10101, 30);
            stack(10103, 40);

            List<ItemOperation> ops = BagItemModule.gatherBag(chr, InvType.ETC, 0);

            assertBytes("9600 01 00 02000000 00"
                    + " 08 04 7527 46000000"
                    + " 09 04 7727", WvsContext.inventoryOperation(true, false, ops));
        } finally {
            ItemData.getItems().remove(STACKED_ITEM);
        }
    }
}
