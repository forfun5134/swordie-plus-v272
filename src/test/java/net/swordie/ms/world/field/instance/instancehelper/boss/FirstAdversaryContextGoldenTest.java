package net.swordie.ms.world.field.instance.instancehelper.boss;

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
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * First Adversary's contexts on entering the fight against GMS v272 (272 End Bosses.txt 18:36:14.606, Easy 410020100):
 * the field Gauge and Level, the user DeathCount, Element, ElementGuardCount and UseGuard (Mob.wz BossFieldSetInfo.img
 * bossFirstAdversary UserContext), then the DeathCountKey alias and the time scale.
 */
public class FirstAdversaryContextGoldenTest {

    private static final int GMS_CHAR = 0x00CB60E8;
    private static final int FIGHT_FIELD = 410020100;
    private static final int FULL_WILL = 1000;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData()).substring(4);
    }

    @Test
    public void entryContextsMatchGmsV272() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setPosMap(FIGHT_FIELD);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(GMS_CHAR);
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

        new FirstAdversaryInstanceHelper().sendGauge(chr, FULL_WILL);

        assertEquals(3, sent.size());
        assertEquals("0200000005004761756765F4010000E803000000000000F401000005004C6576656C0200000005000000000000000200"
                + "00000000000001000000E860CB00040000000A004465617468436F756E74E8030000E803000000000000E80300000700"
                + "456C656D656E74FFFFFFFF0200000000000000FFFFFFFF1100456C656D656E744775617264436F756E74000000000300"
                + "00000000000000000000080055736547756172640000000001000000000000000000000000000000", hex(sent.get(0)));
        assertEquals("00000000010000000D004465617468436F756E744B65790A004465617468436F756E740000000000000000", hex(sent.get(1)));
        assertEquals("04000000E860CB00000000000000F03F", hex(sent.get(2)));
    }
}
