package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Enhanced Support Unit's area (AFFECTED_AREA_CREATED) as GMS sends it next to the unit. */
public class SupportUnitAreaGoldenTest {

    private static final int ENHANCED_SUPPORT_UNIT = 35120002;

    @Test
    public void unitAreaMatchesGms() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(1000001);
        AffectedArea aa = new AffectedArea(ENHANCED_SUPPORT_UNIT);
        aa.setObjectId(5);
        aa.setOwner(owner);
        aa.setSkillID(ENHANCED_SUPPORT_UNIT);
        aa.setSlv(30);
        aa.setDelay((short) 10);
        aa.setOption(1);
        aa.setPosition(new Position(-234, 154));
        aa.setRect(new Rect(-634, -246, 166, 554));
        aa.setDuration(128999);
        assertBytes("8207050000000041420F0082E317021E000A0086FDFFFF0AFFFFFFA60000002A0200000000000016"
                        + "FF9A0000000000010000000000000000000000000000000000000000E7F701000000000000000000"
                        + "00010000000000",
                FieldPacket.affectedAreaCreated(aa));
    }
}
