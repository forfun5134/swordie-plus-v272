package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The item effect that plays when a coupon is used up (a negative quantity). */
public class QuestItemEffectGoldenTest {

    @Test
    public void couponUsedUp() {
        assertBytes("EE04" + "08" + "01" + "F4172500" + "FFFFFFFF" + "00" + "FFFFFFFF",
                UserPacket.effect(Effect.gainQuestItem(2430964, -1)));
    }
}
