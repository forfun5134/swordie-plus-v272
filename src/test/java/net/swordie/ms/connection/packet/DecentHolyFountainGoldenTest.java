package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.junit.Assert.assertEquals;

/** Decent Holy Fountain as GMS v272 sends it (logs 2026-11-13 2046 Channel 1 (2) 20:50:35-38, 2026-11-15 1355 Channel 1 15:20). */
public class DecentHolyFountainGoldenTest {

    private static final int FOUNTAIN = 400001097;
    private static final int VESTIGE = 400001098;

    @Test
    public void healIsXPercentOfMaxHpRoundedDown() {
        // GMS: max HP 31956 at skill level 1 (x = 5) healed 18537 -> 20134
        assertEquals(1597, JobSkillHandler.decentHolyFountainHeal(31956, 5));
    }

    @Test
    public void vestigeAreaMatchesGms() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xC7BB89);
        AffectedArea aa = new AffectedArea(VESTIGE);
        aa.setObjectId(0x797);
        aa.setOwner(owner);
        aa.setSkillID(VESTIGE);
        aa.setSlv(1);
        aa.setPosition(new Position(-4, 47));
        aa.setRect(new Rect(-4, 47, -4, 47));
        aa.setDuration(0x6FCD);
        String gms = "97 07 00 00 00 89 bb c7 00 4a 88 d7 17 01 00 00 00 fc ff ff ff 2f 00 00 00 fc ff ff ff 2f 00 00 00"
                + " 00 00 00 00 fc ff 2f 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                + " cd 6f 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00 cd 6f 00 00";
        assertBytes(gms, FieldPacket.affectedAreaCreated(aa));
    }

    @Test
    public void usedUpFountainIsRemovedWithZero() {
        AffectedArea aa = new AffectedArea(FOUNTAIN);
        aa.setObjectId(0x796);
        aa.setSkillID(FOUNTAIN);
        assertBytes("96 07 00 00 00 00 00 00", FieldPacket.affectedAreaRemoved(aa, false));
    }

    @Test
    public void otherAreasStillRemoveWithOne() {
        AffectedArea aa = new AffectedArea(1);
        aa.setObjectId(0x582);
        aa.setSkillID(400030002);
        assertBytes("82 05 00 00 01 00 00 00", FieldPacket.affectedAreaRemoved(aa, false));
    }

    /** The packet's bytes after its 2-byte header. */
    private static void assertBytes(String gms, OutPacket p) {
        String got = PacketBytes.hex(p).replace(" ", "").toLowerCase();
        assertEquals(gms.replace(" ", "").toLowerCase(), got.substring(4));
    }
}
