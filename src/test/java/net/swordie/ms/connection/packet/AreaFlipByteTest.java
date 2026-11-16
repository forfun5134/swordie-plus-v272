package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * AFFECTED_AREA_CREATED read the way the v272 client reads it (272 0x141899780): the flip byte comes only for the
 * skills of its list (0x14112d990), which holds the HEXA Pirate's Banner ids next to Pirate's Banner itself. Without
 * the byte the client takes the first byte of the duration as the flip and reads past the packet's end.
 */
public class AreaFlipByteTest {

    private static final int DURATION = 60000;
    private static final int BEAST_TAMER_CHAMP_CHARGE = 400021039;
    private static final int OPCODE = 2, INT = 4, SHORT = 2, BYTE = 1, RECT = 16;
    private static final int TO_FLIP = OPCODE + INT + BYTE + INT + INT + SHORT + SHORT + RECT + INT + SHORT + SHORT
            + INT + INT + BYTE + INT + INT + INT + INT;

    private static byte[] banner(int skillId, boolean flip) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(1000001);
        AffectedArea aa = new AffectedArea(skillId);
        aa.setObjectId(7);
        aa.setOwner(owner);
        aa.setSkillID(skillId);
        aa.setSlv(30);
        aa.setRect(new Rect(-330, -430, 330, 100));
        aa.setPosition(new Position(120, 35));
        aa.setFlip(flip);
        aa.setDuration(DURATION);
        return FieldPacket.affectedAreaCreated(aa).getData();
    }

    private static void assertClientReadsFlipThenDuration(int skillId) {
        ByteBuffer read = ByteBuffer.wrap(banner(skillId, true)).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(1, read.get(TO_FLIP));
        Assert.assertEquals(DURATION, read.getInt(TO_FLIP + BYTE));
    }

    @Test
    public void everyHexaPiratesBannerCarriesTheFlipByteAsTheBannerDoes() {
        int length = banner(Pirate.PIRATES_BANNER, true).length;
        for (int hexa : new int[]{Pirate.HEXA_PIRATES_BANNER, Pirate.HEXA_PIRATES_BANNER_2,
                Pirate.HEXA_PIRATES_BANNER_3}) {
            assertClientReadsFlipThenDuration(hexa);
            Assert.assertEquals(length, banner(hexa, true).length);
        }
        assertClientReadsFlipThenDuration(Pirate.PIRATES_BANNER);
    }

    @Test
    public void anAreaOutsideTheListHasNoFlipByte() {
        ByteBuffer read = ByteBuffer.wrap(banner(BEAST_TAMER_CHAMP_CHARGE, true)).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(DURATION, read.getInt(TO_FLIP));
    }

}
