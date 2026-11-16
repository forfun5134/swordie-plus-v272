package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What an account has left: its free burns from the settings, plus gifts, minus what it has used. A gift can always be
 * used, however many free burns went before it.
 */
public class BurnAllowanceTest {

    /** The ledger in memory, as coin_rewards would answer. */
    static final class MemoryStore implements BurnAllowance.Store {
        final Map<String, Integer> rows = new HashMap<>();
        int gifts;
        int writes;
        boolean unreadable;
        /** Reads that still work; after that every read fails, as a lost connection would. */
        int readsLeft = Integer.MAX_VALUE;

        @Override
        public int read(int accId, String kind, String key) {
            if (unreadable || readsLeft-- <= 0) {
                return Integer.MAX_VALUE;
            }
            return rows.getOrDefault(accId + "/" + kind + "/" + key, -1);
        }

        @Override
        public boolean write(int accId, String kind, String key, int amount) {
            writes++;
            rows.put(accId + "/" + kind + "/" + key, amount);
            return true;
        }

        @Override
        public int gifts(int accId, BurnType type) {
            return type == BurnType.HYPER ? gifts : 0;
        }

        int used(String key) {
            return rows.getOrDefault("7/burn_used/" + key, 0);
        }
    }

    private final MemoryStore store = new MemoryStore();
    private BurnAllowance.Store realStore;
    /** the account's world's settings */
    private FeatureValues settings = FeatureOverrides.worldValues(Map.of());

    @Before
    public void useMemory() {
        realStore = BurnAllowance.useStore(store);
    }

    @After
    public void putBack() {
        BurnAllowance.useStore(realStore);
        FeatureOverrides.clear();
    }

    static Account account(Char... chars) {
        Set<Char> set = new HashSet<>(Arrays.asList(chars));
        Account acc = new Account(7, WorldId.Bera.getVal()) {
            @Override
            public Set<Char> getCharacters() {
                return set;
            }
        };
        return acc;
    }

    static Char burned(int id, int burningType) {
        Char chr = MockUtil.createChar();
        chr.setId(id);
        chr.getAvatarData().getCharacterStat().setBurningType(burningType);
        return chr;
    }

    @Test
    public void aNewAccountHasTheFreeAmounts() {
        Account acc = account();

        Assert.assertEquals(2, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.BEYOND, settings));
    }

    @Test
    public void aThirdHyperBurnIsRefused() {
        Account acc = account();

        Assert.assertTrue(BurnAllowance.spend(acc, BurnType.HYPER, settings));
        Assert.assertTrue(BurnAllowance.spend(acc, BurnType.HYPER, settings));
        Assert.assertFalse(BurnAllowance.spend(acc, BurnType.HYPER, settings));
        Assert.assertEquals(0, BurnAllowance.left(acc, BurnType.HYPER, settings));
    }

    @Test
    public void hyperAndBeyondAreCountedApart() {
        Account acc = account();

        BurnAllowance.spend(acc, BurnType.HYPER, settings);

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.BEYOND, settings));
    }

    @Test
    public void freeBurnsAreSpentBeforeGifts() {
        Account acc = account();
        store.gifts = 1;

        Assert.assertEquals(3, BurnAllowance.left(acc, BurnType.HYPER, settings));
        BurnAllowance.spend(acc, BurnType.HYPER, settings);
        BurnAllowance.spend(acc, BurnType.HYPER, settings);
        Assert.assertEquals(0, store.used("hyper_gift"));
        Assert.assertTrue(BurnAllowance.spend(acc, BurnType.HYPER, settings));

        Assert.assertEquals(2, store.used("hyper_free"));
        Assert.assertEquals(1, store.used("hyper_gift"));
        Assert.assertFalse(BurnAllowance.spend(acc, BurnType.HYPER, settings));
    }

    @Test
    public void overspendingFreeBurnsNeverEatsAGift() {
        settings = FeatureOverrides.worldValues(Map.of(Feature.BURNING_FREE_HYPER, 0));
        Account acc = account(burned(1, BurningModule.TYPE_HYPER_MAX));
        store.gifts = 1;

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertTrue(BurnAllowance.spend(acc, BurnType.HYPER, settings));
        Assert.assertEquals(0, BurnAllowance.left(acc, BurnType.HYPER, settings));
    }

    @Test
    public void loweringASettingLeavesGiftsAlone() {
        Account acc = account();
        store.gifts = 1;
        BurnAllowance.spend(acc, BurnType.HYPER, settings);
        BurnAllowance.spend(acc, BurnType.HYPER, settings);

        settings = FeatureOverrides.worldValues(Map.of(Feature.BURNING_FREE_HYPER, 1));

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
    }

    @Test
    public void seedingCountsBurnedCharactersOnce() {
        Account acc = account(burned(1, BurningModule.TYPE_HYPER_MAX), burned(2, BurningModule.TYPE_NONE));

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
        BurnAllowance.seed(acc);
        BurnAllowance.seed(acc);
        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertEquals(1, store.used("hyper_free"));
    }

    @Test
    public void seedingCountsEachTypeOnItsOwnSide() {
        Account acc = account(burned(1, BurningModule.TYPE_BEYOND));

        Assert.assertEquals(2, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertEquals(0, BurnAllowance.left(acc, BurnType.BEYOND, settings));
    }

    @Test
    public void deletingABurnedCharacterGivesNothingBack() {
        Account acc = account(burned(1, BurningModule.TYPE_HYPER_MAX));
        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));

        acc.getCharacters().clear();

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, settings));
    }

    @Test
    public void anUnreadableLedgerIsUnknownAndSpendsNothing() {
        Account acc = account();
        store.unreadable = true;

        Assert.assertEquals(BurnAllowance.UNKNOWN, BurnAllowance.left(acc, BurnType.HYPER, settings));
        Assert.assertFalse(BurnAllowance.spend(acc, BurnType.HYPER, settings));
        Assert.assertEquals(0, store.writes);
    }

    /** Whichever read fails, a used count never goes down: that would hand back every burn the account has used. */
    @Test
    public void aReadFailingPartWayThroughASpendNeverResetsACount() {
        for (int reads = 0; reads < 10; reads++) {
            MemoryStore partial = new MemoryStore();
            BurnAllowance.useStore(partial);
            partial.write(7, "burn_seeded", "seed", 1);
            partial.write(7, "burn_used", "hyper_free", 2);
            partial.gifts = 1;
            partial.readsLeft = reads;

            BurnAllowance.spend(account(), BurnType.HYPER, settings);

            Assert.assertTrue("after " + reads + " reads", partial.used("hyper_free") >= 2);
        }
    }

    @Test
    public void aSpendThatLostItsLedgerWritesNothing() {
        store.write(7, "burn_seeded", "seed", 1);
        store.write(7, "burn_used", "hyper_free", 1);
        int writes = store.writes;
        store.readsLeft = 2; // the seeded flag and the free count; the gift count then fails

        Assert.assertFalse(BurnAllowance.spend(account(), BurnType.HYPER, settings));

        Assert.assertEquals(writes, store.writes);
    }

    @Test
    public void describeLeftUsesSingularAndPlural() {
        Assert.assertEquals("Your account has 2 Hyper Burns and 1 Burning Beyond left.",
                BurnAllowance.describeLeft(2, 1));
        Assert.assertEquals("Your account has 1 Hyper Burn and 0 Burning Beyonds left.",
                BurnAllowance.describeLeft(1, 0));
    }
}
