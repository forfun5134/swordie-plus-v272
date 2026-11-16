package net.swordie.ms.client.character.union;

import net.swordie.ms.enums.ArtifactMissionType;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.loaders.ArtifactData;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** What the account Artifact tells the client after a committed change, against GMS. */
public class AccountArtifactNoticesGoldenTest {

    @Before
    public void load() throws Exception {
        var load = ArtifactData.class.getDeclaredMethod("loadFromWz", WzObject.class);
        load.setAccessible(true);
        load.invoke(null, new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
    }

    private static AccountArtifactState state(int level, int exp, int points, Map<Integer, Integer> progress) {
        return new AccountArtifactState(1, level, exp, points, 0, progress, Map.of(), "2026-11-05", "", 0, 0);
    }

    /** Legion 20:21:08.608: special mission 133 claimed for 1400 EXP, level 9 to 10. */
    @Test
    public void specialMissionClaimThatLevelsUp() {
        var notices = AccountArtifactService.notices(state(9, 1940, 100, Map.of()), state(10, 440, 100, Map.of()),
                List.of(new AccountArtifactService.Done(ArtifactMissionType.SPECIAL, 133, 1400, 0, false)));
        assertEquals(2, notices.size());
        assertBytes("6602" + "78050000" + "00000000" + "0A000000", notices.get(0));
        assertBytes("6802" + "01000000" + "02000000" + "85000000" + "78050000" + "00000000" + "00" + "00", notices.get(1));
    }

    /** 6th job quests 20:31:19.699: the first common mission (enemies near your level) pays 50 EXP and 50 points. */
    @Test
    public void commonMissionDone() {
        var mission = ArtifactData.getCommonMissions().get(0);
        var notices = AccountArtifactService.notices(state(45, 11670 - mission.exp, 11600, Map.of()),
                state(45, 11670, 11600 + mission.point, Map.of(0, 2)), List.of());
        assertEquals(2, notices.size());
        assertBytes("6602" + "32000000" + "32000000" + "00000000", notices.get(0));
        assertBytes("6802" + "01000000" + "00000000" + "00000000" + "32000000" + "32000000" + "00" + "00", notices.get(1));
    }

    @Test
    public void bossHuntThatReplacesALowerClearPaysTheDifference() {
        var notices = AccountArtifactService.notices(state(20, 0, 0, Map.of(-1, 100, -2, 200, -3, 300)),
                state(20, 150, 150, Map.of(-2, 200, -3, 300, -6, 250)), List.of());
        assertEquals(2, notices.size());
        assertBytes("6802" + "01000000" + "01000000" + "05000000" + "96000000" + "96000000" + "00" + "01", notices.get(1));
    }

    @Test
    public void spendingAndUnchangedStateSayNothing() {
        assertEquals(List.of(), AccountArtifactService.notices(state(10, 0, 1000, Map.of(0, 2)), state(10, 0, 500, Map.of(0, 2)), List.of()));
    }
}
