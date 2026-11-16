package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

/**
 * Polo's and Fritto's bounty minigames pay their coins as they're left (Polo_Out, Fritto_Out). The cases pass the
 * Swordie Coins setting rather than read this server's saved settings.
 */
public class BountyCoinsTest {

    private static Char player() {
        Char chr = MockUtil.createChar();
        chr.setAccount(new Account(0, WorldId.Scania.getVal()));
        return chr;
    }

    @Test
    public void whileCoinsAreOffABountyPaysNothing() {
        Assert.assertEquals(0, SwordieCoinRewards.bountyCoins(player(), 7, false));
    }

    @Test
    public void whileCoinsAreOnABountyPaysWhatItEarned() {
        Assert.assertEquals(7, SwordieCoinRewards.bountyCoins(player(), 7, true));
    }
}
