package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.world.ServerEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * How many burns an account can still start: its free ones (its world's settings burning_free_hyper,
 * burning_free_beyond) plus the gifts it qualifies for (ServerEvents), minus what it has used. Hyper Burns and Burning
 * Beyonds are counted apart.
 * <p>
 * A burn is used for good when it starts: ending it early or deleting the character gives nothing back. A burn spends a
 * free one first, then a gift, and the two are stored apart, so having used more than the free amount never eats a gift.
 * <p>
 * The used counts are in coin_rewards (kind burn_used). The first time an account is read they're seeded from its
 * characters, which counts the burns started before this limit existed.
 */
public final class BurnAllowance {

    private static final Logger log = LogManager.getLogger(BurnAllowance.class);

    /** What {@link #left} answers when the ledger can't be read: nothing may start, and nothing is free. */
    public static final int UNKNOWN = -1;

    private static final String KIND_USED = "burn_used";
    private static final String KIND_SEEDED = "burn_seeded";
    private static final String KEY_SEEDED = "seed";
    private static final int NO_RECORD = -1;
    private static final int UNREADABLE = Integer.MAX_VALUE;

    /** Where the counts live; tests swap it with {@link #useStore}. */
    interface Store {
        /** @return the stored amount, -1 for no record, Integer.MAX_VALUE if it can't be read */
        int read(int accId, String kind, String key);

        /** @return whether it was saved */
        boolean write(int accId, String kind, String key, int amount);

        /** @return the gifted burns of this type the account qualifies for, or {@link #UNKNOWN} */
        int gifts(int accId, BurnType type);
    }

    private static final class DatabaseStore implements Store {
        @Override
        public int read(int accId, String kind, String key) {
            return SwordieCoinRewards.stored(accId, kind, key, SwordieCoinRewards.EVER);
        }

        @Override
        public boolean write(int accId, String kind, String key, int amount) {
            return SwordieCoinRewards.store(accId, kind, key, SwordieCoinRewards.EVER, amount);
        }

        @Override
        public int gifts(int accId, BurnType type) {
            return ServerEvents.giftedBurns(accId, type);
        }
    }

    private static Store store = new DatabaseStore();

    private BurnAllowance() {
    }

    /** @return the store it replaced */
    static synchronized Store useStore(Store next) {
        Store old = store;
        store = next;
        return old;
    }

    private static String freeKey(BurnType type) {
        return type.key() + "_free";
    }

    private static String giftKey(BurnType type) {
        return type.key() + "_gift";
    }

    /** @return the used count, or -1 if it can't be read */
    private static int used(int accId, String key) {
        int value = store.read(accId, KIND_USED, key);
        if (value == UNREADABLE) {
            return -1;
        }
        return value == NO_RECORD ? 0 : value;
    }

    /**
     * Counts the burns of the account's characters as used, once ever. After that the stored counts only grow, so
     * deleting a character changes nothing.
     *
     * @return whether the account is seeded
     */
    public static synchronized boolean seed(Account acc) {
        if (acc == null) {
            return false;
        }
        int accId = acc.getId();
        int seeded = store.read(accId, KIND_SEEDED, KEY_SEEDED);
        if (seeded == UNREADABLE) {
            return false;
        }
        if (seeded != NO_RECORD) {
            return true;
        }
        try {
            int hyper = 0;
            int beyond = 0;
            for (Char chr : acc.getCharacters()) {
                // a run's burn spends no allowance, so it never counts as one used
                if (chr.getAvatarData() == null || BurningModule.isRunBurn(chr)) {
                    continue;
                }
                int type = chr.getAvatarData().getCharacterStat().getBurningType();
                if (BurningModule.isHyper(type)) {
                    hyper++;
                } else if (type == BurningModule.TYPE_BEYOND) {
                    beyond++;
                }
            }
            // the flag goes last: a failure part way through is simply seeded again from the same characters
            return (hyper == 0 || store.write(accId, KIND_USED, freeKey(BurnType.HYPER), hyper))
                    && (beyond == 0 || store.write(accId, KIND_USED, freeKey(BurnType.BEYOND), beyond))
                    && store.write(accId, KIND_SEEDED, KEY_SEEDED, 1);
        } catch (Exception e) {
            log.error("Could not count the burns of account " + accId, e);
            return false;
        }
    }

    /**
     * @param settings the account's world's settings
     * @return how many burns of this type the account can still start, or {@link #UNKNOWN}
     */
    public static synchronized int left(Account acc, BurnType type, FeatureValues settings) {
        Counts counts = read(acc, type, settings);
        return counts == null ? UNKNOWN : counts.freeLeft() + counts.giftLeft();
    }

    /**
     * Uses one burn: a free one if any is left, otherwise a gift.
     *
     * @return false when none is left or it couldn't be saved; nothing may start then
     */
    public static synchronized boolean spend(Account acc, BurnType type, FeatureValues settings) {
        // one read for the check and the write: a read failing in between would otherwise look like a count of -1
        Counts counts = read(acc, type, settings);
        if (counts == null) {
            return false;
        }
        if (counts.freeLeft() > 0) {
            return store.write(acc.getId(), KIND_USED, freeKey(type), counts.freeUsed() + 1);
        }
        return counts.giftLeft() > 0 && store.write(acc.getId(), KIND_USED, giftKey(type), counts.giftUsed() + 1);
    }

    private record Counts(int freeSetting, int freeUsed, int gifts, int giftUsed) {
        int freeLeft() {
            return Math.max(0, freeSetting - freeUsed);
        }

        int giftLeft() {
            return Math.max(0, gifts - giftUsed);
        }
    }

    /** @return the account's counts for this type, or null if any of them can't be read */
    private static Counts read(Account acc, BurnType type, FeatureValues settings) {
        if (!seed(acc)) {
            return null;
        }
        int accId = acc.getId();
        int freeUsed = used(accId, freeKey(type));
        int giftUsed = used(accId, giftKey(type));
        int gifts = store.gifts(accId, type);
        if (freeUsed < 0 || giftUsed < 0 || gifts < 0) {
            return null;
        }
        return new Counts(settings.getInt(type.freeSetting()), freeUsed, gifts, giftUsed);
    }

    private static String count(int amount, BurnType type) {
        return amount + " " + (amount == 1 ? type.one() : type.many());
    }

    /** @return the sentence players read about what they have left */
    public static String describeLeft(int hyper, int beyond) {
        return String.format("Your account has %s and %s left.", count(hyper, BurnType.HYPER),
                count(beyond, BurnType.BEYOND));
    }
}
