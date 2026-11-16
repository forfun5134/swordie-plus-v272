package net.swordie.ms.client.character;

import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

/**
 * The meso cap is the v271.5 client's own limit, 9,999,999,999,999 (see docs/v271-notes.md, Mesos). The wallet and
 * storage both stop there.
 */
public class MesoCapTest {

    /** The value 0x1409491B3 returns in the v271.5 client */
    private static final long CLIENT_MESO_LIMIT = 0x9184E729FFFL;
    /** the cap before it followed the client */
    private static final long OLD_MAX_MONEY = 99_999_999_999L;

    @Test
    public void theCapIsTheClientsLimit() {
        Assert.assertEquals(CLIENT_MESO_LIMIT, GameConstants.MAX_MONEY);
    }

    @Test
    public void aWalletTakesMesosPastTheOldCap() {
        Char chr = MockUtil.createChar();
        chr.getAvatarData().getCharacterStat().setMoney(OLD_MAX_MONEY);
        Assert.assertTrue(chr.canAddMoney(GameConstants.MAX_MONEY - OLD_MAX_MONEY));
    }

    @Test
    public void mesoDropRangeHoldsAtTheInt() {
        Assert.assertEquals(GameConstants.MAX_MONEY_MULT * 250, GameConstants.maxMesoDrop(250));
        Assert.assertEquals(Integer.MAX_VALUE, GameConstants.maxMesoDrop(Integer.MAX_VALUE));
    }

    @Test
    public void storageStopsAtTheCap() {
        Trunk trunk = new Trunk();
        Assert.assertTrue(trunk.canAddMoney(GameConstants.MAX_MONEY));
        Assert.assertFalse(trunk.canAddMoney(GameConstants.MAX_MONEY + 1));
    }
}
