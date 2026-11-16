package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * GMS v272 around World Inside the Hat (Hyper Blink): the screen warp played before every move into or out of the hat
 * and Spiegelmann's mission notice (1111-night log 11-12 00:09:37.799 and 00:10:03.435, Challenger-Heroic world 52).
 */
public class HyperBlinkGoldenTest {

    private static final String FIELD_EFFECT = "2E03";
    private static final String BLOW_WEATHER = "3603";
    private static final String CLOSE_UI = "FE04";
    private static final String EFFECT = "EE04";
    private static final String FADE_OUT = "1C00000000" + "2800"
            + "4574632F4D696E6967616D65436C69656E742E696D672F74657261426C696E6B2F466164654F7574" + "0000" + "0A000000"
            + "19000000";
    private static final String FADE_IN = "1C01000000" + "2700"
            + "4574632F4D696E6967616D65436C69656E742E696D672F74657261426C696E6B2F46616465496E" + "0000" + "0A000000"
            + "19000000";
    private static final String WARP_OUT = "1B00000000" + "0900" + "57617270447269766538040000" + "0000000000000000"
            + "32000000320000002300000014000000";
    private static final String WARP_IN = "1B01000000" + "0900" + "576172704472697665" + "E0010000" + "0000000000000000"
            + "32000000320000002300000014000000";

    @Test
    public void theWarpIsSixFieldEffectsInGmsOrder() {
        List<OutPacket> packets = HyperBlink.warpEffects();
        assertEquals(6, packets.size());
        assertBytes(FIELD_EFFECT + FADE_OUT, packets.get(0));
        assertBytes(FIELD_EFFECT + WARP_OUT, packets.get(1));
        assertBytes(FIELD_EFFECT + WARP_OUT, packets.get(2));
        assertBytes(FIELD_EFFECT + FADE_IN, packets.get(3));
        assertBytes(FIELD_EFFECT + WARP_IN, packets.get(4));
        assertBytes(FIELD_EFFECT + WARP_IN, packets.get(5));
    }

    /** The Exit button (lethe-friend 1928 Channel 1, 19:31:25.129-.214 and 19:38:46.219-.296). */
    @Test
    public void theWayOutClosesTheGuideThenWarpsWithThePortalSound() {
        List<OutPacket> packets = HyperBlink.leaveEffects();
        assertEquals(8, packets.size());
        assertBytes(CLOSE_UI + "19060000", packets.get(0));
        assertBytes(FIELD_EFFECT + FADE_OUT, packets.get(1));
        assertBytes(FIELD_EFFECT + WARP_OUT, packets.get(2));
        assertBytes(FIELD_EFFECT + WARP_OUT, packets.get(3));
        assertBytes(FIELD_EFFECT + FADE_IN, packets.get(4));
        assertBytes(FIELD_EFFECT + WARP_IN, packets.get(5));
        assertBytes(FIELD_EFFECT + WARP_IN, packets.get(6));
        assertBytes(EFFECT + "0D" + "FFFFFFFF", packets.get(7));
    }

    @Test
    public void thePotionMissionNotice() {
        String text = "You successfully used the potion! Please talk to Spiegelmann to proceed with the mission!";
        StringBuilder hex = new StringBuilder();
        for (byte b : text.getBytes(java.nio.charset.StandardCharsets.US_ASCII)) {
            hex.append(String.format("%02X", b));
        }
        assertEquals(text, HyperBlink.mission(102429).notice());
        assertBytes(BLOW_WEATHER + "F3204E00" + "5900" + hex + "04000000" + "00" + "01",
                FieldPacket.blowWeather(5120243, text, 4, true));
    }

    @Test
    public void theLevelHuntNotice() {
        // the friend's Lethe log 2026-11-11 1928 Channel 1 19:46:11.181
        String text = HyperBlink.mission(HyperBlinkMissions.LEVEL_HUNT_QUEST).notice();
        assertBytes(BLOW_WEATHER + "F3204E00 4800 596F75277665207265616368656420"
                        + "4C762E203130302E2054616C6B20746F20537069656765"
                        + "6C6D616E6E20746F2070726F63656564207769746820"
                        + "746865206D697373696F6E21 04000000 00 01",
                FieldPacket.blowWeather(5120243, text, 4, true));
    }
}
