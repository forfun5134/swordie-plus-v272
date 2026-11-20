package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.ContentPacket;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** GMS bytes, 271.5 logs with the v272 opcode: the start both Extreme runs got (Dailies Weeklies Monster Park.txt 00:14:31.512, Kanna Bosses.txt 22:50:20.499). */
public class MonsterParkExtremeStartGoldenTest {

    @Test
    public void theFieldStartsWithGmsTimeAndAltar() {
        List<ContentPacket.ExtremeHunt> hunt = List.of(new ContentPacket.ExtremeHunt(0x958F1C, 0, 50),
                new ContentPacket.ExtremeHunt(0x958F1F, 0, 50), new ContentPacket.ExtremeHunt(0x958F22, 0, 50),
                new ContentPacket.ExtremeHunt(0x958F23, 0, 50));
        assertBytes("3F0A 08070000 04000000 1C8F9500 00000000 32000000 1C8F9500 1F8F9500 00000000 32000000 1F8F9500 "
                + "228F9500 00000000 32000000 228F9500 238F9500 00000000 32000000 238F9500 02000000 B80B0000 06060000 "
                + "35F8FFFF FCFFFFFF 0F000000 D0000000 F8000000", MonsterParkExtreme.startPacket(hunt));
    }
}
