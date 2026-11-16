package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.info.ExpIncreaseInfo;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MESSAGE type 3 (exp gain) as the client reads it; the burning field part is a long bonus and an int rate. */
public class ExpGainMessageGoldenTest {

    @Test
    public void burningFieldKill() {
        ExpIncreaseInfo info = new ExpIncreaseInfo();
        info.setLastHit(true);
        info.setIncEXP(0x1F9819);
        info.setPsdBonusExpRate(0x0A1C31);
        info.setBaseAddExp(0x3F3032);
        info.setRestFieldBonusExp(0x161DAB);
        info.setRestFieldExpRate(70);
        assertBytes("B500" + "03" + "01" + "19981F0000000000" + "00" + "00000000" + "0008480000000000"
                        + "311C0A0000000000" + "32303F0000000000" + "AB1D160000000000" + "46000000" + "00000000",
                WvsContext.message(MessagePacket.incExpMessage(info)));
    }
}
