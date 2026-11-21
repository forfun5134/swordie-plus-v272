package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A summon taken off because its skill was cast again leaves as GMS shows it. */
public class SummonRecastGoldenTest {

    @Test
    public void recastSummonLeavesWithTheRecastTypeAsGms() {
        // Mechanic Skills.txt 13:26:15.981, Bots 'n Tots cast again
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0x109E3C);
        Field field = mock(Field.class);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setField(field);
        summon.setObjectId(0x042733);
        summon.setSkillID(Mechanic.BOTS_N_TOTS);
        summon.setRecast(true);
        summon.broadcastLeavePacket();
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, atLeastOnce()).broadcastPacket(sent.capture());
        assertEquals("99063C9E1000332704000D", PacketBytes.hex(sent.getAllValues().get(0)).replace(" ", "").toUpperCase());
    }
}
