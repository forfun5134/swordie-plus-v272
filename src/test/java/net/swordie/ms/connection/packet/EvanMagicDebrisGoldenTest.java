package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** One Magic Debris cast fires every debris in one packet, at all the enemies in range, each from its debris. */
public class EvanMagicDebrisGoldenTest {

    @Test
    public void castFiresEveryDebrisInOnePacket() {
        // Bright Cube, Bonus Bright Cube.txt 08:22:42.543 CREATE_FORCE_ATOM (character id 1000001 here)
        ForceAtomEnum fae = ForceAtomEnum.ADV_WRECKAGE;
        int createTime = 0x0AB6087D;
        List<ForceAtomInfo> infos = List.of(
                new ForceAtomInfo(2, fae.getInc(), 42, 4, 174, 0, createTime, 0, 0, new Position(63, 213)),
                new ForceAtomInfo(3, fae.getInc(), 41, 3, 296, 0, createTime, 0, 0, new Position(249, -223)),
                new ForceAtomInfo(4, fae.getInc(), 41, 4, 304, 0, createTime, 0, 0, new Position(252, -226)));
        ForceAtom fa = new ForceAtom(1000001, fae, List.of(0x9C0936, 0x9C0938, 0x9C0939),
                Evan.ENHANCED_MAGIC_DEBRIS, infos);
        assertBytes("58030041420F00180000000103000000"
                        + "36099C0038099C0039099C00D6495201"
                        + "010200000000000000010000002A0000"
                        + "0004000000AE000000000000003F0000"
                        + "00D50000007D08B60A00000000000000"
                        + "00000000000001030000000000000001"
                        + "00000029000000030000002801000000"
                        + "000000F900000021FFFFFF7D08B60A00"
                        + "00000000000000000000000001040000"
                        + "00000000000100000029000000040000"
                        + "003001000000000000FC0000001EFFFF"
                        + "FF7D08B60A0000000000000000000000"
                        + "000000FFFFFFFF",
                FieldPacket.createForceAtom(fa));
    }
}
