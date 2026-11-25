package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.KalosFieldPacket;
import net.swordie.ms.connection.packet.field.kalos.KalosResult;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * KALOS_FIELD_RESULT type 3 (phase 1 structures) for the 272 reader 0x143101e10. Bodies are GMS Normal Kalos
 * (Ren.txt, 271), plus the bool the 272 client reads first in subs 18 and 22 (without it the client crashed on the
 * first laser or arrow volley).
 */
public class KalosStructuresV272GoldenTest {

    @Test
    public void penitenceLasersStartWithTheSkipBool() {
        // GMS 20:20:11.152: seq 5, two lasers; 272 0x1431022fd reads bool, int seq, n x spot
        assertBytes("E208" + "03000000" + "12000000" + "00" + "05000000"
                        + "02000000" + "6BFEFFFF8E010000" + "340500008E010000",
                KalosFieldPacket.result(KalosResult.penitenceLasers(5,
                        List.of(new int[]{-405, 398}, new int[]{1332, 398}))));
    }

    @Test
    public void abyssVolleyStartsWithTheSkipBool() {
        // GMS 20:21:20.787: seq 2, arrows 17/23/29 at one player, each with a marked spot
        assertBytes("E208" + "03000000" + "16000000" + "00" + "02000000" + "03000000"
                        + "11000000" + "01000000" + "E860CB00" + "01000000" + "B701000012FFFFFF"
                        + "17000000" + "01000000" + "E860CB00" + "01000000" + "9E0600008E010000"
                        + "1D000000" + "01000000" + "E860CB00" + "01000000" + "2C0000008E010000",
                KalosFieldPacket.result(KalosResult.abyssVolley(2, new int[]{17, 23, 29},
                        new int[]{13328616, 13328616, 13328616},
                        List.of(new int[]{439, -238}, new int[]{1694, 398}, new int[]{44, 398}))));
    }

    @Test
    public void abyssVolleyWithoutMarks() {
        // GMS 20:19:00.746
        assertBytes("E208" + "03000000" + "16000000" + "00" + "01000000" + "03000000"
                        + "11000000" + "01000000" + "E860CB00" + "00000000"
                        + "17000000" + "01000000" + "E860CB00" + "00000000"
                        + "1D000000" + "01000000" + "E860CB00" + "00000000",
                KalosFieldPacket.result(KalosResult.abyssVolley(1, new int[]{17, 23, 29},
                        new int[]{13328616, 13328616, 13328616}, null)));
    }

    @Test
    public void penitenceOnMatchesGms() {
        // GMS 20:15:13.925 (272 0x143102261: 11 ints, bool)
        assertBytes("E208" + "03000000" + "11000000" + "A1828700" + "02000000" + "64000000" + "68010000"
                        + "983A0000" + "00000000" + "00000000" + "00000000" + "00000000" + "00000000" + "02000000"
                        + "00",
                KalosFieldPacket.result(KalosResult.penitenceOn(8880801, 15000, 0, 2, false)));
    }

    @Test
    public void abyssOnMatchesGms() {
        // GMS 20:18:45.577 (272 0x1431a29e0: 9 ints, bool)
        assertBytes("E208" + "03000000" + "15000000" + "A1828700" + "03000000" + "983A0000" + "F4010000"
                        + "00000000" + "00000000" + "00000000" + "00000000" + "02000000" + "00",
                KalosFieldPacket.result(KalosResult.abyssOn(8880801, 15000, 0, 2, false)));
    }

    /** Chaos/Extreme can power up: the powered interval (penitence +0x1b0, abyss +0x170) and flag are filled. */
    @Test
    public void poweredEyesCarryThePoweredIntervalAndFlag() {
        assertBytes("E208" + "03000000" + "11000000" + "9B838700" + "02000000" + "64000000" + "68010000"
                        + "C8320000" + "00000000" + "00000000" + "00000000" + "00000000" + "C8320000" + "03000000"
                        + "01",
                KalosFieldPacket.result(KalosResult.penitenceOn(8881051, 13000, 13000, 3, true)));
        assertBytes("E208" + "03000000" + "15000000" + "9B838700" + "03000000" + "C8320000" + "F4010000"
                        + "00000000" + "00000000" + "C8320000" + "00000000" + "03000000" + "01",
                KalosFieldPacket.result(KalosResult.abyssOn(8881051, 13000, 13000, 3, true)));
    }

    @Test
    public void beamDroneMatchesGms() {
        // GMS 20:15:43.587 (272 0x143101e69: 15 ints, 2 bools, 8 + 8 + 16 bytes)
        assertBytes("E208" + "03000000" + "0A000000" + "00000000" + "4A010000" + "A1828700" + "04000000"
                        + "96000000" + "10270000" + "C8000000"
                        + "000000000000000000000000000000000000000000000000"
                        + "01000000" + "01000000" + "01" + "00" + "00000000" + "00000000" + "B0000000"
                        + "6FFDFFFF" + "30FDFFFF" + "D7FDFFFF" + "F9060000" + "D7FDFFFF",
                KalosFieldPacket.result(KalosResult.beamDrone(0, 8880801, 1, true, 0, 0, 176)));
    }
}
