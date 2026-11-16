package net.swordie.ms.client.character;

/** Amounts kept per world account (the coin_rewards table); tests swap in their own. */
public interface AccountLedger {

    /** What {@link #read} answers when there is no record. */
    int NONE = -1;

    /** @return the stored amount, {@link #NONE}, or Integer.MAX_VALUE when it can't be read */
    int read(int accId, String kind, String key, String period);

    /** @return whether it was saved */
    boolean write(int accId, String kind, String key, String period, int amount);

    AccountLedger DATABASE = new AccountLedger() {
        @Override
        public int read(int accId, String kind, String key, String period) {
            return SwordieCoinRewards.stored(accId, kind, key, period);
        }

        @Override
        public boolean write(int accId, String kind, String key, String period, int amount) {
            return SwordieCoinRewards.store(accId, kind, key, period, amount);
        }
    };

    /** @return whether a record is there (an unreadable one counts as there, so nothing is given twice) */
    default boolean has(int accId, String kind, String key, String period) {
        return read(accId, kind, key, period) != NONE;
    }
}
