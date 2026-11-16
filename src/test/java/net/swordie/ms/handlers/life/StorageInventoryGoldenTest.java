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
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.life.modules.NpcHandlerModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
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

/** Storing and taking out items: the inventory changes carry no answer, the storage result answers the request. */
public class StorageInventoryGoldenTest {

    private static final int WHITE_POTION = 2000006;
    private static final int ETC_ITEM = 4000732;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(WHITE_POTION, InvType.CONSUME);
        register(ETC_ITEM, InvType.ETC);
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

    private static Trunk emptyTrunk(Char chr) {
        Trunk trunk = new Trunk(48);
        trunk.setChr(chr);
        trunk.setItems(new ArrayList<>());
        return trunk;
    }

    private static InPacket request(String hex) {
        OutPacket body = new OutPacket();
        for (String b : hex.split(" ")) {
            body.encodeByte((byte) Integer.parseInt(b, 16));
        }
        return new InPacket(body.getData());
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

    /** 2026-11-09 2105 Channel 1.txt 21:10:11.473 and .525: one of the six potions in slot 1 goes into storage. */
    @Test
    public void storingPartOfAStackLowersItWithoutAnAnswer() {
        Char chr = newChar();
        chr.getConsumeInventory().addItem(stack(WHITE_POTION, InvType.CONSUME, 1, 6));
        List<OutPacket> sent = listen(chr);

        NpcHandlerModule.handleTrunkPutItem(request("01 00 86 84 1E 00 01 00 00 00"), chr, emptyTrunk(chr));

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 01 02 0100 05000000", sent.get(0));
    }

    /** 2026-11-09 2105 Channel 1.txt 21:09:57.050 and .093: the whole stack in slot 1 goes into storage. */
    @Test
    public void storingAWholeStackRemovesItWithoutAnAnswer() {
        Char chr = newChar();
        chr.getConsumeInventory().addItem(stack(WHITE_POTION, InvType.CONSUME, 1, 6));
        List<OutPacket> sent = listen(chr);

        NpcHandlerModule.handleTrunkPutItem(request("01 00 86 84 1E 00 06 00 00 00"), chr, emptyTrunk(chr));

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 02 0100", sent.get(0));
    }

    /** 2026-11-09 2105 Channel 1.txt 21:10:08.339 and .382: the first etc item comes out into slot 1. */
    @Test
    public void takingAnItemOutAddsItWithoutAnAnswer() {
        Char chr = newChar();
        Trunk trunk = emptyTrunk(chr);
        trunk.addItem(stack(ETC_ITEM, InvType.ETC, 1, 1), 1);
        List<OutPacket> sent = listen(chr);

        NpcHandlerModule.handleTrunkGetItem(request("04 00 01 00 00 00"), chr, trunk);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 00 04 0100 02 DC0B3D00 00 008005BB46E61702 FFFFFFFF 01 01000000"
                + " 00000000000000000000000000 0000 00 00000000", sent.get(0));
    }
}
