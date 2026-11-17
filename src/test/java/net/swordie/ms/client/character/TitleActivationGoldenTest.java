package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** What GMS sends around a title being worn: the title window records, the item sent again as it was and as it is now, and the entry date. */
public class TitleActivationGoldenTest {

    private static final int TITLE = 3700703;
    private static final long TITLE_EXPIRY_INTS = 0x62A4060001DDB5A9L;
    private static final String TITLE_BUNDLE = "02 DF773800 00 0006A462A9B5DD01 FFFFFFFF 01 01000000 00000000000000000000000000 0000";
    private static final String NICK_ITEM_CHANGED = "A602";
    private static final String REFRESH = "9600 00 00 02000000 00 03 03 0100 00 03 0100 " + TITLE_BUNDLE;

    @Before
    public void assignIds() {
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void clearIds() {
        Item.setIdAssigner(null);
    }

    private static Char player(List<OutPacket> sent, int wornTitle) {
        Char chr = new Char();
        chr.setSkills(java.util.Set.of());
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(1000001);
        chr.setInstallInventory(new Inventory(InvType.INSTALL, 128));
        Item item = new Item(TITLE, 1, -1, new FileTime(TITLE_EXPIRY_INTS, true), InvType.INSTALL, false, Item.Type.ITEM);
        item.setQuantity(1);
        chr.getInstallInventory().addItem(item);
        chr.setNickItem(wornTitle);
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
        sent.clear();
        return chr;
    }

    private static String questEx(int key, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
        return String.format("B500 0D %02X%02X%02X%02X %02X%02X %s", key & 0xFF, (key >> 8) & 0xFF, (key >> 16) & 0xFF,
                key >>> 24, bytes.length & 0xFF, bytes.length >> 8, asciiHex(bytes));
    }

    private static String asciiHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    /** 2026-11-07 1912 Channel 1.txt 19:19:36.982: a title put on in the middle of a map, nothing worn before. */
    @Test
    public void aTitleWornMidMapIsPrecededByTheTitleWindowRecords() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent, 0);

        chr.wearTitle(TITLE);

        assertEquals(11, sent.size());
        assertBytes(questEx(19019, "date=0;id=3700703;expired=1;slotpos=0"), sent.get(0));
        assertBytes(questEx(19019, "date=2027/02/05 19:45:00:000;id=3700703;expired=1;slotpos=0"), sent.get(1));
        assertBytes(questEx(19019, "date=2027/02/05 19:45:00:000;id=3700703;expired=1;slotpos=1"), sent.get(2));
        assertBytes(questEx(19019, "date=2027/02/05 19:45:00:000;id=3700703;expired=0;slotpos=1"), sent.get(3));
        assertBytes(REFRESH + " 01 00000000", sent.get(4));
        assertBytes("D901 00000000", sent.get(5));
        assertBytes(NICK_ITEM_CHANGED + " 00000000 00000000 DF773800", sent.get(6));
        assertBytes(questEx(TitleActivation.PRESET_RECORD, "0=3700703;mig=1"), sent.get(10));
    }

    /** 2026-11-07 2015 Channel 1.txt 20:15:16.631: the worn title sent as it was (0) and then as it is (1), the date last. */
    @Test
    public void aTitleWornAtMapEntryIsSentTwiceAndEndsWithTheDate() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent, TITLE);
        TitleActivation.syncPreset(chr);
        sent.clear();
        chr.setLastFieldSwitchTime();

        chr.wearTitle(TITLE);

        assertEquals(8, sent.size());
        assertBytes(REFRESH + " 00 00000000", sent.get(0));
        assertBytes(REFRESH + " 01 00000000", sent.get(1));
        assertBytes("D901 00000000", sent.get(2));
        assertBytes(NICK_ITEM_CHANGED + " 00000000 DF773800 DF773800", sent.get(3));
        assertTrue(hex(sent.get(7)).replace(" ", "").startsWith("B5000DA3070000" + "1100" + asciiHex("date=".getBytes(StandardCharsets.US_ASCII))));
    }

    /** 2026-11-07 2015 Channel 1.txt 20:15:16.631: QuestEx 1955 "date=261108041516". */
    @Test
    public void theEntryDateIsTheServerClockInTwelveDigits() {
        Char chr = player(new ArrayList<>(), 0);

        assertEquals("date=261108041516", TitleActivation.entryValue(chr, LocalDateTime.of(2026, 11, 8, 4, 15, 16)));
    }

    /** 2026-11-15 1622 Channel 1.txt 16:22:54.688 (field entry, title kept) and 2356 Channel 1 23:59:22.953 (worn mid-map). */
    @Test
    public void aTitleChangeIsDrawnWithThePreviousAndTheNewTitle() {
        assertBytes(NICK_ITEM_CHANGED + " 00000000 DF773800 DF773800", WvsContext.nickItemChanged(TITLE, TITLE));
        assertBytes(NICK_ITEM_CHANGED + " 00000000 00000000 DF773800", WvsContext.nickItemChanged(0, TITLE));
    }

    /** 2026-11-15 1622 Channel 1.txt: "0=3700703;mig=1" before SET_FIELD with a title; 2229: "mig=1" without one. */
    @Test
    public void thePresetRecordGoesOutAtEveryLoginAndOnAWearOnlyWhenItChanges() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent, TITLE);

        TitleActivation.sendPreset(chr);
        TitleActivation.sendPreset(chr);
        TitleActivation.syncPreset(chr);

        assertEquals(2, sent.size());
        assertBytes(questEx(TitleActivation.PRESET_RECORD, "0=3700703;mig=1"), sent.get(0));
        assertBytes(questEx(TitleActivation.PRESET_RECORD, "0=3700703;mig=1"), sent.get(1));
        assertEquals("mig=1", TitleActivation.presetValue(0, false));
    }
}
