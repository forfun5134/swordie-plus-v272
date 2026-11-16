package net.swordie.ms.client.character.quest;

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
import net.swordie.ms.client.character.quest.reward.QuestItemReward;
import net.swordie.ms.client.character.quest.reward.QuestMoneyReward;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** A quest that takes or gives items or mesos sends what it takes and what it gives as two inventory updates. */
public class QuestExchangeGoldenTest {

    private static final int QUEST = 990001;
    private static final int FILLER = 4000000;
    private static final int QUEST_ITEM = 4033632;
    private static final String EMPTY_INVENTORY_UPDATE = "9600 00 00 00000000 00";

    private ItemInfo savedFiller;
    private ItemInfo savedQuestItem;

    @Before
    public void register() {
        savedFiller = ItemData.getItems().get(FILLER);
        savedQuestItem = ItemData.getItems().get(QUEST_ITEM);
        registerItem(FILLER);
        registerItem(QUEST_ITEM);
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void restore() {
        Item.setIdAssigner(null);
        restoreItem(FILLER, savedFiller);
        restoreItem(QUEST_ITEM, savedQuestItem);
        QuestData.getBaseQuests().remove(QUEST);
    }

    private static void registerItem(int itemId) {
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(InvType.ETC);
        info.setSlotMax(9999);
        ItemData.addItemInfo(info);
    }

    private static void restoreItem(int itemId, ItemInfo info) {
        if (info == null) {
            ItemData.getItems().remove(itemId);
        } else {
            ItemData.getItems().put(itemId, info);
        }
    }

    private static QuestInfo quest() {
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(QUEST);
        QuestData.getBaseQuests().put(QUEST, qi);
        return qi;
    }

    private static QuestItemReward item(int itemId, int quantity, int status) {
        QuestItemReward reward = new QuestItemReward();
        reward.setId(itemId);
        reward.setQuantity((short) quantity);
        reward.setStatus(status);
        return reward;
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setMoney(5_000_000);
        chr.setId(1000001);
        chr.setEtcInventory(new Inventory(InvType.ETC, 128));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static Item stack(int itemId, int slot) {
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.ETC, false, Item.Type.ITEM);
        item.setQuantity(1);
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

    private static List<OutPacket> inventoryUpdates(List<OutPacket> sent) {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.INVENTORY_OPERATION.getValue())
                .collect(Collectors.toList());
    }

    /** 2026-11-08 0733 Channel 1.txt 07:37:31.011: starting quest 2958 sends an empty update, then the item it gives. */
    @Test
    public void startingAQuestSendsWhatItTakesThenWhatItGives() {
        QuestInfo qi = quest();
        qi.setHiddenInQuestLog(true);
        qi.addReward(item(QUEST_ITEM, 1, 0));
        Char chr = newChar();
        for (int slot = 1; slot < 10; slot++) {
            chr.getEtcInventory().addItem(stack(FILLER, slot));
        }
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().addQuest(new Quest(QUEST, QuestStatus.Started));

        List<OutPacket> updates = inventoryUpdates(sent);
        assertEquals(2, updates.size());
        assertBytes(EMPTY_INVENTORY_UPDATE, updates.get(0));
        assertBytes("9600 00 00 01 00 00 00 00 00 04 0A00 02 608C3D00 00 008005BB46E61702 FFFFFFFF 01 01000000"
                + " 00000000000000000000000000 0000 00 00000000", updates.get(1));
        assertEquals(sent.get(0), updates.get(0));
        assertEquals(sent.get(1), updates.get(1));
    }

    /** 2026-11-08 0733 Channel 1.txt 07:37:32.535 and .575: completing quest 2958 takes the item, then sends an empty update. */
    @Test
    public void completingAQuestSendsWhatItTakesThenAnEmptyUpdate() {
        quest().addReward(item(QUEST_ITEM, -1, 1));
        Char chr = newChar();
        chr.getEtcInventory().addItem(stack(QUEST_ITEM, 10));
        chr.getQuestManager().getQuests().put(QUEST, new Quest(QUEST, QuestStatus.Started));
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().completeQuest(QUEST);

        List<OutPacket> updates = inventoryUpdates(sent);
        assertEquals(2, updates.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 04 0A00", updates.get(0));
        assertBytes(EMPTY_INVENTORY_UPDATE, updates.get(1));
        assertEquals(sent.get(0), updates.get(0));
    }

    /**
     * 2026-11-08 0800 Channel 1.txt 08:05:04.701 and .789: quest 3300 takes 1,000 mesos: the mesos change, two empty
     * inventory updates, then the mesos notice.
     */
    @Test
    public void aQuestTakingMesosSendsBothUpdatesAndTheNotice() {
        quest().addReward(new QuestMoneyReward(-1000, 1));
        Char chr = newChar();
        chr.getQuestManager().getQuests().put(QUEST, new Quest(QUEST, QuestStatus.Started));
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().completeQuest(QUEST);

        assertEquals(OutHeader.STAT_CHANGED.getValue(), sent.get(0).getHeader());
        assertBytes(EMPTY_INVENTORY_UPDATE, sent.get(1));
        assertBytes(EMPTY_INVENTORY_UPDATE, sent.get(2));
        assertBytes("B500 06 18FCFFFFFFFFFFFF FFFFFFFF", sent.get(3));
        assertEquals(4_999_000, chr.getAvatarData().getCharacterStat().getMoney());
    }

    @Test
    public void aQuestWithoutItemsOrMesosSendsNoInventoryUpdate() {
        quest();
        Char chr = newChar();
        chr.getQuestManager().getQuests().put(QUEST, new Quest(QUEST, QuestStatus.Started));
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().completeQuest(QUEST);

        assertEquals(0, inventoryUpdates(sent).size());
    }
}
