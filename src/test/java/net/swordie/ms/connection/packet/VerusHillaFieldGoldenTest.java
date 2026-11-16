package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.VerusHillaFieldPacket;
import net.swordie.ms.life.mob.boss.verushilla.VerusHillaFieldResult;
import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** VERUS_HILLA_FIELD_OBJECT_CHANGED: Verus Hilla's candles, Spirit Stones, hourglass and Soul Altar. */
public class VerusHillaFieldGoldenTest {

    @Test
    public void fieldObjects() {
        assertBytes("9903 00000000 05000000 00", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.candles(5)));
        assertBytes("9903 01000000 02000000", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.litCandles(2)));
        assertBytes("9903 03000000 03000000 00000000 01 00000000 00 00000000 02",
                VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.spiritStones(Arrays.asList(true, false, null))));
        assertBytes("9903 04000000 20BF0200 F7000000 01000000", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.hourglass(180000)));
        assertBytes("9903 06000000 00000000 0A010000 1E000000", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.altarCreate(0, 266, 30)));
        assertBytes("9903 07000000 0A000000", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.altarTapsLeft(10)));
        assertBytes("9903 08000000 01", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.altarRemove(true)));
        assertBytes("9903 0A000000 01000000 2A000000 03000000", VerusHillaFieldPacket.fieldObjectChanged(VerusHillaFieldResult.deathCounts(Map.of(42, 3))));
    }
}
