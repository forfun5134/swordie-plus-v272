package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * v272 sends the Custom Title as In 1314: the window's SAVE (0x14330e660) writes the title, its Install slot and the
 * text; a title dragged onto the Custom Title (0x144c10730) writes the Custom Title, its slot, the title and its slot.
 */
public class CustomTitleHandlerTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int CUSTOM_TITLE_SLOT = 1;
    private static final int TITLE_SLOT = 2;
    private static final int MVP_RED = 3700625;
    private static final String RECORD_MAX_TIME = "008005BB46E61702";

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final List<Packet> sent = new ArrayList<>();
    private Char chr;

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    @Before
    public void connect() {
        chr = WorldTestUtil.player(WorldType.Normal);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.getInstallInventory().setSlots(24);
    }

    private void give(int itemId, int slot) {
        Item item = new Item();
        item.setId(itemId);
        item.setItemId(itemId);
        item.setQuantity(1);
        item.setBagIndex(slot);
        chr.getInstallInventory().addItem(item);
    }

    private static InPacket save(int titleId, int slot, String text) {
        OutPacket out = new OutPacket();
        out.encodeInt(titleId);
        out.encodeInt(slot);
        out.encodeString(text);
        return new InPacket(out.getData());
    }

    private static InPacket drag(int customTitleId, int customSlot, int titleId, int titleSlot) {
        OutPacket out = new OutPacket();
        out.encodeInt(customTitleId);
        out.encodeInt(customSlot);
        out.encodeInt(titleId);
        out.encodeInt(titleSlot);
        return new InPacket(out.getData());
    }

    private OutPacket reply() {
        for (int i = sent.size() - 1; i >= 0; i--) {
            byte[] data = sent.get(i).getData();
            if (new InPacket(data).decodeShort() == OutHeader.SET_USER_CUSTOM_TITLE.getValue()) {
                OutPacket copy = new OutPacket();
                copy.encodeArr(data);
                return copy;
            }
        }
        fail("no SET_USER_CUSTOM_TITLE was sent");
        return null;
    }

    private String record(String key) {
        return chr.getQuestManager().getOrCreateQuestById(QuestConstants.CUSTOM_TITLE_QUEST_ID).getProperty(key);
    }

    @Test
    public void theRequestIsTheV272Number() {
        assertEquals(1314, InHeader.SET_USER_CUSTOM_TITLE_REQUEST.getValue());
    }

    @Test
    public void saveSetsTheTitleAsLookAndStatsWithTheText() {
        give(ItemConstants.CUSTOM_TITLE_ITEM_ID, CUSTOM_TITLE_SLOT);
        give(MVP_RED, TITLE_SLOT);
        InPacket request = save(MVP_RED, TITLE_SLOT, "MVP Red");

        CustomTitleHandler.handleSetUserCustomTitleRequest(chr, request);

        assertEquals(0, request.getUnreadAmount());
        assertEquals(String.valueOf(MVP_RED), record("Look"));
        assertEquals(String.valueOf(MVP_RED), record("Stat"));
        assertEquals("MVP Red", record("Title"));
        assertBytes("EB02" + "91773800" + "91773800" + "0700" + "4D5650205265 64" + RECORD_MAX_TIME + "00000000", reply());
    }

    @Test
    public void draggingATitleOntoTheCustomTitleKeepsTheText() {
        give(ItemConstants.CUSTOM_BOOST_TITLE_ITEM_ID, CUSTOM_TITLE_SLOT);
        give(MVP_RED, TITLE_SLOT);
        chr.getQuestManager().getOrCreateQuestById(QuestConstants.CUSTOM_TITLE_QUEST_ID).setProperty("Title", "Keep");
        InPacket request = drag(ItemConstants.CUSTOM_BOOST_TITLE_ITEM_ID, CUSTOM_TITLE_SLOT, MVP_RED, TITLE_SLOT);

        CustomTitleHandler.handleSetUserCustomTitleRequest(chr, request);

        assertEquals(0, request.getUnreadAmount());
        assertEquals(String.valueOf(MVP_RED), record("Stat"));
        assertBytes("EB02" + "91773800" + "91773800" + "0400" + "4B656570" + RECORD_MAX_TIME + "00000000", reply());
    }

    @Test
    public void withoutACustomTitleTheSaveIsRefusedAsCannotBeUsed() {
        give(MVP_RED, TITLE_SLOT);

        CustomTitleHandler.handleSetUserCustomTitleRequest(chr, save(MVP_RED, TITLE_SLOT, "MVP Red"));

        assertNull(record("Title"));
        assertBytes("EB02" + "00000000" + "00000000" + "0000" + RECORD_MAX_TIME + "01000000" + "01000000", reply());
    }

    @Test
    public void aTitleThatIsNotInTheSlotIsRefused() {
        give(ItemConstants.CUSTOM_TITLE_ITEM_ID, CUSTOM_TITLE_SLOT);
        give(MVP_RED, TITLE_SLOT);

        CustomTitleHandler.handleSetUserCustomTitleRequest(chr, save(MVP_RED, CUSTOM_TITLE_SLOT, "MVP Red"));

        assertNull(record("Title"));
        assertBytes("EB02" + "00000000" + "00000000" + "0000" + RECORD_MAX_TIME + "01000000" + "01000000", reply());
    }

    @Test
    public void textOverTwentyBytesIsRefused() {
        give(ItemConstants.CUSTOM_TITLE_ITEM_ID, CUSTOM_TITLE_SLOT);
        give(MVP_RED, TITLE_SLOT);

        CustomTitleHandler.handleSetUserCustomTitleRequest(chr, save(MVP_RED, TITLE_SLOT, "x".repeat(21)));

        assertNull(record("Title"));
    }
}
