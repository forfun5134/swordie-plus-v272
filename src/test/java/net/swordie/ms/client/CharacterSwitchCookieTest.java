package net.swordie.ms.client;

import org.junit.Assert;
import org.junit.Test;

import java.util.regex.Pattern;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The relogin cookie of the menu's exit, as GMS v272 sent it (night 2229 Channel 1, 22:33:18.237, 212 bytes). */
public class CharacterSwitchCookieTest {
    private static final String GMS_COOKIE = "RTJYYwOK8r5y1fydvX8wy__NSmlVES69iTCixJrFeIfK_~LSOMySNgsAjKpbNUva_ViXFo_oGi~am77MDS8vhosk2fuuSRlvcsXTXyjYIZojRkQO7OS5fYRaWqY25zR9IWPKmm7350UWOQ6bI4h01GO23P70~yGMmHGikHMwPpaVwZxbEOPWeQwTr9E40sui8jrXzUL4KdBVAO";

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (char ch : text.toCharArray()) {
            sb.append(String.format("%02X", (int) ch));
        }
        return sb.toString();
    }

    @Test
    public void exitCookieMatchesGms() {
        Assert.assertEquals(206, GMS_COOKIE.length());
        assertBytes("6801" + "CE00" + hex(GMS_COOKIE) + "00000000", CharacterSwitch.reloginCookie(GMS_COOKIE, 0));
    }

    @Test
    public void ourCookieHasGmsShape() {
        byte[] data = CharacterSwitch.reloginCookie("x".repeat(206), 0).getData();
        Assert.assertEquals(212 + 2, data.length);
        Assert.assertTrue(Pattern.matches("[A-Za-z0-9_~]{206}", GMS_COOKIE));
    }
}
