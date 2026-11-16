package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Inhuman Speed's passive afterimage shows with the hidden skill's use effect, as GMS sends it. */
public class BowMasterInhumanSpeedGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int LEVEL_200 = 200;

    @Test
    public void passiveAfterimageEffect() {
        assertEquals("012dfdd717c800000001000000ffffffff",
                PacketBytes.hex(UserPacket.effect(BowMaster.inhumanSpeedPassiveEffect(LEVEL_200, 0)))
                        .replace(" ", "").toLowerCase().substring(OPCODE_CHARS));
    }
}
