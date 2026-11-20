package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Kinetic Combo's three energy bombs and its skill effect as GMS sends them. */
public class KinesisKineticComboGoldenTest {

    private static final int KINETIC_COMBO = 142110006;
    private static final int CHAR_ID = 1000001;
    private static final int MOB = 0xCEFBCA;

    @Test
    public void bombsMatchGms() {
        Char chr = new Char();
        chr.setId(CHAR_ID);
        int[] createDelays = {151, 304, 106};
        int[] rotations = {115, 28, 96};
        Position[] spots = {new Position(175, -117), new Position(54, -81), new Position(117, -65)};
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < spots.length; i++) {
            atoms.add(new SecondAtom(10000000 + i, 121, i, CHAR_ID, MOB, KINETIC_COMBO, createDelays[i],
                    createDelays[i] + 360, rotations[i], 5000, rotations[i], 1, spots[i], List.of()).withoutGroup());
        }
        assertBytes("7E04"
                        + "41420F00030000008096980000000000790000000000000041420F00CAFBCE00"
                        + "97000000FF01000073000000366D780800000000000000008813000073000000"
                        + "010000000000000000000000AF0000008BFFFFFF000000000000000000FFFFFF"
                        + "FF0000000000000000000000000000FFFFFFFF81969800000000007900000001"
                        + "00000041420F00CAFBCE0030010000980200001C000000366D78080000000000"
                        + "000000881300001C00000001000000000000000000000036000000AFFFFFFF00"
                        + "0000000000000000FFFFFFFF0000000000000000000000000000FFFFFFFF8296"
                        + "980000000000790000000200000041420F00CAFBCE006A000000D20100006000"
                        + "0000366D78080000000000000000881300006000000001000000000000000000"
                        + "000075000000BFFFFFFF000000000000000000FFFFFFFF000000000000000000"
                        + "0000000000FFFFFFFF00000000",
                SecondAtomPool.createMultipleSecondAtoms(chr, atoms));
    }

    @Test
    public void effectMatchesGms() {
        assertBytes("EF04 01 36 6D 78 08 46 00 00 00 0F 00 00 00 01 FF FF FF FF",
                UserPacket.effect(Effect.skillUse(KINETIC_COMBO, 70, 15, 0)));
    }
}
