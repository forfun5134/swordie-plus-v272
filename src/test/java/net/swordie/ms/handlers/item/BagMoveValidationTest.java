package net.swordie.ms.handlers.item;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.enums.BagItemInventoryOperation;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mockStatic;

/**
 * Bag moves only go between real slots: the item's own bag slot, a slot inside a bag the character has (within its
 * size), and a tab slot from 1 to the tab's size. Anything else changes nothing and only unlocks the client.
 */
public class BagMoveValidationTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private static final int TITLE_BAG = 3080018;
    private static final int CHAIR = 3010000;
    private static final int BAG_SLOTS = 24;
    private static final int BAG_SLOT_1 = 10101;
    private static final int BAG_SLOT_2 = 10102;
    private static final int TAB_SLOTS = 48;
    private static final int INSTALL = InvType.INSTALL.getVal();
    private final byte[] seed = {(byte) 0xBC, 0x51, 0x42, (byte) 0xF2};
    private EmbeddedChannel channel;
    private Char chr;
    private MockedStatic<ItemData> items;
    private Item bag;
    private Item inBag;
    private Item loose;

    @Before public void setup() {
        var template = WorldTestUtil.player(WorldType.Reboot);
        chr = new Char();
        chr.setAvatarData(template.getAvatarData());
        chr.setAccount(template.getAccount());
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        channel = new EmbeddedChannel(new PacketEncoder());
        Client client = new Client(channel, seed.clone(), new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);
        chr.setClient(client);
        client.setFieldTestGate(true);

        bag = item(TITLE_BAG, 8, 0);
        inBag = item(CHAIR, BAG_SLOT_1, 0);
        loose = item(CHAIR, 3, -1);
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bag, inBag, loose)));
        chr.getInstallInventory().setSlots(TAB_SLOTS);
        var info = new ItemInfo();
        info.setItemId(TITLE_BAG);
        info.putSpecStat(SpecStat.slotCount, BAG_SLOTS);
        items = mockStatic(ItemData.class);
        items.when(() -> ItemData.getItemInfoByID(TITLE_BAG)).thenReturn(info);
    }

    @After public void cleanup() {
        items.close();
        if (channel != null) {
            channel.finishAndReleaseAll();
        }
    }

    private static Item item(int itemId, int slot, int bagItemIndex) {
        var item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.INSTALL, false, Item.Type.ITEM);
        item.setQuantity(1);
        item.setBagItemIndex(bagItemIndex);
        return item;
    }

    private void bagToBag(int from, int to, int invType) {
        ByteBuffer b = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0).putInt(from).putInt(to).putInt(invType);
        InventoryHandler.handleUserBagToBagItem(chr, new InPacket(b.array()));
    }

    private void popOrPush(BagItemInventoryOperation op, int invType, int bagPos, int invPos) {
        ByteBuffer b = ByteBuffer.allocate(15).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0).putInt(op.getVal()).put((byte) invType);
        if (op != BagItemInventoryOperation.AddToBagFirstPos) {
            b.putInt(bagPos);
        }
        if (op != BagItemInventoryOperation.RemoveFromBagFirstPos) {
            b.putShort((short) invPos);
        }
        InventoryHandler.handleUserPopOrPushBagItemToInven(chr, new InPacket(b.array()));
    }

    private List<Integer> headers() {
        var result = new ArrayList<Integer>();
        ByteBuf frame;
        while ((frame = channel.readOutbound()) != null) {
            try {
                frame.skipBytes(4);
                byte[] plain = new byte[frame.readableBytes()];
                frame.readBytes(plain);
                MapleCrypto.encInit(seed[0], plain, true);
                MapleCrypto.getNewIv(seed);
                result.add(((plain[1] & 0xff) << 8) | (plain[0] & 0xff));
            } finally {
                frame.release();
            }
        }
        return result;
    }

    private void assertOnlyUnlocked() {
        assertEquals(List.of(OutHeader.EXCL_REQUEST.getValue() & 0xffff), headers());
        assertEquals(BAG_SLOT_1, inBag.getBagIndex());
        assertEquals(0, inBag.getBagItemIndex());
        assertEquals(3, loose.getBagIndex());
        assertEquals(-1, loose.getBagItemIndex());
        assertEquals(8, bag.getBagIndex());
    }

    @Test public void tabSlotIsNoBagSlotToMoveFrom() {
        bagToBag(3, BAG_SLOT_2, INSTALL);
        assertOnlyUnlocked();
    }

    @Test public void bagMoveIntoABagTheCharacterDoesNotHave() {
        bagToBag(BAG_SLOT_1, 10401, INSTALL);
        assertOnlyUnlocked();
    }

    @Test public void bagMovePastTheBagsLastSlot() {
        bagToBag(BAG_SLOT_1, 10100 + BAG_SLOTS + 1, INSTALL);
        assertOnlyUnlocked();
    }

    @Test public void unknownTabIsRefusedWithoutAnError() {
        bagToBag(BAG_SLOT_1, BAG_SLOT_2, 99);
        assertOnlyUnlocked();
        popOrPush(BagItemInventoryOperation.RemoveFromBag, 99, BAG_SLOT_1, 4);
        assertOnlyUnlocked();
    }

    @Test public void bagMoveInsideTheBagWorks() {
        bagToBag(BAG_SLOT_1, BAG_SLOT_2, INSTALL);
        assertEquals(BAG_SLOT_2, inBag.getBagIndex());
        assertEquals(0, inBag.getBagItemIndex());
    }

    @Test public void popToSlotZeroOrPastTheTab() {
        popOrPush(BagItemInventoryOperation.RemoveFromBag, INSTALL, BAG_SLOT_1, 0);
        assertOnlyUnlocked();
        popOrPush(BagItemInventoryOperation.RemoveFromBag, INSTALL, BAG_SLOT_1, TAB_SLOTS + 1);
        assertOnlyUnlocked();
    }

    @Test public void popOfAnItemThatIsNotInABag() {
        popOrPush(BagItemInventoryOperation.RemoveFromBag, INSTALL, 3, 4);
        assertOnlyUnlocked();
    }

    @Test public void popOntoTheBagItselfIsRefused() {
        popOrPush(BagItemInventoryOperation.RemoveFromBag, INSTALL, BAG_SLOT_1, 8);
        assertOnlyUnlocked();
    }

    @Test public void popToAnEmptyTabSlotWorks() {
        popOrPush(BagItemInventoryOperation.RemoveFromBag, INSTALL, BAG_SLOT_1, 4);
        assertEquals(4, inBag.getBagIndex());
        assertEquals(-1, inBag.getBagItemIndex());
    }

    @Test public void pushPastTheBagsLastSlot() {
        popOrPush(BagItemInventoryOperation.AddToBag, INSTALL, 10100 + BAG_SLOTS + 1, 3);
        assertOnlyUnlocked();
    }

    @Test public void pushOfAnItemAlreadyInABag() {
        popOrPush(BagItemInventoryOperation.AddToBag, INSTALL, BAG_SLOT_2, BAG_SLOT_1);
        assertOnlyUnlocked();
    }

    @Test public void bagCannotGoIntoABag() {
        popOrPush(BagItemInventoryOperation.AddToBag, INSTALL, BAG_SLOT_2, 8);
        assertOnlyUnlocked();
    }
}
