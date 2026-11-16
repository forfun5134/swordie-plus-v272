package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.UserSkillUseInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Util;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Set;

/**
 * Each Sylvidia's Flight attack that names a next strike against the REGISTER_EXTRA_SKILL GMS answered it with (Maybe Root
 * Abyss.txt 21:09:09.651-21:09:11.468, 21:10:38.629-21:10:38.761): the entry fields up to the delay data index.
 */
public class MercedesSylvidiaChainTest {

    private static final int OPCODE_BYTES = 2;
    private static final int ENTRY_BYTES = 36;
    private static final List<Integer> FLIGHT_STRIKE_DELAYS = List.of(30, 20, 30, 210);
    private static final List<Integer> STRIKE_DELAYS = List.of(30, 20, 30);
    private static final Set<Integer> GMS_SCATTERED_DELAYS = Set.of(20, 30);

    private static SkillUseInfo request(String hex) {
        SkillUseInfo sui = new SkillUseInfo();
        new UserSkillUseInfo(sui).decode(new InPacket(Util.getByteArrayByString(hex)));
        return sui;
    }

    private static ExtraSkillInfo answer(int skillId, String requestHex, boolean left) {
        SkillInfo flight = new SkillInfo();
        flight.addExtraSkillDelays(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, FLIGHT_STRIKE_DELAYS);
        SkillInfo strike = new SkillInfo();
        strike.addExtraSkillDelays(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, STRIKE_DELAYS);
        return Mercedes.nextSylvidiaStrike(skillId, request(requestHex), flight, strike, left);
    }

    private static String entry(int skillId, ExtraSkillInfo next) {
        byte[] data = FieldPacket.registerExtraSkill(skillId, next).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < OPCODE_BYTES + ENTRY_BYTES; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void theFlightsLastHitOpensTheChainWhereTheClientAimed() {
        ExtraSkillInfo next = answer(Mercedes.SYLVIDIAS_FLIGHT, "a58deed4010100000027000000010900000000000000000000"
                + "0031000000010100000000000000000000000d0000008223261320ffffff400000003b000000a3ffffff000000000001ffffffff00",
                false);
        Assert.assertEquals("29fdd7170100000000002afdd7173b000000a3ffffff0000d200000001000000ffffffff",
                entry(Mercedes.SYLVIDIAS_FLIGHT, next));
    }

    @Test
    public void aStrikeAtTheTargetComesWithoutDelay() {
        ExtraSkillInfo next = answer(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, "a58deed4010000000031000000010100000000000000020000"
                + "000b0000008223261370fffffff20000003b000000a3ffffff822326130000ffffffff00", false);
        Assert.assertEquals("2afdd7170100000000002afdd7173b000000a3ffffff00000000000001000000ffffffff",
                entry(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, next));
    }

    @Test
    public void aScatteredStrikeWaitsOneOfTheStrikesFirstTwoDelays() {
        ExtraSkillInfo next = answer(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, "a58deed4010000000031000000010100000000000000010000"
                + "000c000000000000003b000000a3ffffff70fffffff2000000822326130100ffffffff00", false);
        Assert.assertEquals(-144, next.position.getX());
        Assert.assertEquals(242, next.position.getY());
        Assert.assertTrue(GMS_SCATTERED_DELAYS.contains(next.delay));
    }

    @Test
    public void theReplyCarriesTheCastsWave() {
        ExtraSkillInfo next = answer(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, "a58deed4010000000031000000010100000001000000020000"
                + "000b0000007a87261323000000adfeffff6affffffa3ffffff7a8726130000ffffffff00", true);
        Assert.assertEquals("2afdd7170100010000002afdd7176affffffa3ffffff01000000000001000000ffffffff",
                entry(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, next));
    }

    @Test
    public void anAttackThatNamesNoNextStrikeGetsNone() {
        Assert.assertNull(answer(Mercedes.SYLVIDIAS_FLIGHT_STRIKE, "a58deed40100000000ffffffff00", false));
    }
}
