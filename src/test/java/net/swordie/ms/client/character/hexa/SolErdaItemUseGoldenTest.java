package net.swordie.ms.client.character.hexa;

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
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.HexaPacket;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * Sol Erda energy (2637338) used from the "how many?" box, GMS v272 use-items.txt 12:23:58.338 (x1, no Sol Erda
 * record yet) and 12:24:09.705 (x3): the item removed, the 1489 record key by key, then HEXA_MATRIX_ITEM_USE_RESULT
 * with the energy; no chat line.
 */
public class SolErdaItemUseGoldenTest {

    private static final int ENERGY_ITEM = 2637338;
    private static final int SLOT = 39;

    /** v272 Etc.wz HexaCore.img solErda/0: solErdaExp 1000 for 2637338 */
    private static final int ENERGY = 1000;

    private ItemInfo saved;
    private Integer savedEnergy;

    @Before
    public void registerItem() throws ReflectiveOperationException {
        saved = ItemData.getItems().get(ENERGY_ITEM);
        ItemInfo info = new ItemInfo();
        info.setItemId(ENERGY_ITEM);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(9999);
        ItemData.addItemInfo(info);
        Item.setIdAssigner(mock(IdAssigner.class));
        HexaCoreData.getEnergyItemValue(ENERGY_ITEM);
        savedEnergy = energyItems().put(ENERGY_ITEM, ENERGY);
    }

    @After
    public void restoreItem() throws ReflectiveOperationException {
        Item.setIdAssigner(null);
        if (saved == null) {
            ItemData.getItems().remove(ENERGY_ITEM);
        } else {
            ItemData.getItems().put(ENERGY_ITEM, saved);
        }
        if (savedEnergy == null) {
            energyItems().remove(ENERGY_ITEM);
        } else {
            energyItems().put(ENERGY_ITEM, savedEnergy);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> energyItems() throws ReflectiveOperationException {
        Field field = HexaCoreData.class.getDeclaredField("energyItems");
        field.setAccessible(true);
        return (Map<Integer, Integer>) field.get(null);
    }

    private static Char sixthJobChar(int quantity) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setLevel(260);
        chr.setId(1000001);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, 128));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(HexaConstants.SIXTH_JOB_QUEST,
                new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed));
        if (quantity > 0) {
            Item item = new Item(ENERGY_ITEM, SLOT, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
            item.setQuantity(quantity);
            item.setId(SLOT);
            chr.getConsumeInventory().addItem(item);
        }
        return chr;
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

    @Test
    public void oneItemWithNoRecordYet() {
        Char chr = sixthJobChar(1);
        List<OutPacket> sent = listen(chr);

        HexaModule.useEnergyItems(chr, ENERGY_ITEM, 1);

        assertEquals(4, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 02 2700", sent.get(0));
        assertBytes("B500 0D D1050000 0300 303D31", sent.get(1));
        assertBytes("B500 0D D1050000 0A00 303D313B306578703D30", sent.get(2));
        assertBytes("6202 00000000 E8030000", sent.get(3));
    }

    @Test
    public void threeItemsSendOneRecordWhenTheEnergyKeyStays() {
        Char chr = sixthJobChar(3);
        chr.getQuestManager().getOrCreateExRecord(HexaConstants.SOL_ERDA_QUEST).setQrValue("0=1;0exp=0");
        List<OutPacket> sent = listen(chr);

        HexaModule.useEnergyItems(chr, ENERGY_ITEM, 3);

        assertEquals(3, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 02 2700", sent.get(0));
        assertBytes("B500 0D D1050000 0A00 303D343B306578703D30", sent.get(1));
        assertBytes("6202 00000000 B80B0000", sent.get(2));
    }

    @Test
    public void withoutTheSixthJobOnlyTheResultUnlocks() {
        Char chr = sixthJobChar(1);
        chr.getQuestManager().getQuests().remove(HexaConstants.SIXTH_JOB_QUEST);
        List<OutPacket> sent = listen(chr);

        HexaModule.useEnergyItems(chr, ENERGY_ITEM, 1);

        assertEquals(1, sent.size());
        assertBytes("6202 04000000", sent.get(0));
        assertEquals(1, chr.getConsumeInventory().getItemByItemID(ENERGY_ITEM).getQuantity());
    }

    @Test
    public void aFullSolErdaOnlyTheResultUnlocks() {
        Char chr = sixthJobChar(1);
        int max = HexaCoreData.getSolErdaSlotMax(260);
        chr.getQuestManager().getOrCreateExRecord(HexaConstants.SOL_ERDA_QUEST).setQrValue("0=" + max + ";0exp=0");
        List<OutPacket> sent = listen(chr);

        HexaModule.useEnergyItems(chr, ENERGY_ITEM, 1);

        assertEquals(1, sent.size());
        assertBytes("6202 05000000", sent.get(0));
    }

    @Test
    public void resultBytes() {
        assertBytes("6202 00000000 E8030000", HexaPacket.itemUseResult(SolErdaItemUseResult.SUCCESS, 1000));
        assertBytes("6202 05000000", HexaPacket.itemUseResult(SolErdaItemUseResult.SOL_ERDA_FULL, 0));
    }
}
