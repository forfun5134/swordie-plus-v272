package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.commerce.voyage.VoyageFieldInfo;
import net.swordie.ms.client.character.commerce.voyage.voyagefield.VoyageFieldType;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The trade voyage at sea. The 272.3 En Route field (fieldType 56) takes Out 2357 in its own OnPacket (0x143adf220)
 * and reads 1 type: 4 start (4 4 4, 1 tutorial, 4 route, 1 new voyage; a resumed one reads more), 5 end (1, [4], 4
 * shortened, 4 kills, 4 cost, 4 basic, 4 bonus, 1 route, 4 voyages done), 6 kills (4), 7 horde timer (4 ms, 1 hide),
 * 8 shortened time (4), 9 sail on (nothing). The opcode had no number, so none of it reached the client: no route or
 * progress bar, no horde timer and no end window to leave by.
 */
public class VoyageFieldInfoLayoutTest {

    private static String hex(VoyageFieldInfo info) {
        return HexFormat.of().formatHex(VoyageFieldPool.voyageFieldInfo(info).getData());
    }

    @Test
    public void voyageFieldInfoGoesOutOn2357() {
        assertEquals(2357, OutHeader.VOYAGE_FIELD_INFO.getValue());
    }

    @Test
    public void voyageFieldInfoPassesTheFieldFilter() {
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("VOYAGE_FIELD_INFO"));
    }

    @Test
    public void startNamesTheRouteAsANewVoyage() {
        var info = new VoyageFieldInfo(VoyageFieldType.VoyageStarted);
        info.voyageId = 3;
        assertEquals("3509" + "04" + "00000000" + "00000000" + "00000000" + "00" + "03000000" + "01", hex(info));
    }

    @Test
    public void endCarriesTheTotalsTheEndWindowShows() {
        var info = new VoyageFieldInfo(VoyageFieldType.VoyageCompleted);
        info.shortenedDuration = 1000;
        info.mobKills = 60;
        info.basicIncome = 5;
        info.bonusIncome = 5;
        info.voyageId = 2;
        info.voyageCompletedAmount = 7;
        assertEquals("3509" + "05" + "00" + "e8030000" + "3c000000" + "00000000" + "05000000" + "05000000" + "02"
                + "07000000", hex(info));
    }

    @Test
    public void countersAndTimersAreOneFieldEach() {
        var kills = new VoyageFieldInfo(VoyageFieldType.MobsEliminated);
        kills.mobKills = 12;
        assertEquals("3509" + "06" + "0c000000", hex(kills));

        var horde = new VoyageFieldInfo(VoyageFieldType.HordeTimer);
        horde.hordeTimerSec = 60000;
        assertEquals("3509" + "07" + "60ea0000" + "00", hex(horde));

        var shortened = new VoyageFieldInfo(VoyageFieldType.ShortenedVoyageDuration);
        shortened.shortenedDuration = 2500;
        assertEquals("3509" + "08" + "c4090000", hex(shortened));

        assertEquals("3509" + "09", hex(new VoyageFieldInfo(VoyageFieldType.VoyageDuration)));
    }
}
