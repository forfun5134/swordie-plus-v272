package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.SolHecateSkins;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Sol Hecate skin reply as the 272.3 reader takes it (0x1417063f0): 4 1, 4 mode, 4 skin id. */
public class SkinEquipMessageGoldenTest {

    @Test
    public void wearAndUnlock() {
        assertBytes("BE02" + "01000000" + "00000000" + "07000000",
                WvsContext.skinEquipMessage(SolHecateSkins.SHOW_EQUIPPED, 7));
        assertBytes("BE02" + "01000000" + "02000000" + "06000000",
                WvsContext.skinEquipMessage(SolHecateSkins.SHOW_ACTIVATED, 6));
    }
}
