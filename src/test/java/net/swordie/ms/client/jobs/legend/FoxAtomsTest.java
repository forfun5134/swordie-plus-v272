package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.connection.packet.SecondAtomPool;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Fox Spirits and Fox Marble Fusion atoms as GMS sends them. */
public class FoxAtomsTest {

    private static final int CHR_ID = 1089078;
    private static final int FIRST_ATOM_ID = 10000000;
    private static final int OPCODE_BYTES = 2;
    private static final int FOX_SPIRITS_ATOM = 25100010;
    private static final int FOX_MARBLE_FUSION = 25121131;
    private static final int FOX_SPIRIT_SHAPE = 62;
    private static final int FOX_SPIRIT_ENABLE_DELAY = 420;
    private static final int ATOM_LIFETIME = 5000;
    private static final int FOX_SPIRIT_ATTACKS = 3;
    private static final int MARBLE_BURST = 3;
    private static final int MARBLE_INDEX_DELAY = 120;
    private static final String FOX_SPIRIT = "369e10000100000080969800809698003e00000000000000369e10000000000000000000a401000000000000eafe7e0100000000000000008813000000000000030000000000000000000000a0faffffa4ffffff000000000000000000ffffffff0000000000000000000000000000ffffffff00000000";
    private static final String MARBLE = "369e10000300000095969800959698004000000000000000369e10000000000000000000a4010000000000006b517f010000000000000000881300000000000003000000000000000000000010ffffffceffffff00000000000400000040000000410000004200000043000000ffffffff0000000000000000000000000000ffffffff96969800969698004200000001000000369e100000000000780000001c020000000000006b517f01000000000000000088130000000000000300000000000000000000004affffff0900000000000000000400000040000000410000004200000043000000ffffffff0000000000000000000000000000ffffffff97969800979698004100000002000000369e100000000000f000000094020000000000006b517f010000000000000000881300000000000003000000000000000000000015ffffffcd00000000000000000400000040000000410000004200000043000000ffffffff0000000000000000000000000000ffffffff00000000";
    private static final int[] MARBLE_SPOTS_X = {-170, -45, -45, -130, -130, -155, -90, -95, -155, -219, -217, -186, -183, -188, -223};
    private static final int[] MARBLE_SPOTS_Y = {-60, -185, 75, 30, -145, -110, -170, 55, -15, -10, -95, -147, 51, -204, 96};

    private static Char chr() {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHR_ID);
        return chr;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i]));
        }
        return sb.toString();
    }

    private static SecondAtomInfo foxSpiritInfo() {
        SecondAtomInfo sai = new SecondAtomInfo();
        sai.setDataIndex(FOX_SPIRIT_SHAPE);
        sai.setEnableDelay(FOX_SPIRIT_ENABLE_DELAY);
        sai.setExpire(ATOM_LIFETIME);
        return sai;
    }

    private static SecondAtomInfo marbleInfo() {
        SecondAtomInfo sai = new SecondAtomInfo();
        sai.setEnableDelay(FOX_SPIRIT_ENABLE_DELAY);
        sai.setExpire(ATOM_LIFETIME);
        for (int shape = 64; shape <= 67; shape++) {
            sai.addCustom(shape);
        }
        for (int i = 0; i < MARBLE_SPOTS_X.length; i++) {
            sai.addExtraPos(new Position(MARBLE_SPOTS_X[i], MARBLE_SPOTS_Y[i]));
        }
        return sai;
    }

    @Test
    public void foxSpiritMatchesTheBytes() {
        SecondAtom atom = FoxAtoms.spirit(() -> FIRST_ATOM_ID, CHR_ID, FOX_SPIRITS_ATOM, foxSpiritInfo(),
                FOX_SPIRIT_ATTACKS, new Position(-1376, -92));
        Assert.assertEquals(FOX_SPIRIT, hex(SecondAtomPool.createMultipleSecondAtoms(chr(), List.of(atom)).getData()));
    }

    @Test
    public void aCharactersFirstAtomTakesGmsFirstId() {
        Char chr = new Char();
        chr.setId(CHR_ID);
        SecondAtom atom = FoxAtoms.spirit(chr::getNewSecondAtomKey, CHR_ID, FOX_SPIRITS_ATOM, foxSpiritInfo(),
                FOX_SPIRIT_ATTACKS, new Position(-1376, -92));
        Assert.assertEquals(FOX_SPIRIT, hex(SecondAtomPool.createMultipleSecondAtoms(chr, List.of(atom)).getData()));
        Assert.assertEquals(FIRST_ATOM_ID + 1, chr.getNewSecondAtomKey());
        chr.clearSecondAtomMap();
        Assert.assertEquals(FIRST_ATOM_ID, chr.getNewSecondAtomKey());
    }

    @Test
    public void marbleBurstMatchesTheBytes() {
        int[] picks = {0, 13, 1, 4, 0, 11};
        int[] next = {0};
        int[] ids = {FIRST_ATOM_ID + 21};
        List<SecondAtom> atoms = FoxAtoms.marble(() -> ids[0]++, CHR_ID, FOX_MARBLE_FUSION, marbleInfo(), MARBLE_BURST,
                MARBLE_INDEX_DELAY, FOX_SPIRIT_ATTACKS, new Position(-52, 154), bound -> picks[next[0]++]);
        Assert.assertEquals(MARBLE, hex(SecondAtomPool.createMultipleSecondAtoms(chr(), atoms).getData()));
    }
}
