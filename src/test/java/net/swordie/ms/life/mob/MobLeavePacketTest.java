package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Field.removeLife(id, true) shows a life's leave through broadcastLeavePacket. A mob had none (Life's is empty), so a
 * mob a script took away stayed on everyone's screen: Erda Spectrum's scored clusters and pushed Arma Jr., Ranheim
 * Defense's destroyed Body Fragments, Spirit Savior's Toxic Spirit when it grew.
 */
public class MobLeavePacketTest {

    @Test
    public void aMobTakenAwaySendsItsLeave() {
        Field field = mock(Field.class);
        Mob mob = new Mob(9833981);
        mob.setObjectId(0x0F42BC);
        mob.setField(field);

        mob.broadcastLeavePacket();

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        assertEquals(OutHeader.MOB_LEAVE_FIELD.getValue(), sent.getValue().getHeader());
        String hex = PacketBytes.hex(sent.getValue());
        assertTrue(hex, hex.contains("BC 42 0F 00 01"));
    }
}
