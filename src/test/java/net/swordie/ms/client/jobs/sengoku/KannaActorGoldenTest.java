package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Shikigami's base properties and their placement next to the summoner, as GMS sends them. */
public class KannaActorGoldenTest {

    @Test
    public void shikigamiBaseReplicatesMovement() {
        OutPacket packet = new OutPacket();
        ActorPacket.encodeActorBase(packet, 0x0BA394A1, 0x0FD429, ActorPacket.ROLE_AUTONOMOUS, true);
        assertBytes("1000 A194A30B 29D40F00 1100 02 1200 01 1300 00", packet);
    }

    @Test
    public void teleportNextToSummoner() {
        assertBytes("3F04 29D40F00 09 0E00 5A000000 4400 00004043 000030C2",
                ActorPacket.userActorRpc(0x0FD429, 90, 68, KannaShikigamiAi.teleportArgs(new Position(192, -44))));
    }
}
