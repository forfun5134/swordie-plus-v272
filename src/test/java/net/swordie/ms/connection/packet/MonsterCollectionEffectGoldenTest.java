package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The effect over the character when a monster is registered in the Monster Collection. */
public class MonsterCollectionEffectGoldenTest {

    /** gms-1121-friend-classes Phantom.txt 22:18:50.115: effect type 91 with only the path, 43 bytes. */
    @Test
    public void registrationEffectIsThePathAlone() {
        assertBytes("EF04 5B 2800 4566666563742F42617369634566662E696D672F6D6F6E73746572436F6C6C656374696F6E476574",
                UserPacket.effect(Effect.effectPath("Effect/BasicEff.img/monsterCollectionGet")));
    }
}
