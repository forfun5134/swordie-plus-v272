package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/** The Legion window and the Tower of Oz timer. */
public class UnionResultGoldenTest {

    private static final String LISTED_MEMBER = "01000000 41420F00 D9000000 A9080000 00000000 00000000 FFFFFFFF"
            + " D0000000 323C1F0000000000 0500 416C706861";
    /** No active members, the four optional members absent, an empty special member map and nothing after it. */
    private static final String BLOCK_TAIL = "00000000 00000000 00";

    private static Char listed() {
        Char chr = spy(MockUtil.createChar());
        chr.setId(1000001);
        chr.getAvatarData().getCharacterStat().setName("Alpha");
        chr.getAvatarData().getCharacterStat().setLevel(217);
        chr.getAvatarData().getCharacterStat().setJob(2217);
        doReturn(0x1F3C32L).when(chr).getCombatPower();
        doReturn(208).when(chr).getTotalChuc();
        return chr;
    }

    @Test
    public void legionAndOz() {
        assertBytes("F90A 05000000 00 03000000 00000000 " + BLOCK_TAIL,
                CUIHandler.unionResult(5, 3, List.of(), mock(UnionBoard.class), null, null, null));
        assertBytes("FFFF 01000000 01000000 E8030000 00000000 88130000 1BA40000", CUIHandler.towerOfOzUpdate(true, 1000, 5000));
        assertBytes("FFFF 01000000 02000000 E8030000 00000000 88130000 1BA40000", CUIHandler.towerOfOzUpdate(false, 1000, 5000));
    }

    @Test
    public void windowEndsWithTheEmptySpecialMemberMap() {
        assertBytes("F90A 00000000 00 00000000 01000000 " + LISTED_MEMBER + BLOCK_TAIL,
                CUIHandler.unionResult(0, 0, List.of(listed()), mock(UnionBoard.class), null, null, null));
    }

    @Test
    public void assignResultEndsWithTheEmptySpecialMemberMap() {
        assertBytes("0502 00000000 01000000 " + LISTED_MEMBER + BLOCK_TAIL,
                CUIHandler.unionAssignResult(0, List.of(listed()), mock(UnionBoard.class), null, null, null));
    }
}
