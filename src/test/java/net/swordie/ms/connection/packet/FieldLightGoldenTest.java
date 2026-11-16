package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.world.field.FieldLight;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/**
 * The spotlight GMS v272 puts on Spiegelette's Horizon Portal hint in Henesys (gms-1113-v272-lethe-skip-arcane
 * 2026-11-13 2022 Channel 1, 20:37:55.585-20:38:02.098), packet by packet; the light's removal from the Nameless Town
 * hint (20:41:47.279).
 */
public class FieldLightGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final String SPOTLIGHT = "light0";
    private static final int KIND = 1;

    private static byte[] hex(String text) {
        byte[] out = new byte[text.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(text.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static void assertGms(String gms, FieldLight light) {
        OutPacket packet = FieldPacket.fieldLight(light);
        byte[] data = packet.getData();
        Assert.assertArrayEquals(hex(gms), Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
    }

    @Test
    public void lightsOff() {
        assertGms("02000000", FieldLight.off());
    }

    @Test
    public void lightingOnInWhite() {
        assertGms("0100000001000000", FieldLight.on(1));
        assertGms("0500000003000000FF000000FF000000FF000000", FieldLight.color(3, 255, 255, 255));
    }

    @Test
    public void spotlightPlacedOnThePortal() {
        assertGms("07000000010000000100000006006C6967687430", FieldLight.create(KIND, SPOTLIGHT));
        assertGms("07000000040000000100000006006C6967687430FF000000FF000000FF000000FF000000",
                FieldLight.color(KIND, SPOTLIGHT, 255, 255, 255, 255));
        assertGms("07000000030000000100000006006C6967687430E60000008CFFFFFF",
                FieldLight.position(KIND, SPOTLIGHT, 230, -116));
        assertGms("07000000050000000100000006006C6967687430B80B0000A00F0000",
                FieldLight.radius(KIND, SPOTLIGHT, 3000, 4000));
    }

    @Test
    public void sceneDimsAroundTheSpotlight() {
        assertGms("0600000002000000FF000000FF000000FF00000004000000B80B0000", FieldLight.fade(2, 255, 255, 255, 4, 3000));
        assertGms("060000000300000032000000320000003200000004000000B80B0000",
                FieldLight.fade(3, 50, 50, 50, 4, 3000));
        assertGms("070000000B0000000100000006006C696768743078000000A000000004000000DC050000",
                FieldLight.radiusTween(KIND, SPOTLIGHT, 120, 160, 4, 1500));
    }

    @Test
    public void spotlightRemoved() {
        assertGms("07000000020000000100000006006C6967687430", FieldLight.remove(KIND, SPOTLIGHT));
    }
}
