package net.swordie.ms.handlers.user;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * The Lie Detector answer: the v272 client sends the test type first, then the typed text.
 */
public class AntiMacroResponseTest {

    // 4 test type 51, then the answer as a string
    private static InPacket answer(String text) {
        byte[] t = text.getBytes();
        byte[] body = new byte[4 + 2 + t.length];
        body[0] = 51;
        body[4] = (byte) t.length;
        System.arraycopy(t, 0, body, 6, t.length);
        return new InPacket(body);
    }

    private static Char chr() {
        Char chr = new Char();
        User user = new User("ldtest");
        chr.setUser(user);
        user.getOffenseManager().setChr(chr);
        return chr;
    }

    @Test
    public void correctAnswerAfterTheTypePasses() {
        Char chr = chr();
        var om = chr.getOffenseManager();
        om.setLieDetectorAnswer("ABCDEF");
        om.setLieDetectorFails(2);

        MacroHandler.handleAntiMacroResponse(chr, answer("abcdef"));

        assertFalse(om.isDoingLieDetector());
        assertEquals(0, om.getLieDetectorFails());
    }

    @Test
    public void answerWithoutATestIsIgnored() {
        Char chr = chr();
        var om = chr.getOffenseManager();
        om.setLieDetectorFails(2);

        MacroHandler.handleAntiMacroResponse(chr, answer(""));

        assertEquals(2, om.getLieDetectorFails());
    }
}
