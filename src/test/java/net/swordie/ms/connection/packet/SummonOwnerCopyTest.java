package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The owner's !remote copy hears of the summon under the copy's own ids; the summon itself keeps its own meanwhile. */
public class SummonOwnerCopyTest {

    private static final int OWNER_ID = 0x109E3C;
    private static final int COPY_ID = 0x109E3D;
    private static final int SUMMON_ID = 0x042733;
    private static final int CHAR_ID_AT = 2;
    private static final int SUMMON_ID_AT = 6;

    @Test
    public void theCopysPacketLeavesTheSummonAsItIs() {
        Char owner = mock(Char.class);
        Char copy = mock(Char.class);
        when(owner.getId()).thenReturn(OWNER_ID);
        when(copy.getId()).thenReturn(COPY_ID);
        when(owner.getCopy()).thenReturn(copy);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setField(mock(Field.class));
        summon.setObjectId(SUMMON_ID);
        summon.setSkillID(Mechanic.BOTS_N_TOTS);
        List<OutPacket> toOwner = new ArrayList<>();
        List<Integer> idsWhileWriting = new ArrayList<>();
        List<Char> ownersWhileWriting = new ArrayList<>();
        doAnswer(inv -> {
            toOwner.add(inv.getArgument(0));
            idsWhileWriting.add(summon.getObjectId());
            ownersWhileWriting.add(summon.getChr());
            return null;
        }).when(owner).write(any(OutPacket.class));

        summon.broadcastLeavePacket();

        assertEquals(1, toOwner.size());
        ByteBuffer sent = ByteBuffer.wrap(toOwner.get(0).getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(COPY_ID, sent.getInt(CHAR_ID_AT));
        assertNotEquals(SUMMON_ID, sent.getInt(SUMMON_ID_AT));
        assertEquals("the summon's id while the copy's packet was made and sent", SUMMON_ID, (int) idsWhileWriting.get(0));
        assertSame(owner, ownersWhileWriting.get(0));
        assertEquals(SUMMON_ID, summon.getObjectId());
        assertSame(owner, summon.getChr());
    }
}
