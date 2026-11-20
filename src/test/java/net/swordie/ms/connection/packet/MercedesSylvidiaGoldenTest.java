package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Ignore;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** REGISTER_EXTRA_SKILL as GMS sends it for the strikes of Sylvidia's Flight. */
public class MercedesSylvidiaGoldenTest {

    private static final int FLIGHT = 400031017;
    private static final int STRIKE = 400031018;

    @Test
    @Ignore("needs v272 bytes")
    public void openingStrikeMatchesGms() {
        assertBytes("A20529fdd7170100000000002afdd717"
                        + "3b000000a3ffffff0000d20000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(FLIGHT, new ExtraSkillInfo(STRIKE, new Position(59, -93), false, 210, 1)));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void farStrikeMatchesGms() {
        assertBytes("A2052afdd7170100000000002afdd717"
                        + "70fffffff20000000000140000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(STRIKE, new ExtraSkillInfo(STRIKE, new Position(-144, 242), false, 20, 1)));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void nearStrikeMatchesGms() {
        assertBytes("A2052afdd7170100000000002afdd717"
                        + "3b000000a3ffffff0000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(STRIKE, new ExtraSkillInfo(STRIKE, new Position(59, -93), false, 0, 1)));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void strikeFacingIsOneWhenLeft() {
        assertBytes("A20529fdd7170100000000002afdd717"
                        + "2effffff230000000100d20000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(FLIGHT, new ExtraSkillInfo(STRIKE, new Position(-210, 35), true, 210, 1)));
    }
}
