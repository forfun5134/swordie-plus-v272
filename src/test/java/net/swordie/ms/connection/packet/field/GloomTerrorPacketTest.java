package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

public class GloomTerrorPacketTest {

    private static final int CHAR = 1000001;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void deathInTerrorCarriesTheCharacter() {
        assertEquals("AE08" + "41420F00", hex(GloomFieldPacket.terrorDeath(CHAR)));
    }

    @Test
    public void gaugeAfterAHitOutsideTerror() {
        assertEquals("AD08" + "000C030000E8030000", hex(GloomFieldPacket.gloomGaugeUpdate(false, 780, 1000)));
    }

    @Test
    public void gaugeDrainingInTerror() {
        assertEquals("AD08" + "01BB030000E8030000", hex(GloomFieldPacket.gloomGaugeUpdate(true, 955, 1000)));
    }

    @Test
    public void terrorRunOutCarriesTheCharacter() {
        assertEquals("AF08" + "41420F00", hex(GloomFieldPacket.terrorSurvived(CHAR)));
    }
}
