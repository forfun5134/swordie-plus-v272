package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.Summon;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** 272 0x1446760c0: owner and object IDs, then action and skill override. */
public class SummonedAssistAttackRequestTest {
    private Summon summon() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(20);
        Summon summon = mock(Summon.class);
        when(summon.getChr()).thenReturn(owner);
        when(summon.getObjectId()).thenReturn(1000115);
        return summon;
    }

    @Test public void condemnationRequestIncludesTheMissingSkillOverride() {
        // The reported crash frame was this one without the last four zero bytes.
        var packet = Summoned.summonedAssistAttackRequest(summon(), 0);
        assertBytes("a406 14000000 b3420f00 00000000 00000000", packet);
        var reader = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(1700, Short.toUnsignedInt(reader.getShort()));
        assertEquals(20, reader.getInt());
        assertEquals(1000115, reader.getInt());
        assertEquals(0, reader.getInt()); // use default attack action
        assertEquals(0, reader.getInt()); // use the summon's skill, not an override
        assertFalse(reader.hasRemaining());
    }

    @Test public void nonDefaultActionsKeepTheirOwnField() {
        // Ho Young also uses this shared packet builder with an explicit action.
        assertBytes("a406 14000000 b3420f00 0b000000 00000000",
                Summoned.summonedAssistAttackRequest(summon(), 11));
    }
}
