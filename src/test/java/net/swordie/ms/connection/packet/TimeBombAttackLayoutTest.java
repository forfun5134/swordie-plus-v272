package net.swordie.ms.connection.packet;

import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

/**
 * The bomb blast (Out 1304) as the 272 client reads it: local-user case 1304 of 0x1458e5e90 jumps to 0x1458f0c50
 * (272.2 0x1458f0d70), five Decode4 and nothing else: skill id, x, y, knock-back %, damage. The bytes
 * follow the client's reader; the values are a Lucid Easy blast (37507 damage).
 */
public class TimeBombAttackLayoutTest {

    @Test
    public void lucidBlastIsFiveIntsAfterTheOpcode() {
        byte[] data = UserLocal.timeBombAttack(0, -412, 33, 100, 37507).getData();
        assertEquals("1905" + "00000000" + "64feffff" + "21000000" + "64000000" + "83920000",
                HexFormat.of().formatHex(data));
    }
}
