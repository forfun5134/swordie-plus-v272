package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.life.Wreckage;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** One Magic Debris cast fires every debris in one packet, at all the enemies in range, each from its debris. */
public class EvanMagicDebrisGoldenTest {

    private static final int OWNER = 1000001;
    private static final int DEBRIS_MS = 20_000;

    private static Wreckage debris(int oid, Position at) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(OWNER);
        Wreckage w = Wreckage.getWreckageBy(chr, Evan.ENHANCED_MAGIC_DEBRIS, at, DEBRIS_MS, 0);
        w.setObjectId(oid);
        return w;
    }

    @Test
    public void aPieceShowsWithItsTimeAfterTheDelayAsGms() {
        // Bright Cube, Bonus Bright Cube.txt 08:22:39.606 ADD_WRECKAGE (character id 1000001 here)
        assertBytes("900341420F003F000000D50000000000"
                        + "0000204E000000000000D64952010000"
                        + "000001000000",
                FieldPacket.addWreckage(debris(0, new Position(63, 213)), 1));
    }

    @Test
    public void firedPiecesGoWithBothFlagsOffAsGms() {
        // Bright Cube, Bonus Bright Cube.txt 08:22:42.543 DEL_WRECKAGE (character id 1000001 here)
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(OWNER);
        assertBytes("910341420F0003000000000000000000"
                        + "0100000002000000",
                FieldPacket.delWreckage(chr, List.of(debris(0, new Position(0, 0)), debris(1, new Position(0, 0)),
                        debris(2, new Position(0, 0)))));
    }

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
        assertBytes("59030041420F00180000000103000000"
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
