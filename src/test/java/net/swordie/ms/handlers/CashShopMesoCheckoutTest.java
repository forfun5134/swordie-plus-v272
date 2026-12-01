package net.swordie.ms.handlers;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CashShopMesoCheckoutTest {
    private static final int UNKNOWN_OFFER = 1;

    private final List<OutPacket> sent = new ArrayList<>();
    private Client client;
    private Char chr;

    @Before
    public void setUp() {
        client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add((OutPacket) packet);
            }
        };
        chr = mock(Char.class);
        when(chr.getUser()).thenReturn(mock(User.class));
        when(chr.getAccount()).thenReturn(mock(Account.class));
    }

    @Test
    public void refusedCheckoutIsFollowedByTheBalance() {
        CashShopHandler.handleBuyNormal(client, checkout(UNKNOWN_OFFER), chr);

        assertReplyThenBalance(CashItemType.Res_BuyNormal_Failed);
    }

    @Test
    public void malformedCheckoutIsFollowedByTheBalance() {
        CashShopHandler.handleBuyNormal(client, new InPacket(new byte[]{1}), chr);

        assertReplyThenBalance(CashItemType.Res_BuyNormal_Failed);
    }

    private void assertReplyThenBalance(CashItemType reply) {
        assertEquals(2, sent.size());
        assertEquals(OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue(), sent.get(0).getHeader());
        assertEquals(reply.getVal(), sent.get(0).getData()[2]);
        assertEquals(OutHeader.CASH_SHOP_QUERY_CASH_RESULT.getValue(), sent.get(1).getHeader());
    }

    private static InPacket checkout(int offer) {
        var out = new OutPacket();
        out.encodeInt(offer);
        return new InPacket(out.getData());
    }
}
