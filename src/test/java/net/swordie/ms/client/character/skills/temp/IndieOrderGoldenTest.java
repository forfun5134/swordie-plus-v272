package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Test;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * The order of the options inside one Indie stat against GMS v272 sets (friend v272 logs, gms-1112-v272-friend1112):
 * the options are put in the order GMS gave them, the set lists them as GMS did.
 */
public class IndieOrderGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int TERM_MS = 60000;
    private static final int DAM_R_INDEX = 26;
    private static final int NOT_DAMAGED_INDEX = 50;

    /** 272 End Bosses.txt 18:36:20.781 (Ren): IndieDamR of an item buff and three skills. */
    private static final String REN_DAM_SET = "A5000000000400000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "0000001A0000000400000004B4C4040F"
            + "000000F20ECA0700000000E02E000000"
            + "00000000000000000000000000000083"
            + "B8C4043C0000002B0CCA07C7020000C8"
            + "32000000000000000000000000000000"
            + "000000101DE1FF0A00000025DBC907CD"
            + "33000000DD6D00000000000000000000"
            + "000000000000001988D717280000007E"
            + "0ACA0774040000409C00000000000000"
            + "00000000000000000000000000000001"
            + "010100000000000BFFFFFFFF";

    /** 272 End Bosses.txt 18:38:03.184 (Ren): IndieNotDamaged of three HEXA skills. */
    private static final String REN_NOT_DAMAGED_SET = "A5000000000000000400000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "0000003200000003000000FFD29A0901"
            + "000000DF9CCB070F0200000406000000"
            + "00000000000000000000000000000000"
            + "D39A0901000000EE9ECB0700000000E0"
            + "0B000000000000000000000000000000"
            + "000000FED29A0901000000959ACB0759"
            + "04000004060000000000000000000000"
            + "00000000000000000000000001010000"
            + "0000000BFFFFFFFF";

    /** Erel Light.txt 18:56:43.224: IndieDamR of six skills, two of them in one bucket. */
    private static final String EREL_DAM_SET = "A5000000000400000000010000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000002"
            + "0000001A0000000600000012B0CB0A0A"
            + "00000051B5DC07D20000003075000000"
            + "000000000000000000000000000000F3"
            + "AFCB0A0A0000009E68D907854D0300E0"
            + "93040000000000000000000000000000"
            + "000000D888CB0A140000009D68D90786"
            + "4D0300E0930400000000000000000000"
            + "0000000000000083B8C4043C00000023"
            + "B6DC0700000000983A00000000000000"
            + "0000000000000000000000D2BEC40412"
            + "0000001FAFDC07040700001027000000"
            + "00000000000000000000000000000002"
            + "B6C4040B0000008FA4DC079411000088"
            + "13000000000000000000000000000000"
            + "000000400000000100000083B8C40401"
            + "00000023B6DC0700000000983A000000"
            + "00000000000000000000000000000000"
            + "00000001010100000000003DFFFFFFFF";

    private static List<Integer> gmsOrder(String hex, int index) {
        byte[] data = HexFormat.of().parseHex(hex);
        return V271LocalStatsReader.indieSkills(Arrays.copyOfRange(data, OPCODE_BYTES, data.length)).get(index);
    }

    private static List<Integer> ourOrder(CharacterTemporaryStat cts, int index, int... putOrder) {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        for (int skillId : putOrder) {
            Option o = new Option(1, skillId, TERM_MS);
            o.setInMillis(true);
            tsm.putCharacterStatValue(cts, o, true);
        }
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        return V271LocalStatsReader.indieSkills(Arrays.copyOfRange(data, OPCODE_BYTES, data.length)).get(index);
    }

    @Test
    public void anItemBuffSitsInTheBucketOfItsIdAsA64BitNumber() {
        assertEquals(List.of(80000004, 80001155, -2024176, 400001049), gmsOrder(REN_DAM_SET, DAM_R_INDEX));
        assertEquals(gmsOrder(REN_DAM_SET, DAM_R_INDEX),
                ourOrder(IndieDamR, DAM_R_INDEX, -2024176, 400001049, 80001155, 80000004));
    }

    @Test
    public void theLastBucketComesAfterTheFirst() {
        assertEquals(List.of(161141503, 161141504, 161141502), gmsOrder(REN_NOT_DAMAGED_SET, NOT_DAMAGED_INDEX));
        assertEquals(gmsOrder(REN_NOT_DAMAGED_SET, NOT_DAMAGED_INDEX),
                ourOrder(IndieNotDamaged, NOT_DAMAGED_INDEX, 161141502, 161141503, 161141504));
    }

    @Test
    public void theNewestOptionOfABucketComesFirst() {
        assertEquals(List.of(181121042, 181121011, 181111000, 80001155, 80002770, 80000514),
                gmsOrder(EREL_DAM_SET, DAM_R_INDEX));
        assertEquals(gmsOrder(EREL_DAM_SET, DAM_R_INDEX),
                ourOrder(IndieDamR, DAM_R_INDEX, 181111000, 181121011, 80000514, 80002770, 181121042, 80001155));
    }
}
