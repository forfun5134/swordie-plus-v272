package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The Legion member record and a saved preset, as the client sends and reads them. */
public class UnionMemberGoldenTest {

    private static final String MEMBER = "01000000 339E1000 D9000000 A9080000 00000000 0E010000 2B000000 D0000000"
            + " 323C1F0000000000 0500 416C706861";

    private static Char member() {
        Char chr = spy(MockUtil.createChar());
        chr.setId(0x109E33);
        chr.getAvatarData().getCharacterStat().setName("Alpha");
        chr.getAvatarData().getCharacterStat().setLevel(217);
        chr.getAvatarData().getCharacterStat().setJob(2217);
        doReturn(0x1F3C32L).when(chr).getCombatPower();
        doReturn(208).when(chr).getTotalChuc();
        return chr;
    }

    private static byte[] bytes(String hex) {
        String h = hex.replaceAll("\s+", "");
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    @Test
    public void placedMemberKeepsItsNameAndPosition() {
        UnionMember um = new UnionMember(1, member(), null);
        um.setGridRotation(270);
        um.setGridPos(43);
        var out = new net.swordie.ms.connection.OutPacket();
        um.encode(out);
        PacketBytes.assertBytes(MEMBER, out);
    }

    @Test
    public void savedPresetListsTheGridAndTheMembers() {
        UnionMember um = new UnionMember(1, member(), null);
        um.setGridRotation(270);
        um.setGridPos(43);
        UnionBoard board = new UnionBoard(true);
        board.setSynergyGrid(List.of(7, 1, 3, 4, 5, 6, 0, 2));
        board.setActiveMembers(new HashSet<>(List.of(um)));
        PacketBytes.assertBytes("0A02 01000000 01 07000000 01000000 03000000 04000000 05000000 06000000 00000000"
                + " 02000000 01000000 " + MEMBER, WvsContext.unionPresetInfoResult(1, true, board));
    }

    @Test
    public void clientRecordGivesRotationThenPosition() {
        Char chr = member();
        Account account = mock(Account.class);
        Union union = mock(Union.class);
        when(account.getCharById(0x109E33)).thenReturn(chr);
        when(account.getUnion()).thenReturn(union);
        when(union.isEligibleUnionChar(any())).thenReturn(true);
        UnionMember.setCharGridPos(new InPacket(bytes(MEMBER)), 1, account);
        verify(union).setCharPosForPreset(1, chr, 270, 43);
    }
}
