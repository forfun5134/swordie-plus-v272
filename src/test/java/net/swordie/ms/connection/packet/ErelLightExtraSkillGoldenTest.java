package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** REGISTER_EXTRA_SKILL as GMS v272 sends it for the Erel Light attacks. */
public class ErelLightExtraSkillGoldenTest {

    @Test
    public void unplacedSentinelMatchesGms() {
        assertBytes("A2050afecb0a010000000000ca61cb0a"
                        + "00000000000000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(181141002, ExtraSkillInfo.unplaced(181101002)));
    }

    @Test
    public void stellarStrikeUnplacedMatchesGms() {
        assertBytes("A20508fecb0a01000000000009fecb0a"
                        + "00000000000000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(181141000, ExtraSkillInfo.unplaced(181141001)));
    }

    @Test
    public void eternalLightUnplacedMatchesGms() {
        assertBytes("A20508fecb0a0100000000009dafd717"
                        + "00000000000000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(181141000, ExtraSkillInfo.unplaced(400011165)));
    }

    @Test
    public void captainWithSentinelMatchesGms() {
        assertBytes("A2050bfecb0a020000000000a6afd717"
                        + "6d000000f0ffffffffff000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "000000000000000000000000000000ca"
                        + "61cb0a6d000000f0ffffffffff000000"
                        + "0001000000ffffffff00000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000000000",
                FieldPacket.registerExtraSkill(new Position(109, -16), 181141003, List.of(400011174, 181101002), true));
    }

    @Test
    public void captainFacingRightMatchesGms() {
        assertBytes("A2050afecb0a020000000000a6afd717"
                        + "2b0100008e0100000100000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "000000000000000000000000000000ca"
                        + "61cb0a2b0100008e0100000100000000"
                        + "0001000000ffffffff00000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000000000",
                FieldPacket.registerExtraSkill(new Position(299, 398), 181141002, List.of(400011174, 181101002), false));
    }

    @Test
    public void radiantSentinelAtMobMatchesGms() {
        assertBytes("A2059dafd7170100000000009eafd717"
                        + "2d000000f0ffffffffff000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(400011165, new ExtraSkillInfo(400011166, new Position(45, -16), true, 0, 1)));
    }

    @Test
    public void radiantSentinelUnplacedMatchesGms() {
        assertBytes("A2059dafd7170100000000009eafd717"
                        + "00000000000000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(400011165, ExtraSkillInfo.unplaced(400011166)));
    }

    @Test
    public void treeOfStarsRegistersItsStrikeUnplacedWithThreeStrikes() {
        ExtraSkillInfo strike = ExtraSkillInfo.unplaced(500001146);
        strike.unk = 3;
        assertBytes("A2057869cd1d0100000000007a69cd1d"
                        + "00000000000000000000000000000300"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(500001144, strike));
    }
}
