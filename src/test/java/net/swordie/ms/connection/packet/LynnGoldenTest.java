package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.jianghu.Lynn;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.StackOverTimeSkill;
import static org.mockito.Mockito.mock;

/** Lynn buff packets as GMS sends them. */
public class LynnGoldenTest {

    private static final int SWEEP_CHARGES_LEFT = 4;
    private static final int GMS_LYNN = 0x0096D9B6;
    private static final int FOREST_REDUCTION = 30;
    private static final int FOREST_TIME_LEFT_MS = 39656;

    @Test
    public void sweepSpendsAChargeInItsOwnPacket() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(StackOverTimeSkill, new Option(SWEEP_CHARGES_LEFT, Lynn.SWEEP, 0), true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000040000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000400890D420A0000000000000000"
                + "00000000000000000000000000000000"
                + "00000101000000000005FFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm));
    }

    /** Lynn All Skills 1-5.txt 21:10:40.917: the zone's two buff entries for the Lynn standing in it. */
    @Test
    public void forestProtectionZoneGivesReductionAndNegationMark() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Lynn.putForestProtection(tsm, Lynn.FOREST_PROTECTION, FOREST_REDUCTION, GMS_LYNN, FOREST_TIME_LEFT_MS);
        String expected = "A500"
                + "0000000000001000000040000000000000000000000000000000000000000000"
                + "0000000000000000000000000000000000000000000000000000000000000000"
                + "0000000000000000000000000000000000000000000000000000000000000000"
                + "0000000000000000000000000000000000000000000000000000000000000000"
                + "0000000000000000000000000000000000000000000000000000000000000000"
                + "00000000000000000000000000020000003400000001000000D35B420A1E0000"
                + "00C48D550D00000000E89A0000000000000000000001000000E9030000D35B42"
                + "0A000000005600000001000000D35B420AB6D99600C48D550D00000000E89A00"
                + "0000000000000000000100000000000000010000000000000000000000000101"
                + "00000000000BFFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm),
                PacketBytes.indieEntry(Lynn.FOREST_PROTECTION, FOREST_REDUCTION),
                PacketBytes.indieEntry(Lynn.FOREST_PROTECTION, GMS_LYNN));
    }
}
