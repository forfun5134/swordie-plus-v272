package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** 272 0x145f37a90 sends a Use AP Reset Scroll (2501000-2501999) as In 347: 4 tick, 2 slot, 4 item. */
public class AbilityResetItemRequestTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int AP_RESET_SCROLL = 2501000;
    private static final short SLOT = 1;

    @Test public void theUseScrollResetsTheStatsToFourAndAnswers() {
        assertEquals(347, InHeader.USER_ABILITY_RESET_ITEM_USE_REQUEST.getValue());
        List<Packet> sent = new ArrayList<>();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setJob(100);
        chr.setStat(Stat.level, 30);
        chr.setStat(Stat.str, 50);
        chr.setStat(Stat.dex, 4);
        chr.setStat(Stat.inte, 4);
        chr.setStat(Stat.luk, 4);
        chr.getConsumeInventory().setSlots(24);
        Item scroll = new Item();
        scroll.setId(1);
        scroll.setItemId(AP_RESET_SCROLL);
        scroll.setQuantity(2);
        scroll.setBagIndex(SLOT);
        chr.getConsumeInventory().addItem(scroll);

        OutPacket out = new OutPacket();
        out.encodeInt(123456);
        out.encodeShort(SLOT);
        out.encodeInt(AP_RESET_SCROLL);
        InPacket request = new InPacket(out.getData());
        ItemHandler.handleUserAbilityResetItemUseRequest(chr, request);

        assertEquals(0, request.getUnreadAmount());
        assertEquals(4, chr.getStat(Stat.str));
        assertEquals(46, chr.getStat(Stat.ap));
        assertEquals(1, scroll.getQuantity());
        assertTrue(sent.stream().anyMatch(p -> new InPacket(p.getData()).decodeShort() == OutHeader.ABILITY_RESET_ITEM_RESULT.getValue()));
    }
}
