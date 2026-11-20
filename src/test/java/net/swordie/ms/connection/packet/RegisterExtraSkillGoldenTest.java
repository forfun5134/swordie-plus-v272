package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Ignore;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** REGISTER_EXTRA_SKILL as GMS v272 sends it (0x05A1, 67 bytes per entry). */
public class RegisterExtraSkillGoldenTest {

    @Test
    @Ignore("no v272 GMS packet of it in the logs")
    public void registerExtraSkillMatchesGms() {
        // payload as int32 values (first 17): 400031017 1 -47579136 4003799 -28311552 131071 210 1 -1 0 0 0 0 0 0 0 0
        assertBytes("A20529FDD7170100000000002AFDD717"
                        + "3D00000050FEFFFF0100D20000000100"
                        + "0000FFFFFFFF00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(400031017, new ExtraSkillInfo(400031018, new Position(61, -432), true, 210, 1)));
    }
    @Test
    @Ignore("no v272 GMS packet of it in the logs")
    public void spiritStrikeIiMatchesGms() {
        assertBytes("A205DC5B9A09010000000000DC5B9A09"
                        + "A4000000FFFFFFFF0100000000000100"
                        + "0000FFFFFFFF00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(161111004, new ExtraSkillInfo(161111004, new Position(164, -1), true, 0, 1)));
    }

    @Test
    @Ignore("no v272 GMS packet of it in the logs")
    public void rainingBlossomsMatchesGms() {
        assertBytes("A205F1579A09010000000000DA5B9A09"
                        + "43010000130100000000000000000100"
                        + "0000FFFFFFFF00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(161110001, new ExtraSkillInfo(161111002, new Position(323, 275), false, 0, 1)));
    }

    @Test
    public void hexaSpiritStrikeAimsAtTheHitEnemy() {
        assertBytes("A20509d19a0901000000000009d19a09"
                        + "1c000000370000000100000000000100"
                        + "0000ffffffff00000000010000002b25"
                        + "8e000000000000000000000000000000"
                        + "000000000000000000000000000000",
                FieldPacket.registerExtraSkill(161141001, new ExtraSkillInfo(161141001, new Position(28, 55), true, 0, 1)
                        .withTargets(List.of(9315627))));
    }

    @Test
    @Ignore("no v272 GMS packet of it in the logs")
    public void spiritStrikeIiiAimsAtTheHitEnemy() {
        assertBytes("A205EA829A09010000000000EA829A09"
                        + "FCFDFFFF12FFFFFF0100000000000100"
                        + "0000FFFFFFFF0000000001000000F401"
                        + "1A0C0000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(161121002, new ExtraSkillInfo(161121002, new Position(-516, -238), true, 0, 1)
                        .withTargets(List.of(203031028))));
    }

    @Test
    public void bladeOfTheUnboundHeartRegistersItsStrikeUnplaced() {
        assertBytes("A20592afd71701000000000093afd717"
                        + "00000000000000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(400011154, ExtraSkillInfo.unplaced(400011155)));
    }

    @Test
    public void soulImmeasurableStrikeStandsAtTheCaster() {
        assertBytes("A2058eafd7170100000000008fafd717"
                        + "d1000000370000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(400011150, new ExtraSkillInfo(400011151, new Position(209, 55), false, 0, 1).withoutFacing()));
    }

    @Test
    public void thousandBlossomFlurryBarrageStandsAtTheCaster() {
        assertBytes("A2058cafd7170100000000008dafd717"
                        + "b3000000370000000000000000000100"
                        + "0000ffffffff00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(400011148, new ExtraSkillInfo(400011149, new Position(179, 55), false, 0, 1).withoutFacing()));
    }
}
