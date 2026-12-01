package net.swordie.ms.connection.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.shop.cashshop.BeautyCatalog;
import org.junit.Rule;
import org.junit.Test;

import java.io.StringReader;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mockStatic;

public class BeautyCatalogTransportTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    @Test public void realDispatchAndDefaultFilterAdmitBothRequestsAndEncryptedReplies() throws Exception {
        var catalog = BeautyCatalog.read(new StringReader("5150040.male=all\n5150040.female=all\n"), 1,
                new BeautyCatalog.Styles() {
                    public List<Integer> all(boolean hair) { return List.of(30000); }
                    public boolean exists(int style) { return style == 30000; }
                });
        byte[] seed = {(byte) 0xbc, 0x51, 0x42, (byte) 0xf2};
        var handler = new ChannelHandler(false);
        var channel = new EmbeddedChannel(new PacketEncoder(), handler);
        var client = new Client(channel, seed.clone(), new byte[4]);
        var chr = new Char() { @Override public String getName() { return "BeautyTransport"; } };
        chr.setClient(client);
        chr.setInCashShop(true);
        client.setChr(chr);
        client.setFieldTestGate(true);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        var field = ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        @SuppressWarnings("unchecked") var handlers = (Map<InHeader, Method>) field.get(null);
        InHeader[] headers = {InHeader.CASH_SHOP_BEAUTY_DATA_REQUEST, InHeader.CASH_SHOP_BEAUTY_CATALOG_REQUEST};
        Method[] methods = {
                CashShopHandler.class.getMethod("handleBeautyDataRequest", Char.class, InPacket.class),
                CashShopHandler.class.getMethod("handleBeautyCatalogRequest", Char.class, InPacket.class)
        };
        Method[] previous = new Method[2];
        for (int i = 0; i < 2; i++) {
            assertEquals(headers[i], methods[i].getAnnotation(Handler.class).op());
            previous[i] = handlers.put(headers[i], methods[i]);
        }
        try (var mocked = mockStatic(BeautyCatalog.class)) {
            mocked.when(BeautyCatalog::get).thenReturn(catalog);
            for (int i = 0; i < 2; i++) {
                var request = new OutPacket(headers[i].getValue());
                if (i == 0) { request.encodeInt(5150040); request.encodeInt(0); }
                request.encodeLong(0);
                handler.channelRead0(channel.pipeline().context(handler), new InPacket(request.getData()));
                ByteBuf wire = channel.readOutbound();
                assertNotNull("Beauty request/reply was blocked: " + headers[i], wire);
                try {
                    wire.skipBytes(4);
                    byte[] plain = new byte[wire.readableBytes()];
                    wire.readBytes(plain);
                    MapleCrypto.encInit(seed[0], plain, true);
                    MapleCrypto.getNewIv(seed);
                    assertArrayEquals((i == 0 ? CCashShop.beautyData(catalog, 5150040)
                            : CCashShop.beautyCatalog(catalog, true)).getData(), plain);
                } finally { wire.release(); }
                // Truncated bodies don't read past the packet or send partial records.
                handler.channelRead0(channel.pipeline().context(handler),
                        new InPacket(new OutPacket(headers[i].getValue()).getData()));
                assertNull(channel.readOutbound());
                chr.setInCashShop(false);
                handler.channelRead0(channel.pipeline().context(handler), new InPacket(request.getData()));
                assertNull("Field sessions must not use Cash Shop Beauty handlers", channel.readOutbound());
                chr.setInCashShop(true);
            }
            var unrelated = new OutPacket(OutHeader.MESSAGE);
            unrelated.encodeByte(127);
            client.write(unrelated);
            assertNull("Unverified packets must still be blocked", channel.readOutbound());
        } finally {
            for (int i = 0; i < 2; i++) {
                if (previous[i] == null) handlers.remove(headers[i]); else handlers.put(headers[i], previous[i]);
            }
            channel.pipeline().remove(handler);
            channel.finishAndReleaseAll();
        }
    }
}
