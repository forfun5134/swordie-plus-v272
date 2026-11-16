package net.swordie.ms.handlers.life;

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
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** Buying and selling at a shop: the inventory change carries no answer, the shop result answers the request. */
public class ShopInventoryGoldenTest {

    private static final int FILLER = 2000000;
    private static final int SHOP_POTION = 2210049;
    private static final int ETC_ITEM = 4000732;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(FILLER, InvType.CONSUME, 0);
        register(SHOP_POTION, InvType.CONSUME, 0);
        register(ETC_ITEM, InvType.ETC, 1);
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void restoreItems() {
        Item.setIdAssigner(null);
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.getItems().put(id, info);
            }
        });
    }

    private void register(int itemId, InvType invType, int price) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(invType);
        info.setSlotMax(9999);
        info.setPrice(price);
        ItemData.addItemInfo(info);
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setMoney(1_000_000);
        chr.setId(1000001);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, 128));
        chr.setEtcInventory(new Inventory(InvType.ETC, 128));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static Item stack(int itemId, InvType invType, int slot, int quantity) {
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), invType, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        item.setId(1000 + slot);
        return item;
    }

    private static NpcShopDlg shopSelling(int... itemIds) {
        NpcShopDlg nsd = new NpcShopDlg();
        nsd.setItems(new ArrayList<>());
        for (int itemId : itemIds) {
            NpcShopItem nsi = new NpcShopItem();
            nsi.setItemID(itemId);
            nsi.setPrice(2000);
            nsi.setQuantity((short) 1);
            nsd.addItem(nsi);
        }
        return nsd;
    }

    private static InPacket request(String hex) {
        OutPacket body = new OutPacket();
        for (String b : hex.split(" ")) {
            body.encodeByte((byte) Integer.parseInt(b, 16));
        }
        return new InPacket(body.getData());
    }

    private static void assertStatChangeWithoutAnAnswer(OutPacket packet) {
        byte[] data = packet.getData();
        assertEquals((byte) OutHeader.STAT_CHANGED.getValue(), data[0]);
        assertEquals(0, data[2]);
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

    /** 2026-11-09 2137 Channel 1 (2).txt 21:37:57.321 to .464: five of the third row, into use slot 30, after the mesos. */
    @Test
    public void aPurchaseAddsTheItemWithoutAnAnswer() {
        Char chr = newChar();
        for (int slot = 1; slot < 30; slot++) {
            chr.getConsumeInventory().addItem(stack(FILLER, InvType.CONSUME, slot, 1));
        }
        List<OutPacket> sent = listen(chr);

        ShopModule.handleShopBuy(chr, request("02 00 01 B9 21 00 05 00 00 00"), shopSelling(FILLER, FILLER, SHOP_POTION));

        assertEquals(3, sent.size());
        assertStatChangeWithoutAnAnswer(sent.get(0));
        assertBytes("9600 00 00 01 00 00 00 00 00 02 1E00 02 01B92100 00 008005BB46E61702 FFFFFFFF 01 05000000"
                + " 00000000000000000000000000 0000 00 00000000", sent.get(1));
    }

    /** 2026-11-09 2137 Channel 1 (2).txt 21:38:11.175 and .216: the etc item in slot 1 sold, then the mesos. */
    @Test
    public void aSaleRemovesTheItemWithoutAnAnswer() {
        Char chr = newChar();
        chr.getEtcInventory().addItem(stack(ETC_ITEM, InvType.ETC, 1, 1));
        List<OutPacket> sent = listen(chr);

        ShopModule.handleShopSell(chr, request("01 00 DC 0B 3D 00 01 00 00 00"), shopSelling(FILLER));

        assertEquals(3, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 04 0100", sent.get(0));
        assertStatChangeWithoutAnAnswer(sent.get(1));
    }
}
