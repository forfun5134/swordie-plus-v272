package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.DropPickupMessageType;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Pickup messages against GMS v272 (gms-1111-v272-1111-night 2234 Channel 1). */
public class PickupMessageGoldenTest {

    /** 22:42:23.060: the player's own pickup request (tick 0x176DA87A), one item 1040020. */
    @Test
    public void aPlayersPickupCarriesItsRequestTick() {
        assertBytes("B500" + "00" + "7AA86D17" + "00" + "00" + "94DE0F00" + "01000000" + "00",
                WvsContext.message(MessagePacket.pickupAnswer(MessagePacket.dropPickupMessage(1040020, 0,
                        DropPickupMessageType.Item, (short) 0, (short) 1), 0x176DA87A, false)));
    }

    /** 22:50:17.034: a pet's pickup request (tick 0x17749F5E), 900 mesos. */
    @Test
    public void aPetsPickupIsFlagged() {
        assertBytes("B500" + "00" + "5E9F7417" + "01" + "01" + "00" + "84030000" + "0000" + "00000000",
                WvsContext.message(MessagePacket.pickupAnswer(MessagePacket.dropPickupMessage(900, (short) 0),
                        0x17749F5E, true)));
    }
}
