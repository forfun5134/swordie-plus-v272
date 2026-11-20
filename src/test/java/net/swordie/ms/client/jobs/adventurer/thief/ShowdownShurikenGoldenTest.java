package net.swordie.ms.client.jobs.adventurer.thief;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.connection.packet.SecondAtomPool;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Showdown's dark shurikens (CREATE_MULTIPLE_SECOND_ATOMS) as GMS sends them for a caster facing right. */
public class ShowdownShurikenGoldenTest {

    private static final int[][] RING = {{35, 325, -145}, {0, 230, -176}, {330, 135, -145}, {150, 320, -45}, {180, 230, 0},
            {210, 150, -45}};

    @Test
    public void shurikenRingMatchesGms() {
        Char chr = new Char();
        chr.setId(1000001);
        chr.setPosition(new Position(51, 0));
        chr.setSecondAtomKeyCounter(10000000);
        List<SecondAtomInfo> infos = new ArrayList<>();
        for (int[] atom : RING) {
            SecondAtomInfo sai = new SecondAtomInfo();
            sai.setDataIndex(33);
            sai.setAttackableCount(1);
            sai.setEnableDelay(120);
            sai.setExpire(2000);
            sai.setRotate(atom[0]);
            sai.setPosition(new Position(atom[1], atom[2]));
            infos.add(sai);
        }
        var atoms = NightLord.showdownRing(chr, NightLord.SHOWDOWN_SHURIKEN, infos, 810, 60, List.of(4, 2, 3, 5, 1, 0),
                false, 30);
        assertBytes("7E0441420F0006000000809698008096"
                        + "9800210000000000000041420F000000"
                        + "00001A0400009204000023000000BCE1"
                        + "3E00000000001E000000EA0B00002300"
                        + "00000100000000000000000000007801"
                        + "00006FFFFFFF000000000000000000FF"
                        + "FFFFFF00000000000000000000000000"
                        + "00FFFFFFFF8196980080969800210000"
                        + "000100000041420F0000000000A20300"
                        + "001A04000000000000BCE13E00000000"
                        + "001E000000720B000000000000010000"
                        + "0000000000000000001901000050FFFF"
                        + "FF000000000000000000FFFFFFFF0000"
                        + "000000000000000000000000FFFFFFFF"
                        + "82969800809698002100000002000000"
                        + "41420F0000000000DE03000056040000"
                        + "4A010000BCE13E00000000001E000000"
                        + "AE0B00004A0100000100000000000000"
                        + "00000000BA0000006FFFFFFF00000000"
                        + "0000000000FFFFFFFF00000000000000"
                        + "00000000000000FFFFFFFF8396980080"
                        + "969800210000000300000041420F0000"
                        + "00000056040000CE04000096000000BC"
                        + "E13E00000000001E000000260C000096"
                        + "00000001000000000000000000000073"
                        + "010000D3FFFFFF000000000000000000"
                        + "FFFFFFFF000000000000000000000000"
                        + "0000FFFFFFFF84969800809698002100"
                        + "00000400000041420F00000000006603"
                        + "0000DE030000B4000000BCE13E000000"
                        + "00001E000000360B0000B40000000100"
                        + "00000000000000000000190100000000"
                        + "0000000000000000000000FFFFFFFF00"
                        + "00000000000000000000000000FFFFFF"
                        + "FF859698008096980021000000050000"
                        + "0041420F00000000002A030000A20300"
                        + "00D2000000BCE13E00000000001E0000"
                        + "00FA0A0000D200000001000000000000"
                        + "0000000000C9000000D3FFFFFF000000"
                        + "000000000000FFFFFFFF000000000000"
                        + "0000000000000000FFFFFFFF00000000",
                SecondAtomPool.createMultipleSecondAtoms(chr, atoms));
    }
}
