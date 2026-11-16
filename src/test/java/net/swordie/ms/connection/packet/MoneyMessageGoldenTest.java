package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The mesos line in the chat box: the amount, then the reason the client shows it for. */
public class MoneyMessageGoldenTest {

    /** 2026-11-07 1144 Channel 1.txt 12:21:21.871: a quest pays 1,000,000 mesos. */
    @Test
    public void gainedMesosShowTheGainLine() {
        assertBytes("B500 06 40420F0000000000 FFFFFFFF",
                WvsContext.message(MessagePacket.incMoneyMessage(1_000_000)));
    }

    /** 2026-11-08 0800 Channel 1.txt 08:05:04.789: a quest takes 1,000 mesos. */
    @Test
    public void spentMesosShowTheLossLine() {
        assertBytes("B500 06 18FCFFFFFFFFFFFF FFFFFFFF",
                WvsContext.message(MessagePacket.incMoneyMessage(-1000)));
    }
}
