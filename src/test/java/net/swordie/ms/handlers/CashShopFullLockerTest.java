package net.swordie.ms.handlers;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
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

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** A Cash Shop purchase into a full locker is refused before it's paid for, unless it adds to a stack there. */
public class CashShopFullLockerTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int SN = 10000000;
    private static final int ITEM = 5062000;
    private static final int PRICE = 900;
    private static final int NX = 10_000;
    private static final int OTHER_ITEM = 5150000;

    private Map<Integer, CommodityItem> commodities;
    private CommodityItem savedCommodity;
    private final Map<Integer, ItemInfo> savedItems = new HashMap<>();

    @Before @SuppressWarnings("unchecked") public void setUp() throws Exception {
        Field field = EtcData.class.getDeclaredField("commodityItems");
        field.setAccessible(true);
        commodities = (Map<Integer, CommodityItem>) field.get(null);
        var ci = new CommodityItem();
        ci.setSn(SN);
        ci.setItemId(ITEM);
        ci.setPrice(PRICE);
        ci.setCount(1);
        ci.setOnSale(true);
        ci.setWorlds(new int[]{WorldId.Bera.getVal()});
        savedCommodity = commodities.put(SN, ci);
        for (int id : new int[]{ITEM, OTHER_ITEM}) {
            var info = new ItemInfo();
            info.setItemId(id);
            info.setCash(true);
            info.setInvType(InvType.CASH);
            info.setSlotMax(100);
            savedItems.put(id, ItemData.getItems().put(id, info));
        }
        Item.setIdAssigner(mock(IdAssigner.class));
        CashItemInfo.setIdAssigner(mock(IdAssigner.class));
    }

    @After public void tearDown() {
        Item.setIdAssigner(null);
        CashItemInfo.setIdAssigner(null);
        if (savedCommodity == null) {
            commodities.remove(SN);
        } else {
            commodities.put(SN, savedCommodity);
        }
        savedItems.forEach((id, info) -> {
            if (info == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.getItems().put(id, info);
            }
        });
    }

    private static CashItemInfo lockerEntry(int itemId, FileTime expire) {
        var cii = new CashItemInfo();
        Item item = ItemData.getItemDeepCopy(itemId);
        item.setQuantity(1);
        item.setDateExpire(expire);
        cii.setItem(item);
        return cii;
    }

    private static Char buyer(Trunk trunk) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        World world = chr.getWorld();
        chr.getAccount().setTrunk(trunk);
        chr.getAccount().setNxCredit(NX);
        User user = new User();
        chr.setUser(user);
        Client client = new Client(new EmbeddedChannel(), new byte[4], new byte[4]) {
            @Override public World getWorld() { return world; }
        };
        client.setChr(chr);
        client.setUser(user);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    private static void buy(Char chr) {
        byte[] request = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).put((byte) CashItemType.Req_Buy.getVal())
                .put((byte) 0).putInt(1).put((byte) 0).put((byte) 0).putInt(SN).putInt(0).array();
        CashShopHandler.handleCashShopCashItemRequest(chr.getClient(), new InPacket(request));
    }

    @Test public void aBuyIntoAFullLockerIsRefusedBeforePaying() {
        Trunk trunk = new Trunk();
        for (int i = 0; i < GameConstants.MAX_LOCKER_SIZE; i++) {
            trunk.addCashItem(lockerEntry(OTHER_ITEM, FileTime.fromType(FileTime.Type.MAX_TIME)));
        }
        Char chr = buyer(trunk);

        buy(chr);

        assertEquals(NX, chr.getAccount().getNxCredit());
        assertEquals(GameConstants.MAX_LOCKER_SIZE, trunk.getLocker().size());
    }

    @Test public void aBuyThatAddsToAStackInAFullLockerGoesThrough() {
        Trunk trunk = new Trunk();
        for (int i = 0; i < GameConstants.MAX_LOCKER_SIZE - 1; i++) {
            trunk.addCashItem(lockerEntry(OTHER_ITEM, FileTime.fromType(FileTime.Type.MAX_TIME)));
        }
        CashItemInfo stack = lockerEntry(ITEM, FileTime.fromType(FileTime.Type.MAX_TIME));
        trunk.addCashItem(stack);
        Char chr = buyer(trunk);

        buy(chr);

        assertEquals(NX - PRICE, chr.getAccount().getNxCredit());
        assertEquals(GameConstants.MAX_LOCKER_SIZE, trunk.getLocker().size());
        assertEquals(2, stack.getItem().getQuantity());
    }
}
