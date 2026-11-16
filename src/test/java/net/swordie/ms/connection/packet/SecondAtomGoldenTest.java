package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** CREATE_MULTIPLE_SECOND_ATOMS: the Raining Blossoms petals and Sol Hecate's particles as GMS sends them. */
public class SecondAtomGoldenTest {

    @Test
    public void rainingBlossomsPetalsMatchGms() {
        Char chr = new Char();
        chr.setId(1092278);
        List<Integer> custom = List.of(105, 117);
        List<SecondAtom> atoms = List.of(
                new SecondAtom(10000035, 117, 0, 1092278, 0, 161111002, 60, 300, -104, 4000, -104, 1, new Position(1231, -68), custom).withoutGroup(),
                new SecondAtom(10000036, 105, 1, 1092278, 0, 161111002, 60, 300, -92, 4000, -92, 1, new Position(1128, -35), custom).withoutGroup(),
                new SecondAtom(10000037, 105, 2, 1092278, 0, 161111002, 60, 300, 53, 4000, 53, 1, new Position(1279, 3), custom).withoutGroup(),
                new SecondAtom(10000038, 117, 3, 1092278, 0, 161111002, 60, 300, -88, 4000, -88, 1, new Position(1177, 18), custom).withoutGroup(),
                new SecondAtom(10000039, 117, 4, 1092278, 0, 161111002, 60, 300, 105, 4000, 105, 1, new Position(1128, 20), custom).withoutGroup());
        assertBytes("7D04B6AA100005000000A39698000000"
                        + "00007500000000000000B6AA10000000"
                        + "00003C0000002C01000098FFFFFFDA5B"
                        + "9A090000000000000000A00F000098FF"
                        + "FFFF010000000000000000000000CF04"
                        + "0000BCFFFFFF00000000000200000069"
                        + "00000075000000FFFFFFFF0000000000"
                        + "000000000000000000FFFFFFFFA49698"
                        + "00000000006900000001000000B6AA10"
                        + "00000000003C0000002C010000A4FFFF"
                        + "FFDA5B9A090000000000000000A00F00"
                        + "00A4FFFFFF0100000000000000000000"
                        + "0068040000DDFFFFFF00000000000200"
                        + "00006900000075000000FFFFFFFF0000"
                        + "000000000000000000000000FFFFFFFF"
                        + "A5969800000000006900000002000000"
                        + "B6AA1000000000003C0000002C010000"
                        + "35000000DA5B9A090000000000000000"
                        + "A00F0000350000000100000000000000"
                        + "00000000FF0400000300000000000000"
                        + "00020000006900000075000000FFFFFF"
                        + "FF0000000000000000000000000000FF"
                        + "FFFFFFA6969800000000007500000003"
                        + "000000B6AA1000000000003C0000002C"
                        + "010000A8FFFFFFDA5B9A090000000000"
                        + "000000A00F0000A8FFFFFF0100000000"
                        + "00000000000000990400001200000000"
                        + "00000000020000006900000075000000"
                        + "FFFFFFFF000000000000000000000000"
                        + "0000FFFFFFFFA7969800000000007500"
                        + "000004000000B6AA1000000000003C00"
                        + "00002C01000069000000DA5B9A090000"
                        + "000000000000A00F0000690000000100"
                        + "00000000000000000000680400001400"
                        + "00000000000000020000006900000075"
                        + "000000FFFFFFFF000000000000000000"
                        + "0000000000FFFFFFFF00000000",
                SecondAtomPool.createMultipleSecondAtoms(chr, atoms));
    }

    @Test
    public void solHecateParticlesMatchGms() {
        Char chr = new Char();
        chr.setId(1037353);
        int skill = 500001010;
        int[] rotations = {171, -133, -117, -55};
        Position[] spots = {new Position(2095, -1642), new Position(1883, -1514), new Position(2231, -1524),
                new Position(1897, -1657)};
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < spots.length; i++) {
            SecondAtom atom = new SecondAtom(10000000 + i, 123, i, 1037353, 13408140, skill, 0, 360, rotations[i], 5000,
                    rotations[i], 1, spots[i], List.of());
            atom.setFirstAngleStart(1);
            atoms.add(atom.special().inGroupOf(10000000, 1));
        }
        assertBytes("7D0429D40F0004000000809698008096"
                        + "98007B0000000000000029D40F008C97"
                        + "CC000000000068010000AB000000F268"
                        + "CD1D000000000100000088130000AB00"
                        + "00000100000000000000000000002F08"
                        + "000096F9FFFF000001000000000000FF"
                        + "FFFFFF00000000000000000000000000"
                        + "000100000081969800809698007B0000"
                        + "000100000029D40F008C97CC00000000"
                        + "00680100007BFFFFFFF268CD1D000000"
                        + "0001000000881300007BFFFFFF010000"
                        + "0000000000000000005B07000016FAFF"
                        + "FF000001000000000000FFFFFFFF0000"
                        + "00000000000000000000000001000000"
                        + "82969800809698007B00000002000000"
                        + "29D40F008C97CC000000000068010000"
                        + "8BFFFFFFF268CD1D0000000001000000"
                        + "881300008BFFFFFF0100000000000000"
                        + "00000000B70800000CFAFFFF00000100"
                        + "0000000000FFFFFFFF00000000000000"
                        + "00000000000000010000008396980080"
                        + "9698007B0000000300000029D40F008C"
                        + "97CC000000000068010000C9FFFFFFF2"
                        + "68CD1D000000000100000088130000C9"
                        + "FFFFFF01000000000000000000000069"
                        + "07000087F9FFFF000001000000000000"
                        + "FFFFFFFF000000000000000000000000"
                        + "00000100000000000000",
                SecondAtomPool.createMultipleSecondAtoms(chr, atoms));
    }
}
