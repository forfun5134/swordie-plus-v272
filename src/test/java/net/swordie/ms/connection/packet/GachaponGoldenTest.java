package net.swordie.ms.connection.packet;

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
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.gach.GachaponConstants;
import net.swordie.ms.world.gach.GachaponInfo;
import net.swordie.ms.world.gach.result.GachaponDlgType;
import net.swordie.ms.world.gach.result.GachaponOpenType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/** The gachapon window a used Gachapon Ticket opens and one spin, against GMS v272 (use-gachapon-tickets.txt). */
public class GachaponGoldenTest {

    private static final int CHAR_ID = 13115878;
    private static final int TICKET = 5220000;
    private static final int TICKET_SLOT = 3;
    private static final int CHAIR = 3019291;
    private static final int FILLER_CHAIR = 3010000;
    private static final int CHAIR_SLOT = 10;

    private static final List<String> GMS_MESSAGES = List.of(
            "Only the best from the new Gachapon!",
            "Step right up and play to win the best items in Maple World!",
            "There's a whole new Gachapon in town! Don't miss it!",
            "Let me take you on a Gachatastic adventure to Item Town!",
            "Items, equipment, and more, only in the new Gachapon!",
            "Take your chance to get some amazing items with a heaping helping of mystery!",
            "No wheels to spin, no hoops to jump, just a bunch of great Gachagoodies!");

    private static final List<Integer> FIRST_OPEN_FEATURED = List.of(2650011, 3010986, 2210166, 1662041, 3015482,
            1662131, 2892000, 1662155, 2740099, 2896006, 4330028, 3019609, 2896005, 3080018, 2437809);

    /** 12:14:03.563, the answer to GACHAPON_REQUEST 03 at 12:14:03.525. */
    private static final String GMS_TICKET_WINDOW = "B10900000724004F6E6C792074686520626573742066726F6D20746865206E6577204761636861706F6E213C00537465"
            + "7020726967687420757020616E6420706C617920746F2077696E207468652062657374206974656D7320696E204D6170"
            + "6C6520576F726C642134005468657265277320612077686F6C65206E6577204761636861706F6E20696E20746F776E21"
            + "20446F6E2774206D6973732069742138004C6574206D652074616B6520796F75206F6E20612047616368617461737469"
            + "6320616476656E7475726520746F204974656D20546F776E2135004974656D732C2065717569706D656E742C20616E64"
            + "206D6F72652C206F6E6C7920696E20746865206E6577204761636861706F6E214D0054616B6520796F7572206368616E"
            + "636520746F2067657420736F6D6520616D617A696E67206974656D73207769746820612068656170696E672068656C70"
            + "696E67206F66206D7973746572792148004E6F20776865656C7320746F207370696E2C206E6F20686F6F707320746F20"
            + "6A756D702C206A75737420612062756E6368206F66206772656174204761636861676F6F646965732100000F009B6F28"
            + "0000AAF12D000076B9210000595C1900003A032E0000B35C190000E0202C0000CB5C19000083CF29000086302C00002C"
            + "1242000059132E000085302C000052FF2E0000B1322500";

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(TICKET, InvType.CASH);
        register(CHAIR, InvType.INSTALL);
        register(FILLER_CHAIR, InvType.INSTALL);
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
        info.setSlotMax(invType == InvType.CASH ? 100 : 1);
        ItemData.addItemInfo(info);
    }

    @Test
    public void theTicketWindowIsGmsByteForByte() {
        OutPacket window = GachaponDlg.openGach(GachaponOpenType.HELD_TICKETS, GachaponDlgType.TOWN, GMS_MESSAGES,
                Collections.emptyList(), FIRST_OPEN_FEATURED);
        assertBytes(GMS_TICKET_WINDOW, window);
    }

    @Test
    public void theTicketWindowShowsTheGmsLinesAndFifteenPoolItems() {
        OutPacket window = new Char().getGachaponManager().encodeTicketWindow(0);
        String gmsHead = GMS_TICKET_WINDOW.replace(" ", "");
        gmsHead = gmsHead.substring(0, gmsHead.indexOf("00000F") + 6);
        String ours = hex(window).replace(" ", "");
        assertTrue(ours.startsWith(gmsHead));
        assertEquals(gmsHead.length() / 2 + GachaponConstants.FEATURED_ITEMS * 5, ours.length() / 2);
    }

    /**
     * 12:17:18.316, the eleventh spin, on the last ticket: Chair 3019291 into Setup slot 10. The inventory add's owner
     * text is empty (its first byte 0); GMS leaves the rest of that 13-byte buffer as it was (here C0 C0 C0 C0 96 C0
     * D1 C0 C0 C0 C0 C0), zeroed below.
     */
    @Test
    public void aSpinSendsWhatGmsSendsInItsOrder() {
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);
        for (int slot = 1; slot < CHAIR_SLOT; slot++) {
            chr.getInstallInventory().addItem(item(FILLER_CHAIR, InvType.INSTALL, slot, 1));
        }
        Item ticket = item(TICKET, InvType.CASH, TICKET_SLOT, 1);
        chr.getCashInventory().addItem(ticket);
        chr.getQuestManager().getQuests().put(GachaponConstants.LAST_REWARD_RECORD, started(
                GachaponConstants.LAST_REWARD_RECORD, "2650012"));
        chr.getQuestManager().getQuests().put(GachaponConstants.SPIN_COUNT_RECORD, started(
                GachaponConstants.SPIN_COUNT_RECORD, "10"));

        chr.getGachaponManager().spin(chr, GachaponDlgType.TOWN, ticket, new GachaponInfo.GachItem(CHAIR));

        List<String> expected = new ArrayList<>(List.of(
                "9600 00 00 01000000 00 00 03 0A00 02 1B122E00 00 008005BB46E61702 FFFFFFFF 01 01000000"
                        + " 00000000000000000000000000 0000 00 00000000",
                "B500 01 C5700000 00 00",
                "B500 01 C5700000 01 0700 33303139323931",
                "B500 01 04710000 01 0200 3131",
                "8804 E621C800",
                "B209 00 1B122E00 0100 02 1B122E00 00 008005BB46E61702 FFFFFFFF 00 01000000"
                        + " 00000000000000000000000000 0000 00 00000000",
                "EE04 08 01 1B122E00 01000000 00 FFFFFFFF",
                "9600 00 00 01000000 00 03 05 0300"));
        assertEquals(expected.size(), sent.size());
        for (int i = 0; i < expected.size(); i++) {
            assertBytes(expected.get(i), sent.get(i));
        }
    }

    private static Quest started(int id, String value) {
        Quest quest = new Quest(id, QuestStatus.Started);
        quest.setQrValue(value);
        return quest;
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(CHAR_ID);
        chr.setInstallInventory(new Inventory(InvType.INSTALL, 128));
        chr.setCashInventory(new Inventory(InvType.CASH, 128));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static Item item(int itemId, InvType invType, int slot, int quantity) {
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
        Field field = mock(Field.class);
        doAnswer(call -> sent.add(call.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        chr.setField(field);
        return sent;
    }
}
