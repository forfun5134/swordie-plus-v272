package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.SecondAtomPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Assize: the vassals' marks, a charging imp and the Fel Storm order, against the bytes GMS v272 sent. */
public class LetheAssizeGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final List<Integer> IMP_SHAPES = List.of(132, 133, 134, 135, 139, 140);

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void aDreadKnightMarksThreeMobsWithItsHitDelays() {
        AssizeMarks marks = new AssizeMarks();
        long now = 1_000_000;
        assertFalse(marks.mark(0x8d3617, AssizeMarks.DREAD_KNIGHT, 290, now));
        marks.mark(0x8d3d5b, AssizeMarks.DREAD_KNIGHT, 360, now);
        marks.mark(0x8d3d5c, AssizeMarks.DREAD_KNIGHT, 430, now);
        assertEquals("b15d730b010300000017368d000000000000000000000000002201000001000000005b3d8d00000000000000000000"
                        + "0000006801000001000000005c3d8d00000000000000000000000000ae01000001000000000300000017368d0002"
                        + "0000005b3d8d00020000005c3d8d000200000000000000",
                body(UserLocal.mobAdvMark(AdventurerMark.vassals(Lethe.ASSIZE, marks.entries(now)))));
    }

    @Test
    public void rampageStacksItsMarkOnAMobTheVargrMarked() {
        AssizeMarks marks = new AssizeMarks();
        long now = 1_000_000;
        marks.mark(0x9220bc, AssizeMarks.VARGR, 59, now);
        marks.entries(now);
        for (int i = 0; i < 7; i++) {
            assertFalse(marks.stack(0x9220bc, AssizeMarks.VARGR, 0, now));
        }
        assertEquals("b15d730b0101000000bc20920000000000000000000000000000000000010000000001000000bc2092000100000001"
                        + "000000bc20920000000000070000000000000000000000",
                body(UserLocal.mobAdvMark(AdventurerMark.vassals(Lethe.ASSIZE, marks.entries(now)))));
    }

    @Test
    public void anotherVassalsEdictTakesOneOfTheLargestOtherStack() {
        AssizeMarks marks = new AssizeMarks();
        for (int i = 0; i < 4; i++) {
            marks.stack(1, AssizeMarks.IMP, 0, 0);
        }
        for (int i = 0; i < 16; i++) {
            marks.stack(1, AssizeMarks.VARGR, 0, 0);
        }
        for (int i = 0; i < 21; i++) {
            marks.stack(1, AssizeMarks.DREAD_KNIGHT, 0, 0);
        }
        assertTrue(marks.stack(1, AssizeMarks.DREAD_KNIGHT, 0, 0));
        marks.consume(1, AssizeMarks.DREAD_KNIGHT);
        assertEquals(List.of(4, 15, 22, 0),
                Arrays.stream(marks.entries(0).get(0).stacks()).boxed().toList());
    }

    @Test
    public void aVassalOfAnotherKindChangesTheMark() {
        AssizeMarks marks = new AssizeMarks();
        marks.mark(1, AssizeMarks.VARGR, 59, 0);
        assertFalse(marks.mark(1, AssizeMarks.VARGR, 59, 10));
        assertTrue(marks.mark(1, AssizeMarks.IMP, 239, 20));
    }

    @Test
    public void aChargingImpStartsRightOfItsMob() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xc71368);
        SecondAtom imp = new SecondAtom(10000000, 134, 0, 0xc71368, 0x8d61c8, Lethe.ASSIZE, 0, 210, 3, 5000, 3, 1,
                new Position(95, -1237), IMP_SHAPES).withoutGroup().besideTarget(true);
        assertEquals("6813c70001000000809698000000000086000000000000006813c700c8618d0000000000d200000003000000b15d730b"
                        + "000000000000000088130000030000000100000000000000000000005f0000002bfbffff00000100000600000084"
                        + "0000008500000086000000870000008b0000008c000000ffffffff0000000000000000000000000000ffffffff00"
                        + "000000",
                body(SecondAtomPool.createMultipleSecondAtoms(owner, List.of(imp))));
    }

    @Test
    public void theThirtiethImpOrdersFelStorm() {
        assertEquals("b55d730b010000000000b55d730b1a0300002bffffffffff0000000004000000ffffffff000000000000000000000000"
                        + "00000000000000000000000000000000000000000000000000",
                body(FieldPacket.registerExtraSkill(Lethe.EDICT_FEL_STORM, new ExtraSkillInfo(Lethe.EDICT_FEL_STORM,
                        new Position(794, -213), true, 0, 4))));
    }
}
