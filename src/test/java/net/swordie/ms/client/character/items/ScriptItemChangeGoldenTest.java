package net.swordie.ms.client.character.items;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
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

/** A script's item changes carry no answer to the client's request: GMS answers the item use or dialog separately. */
public class ScriptItemChangeGoldenTest {

    private static final int SCRIPT_BOX = 2830545;
    private static final int STAR_SPECK = 4037446;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(SCRIPT_BOX, InvType.CONSUME);
        register(STAR_SPECK, InvType.ETC);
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
        item.setId(slot);
        return item;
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

    /** Item Uses.txt 13:51:52.612: the box goes from 59 to 58 in slot 77, Star Specks from 2566 to 2567 in slot 56. */
    @Test
    public void aScriptsStackChangesCarryNoAnswer() {
        Char chr = newChar();
        chr.getConsumeInventory().addItem(stack(SCRIPT_BOX, InvType.CONSUME, 77, 59));
        chr.getEtcInventory().addItem(stack(STAR_SPECK, InvType.ETC, 56, 2566));
        List<OutPacket> sent = listen(chr);

        chr.consumeItem(SCRIPT_BOX, 1, false);
        chr.addItemToInventory(STAR_SPECK, 1, FileTime.MAX_TIME(), false);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 01 02 4D00 3A000000", sent.get(0));
        assertBytes("9600 00 00 01 00 00 00 00 01 04 3800 070A0000", sent.get(1));
    }

    @Test
    public void aGivenItemIsAnnouncedOnce() {
        Char chr = newChar();
        chr.getEtcInventory().addItem(stack(STAR_SPECK, InvType.ETC, 56, 2566));
        List<OutPacket> sent = listen(chr);

        chr.addItemToInventory(STAR_SPECK, 3);

        assertEquals(1, sent.size());
        assertBytes("9600 01 00 01 00 00 00 00 01 04 3800 090A0000", sent.get(0));
    }

    @Test
    public void consumingSpansStacksAndStopsWhenNoneAreLeft() {
        Char chr = newChar();
        chr.getEtcInventory().addItem(stack(STAR_SPECK, InvType.ETC, 1, 2));
        chr.getEtcInventory().addItem(stack(STAR_SPECK, InvType.ETC, 2, 2));
        List<OutPacket> sent = listen(chr);

        chr.consumeItem(STAR_SPECK, 5, false);

        assertEquals(2, sent.size());
        assertEquals(null, chr.getEtcInventory().getItemByItemID(STAR_SPECK));
    }
}
