package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ItemLinkedChatTest {

    private static final int ITEM_SUBTYPE = 1;
    private static final int OTHER_SUBTYPE = 2;
    private static final int SLOT = 5;
    private static final int ITEM_ID = 2000000;
    private static final int CHAR_ID = 77;

    private Char chr;
    private Field field;
    private Inventory consume;

    @Before
    public void aCharacterWithAnItemInTheBag() {
        chr = mock(Char.class);
        field = mock(Field.class);
        consume = mock(Inventory.class);
        Client client = mock(Client.class);
        when(chr.getId()).thenReturn(CHAR_ID);
        when(chr.getField()).thenReturn(field);
        when(chr.getClient()).thenReturn(client);
        when(chr.getInventoryByType(InvType.CONSUME)).thenReturn(consume);
        Item potion = new Item();
        potion.setItemId(ITEM_ID);
        potion.setType(Item.Type.ITEM);
        when(consume.getItemBySlot(SLOT)).thenReturn(potion);
    }

    private static InPacket link(int subType, int invType, int pos) {
        OutPacket out = new OutPacket();
        out.encodeInt(0);
        out.encodeString("look at this");
        out.encodeByte(0);
        out.encodeInt(subType);
        out.encodeInt(invType);
        out.encodeInt(pos);
        return new InPacket(out.getData());
    }

    @Test
    public void anItemLinkReachesEveryoneInTheMap() {
        ChatHandler.handleUserItemLinkedChat(chr, link(ITEM_SUBTYPE, InvType.CONSUME.getVal(), SLOT));

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        assertEquals(OutHeader.ITEM_LINKED_CHAT.getValue(), sent.getValue().getHeader());
    }

    @Test
    public void aLinkToAnEmptySlotIsRefused() {
        ChatHandler.handleUserItemLinkedChat(chr, link(ITEM_SUBTYPE, InvType.CONSUME.getVal(), SLOT + 1));

        verify(chr).chatMessage("Could not find that item.");
        verify(field, never()).broadcastPacket(org.mockito.ArgumentMatchers.any(OutPacket.class));
    }

    @Test
    public void anAchievementLinkIsAnsweredNotSupported() {
        ChatHandler.handleUserItemLinkedChat(chr, link(OTHER_SUBTYPE, 0, 0));

        verify(chr).chatMessage("This is currently not supported.");
        verify(chr, never()).chatMessage("Could not find that item.");
    }
}
