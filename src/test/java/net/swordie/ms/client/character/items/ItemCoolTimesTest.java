package net.swordie.ms.client.character.items;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Quanah World's consumable cooldowns (friend v272 logs c, Quanah World Bosses.txt). */
public class ItemCoolTimesTest {

    private static final int ELIXIR = 2000004;
    private static final int EXTREME_BLUE = 2023127;
    private static final int EXP_BUFF = 2024249;
    private static final int ALCHEMY_EXP_POTION = 2003617;
    private static final int QUANAH_SECONDS = 9;

    private static Char character() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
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

    /** 22:08:02.210 2023127 and 22:08:03.545 2024249 start, both end together on the 22:08:15.329 tick, first used first. */
    @Test
    public void eachItemCoolsOnItsOwnAndEndsInUseOrder() {
        ItemCoolTimes times = new ItemCoolTimes();
        assertTrue(times.start(EXTREME_BLUE, QUANAH_SECONDS, 0));
        assertTrue(times.start(EXP_BUFF, QUANAH_SECONDS, 1_335));
        assertTrue(times.isCooling(EXTREME_BLUE));
        assertFalse(times.isCooling(ELIXIR));

        assertEquals(Set.of(), times.expire(8_999));
        assertEquals(List.of(EXTREME_BLUE, EXP_BUFF), new ArrayList<>(times.expire(13_119)));
        assertFalse(times.isCooling(EXTREME_BLUE));
    }

    /** 22:36:22.317: the alchemy EXP potion is used without a cooldown. */
    @Test
    public void theAlchemyExpPotionHasNoCooldown() {
        ItemCoolTimes times = new ItemCoolTimes();
        assertFalse(times.start(ALCHEMY_EXP_POTION, QUANAH_SECONDS, 0));
        assertFalse(times.isCooling(ALCHEMY_EXP_POTION));
    }

    @Test
    public void outsideQuanahNothingCools() {
        ItemCoolTimes times = new ItemCoolTimes();
        assertFalse(times.start(ELIXIR, ItemCoolTimes.secondsFor(new Char()), 0));
        assertFalse(times.isCooling(ELIXIR));
    }

    /** 22:28:07.204: a pet's Elixir inside the cooldown gets an empty stat change and the unlock, nothing else. */
    @Test
    public void aUseInsideTheCooldownIsAnsweredAndRefused() {
        Char chr = character();
        List<OutPacket> sent = listen(chr);
        chr.getItemCoolTimes().start(ELIXIR, QUANAH_SECONDS, System.currentTimeMillis());

        assertTrue(chr.getItemCoolTimes().refuse(chr, ELIXIR));
        assertFalse(chr.getItemCoolTimes().refuse(chr, EXTREME_BLUE));

        assertEquals(2, sent.size());
        assertBytes("A400 01 00 01 0000000000000000 00 00", sent.get(0));
        assertBytes("2606", sent.get(1));
    }

    /** 22:08:27.791: the tick that finds the Elixir's cooldown over sends its end once. */
    @Test
    public void theTickSendsTheEndOnce() {
        Char chr = character();
        List<OutPacket> sent = listen(chr);
        chr.getItemCoolTimes().start(ELIXIR, QUANAH_SECONDS, 0);

        chr.getItemCoolTimes().tick(chr, 8_000);
        chr.getItemCoolTimes().tick(chr, 9_000);
        chr.getItemCoolTimes().tick(chr, 9_250);

        assertEquals(1, sent.size());
        assertBytes("2C01 01 84841E00 0000000000000000", sent.get(0));
    }
}
