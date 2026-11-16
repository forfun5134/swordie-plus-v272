package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class MechanicGoldenTest {

    @Test
    public void homingBeaconFiresEveryRocketInOnePacket() {
        // Mechanic Skills.txt 13:23:52.486 CREATE_FORCE_ATOM: 9 rockets at the 2 enemies the cast locked on to
        ForceAtomEnum fae = ForceAtomEnum.MECH_MEGA_ROCKET_2;
        int createTime = 0x0BC9BBE1;
        int[][] impactAndAngle = {{13, 10}, {14, 39}, {10, 10}, {11, 44}, {11, 10}, {14, 33}, {10, 47}, {13, 29}, {10, 37}};
        List<ForceAtomInfo> rockets = new ArrayList<>();
        for (int i = 0; i < impactAndAngle.length; i++) {
            rockets.add(new ForceAtomInfo(2 + i, fae.getInc(), 50, impactAndAngle[i][0], impactAndAngle[i][1], 500,
                    createTime, 0, 0, new Position()));
        }
        ForceAtom fa = new ForceAtom(0x109E3C, fae, List.of(0x8D6622, 0x8D6624), Mechanic.ADV_HOMING_BEACON, rockets);
        fa.setPosition(new Position(305, -236));
        assertBytes("5803003C9E100014000000010200000022668D0024668D0081BC170201020000"
                        + "000000000002000000320000000D0000000A000000F401000000000000000000"
                        + "00E1BBC90B000000000000000000000000000103000000000000000200000032"
                        + "0000000E00000027000000F40100000000000000000000E1BBC90B0000000000"
                        + "000000000000000001040000000000000002000000320000000A0000000A0000"
                        + "00F40100000000000000000000E1BBC90B000000000000000000000000000105"
                        + "0000000000000002000000320000000B0000002C000000F40100000000000000"
                        + "000000E1BBC90B00000000000000000000000000010600000000000000020000"
                        + "00320000000B0000000A000000F40100000000000000000000E1BBC90B000000"
                        + "0000000000000000000001070000000000000002000000320000000E00000021"
                        + "000000F40100000000000000000000E1BBC90B00000000000000000000000000"
                        + "01080000000000000002000000320000000A0000002F000000F4010000000000"
                        + "0000000000E1BBC90B0000000000000000000000000001090000000000000002"
                        + "000000320000000D0000001D000000F40100000000000000000000E1BBC90B00"
                        + "000000000000000000000000010A0000000000000002000000320000000A0000"
                        + "0025000000F40100000000000000000000E1BBC90B0000000000000000000000"
                        + "0000003101000014FFFFFF",
                FieldPacket.createForceAtom(fa));
    }

    @Test
    public void supportUnitHealShowsOnTheHealedCharacter() {
        // Mechanic Skills.txt 13:24:42.206 EFFECT after the Enhanced Support Unit's heal (25 of 25 heals)
        assertBytes("EE040582E317021E00000000FFFFFFFFFFFFFFFF",
                UserPacket.effect(Effect.supportUnitHeal(Mechanic.ENHANCED_SUPPORT_UNIT, 30)));
    }
}
