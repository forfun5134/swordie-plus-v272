package net.swordie.ms.connection.packet;

import net.swordie.ms.life.mob.boss.verushilla.RedThreadEntry;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Verus Hilla's Red Threads and caught souls (mob pool). */
public class RedThreadGoldenTest {

    @Test
    public void verusHillaRedThreads() {
        assertBytes("2907 07000000 02000000 01000000 01000000 F6000000 02000000 01010000 00640038 FFF40100 00000000 00000000 00010000 00010000 00020000 00030000 00040000 00010000 00020000 00F60000 00020000 00010100 0000E2FF 28000000 00000000 00000000 00000000 0000", MobPool.verusHillaBlackHand(7, List.of(
                new RedThreadEntry(1, 2, 100, -200, 500, List.of(new Rect(1, 2, 3, 4))),
                new RedThreadEntry(2, 2, -30, 40, 0, List.of()))));
        assertBytes("2A07 07000000 09000000 02000000 0A000000 0B000000 0A001400 01000000 F6000000 01000000 01010000 000A00FC FE2C0100 00000000 00000000 00010000 00FBFFFF FFFAFFFF FF070000 00080000 00", MobPool.verusHillaSpirit(7, 9, List.of(10, 11), new Position(10, 20),
                new RedThreadEntry(1, 1, 10, -260, 300, List.of(new Rect(-5, -6, 7, 8)))));
    }
}
