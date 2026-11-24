package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The guild contribution line in the chat box after a guild check-in. */
public class GuildContributionMessageGoldenTest {

    /** 2026-11-11 2234 Channel 1.txt 23:51:59.838: the check-in gives 60 contribution, sent three times so the plain line shows. */
    @Test
    public void checkInShowsTheEarnedLine() {
        assertBytes("B500 08 3C000000 3C000000 3C000000",
                WvsContext.message(MessagePacket.incCommitmentMessage(60)));
    }
}
