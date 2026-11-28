package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

/** GMS client skill-up bytes (Khali's Impulse, max level 9). */
public class SkillUpAmountTest {

    private static int amountOf(String hex) {
        String[] h = hex.split(" ");
        byte[] b = new byte[h.length];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(h[i], 16);
        }
        InPacket in = new InPacket(b);
        in.decodeInt(); // skill
        return in.decodeInt();
    }

    @Test
    public void sevenToEightSendsOneLevel() {
        Assert.assertEquals(1, UserStatHandler.skillUpAmount(amountOf("28 61 2f 09 01 00 00 00")));
    }

    @Test
    public void lastLevelSendsZeroAndMeansOneLevel() {
        Assert.assertEquals(1, UserStatHandler.skillUpAmount(amountOf("28 61 2f 09 00 00 00 00")));
    }

    @Test
    public void gmsTwoLevelRequestKept() {
        Assert.assertEquals(2, UserStatHandler.skillUpAmount(amountOf("EA 03 00 00 02 00 00 00")));
    }

    @Test
    public void negativeStaysInvalid() {
        Assert.assertTrue(UserStatHandler.skillUpAmount(-1) < 1);
    }
}
