package net.swordie.ms.client.character.erdalink;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;

public class ErdaLinkModuleTest {

    @Test
    public void characterWithoutStonesSendsTheEmptyState() {
        Char chr = MockUtil.createChar();
        OutPacket out = new OutPacket();
        ErdaLinkModule.encode(chr, out);
        assertArrayEquals(new byte[9], out.getData());
    }

    @Test
    public void stoneEntryCarriesItsIdAsDataKey() {
        OutPacket out = new OutPacket();
        ErdaLinkModule.encodeStone(out, 5, 3);
        assertArrayEquals(new byte[]{5, 0, 0, 0, 5, 0, 0, 0, 3, 0, 0, 0}, out.getData());
    }
}
