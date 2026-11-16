package net.swordie.ms.life;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.util.*;

import static org.junit.Assert.assertEquals;

/** Summoned familiars follow their owner through a warp with one FAMILIAR_ENTER_FIELD, not one per familiar. */
public class FamiliarWarpTest {

    @Rule
    public HeroicTestDatabase db = new HeroicTestDatabase();

    private static Familiar familiar(Char chr, int id, int template) {
        var f = new Familiar();
        f.setId(id);
        f.setFamiliarID(template);
        f.setChr(chr);
        f.setOptions(new int[]{0, 0});
        return f;
    }

    @Test
    public void summonedFamiliarsEnterTheNewFieldOnce() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        List<OutPacket> sent = new ArrayList<>();
        var channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        chr.setClient(client);
        client.setFieldTestGate(true);
        try {
            var fcm = chr.getFamiliarCodexManager();
            var snail = familiar(chr, 1, 9960000);
            var spore = familiar(chr, 2, 9960002);
            fcm.setFamiliars(new HashSet<>(List.of(snail, spore)));
            fcm.setActiveFamiliars(new int[]{1, 2, 0});
            var field = new Field(100000000);
            chr.setField(field);
            field.getChars().add(chr);
            fcm.summonFamiliars(EnterType.NoAnimation);
            field.removeFamiliar(snail);
            field.removeFamiliar(spore);
            sent.clear();

            snail.reenterFieldAfterWarp(chr);
            spore.reenterFieldAfterWarp(chr);

            long entries = sent.stream().filter(p -> p.getHeader() == OutHeader.FAMILIAR_ENTER_FIELD.getValue()).count();
            assertEquals(1, entries);
            assertEquals(2, field.getFamiliarsByChrId(chr.getId()).size());
        } finally {
            chr.setClient(null);
        }
    }
}
