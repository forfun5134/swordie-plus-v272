package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.commerce.vessel.Vessel;
import net.swordie.ms.client.character.commerce.voyage.VoyageInfoType;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Maestra Fiametta's trade voyage window. The 272.3 client reads the voyage info on Out 734 (case 734 of
 * 0x145f15430 -> 0x145f90760): 1 type, then for 12 a success byte and the vessel (1 type, 4 level, 4 exp, 4 energy,
 * FILETIME) that the sailing window checks its energy against. We sent it as 627, a Zero/Angelic Buster handler, so the
 * window saw no energy and other servers' clients got a packet they did not expect. GMS sends the same body on 734
 * (2026-11-11 2229 Channel 1 22:29:39.620 and 11 more logs).
 */
public class VoyageInfoLayoutTest {

    private static Vessel newSkiff() {
        return new Vessel() {
            @Override
            public int getMaxEnergy() {
                return 100;
            }
        };
    }

    @Test
    public void vesselInfoIsSentOn734AsGmsSendsIt() {
        assertEquals(734, OutHeader.UPDATE_VOYAGE_INFO.getValue());
        String hex = HexFormat.of().formatHex(
                WvsContext.updateVoyageInfo(VoyageInfoType.UpdateVesselInfo_2, newSkiff()).getData());
        assertEquals(2 + 23, hex.length() / 2);
        assertEquals("de02" + "0c01" + "00" + "01000000" + "00000000" + "64000000", hex.substring(0, 2 * 17));
    }

    @Test
    public void routeUnlockSaysItWorkedThenNamesTheRoute() {
        assertEquals("de02" + "0d" + "01" + "03",
                HexFormat.of().formatHex(WvsContext.updateVoyageInfo(VoyageInfoType.UnlockVoyageRoute, 3).getData()));
    }

    @Test
    public void voyageInfoPassesTheFieldFilter() {
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("UPDATE_VOYAGE_INFO"));
    }
}
