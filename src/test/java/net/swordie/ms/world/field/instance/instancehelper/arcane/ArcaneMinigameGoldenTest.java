package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.CollectorColour;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.ErdaSpectrumState;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.Phase1Gauge;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.Phase2Gauge;
import net.swordie.ms.connection.packet.field.MidnightChaserFieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Erda Spectrum and Midnight Chaser packets against the GMS 271 log "Dailies Weeklies Monster Park" with the v272
 * opcodes: no v272 log has either run, and the upgrade map finds their client reads unchanged.
 */
public class ArcaneMinigameGoldenTest {

    private static final int[] FURNITURE_OF_ROOM = {0, 8, 6, 1, 7, 5, 2, 4, 3, 0};
    private static final int[] HINT_FURNITURE = {6, 0, 5, 8, 3, 4, 1, 7, 2};
    private static final int[] GMS_MINIMAP = {1, 8, 4, 0, 7, 6, 2, 3, 5};

    @Test
    public void gaugeWithTheCollectorOffMatchesGms() {
        // 23:52:19.779, field entry
        assertBytes("E309 00000000 FFFFFFFF FFFFFFFF 00000000 00000000",
                ErdaSpectrumFieldPacket.gauge(new Phase1Gauge(0, null, null, 0, CollectorColour.Red)));
    }

    @Test
    public void gaugeWithTheCollectorOnSendsBothGatesMatchesGms() {
        // 23:53:19.371 (red gate left) and 23:55:40.928 (blue gate left)
        assertBytes("E309 6A000000 00000000 01000000 00000000 00000000",
                ErdaSpectrumFieldPacket.gauge(
                        new Phase1Gauge(106, CollectorColour.Red, CollectorColour.Blue, 0, CollectorColour.Red)));
        assertBytes("E309 66000000 01000000 00000000 00000000 00000000",
                ErdaSpectrumFieldPacket.gauge(
                        new Phase1Gauge(102, CollectorColour.Blue, CollectorColour.Red, 0, CollectorColour.Red)));
    }

    @Test
    public void phaseTwoGaugeStateAndValuesMatchGms() {
        // 23:53:55.925 (the charge carried over), 23:58:21.907 clear
        assertBytes("E309 4D000000 00000000 05000000", ErdaSpectrumFieldPacket.gauge(new Phase2Gauge(77, 0, 5)));
        assertBytes("E209 03000000", ErdaSpectrumFieldPacket.state(ErdaSpectrumState.Cleared));
        assertBytes("E109 C0270900 0A000000", ErdaSpectrumFieldPacket.values(600000, 10));
        assertBytes("E109 F0490200", ErdaSpectrumFieldPacket.values(150000, -1));
    }

    @Test
    public void gimmicksMatchGms() {
        // 23:52:26.327 erdaGain, 23:53:30.278 erdaLoss
        assertBytes("8109 01000000 21000000 32010000 00000000 C4090000 88FFFFFF 80FFFFFF 78000000 05000000 E6FEFFFF 2F000000",
                ErdaSpectrumFieldPacket.erdaGimmick(ErdaSpectrumFieldPacket.GIMMICK_ERDA_GAIN, 306,
                        ErdaSpectrumInstanceHelper.GAIN_MS, ErdaSpectrumInstanceHelper.GAIN_LEFT,
                        ErdaSpectrumInstanceHelper.GAIN_TOP, ErdaSpectrumInstanceHelper.GAIN_RIGHT,
                        ErdaSpectrumInstanceHelper.GAIN_BOTTOM, -282, 47));
        assertBytes("8109 01000000 1F000000 38010000 00000000 B80B0000 88FFFFFF 66FFFFFF 78000000 05000000 12000000 2F000000",
                ErdaSpectrumFieldPacket.erdaGimmick(ErdaSpectrumFieldPacket.GIMMICK_ERDA_LOSS, 312,
                        ErdaSpectrumInstanceHelper.LOSS_MS, ErdaSpectrumInstanceHelper.LOSS_LEFT,
                        ErdaSpectrumInstanceHelper.LOSS_TOP, ErdaSpectrumInstanceHelper.LOSS_RIGHT,
                        ErdaSpectrumInstanceHelper.LOSS_BOTTOM, 18, 47));
    }

    @Test
    public void gainRectIsAroundItsSpot() {
        assertTrue(ErdaSpectrumInstanceHelper.inGain(new Position(-134, 177), -134, 177));
        assertTrue(ErdaSpectrumInstanceHelper.inGain(new Position(-254, 49), -134, 177));
        assertFalse(ErdaSpectrumInstanceHelper.inGain(new Position(-134, 183), -134, 177));
        assertFalse(ErdaSpectrumInstanceHelper.inGain(null, -134, 177));
    }

    @Test
    public void clustersScoreInTheGateOfTheirColour() {
        boolean redLeft = false;
        assertEquals(1, ErdaSpectrumInstanceHelper.pointsFor(ErdaSpectrumInstanceHelper.RED_CLUSTER,
                ErdaSpectrumInstanceHelper.SIDE_LEFT, redLeft));
        assertEquals(0, ErdaSpectrumInstanceHelper.pointsFor(ErdaSpectrumInstanceHelper.RED_CLUSTER,
                ErdaSpectrumInstanceHelper.SIDE_RIGHT, redLeft));
        assertEquals(1, ErdaSpectrumInstanceHelper.pointsFor(ErdaSpectrumInstanceHelper.BLUE_CLUSTER,
                ErdaSpectrumInstanceHelper.SIDE_LEFT, !redLeft));
        assertEquals(2, ErdaSpectrumInstanceHelper.pointsFor(ErdaSpectrumInstanceHelper.PURPLE_CLUSTER,
                ErdaSpectrumInstanceHelper.SIDE_RIGHT, redLeft));
    }

    @Test
    public void collectorColoursFollowGmsOrder() {
        assertEquals(List.of(CollectorColour.Purple, CollectorColour.Blue, CollectorColour.Purple, CollectorColour.Red),
                List.of(ErdaSpectrumInstanceHelper.COLOUR_CYCLE));
    }

    @Test
    public void midnightChaserObjectsListRoomsInFurnitureOrderMatchesGms() {
        // 00:00:09.862
        List<Integer> rooms = MidnightChaserInstanceHelper.roomsByFurniture(FURNITURE_OF_ROOM);
        assertBytes("4B0A 09 0900 0301 0602 0803 0704 0505 0206 0407 0108",
                MidnightChaserFieldPacket.objects(rooms, FURNITURE_OF_ROOM));
    }

    @Test
    public void midnightChaserHintsAndStepResultsMatchGms() {
        assertBytes("4A0A 0006", MidnightChaserFieldPacket.hint(0, HINT_FURNITURE[0]));
        for (int slot = 0; slot < HINT_FURNITURE.length; slot++) {
            int room = roomOf(HINT_FURNITURE[slot]);
            assertEquals(GMS_MINIMAP[slot], MidnightChaserInstanceHelper.minimapIndex(room));
        }
        assertBytes("4D0A 0101", MidnightChaserFieldPacket.stepResult(MidnightChaserInstanceHelper.minimapIndex(2), true));
    }

    private static int roomOf(int furniture) {
        for (int room = 1; room < FURNITURE_OF_ROOM.length; room++) {
            if (FURNITURE_OF_ROOM[room] == furniture) {
                return room;
            }
        }
        throw new IllegalArgumentException("furniture " + furniture);
    }
}
