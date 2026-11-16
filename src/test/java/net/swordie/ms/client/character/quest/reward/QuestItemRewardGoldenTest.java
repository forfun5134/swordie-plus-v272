package net.swordie.ms.client.character.quest.reward;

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

/** A quest's items come and go without answering the request: the quest result answers it. */
public class QuestItemRewardGoldenTest {

    private static final int FILLER = 4000000;
    private static final int QUEST_ITEM = 4033632;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(FILLER);
        register(QUEST_ITEM);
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

    private void register(int itemId) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(InvType.ETC);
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

    private static QuestItemReward reward(int itemId, int quantity) {
        QuestItemReward reward = new QuestItemReward();
        reward.setId(itemId);
        reward.setQuantity((short) quantity);
        return reward;
    }

    /** 2026-11-08 0733 Channel 1.txt 07:37:30.875 and 07:37:31.011: quest 2958 hands its item into etc slot 10. */
    @Test
    public void aQuestItemIsGivenWithoutAnAnswer() {
        Char chr = newChar();
        for (int slot = 1; slot < 10; slot++) {
            chr.getEtcInventory().addItem(stack(FILLER, InvType.ETC, slot, 1));
        }
        List<OutPacket> sent = listen(chr);

        reward(QUEST_ITEM, 1).giveReward(chr);

        assertEquals(1, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 00 04 0A00 02 608C3D00 00 008005BB46E61702 FFFFFFFF 01 01000000"
                + " 00000000000000000000000000 0000 00 00000000", sent.get(0));
    }

    /** 2026-11-08 0733 Channel 1.txt 07:37:32.494 and .535: completing quest 2958 takes the item back from etc slot 10. */
    @Test
    public void aQuestItemIsTakenWithoutAnAnswer() {
        Char chr = newChar();
        chr.getEtcInventory().addItem(stack(QUEST_ITEM, InvType.ETC, 10, 1));
        List<OutPacket> sent = listen(chr);

        reward(QUEST_ITEM, -1).giveReward(chr);

        assertEquals(1, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 04 0A00", sent.get(0));
    }
}
