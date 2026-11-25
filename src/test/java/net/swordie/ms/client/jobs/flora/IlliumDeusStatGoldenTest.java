package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.util.Util;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** Crystal Skill - Deus's stat set as GMS v272 sends it (Illium.txt 22:11:14.177): Deus at index 756 beside the icons. */
public class IlliumDeusStatGoldenTest {

    private static final String GMS = "A5000000000000000100000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "10000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000100AD2E1109973A000000000000"
            + "00000000000000000001000000300000"
            + "0002000000AD2E110901000000DBE248"
            + "0801000000983A000000000000000000"
            + "00000000000000000088E01009010000"
            + "009F6A48083D7800004C040000000000"
            + "00000000000000000000000000000000"
            + "0000010100000000001CFFFFFFFF";
    private static final int NOW = 0x0848E2DC;
    private static final int COUNT_BYTE_FROM_END = 5;

    private static Option option(int n, int skill, int term, int start) {
        Option o = new Option(n, skill, term);
        o.setInMillis(true);
        o.tStart = start;
        return o;
    }

    @Test
    public void deusCastSetsIndex756WithTheSummonsIcons() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        List<Option> icons = new ArrayList<>(List.of(
                option(1, Illium.CRYSTAL_SKILL_DEUS, 15000, 0x0848E2DB),
                option(1, Illium.DEPLOY_CRYSTAL, 1100, 0x08486A9F)));
        Option deus = option(1, Illium.CRYSTAL_SKILL_DEUS, 14999, NOW);
        tsm.getNewStats().put(CharacterTemporaryStat.IndieBuffIcon, icons);
        tsm.getCurrentStats().put(CharacterTemporaryStat.IndieBuffIcon, icons);
        tsm.getNewStats().put(CharacterTemporaryStat.Deus, new ArrayList<>(List.of(deus)));
        tsm.getCurrentStats().put(CharacterTemporaryStat.Deus, new ArrayList<>(List.of(deus)));
        byte[] actual;
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(Util::getCurrentTime).thenReturn(NOW);
            actual = WvsContext.temporaryStatSet(tsm).getData();
        }
        byte[] expected = HexFormat.of().parseHex(GMS);
        expected[expected.length - COUNT_BYTE_FROM_END] = 0;
        actual = Arrays.copyOf(actual, actual.length);
        actual[actual.length - COUNT_BYTE_FROM_END] = 0;
        Assert.assertEquals(HexFormat.of().formatHex(expected), HexFormat.of().formatHex(actual));
    }
}
