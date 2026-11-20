package net.swordie.ms.handlers.item;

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
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.scripts.ScriptInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.connection.db.IdAssigner;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;

/** How GMS answers item uses: the inventory change carries no answer, an empty stat change does. */
public class ItemUseAnswerGoldenTest {

    private static final int GOLD_BEACH_ENTRY_PASS = 2030046;
    private static final int SUBWAY_TRANS_TICKET = 2030028;

    @Before
    public void assignIds() {
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void clearIds() {
        Item.setIdAssigner(null);
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, 48));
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

    private static Item scroll(int itemId, int slot, int quantity) {
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    /** 2026-11-08 0733 Channel 1.txt 07:49:54.400 and .484: 2030046 from slot 16, 9 left. */
    @Test
    public void aPortalScrollAnswersAfterTheStackGoesDown() {
        Char chr = newChar();
        Item item = scroll(GOLD_BEACH_ENTRY_PASS, 16, 10);
        List<OutPacket> sent = listen(chr);

        ItemHandler.spendPortalScroll(chr, item);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 01 02 1000 09000000", sent.get(0));
        assertBytes("A400 01 00 01 0000000000000000 00 00", sent.get(1));
    }

    /** 2026-11-09 2146 Channel 1.txt 21:49:36.116 and .211: 2030028, the last one, from slot 35. */
    @Test
    public void theLastPortalScrollIsRemovedWithoutAnAnswer() {
        Char chr = newChar();
        Item item = scroll(SUBWAY_TRANS_TICKET, 35, 1);
        List<OutPacket> sent = listen(chr);

        ItemHandler.spendPortalScroll(chr, item);

        assertEquals(2, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 02 2300", sent.get(0));
        assertBytes("A400 01 00 01 0000000000000000 00 00", sent.get(1));
    }

    /**
     * Item Uses.txt 13:52:24.991 to 13:52:25.019: the script's dialog, then the empty stat change and the unlock; the
     * v272 unlock carries an int, -1 (lethe-friend 2016 Channel 1 20:31:44.578).
     */
    @Test
    public void aScriptItemIsAnsweredOnceByAnEmptyStatChangeAndTheUnlock() {
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);

        chr.awaitItemUseAnswer();
        chr.dispose();
        chr.dispose();

        assertEquals(3, sent.size());
        assertBytes("A400 01 00 01 0000000000000000 00 00", sent.get(0));
        assertBytes("2706", sent.get(1));
        assertBytes("B100 FFFFFFFF", sent.get(2));
        assertFalse(chr.answerPendingItemUse());
    }

    /** 2026-11-09 2146 Channel 1.txt 21:49:36.116: a script taking an item answers no request, so the removal carries 0. */
    @Test
    public void anItemTakenByARunningScriptCarriesNoAnswer() {
        Char chr = newChar();
        Item ticket = scroll(SUBWAY_TRANS_TICKET, 35, 1);
        chr.getConsumeInventory().addItem(ticket);
        List<OutPacket> sent = listen(chr);
        ScriptInfo running = new ScriptInfo(ScriptType.Npc, null, 0, "test");
        running.setActive(true);
        chr.getScriptManager().getScripts().put(ScriptType.Npc, running);

        chr.consumeItem(ticket, 1);

        assertEquals(1, sent.size());
        assertBytes("9600 00 00 01 00 00 00 00 03 02 2300", sent.get(0));
    }

    @Test
    public void anItemTakenWithoutAScriptKeepsTheAnswer() {
        Char chr = newChar();
        Item ticket = scroll(SUBWAY_TRANS_TICKET, 35, 1);
        chr.getConsumeInventory().addItem(ticket);
        List<OutPacket> sent = listen(chr);

        chr.consumeItem(ticket, 1);

        assertBytes("9600 01 00 01 00 00 00 00 03 02 2300", sent.get(0));
    }
}
