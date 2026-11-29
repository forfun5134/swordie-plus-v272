package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** FIELD_ACTOR_REPLICATION with the field's ASkillMonolithManager, which the client needs to cast the Monolith. */
public class MonolithManagerGoldenTest {

    @Test
    public void summonableField() {
        assertBytes("B803 0B"
                        // object 0x30000001, class ASkillMonolithManager, create/update, no components
                        + " 01000030 9B58F7B7 03 00"
                        // AActor: 16 NetOwnerID (none), 17 role simulated, 18 bReplicateMovement, 19 bHidden
                        + " 1000 00000000 00000000 1100 01 1200 00 1300 00"
                        // 20 bSummonableField
                        + " 1400 01"
                        // end of properties, sub-blocks, records
                        + " 0000 0000 00",
                ActorPacket.monolithManager(true));
    }

    @Test
    public void notSummonableField() {
        assertBytes("B803 0B 01000030 9B58F7B7 03 00 1000 00000000 00000000 1100 01 1200 00 1300 00 1400 00"
                + " 0000 0000 00", ActorPacket.monolithManager(false));
    }
}
