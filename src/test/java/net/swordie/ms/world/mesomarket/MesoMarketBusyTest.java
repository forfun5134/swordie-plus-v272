package net.swordie.ms.world.mesomarket;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.social.miniroom.MiniRoom;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A character in a trade, shop or storage can't open the Meso Market (Quick Move included) or use its window. */
public class MesoMarketBusyTest {
    private Char chr;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        when(chr.isOnline()).thenReturn(true);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getLevel()).thenReturn((short) 200);
        when(chr.getMiniRoom()).thenReturn(mock(MiniRoom.class));
    }

    @Test
    public void aRequestFromATradeIsRefused() {
        MesoMarket.handle(chr, MesoMarketType.SELL, new MesoMarketRecord());

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(sent.capture());
        // type 2 sell, twice, then status 15 failed
        assertTrue(PacketBytes.hex(sent.getValue()).replace(" ", "").startsWith("6D03" + "02000000" + "02000000"
                + "0F000000"));
        verify(chr).chatMessage("Close the trade, shop or storage first.");
        verify(chr).dispose();
    }

    @Test
    public void openingFromATradeShowsNoWindow() {
        MesoMarket.open(chr);

        verify(chr, never()).write(any());
        verify(chr).chatMessage("Close the trade, shop or storage first.");
        verify(chr).dispose();
    }

    @Test
    public void openingFromStorageShowsNoWindow() {
        when(chr.getMiniRoom()).thenReturn(null);
        when(chr.isInTrunk()).thenReturn(true);

        MesoMarket.open(chr);

        verify(chr, never()).write(any());
        verify(chr).dispose();
    }
}
