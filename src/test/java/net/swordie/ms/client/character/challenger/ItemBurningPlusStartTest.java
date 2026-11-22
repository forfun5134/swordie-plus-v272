package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A start whose gear could not be handed out has to be retryable (EVT-01): the account marker is written before the
 * items, so the failure path clears it again instead of locking the account out of the event for good.
 */
public class ItemBurningPlusStartTest {

    private boolean stored;
    private AccountLedger old;

    @Before
    public void setUp() {
        old = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return stored ? 1 : NONE;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                stored = amount != NONE;
                return true;
            }
        });
    }

    @After
    public void tearDown() {
        ItemBurningPlus.useLedger(old);
    }

    @Test
    public void aStartWhoseGearCouldNotBeGivenIsReleasedAgain() {
        Char chr = MockUtil.createPlayer(1, 7, "Challenger", 200);
        assertFalse(ItemBurningPlus.started(chr));
        stored = true;
        chr.setItemBurningPlusStarted(null);
        assertTrue("the account is marked started", ItemBurningPlus.started(chr));

        ItemBurningPlus.releaseStart(chr);

        assertFalse("the ledger row is cleared", stored);
        assertFalse("and the session no longer thinks it started", ItemBurningPlus.started(chr));
    }
}
