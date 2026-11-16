package net.swordie.ms.connection.packet;

import net.swordie.ms.enums.ArtifactMissionType;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

/** The mission done and crystal extension packets as the client reads them. */
public class UnionArtifactPacketTest {

    private static final long EXPIRY = 1796778240000L;
    private static final long FILETIME_EPOCH = 116444736000000000L;
    private static final long TICKS_PER_MS = 10000L;

    @Test
    public void reducedBossHunt() {
        PacketBytes.assertBytes("68 02 01000000 01000000 17000000 64000000 64000000 00 01",
                UnionArtifactPacket.missionDone(ArtifactMissionType.HUNT, 23, 100, 100, true));
    }

    @Test
    public void fullBossHunt() {
        PacketBytes.assertBytes("68 02 01000000 01000000 07000000 B4000000 B4000000 00 00",
                UnionArtifactPacket.missionDone(ArtifactMissionType.HUNT, 7, 180, 180, false));
    }

    @Test
    public void claimedSpecialMission() {
        PacketBytes.assertBytes("68 02 01000000 02000000 F2030000 F4010000 00000000 00 00",
                UnionArtifactPacket.missionDone(ArtifactMissionType.SPECIAL, 1010, 500, 0, false));
    }

    @Test
    public void commonMission() {
        PacketBytes.assertBytes("68 02 01000000 00000000 04000000 64000000 64000000 00 00",
                UnionArtifactPacket.missionDone(ArtifactMissionType.COMMON, 4, 100, 100, false));
    }

    /** 145A04150 reads the new expiry as two ints, high half first, then turns the FILETIME into a date. */
    @Test
    public void oneCrystalExtensionSendsTheDateHighHalfFirst() {
        PacketBytes.assertBytes("68 02 02000000 01000000" + highThenLow(),
                UnionArtifactPacket.extended(1, FileTime.fromEpochMillis(EXPIRY)));
    }

    @Test
    public void extendAllSendsTheDateHighHalfFirst() {
        PacketBytes.assertBytes("68 02 03000000" + highThenLow(),
                UnionArtifactPacket.extended(-1, FileTime.fromEpochMillis(EXPIRY)));
    }

    private static String highThenLow() {
        long fileTime = FileTime.toClientWallMillis(EXPIRY) * TICKS_PER_MS + FILETIME_EPOCH;
        return littleEndian((int) (fileTime >>> Integer.SIZE)) + littleEndian((int) fileTime);
    }

    private static String littleEndian(int value) {
        return String.format("%08X", Integer.reverseBytes(value));
    }
}
