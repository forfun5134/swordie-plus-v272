package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.hexa.HexaErdaConversion;
import net.swordie.ms.client.character.hexa.HexaMessage;
import net.swordie.ms.client.character.hexa.HexaOperation;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** HEXA_MESSAGE and HEXA_SKILL_ERDA_CONVERSION. */
public class HexaGoldenTest {

    @Test
    public void hexa() {
        assertBytes("6302 00000000 00000000 01000000 02000000 01000000 1F442800 1E000000 01000000 0B432800 01000000", HexaPacket.erdaConversion(HexaErdaConversion.list()));
        assertBytes("6302 01000000 00000000 0500282D 28000300 0000", HexaPacket.erdaConversion(HexaErdaConversion.converted(5, 2633000, 3)));
        assertBytes("5D02 00000000 00000000 F4010000", HexaPacket.message(HexaMessage.activated(HexaOperation.ActivateNode, 500)));
        assertBytes("5D02 01000000 00000000 F4010000 03000000", HexaPacket.message(HexaMessage.enhanced(HexaOperation.EnhanceNode, 500, 3)));
        assertBytes("5D02 03000000 00000000", HexaPacket.message(HexaMessage.enhanced(HexaOperation.EnhanceStat, 501, 2)));
        assertBytes("5D02 04000000 00000000", HexaPacket.message(HexaMessage.done(4)));
    }
}
