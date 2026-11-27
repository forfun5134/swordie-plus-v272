package net.swordie.ms.world.shop;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * An NPC shop row's stock (GMS: the Monster Park shop's 2,000,000,000 and a weapon shop's 1,000,000 go down by what
 * the character bought and stay down on the next visit): a buy past it is refused before paying, what was bought is
 * kept for the next visit and shown as the stock left, and the stock is full again after the daily reset.
 */
public class ShopStockTest {

    private static final int SHOP = 9071001;
    private static final int POTION = 2023126;
    private static final int ETC = 4000000;
    private static final long MESOS = 5_000_000_000L;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();
    private static final Instant DAY_ONE = Instant.parse("2026-11-25T12:00:00Z");

    private final Map<Integer, Map<Integer, Long>> rows = new HashMap<>();
    private final Map<Integer, LocalDate> rowDays = new HashMap<>();
    private ShopPurchases.Store previous;

    @Before
    public void setUp() {
        register(POTION, InvType.CONSUME);
        register(ETC, InvType.ETC);
        Item.setIdAssigner(mock(IdAssigner.class));
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(DAY_ONE, ZoneOffset.UTC));
        previous = ShopPurchases.setStore(new ShopPurchases.Store() {
            @Override
            public Map<Integer, Long> load(int charId, int shopId, LocalDate day) {
                Map<Integer, Long> bought = new HashMap<>(rows.getOrDefault(shopId, Map.of()));
                bought.keySet().removeIf(itemId -> !day.equals(rowDays.get(itemId)));
                return bought;
            }

            @Override
            public boolean add(int charId, int shopId, int itemId, long quantity, LocalDate day) {
                Map<Integer, Long> shopRows = rows.computeIfAbsent(shopId, k -> new HashMap<>());
                if (!day.equals(rowDays.put(itemId, day))) {
                    shopRows.remove(itemId);
                }
                shopRows.merge(itemId, quantity, Long::sum);
                return true;
            }
        });
    }

    @After
    public void tearDown() {
        ShopPurchases.setStore(previous);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        Item.setIdAssigner(null);
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.getItems().put(id, info);
            }
        });
    }

    private void register(int itemId, InvType invType) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(invType);
        info.setSlotMax(9999);
        ItemData.addItemInfo(info);
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setMoney(MESOS);
        chr.setId(1000001);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, 128));
        chr.setEtcInventory(new Inventory(InvType.ETC, 128));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static NpcShopDlg shop(int stock) {
        NpcShopDlg nsd = new NpcShopDlg();
        nsd.setShopID(SHOP);
        nsd.setItems(new ArrayList<>());
        NpcShopItem nsi = new NpcShopItem();
        nsi.setItemID(POTION);
        nsi.setPrice(100);
        nsi.setQuantity((short) 1);
        nsi.setBuyLimit(stock);
        nsd.addItem(nsi);
        return nsd;
    }

    private static InPacket buy(int index, int itemId, int quantity) {
        return new InPacket(ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN).putShort((short) index)
                .putInt(itemId).putInt(quantity).array());
    }

    private static List<OutPacket> listen(Char chr) {
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return sent;
    }

    private static byte[] last(List<OutPacket> sent, OutHeader header) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            byte[] data = sent.get(i).getData();
            if (ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getShort() == header.getValue()) {
                return data;
            }
        }
        throw new AssertionError("no " + header);
    }

    private static int intAt(byte[] data, int offset) {
        return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(offset);
    }

    @Test
    public void aBuyOfMoreThanTheStockIsRefusedBeforePaying() {
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);

        ShopModule.handleShopBuy(chr, buy(0, POTION, 6), shop(5));

        assertEquals(MESOS, chr.getMoney());
        assertEquals(0, chr.getConsumeInventory().getItems().size());
        byte[] refusal = last(sent, OutHeader.SHOP_RESULT);
        assertEquals(1, refusal[2]); // the vendor doesn't have enough in stock
        assertEquals(POTION, intAt(refusal, 3));
    }

    @Test
    public void whatWasBoughtStaysOffTheStockOnTheNextVisit() {
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);

        ShopModule.handleShopBuy(chr, buy(0, POTION, 3), shop(5));
        byte[] answer = last(sent, OutHeader.SHOP_RESULT);
        assertEquals(POTION, intAt(answer, 4));
        assertEquals(2, intAt(answer, 8));
        assertEquals(MESOS - 300, chr.getMoney());

        ShopModule.handleShopBuy(chr, buy(0, POTION, 3), shop(5));
        assertEquals("only 2 are left to this character", MESOS - 300, chr.getMoney());

        ShopModule.handleShopBuy(chr, buy(0, POTION, 2), shop(5));
        assertEquals(MESOS - 500, chr.getMoney());
        assertEquals(5L, (long) rows.get(SHOP).get(POTION));

        byte[] open = ShopDlg.openShop(chr, 0, shop(5)).getData();
        // header, npc, no pet, 4 + 4 + "" + 4, item count, then the row: stock left, index, item, tab, stock
        int row = 2 + 4 + 1 + 4 + 4 + 2 + 4 + 2;
        assertEquals(0, intAt(open, row));
        assertEquals(POTION, intAt(open, row + 8));
        assertEquals(5, intAt(open, row + 16));
    }

    @Test
    public void theStockIsFullAgainAfterTheDailyReset() {
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);
        ShopModule.handleShopBuy(chr, buy(0, POTION, 5), shop(5));
        ShopModule.handleShopBuy(chr, buy(0, POTION, 1), shop(5));
        assertEquals(MESOS - 500, chr.getMoney());

        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-11-26T00:00:00Z"), ZoneOffset.UTC));
        int row = 2 + 4 + 1 + 4 + 4 + 2 + 4 + 2;
        assertEquals(5, intAt(ShopDlg.openShop(chr, 0, shop(5)).getData(), row));
        ShopModule.handleShopBuy(chr, buy(0, POTION, 5), shop(5));

        assertEquals(MESOS - 1000, chr.getMoney());
        assertEquals(0, intAt(last(sent, OutHeader.SHOP_RESULT), 8));
        assertEquals(5L, (long) rows.get(SHOP).get(POTION));
    }

    @Test
    public void aBuyBackOfASaleOverTwoBillionCostsWhatTheSalePaid() {
        Char chr = newChar();
        listen(chr);
        Item sold = new Item(ETC, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                Item.Type.ITEM);
        sold.setQuantity(1);
        chr.addItemToBuyBack(sold, 4_000_000_000L);
        NpcShopDlg nsd = shop(5);

        ShopModule.handleShopBuy(chr, buy(nsd.getItems().size(), ETC, 1), nsd);

        assertEquals(MESOS - 4_000_000_000L, chr.getMoney());
        assertTrue(chr.getBuyBack().isEmpty());
    }
}
