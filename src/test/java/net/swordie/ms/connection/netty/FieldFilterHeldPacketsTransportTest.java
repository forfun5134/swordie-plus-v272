package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.life.mob.skill.MobCastingBarSkill;
import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * Packets the field filter used to hold back although GMS v272 sends them with the same layout: a boss's cast bar,
 * the Monster Collection registration effect, the guild contribution line, the repeating story effect (EFFECT 55),
 * the speech balloon (EFFECT 60) and the SP gained line (MESSAGE 4).
 */
public class FieldFilterHeldPacketsTransportTest {

    private static void assertPasses(Client client, EmbeddedChannel channel, OutPacket packet) {
        client.write(packet);
        assertSame(packet, channel.readOutbound());
    }

    @Test
    public void packetsGmsSendsReachTheClient() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            assertPasses(client, channel, MobPool.castingBarSkill(1, MobCastingBarSkill.start(13, 19500, false, false)));
            assertPasses(client, channel, MobPool.castingBarSkill(1, MobCastingBarSkill.end(false, 30, 170, 51, 0)));
            assertPasses(client, channel, UserPacket.effect(Effect.effectPath("Effect/BasicEff.img/monsterCollectionGet")));
            assertPasses(client, channel, WvsContext.message(MessagePacket.incCommitmentMessage(60)));
            assertPasses(client, channel, UserPacket.effect(Effect.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/8", true,
                    false, -710, 600, 1)));
            assertPasses(client, channel, UserPacket.effect(Effect.speechBalloonForUser(true, 0, 0, "Excuse me...", 1000, 1, 0,
                    0, 0, 4, 1541022, 1)));
            assertPasses(client, channel, WvsContext.message(MessagePacket.incSpMessage((short) 400, (byte) 5)));
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /** GMS sends the full path effect (type 38) with an int after it that our encoder leaves out. */
    @Test
    public void theFullPathEffectStaysHeld() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            client.write(UserPacket.effect(Effect.effectFromWZ("Effect/BasicEff.img/monsterCollectionGet", false, 0, 4, 0)));
            assertNull(channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
