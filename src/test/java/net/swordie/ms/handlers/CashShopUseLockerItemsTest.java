package net.swordie.ms.handlers;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * Use 1 / Use All on locker boxes (Surprise Style Box): the click opens the reveal window and only the gachapon result
 * closes it (272 0x14608b810), so every request gets one, empty when nothing opened.
 */
public class CashShopUseLockerItemsTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int BOX = ItemConstants.SURPRISE_STYLE_BOX;
    private static final int OTHER = 5150000;
    private static final byte USE_LOCKER_ITEMS = 0x4c;
    private static final short LOCKER = (short) OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue();
    private static final short LOCK = (short) OutHeader.CASH_SHOP_REQUEST_LOCK_RESULT.getValue();
    private static final short REVEAL = (short) OutHeader.CASH_GACHAPON_RESULT.getValue();
    private static final short SURPRISE = (short) OutHeader.CASH_SHOP_SURPRISE_ITEM_RESULT.getValue();

    private ItemInfo savedBox, savedOther;
    private final List<Packet> sent = new ArrayList<>();

    @Before public void setUp() {
        savedBox = ItemData.getItems().put(BOX, info(BOX));
        savedOther = ItemData.getItems().put(OTHER, info(OTHER));
        Item.setIdAssigner(mock(IdAssigner.class));
        CashItemInfo.setIdAssigner(mock(IdAssigner.class));
    }

    @After public void tearDown() {
        Item.setIdAssigner(null);
        CashItemInfo.setIdAssigner(null);
        restore(BOX, savedBox);
        restore(OTHER, savedOther);
    }

    private static ItemInfo info(int id) {
        var info = new ItemInfo();
        info.setItemId(id);
        info.setCash(true);
        info.setInvType(InvType.CASH);
        info.setSlotMax(100);
        return info;
    }

    private static void restore(int id, ItemInfo info) {
        if (info == null) {
            ItemData.getItems().remove(id);
        } else {
            ItemData.getItems().put(id, info);
        }
    }

    private static CashItemInfo stack(int itemId, int quantity, long sn) {
        var cii = new CashItemInfo();
        Item item = ItemData.getItemDeepCopy(itemId);
        item.setQuantity(quantity);
        item.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        item.setId(sn);
        cii.setItem(item);
        return cii;
    }

    private static Trunk fullLockerWithBoxes(CashItemInfo boxes) {
        Trunk trunk = new Trunk();
        for (int i = 0; i < GameConstants.MAX_LOCKER_SIZE - 1; i++) {
            trunk.addCashItem(stack(OTHER, 1, 100 + i));
        }
        trunk.addCashItem(boxes);
        return trunk;
    }

    private Char player(Trunk trunk) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        World world = chr.getWorld();
        chr.getAccount().setTrunk(trunk);
        User user = new User();
        chr.setUser(user);
        chr.getAccount().setUser(user);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return world; }
            @Override public void write(Packet packet) { sent.add(packet); }
        };
        client.setChr(chr);
        client.setUser(user);
        chr.setClient(client);
        return chr;
    }

    /** 1 type, 1 from Cash Inventory, 4 box, 4 n, n x (8 sn, 4, 4 count). */
    private static InPacket use(long sn, int count) {
        OutPacket out = new OutPacket();
        out.encodeByte(USE_LOCKER_ITEMS);
        out.encodeByte(0);
        out.encodeInt(BOX);
        out.encodeInt(1);
        out.encodeLong(sn);
        out.encodeInt(0);
        out.encodeInt(count);
        return new InPacket(out.getData());
    }

    private List<Short> headers() {
        return sent.stream().map(p -> new InPacket(p.getData()).decodeShort()).toList();
    }

    private static int revealed(Packet reveal) {
        InPacket in = new InPacket(reveal.getData());
        in.decodeShort();
        in.decodeShort();
        assertEquals(BOX, in.decodeInt());
        return in.decodeInt();
    }

    @Test public void aClickOnUsedUpBoxesStillAnswersTheRevealWindow() {
        Trunk trunk = new Trunk();
        trunk.addCashItem(stack(OTHER, 1, 11));
        Char chr = player(trunk);

        CashShopHandler.handleCashShopCashItemRequest(chr.getClient(), use(22, 5));

        assertEquals(List.of(LOCKER, LOCK, REVEAL), headers());
        assertEquals(0, revealed(sent.get(2)));
        assertEquals(1, trunk.getLocker().size());
    }

    @Test public void useAllOnAFullLockerAnswersTheWindowThenSaysSo() {
        CashItemInfo boxes = stack(BOX, 5, 22);
        Trunk trunk = fullLockerWithBoxes(boxes);
        Char chr = player(trunk);

        CashShopHandler.handleCashShopCashItemRequest(chr.getClient(), use(22, 5));

        assertEquals(List.of(LOCKER, LOCK, REVEAL, LOCKER), headers());
        assertEquals(0, revealed(sent.get(2)));
        InPacket notice = new InPacket(sent.get(3).getData());
        notice.decodeShort();
        assertEquals(CashItemType.Res_Buy_Failed.getVal(), notice.decodeByte());
        assertEquals(CashItemType.BuyFailed_TooManyCashItems.getVal(), notice.decodeByte());
        assertEquals(5, boxes.getQuantity());
        assertEquals(GameConstants.MAX_LOCKER_SIZE, trunk.getLocker().size());
    }

    /** 272 0x1423ad670: sub-type 0xc5 + reason fails the single open; reason 63 shows the too many Cash Items text. */
    @Test public void theSingleOpenOnAFullLockerFailsWithTheV272SubType() {
        Char chr = player(fullLockerWithBoxes(stack(BOX, 5, 22)));
        OutPacket out = new OutPacket();
        out.encodeLong(22);

        CashShopHandler.handleCashShopSurpriseItemOpen(chr, new InPacket(out.getData()));

        assertEquals(List.of(SURPRISE, LOCK), headers());
        InPacket failed = new InPacket(sent.get(0).getData());
        failed.decodeShort();
        assertEquals(0xc5, failed.decodeByte() & 0xff);
        assertEquals(CashItemType.BuyFailed_TooManyCashItems.getVal(), failed.decodeByte());
    }
}
