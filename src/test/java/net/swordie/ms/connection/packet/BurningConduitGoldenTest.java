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

/** Burning Conduit's pentacle (AFFECTED_AREA_CREATED) as GMS sends it: delay 6 and the stretched duration. */
public class BurningConduitGoldenTest {

    private static final int BURNING_CONDUIT = 12121005;

    @Test
    public void pentacleMatchesGms() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(1000001);
        AffectedArea aa = new AffectedArea(BURNING_CONDUIT);
        aa.setObjectId(3);
        aa.setOwner(owner);
        aa.setSkillID(BURNING_CONDUIT);
        aa.setSlv(30);
        aa.setDelay((short) 6);
        aa.setRect(new Rect(-264, -150, 336, 150));
        aa.setPosition(new Position(36, 0));
        aa.setDuration(45200);
        assertBytes("8107030000000041420F00ADF3B8001E000600F8FEFFFF6AFFFFFF50010000960000000000000024"
                        + "0000000000000000000000000000000000000000000000000000000090B000000000000000000000"
                        + "00010000000000",
                FieldPacket.affectedAreaCreated(aa));
    }
}
