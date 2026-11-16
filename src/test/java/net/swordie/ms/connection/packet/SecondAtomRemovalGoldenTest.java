package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A second atom the client asked to remove comes back with the reason it sent, one packet per atom. */
public class SecondAtomRemovalGoldenTest {

    private static final int CHR_ID = 1089078;
    private static final int ATOM_ID = 10000000;
    private static final int OPCODE_BYTES = 2;
    private static final int REQUESTED_REMOVAL = 6;
    private static final String REMOVED = "369e100001000000809698000000000006000000";
    private static final String REMOVED_OTHER = "29d40f0001000000849698000000000006000000";

    private static String body(Char chr, int atomId) {
        byte[] data = SecondAtomPool.removeSecondAtom(chr, List.of(atomId), REQUESTED_REMOVAL).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i]));
        }
        return sb.toString();
    }

    @Test
    public void removalCarriesTheClientsReason() {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHR_ID);
        Assert.assertEquals(REMOVED, body(chr, ATOM_ID));
    }

    @Test
    public void removalOfAnotherAtomMatchesToo() {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(0x0FD429);
        Assert.assertEquals(REMOVED_OTHER, body(chr, ATOM_ID + 4));
    }

    @Test
    public void severalAtomsLeaveInOnePacketEach() {
        Char chr = mock(Char.class, CALLS_REAL_METHODS);
        Field field = mock(Field.class);
        Map<Integer, SecondAtom> atoms = new HashMap<>();
        for (int id = ATOM_ID; id < ATOM_ID + 3; id++) {
            SecondAtom atom = mock(SecondAtom.class);
            atoms.put(id, atom);
            doReturn(atom).when(chr).getSecondAtomById(id);
        }
        doReturn(CHR_ID).when(chr).getId();
        doReturn(atoms).when(chr).getSecondAtoms();
        doReturn(field).when(chr).getField();
        chr.removeSecondAtom(List.of(ATOM_ID, ATOM_ID + 1, ATOM_ID + 2), REQUESTED_REMOVAL);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, times(3)).broadcastPacket(sent.capture());
        Assert.assertEquals(OPCODE_BYTES + REMOVED.length() / 2, sent.getAllValues().get(0).getData().length);
        Assert.assertTrue(atoms.isEmpty());
    }
}
