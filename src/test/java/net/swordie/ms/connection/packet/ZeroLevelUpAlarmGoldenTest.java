package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** ZeroLevelUpAlarm: the bytes GMS sends (opcode 0x0543, 8 payload bytes). */
public class ZeroLevelUpAlarmGoldenTest {

    @Test
    public void zeroLevelUpAlarmMatchesGms() {
        // payload as int32 values (first 2): 101 0
        assertBytes("5D056500000000000000",
                UserLocal.zeroLevelUpAlarm(101));
    }
}
