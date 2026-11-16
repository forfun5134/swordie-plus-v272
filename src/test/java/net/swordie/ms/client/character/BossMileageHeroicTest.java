package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** Heroic worlds keep Reward Points in RewardPointWallet; the upstream mileage ledger must leave them alone. */
public class BossMileageHeroicTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Test
    public void heroicCharactersAreLeftToTheHeroicWallet() {
        assertFalse(BossMileage.appliesTo(WorldTestUtil.player(WorldType.Reboot)));
        assertTrue(BossMileage.appliesTo(WorldTestUtil.player(WorldType.Normal)));
        assertFalse(BossMileage.appliesTo(null));
    }

    @Test
    public void expiryNeverTrimsAHeroicBalance() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setRewardPoints(1234);
        BossMileage.expire(chr);
        assertEquals(1234, chr.getRewardPoints());
    }
}
