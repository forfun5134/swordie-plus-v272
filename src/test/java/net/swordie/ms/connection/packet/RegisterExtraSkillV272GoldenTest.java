package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** RegisterExtraSkill on v272 (opcode 0x05A1, 73 payload bytes for one entry): the third list and the closing fields. */
public class RegisterExtraSkillV272GoldenTest {

    @Test
    public void lethePlacedStrikeFacingLeft() {
        assertBytes("A105B55D730B010000000000B55D730B580100002F000000FFFF0000000004000000FFFFFFFF"
                        + "00000000000000000000000000000000000000000000000000000000000000000000000000",
                FieldPacket.registerExtraSkill(192110005, new ExtraSkillInfo(192110005, new Position(344, 47), true, 0, 4)));
    }

    @Test
    public void lethePlacedStrikeFacingRight() {
        assertBytes("A105B55D730B010000000000B55D730B4DFFFFFF5600000001000000000004000000FFFFFFFF"
                        + "00000000000000000000000000000000000000000000000000000000000000000000000000",
                FieldPacket.registerExtraSkill(192110005, new ExtraSkillInfo(192110005, new Position(-179, 86), false, 0, 4)));
    }

    @Test
    public void hyperSkillStrikeFacingRight() {
        assertBytes("A10549BFC40401000000000049BFC404A10000007CFEFFFF01000000000001000000FFFFFFFF"
                        + "00000000000000000000000000000000000000000000000000000000000000000000000000",
                FieldPacket.registerExtraSkill(80002889, new ExtraSkillInfo(80002889, new Position(161, -388), false, 0, 1)));
    }

    @Test
    public void hyperSkillStrikeWithoutFacing() {
        assertBytes("A10549BFC40401000000000049BFC4048901000092FFFFFF00000000000001000000FFFFFFFF"
                        + "00000000000000000000000000000000000000000000000000000000000000000000000000",
                FieldPacket.registerExtraSkill(80002889, new ExtraSkillInfo(80002889, new Position(393, -110), false, 0, 1).withoutFacing()));
    }
}
